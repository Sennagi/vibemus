package com.sennagiapp.mgaide.utils

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.sennagiapp.mgaide.MGAideApplication
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.data.network.TownGatewayClient
import com.sennagiapp.mgaide.viewmodel.account.decodeAccountProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 绑定状态快照：uid 标明这份结论属于哪个账号，切账号时旧结论不会被误用。 */
internal data class TownBindingState(val uid: String = "", val bound: Boolean? = null)

/**
 * 登录账号是否已绑定毛怪小镇（2026-12-16 用户「未绑定毛怪小镇的账户，在毛怪小镇页
 * 不用显示小镇助手的入口。shortcuts 也是」）。
 *
 * 绑定关系只在网关侧（MG 俱乐部 UID ↔ Minecraft 玩家），本地没有可读标志：
 * 未绑定查网关 `/players/by-mgclub/{uid}/minecraft` 返回 40401「未找到该 mgclub id 绑定的玩家」。
 * 判定规则：
 *  - 未登录（uid 空）→ 未绑定；
 *  - 网关 code=0 且有玩家资料 → 已绑定；code=40401 → 未绑定；网络/其它异常 → 保持上次结论；
 *  - 结论按 UID 缓存在本机 prefs，进页先按缓存渲染再后台校准，避免闪烁。
 * 未绑定时停用「小镇助手」桌面快捷方式（静态入口 + 已固定的副本），绑定后重新启用。
 */
internal object TownAccountBinding {

    private const val PREFS_NAME = "town_assistant_binding"
    private const val KEY_BOUND_PREFIX = "bound_"
    private const val RECHECK_INTERVAL_MS = 10 * 60 * 1000L

    private val _state = MutableStateFlow(TownBindingState())
    val state: StateFlow<TownBindingState> = _state.asStateFlow()

    private var lastCheckedUid: String? = null
    private var lastCheckedAt: Long = 0L

    /** 本机缓存的上次结论：true 已绑定 / false 未绑定 / null 从未查过；未登录恒为 false */
    fun cached(context: Context, uid: String?): Boolean? {
        val id = uid?.trim().orEmpty()
        if (id.isEmpty()) return false
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_BOUND_PREFIX + id)) return null
        return prefs.getBoolean(KEY_BOUND_PREFIX + id, false)
    }

    /**
     * 当前账号是否已确认未绑定：仅当未登录、或本机缓存明确记录为未绑定时为 true。
     * 直接读 Auth prefs 取登录态，供拿不到 ViewModel 的同步入口路由用。
     */
    fun isConfirmedUnbound(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PrefsFiles.Auth, Context.MODE_PRIVATE)
        val profile = prefs.getString("simulated_profile", null)
            ?.let(::decodeAccountProfile)
            ?.takeIf { it.uid.isNotBlank() }
            ?: prefs.getString("mg_profile", null)?.let(::decodeAccountProfile)
        val uid = profile?.uid?.trim().orEmpty()
        if (uid.isEmpty()) return true
        return cached(context, uid) == false
    }

    /** 账号 UID 变化或进入相关页面时调用：先用缓存给出状态并同步快捷方式，再按间隔向网关校准。 */
    suspend fun sync(context: Context, uid: String?) {
        val app = context.applicationContext
        val id = uid?.trim().orEmpty()
        if (id.isEmpty()) {
            lastCheckedUid = null
            lastCheckedAt = 0L
            _state.value = TownBindingState("", false)
            TownAssistantShortcut.setEnabled(app, false)
            return
        }
        if (_state.value.uid != id) {
            _state.value = TownBindingState(id, cached(app, id))
        }
        val known = _state.value.bound
        if (known != null) TownAssistantShortcut.setEnabled(app, known)
        val now = System.currentTimeMillis()
        if (lastCheckedUid == id && now - lastCheckedAt < RECHECK_INTERVAL_MS) return
        val fresh = runCatching { TownGatewayClient.queryAccountBinding(id) }.getOrNull()
        // 请求期间账号已切换：旧结果作废
        if (_state.value.uid != id) return
        lastCheckedUid = id
        lastCheckedAt = now
        if (fresh == null) return
        app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_BOUND_PREFIX + id, fresh)
            .apply()
        _state.value = TownBindingState(id, fresh)
        TownAssistantShortcut.setEnabled(app, fresh)
    }
}

/**
 * 当前账号的绑定状态：true 已绑定 / false 未绑定（或未登录）/ null 尚未有结论。
 * 只有确认已绑定才显示小镇助手入口；未确认前按缓存结论走（从没查过则先隐藏，查到后出现）。
 */
@Composable
internal fun rememberTownAccountBound(): Boolean? {
    val context = LocalContext.current
    val app = context.applicationContext as MGAideApplication
    val uid by app.sharedMusicViewModel.currentUid.collectAsState()
    val snapshot by TownAccountBinding.state.collectAsState()
    val id = uid?.trim().orEmpty()
    val cached = remember(id) { TownAccountBinding.cached(context, id) }
    LaunchedEffect(id) {
        runCatching { TownAccountBinding.sync(context, id) }
    }
    return when {
        id.isEmpty() -> false
        snapshot.uid == id -> snapshot.bound ?: cached
        else -> cached
    }
}
