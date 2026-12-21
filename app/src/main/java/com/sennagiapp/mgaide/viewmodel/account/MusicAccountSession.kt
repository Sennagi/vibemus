package com.sennagiapp.mgaide.viewmodel.account

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import com.sennagiapp.mgaide.data.account.PresetAccounts
import com.sennagiapp.mgaide.data.local.AppDispatchers
import com.sennagiapp.mgaide.data.local.AppJson
import com.sennagiapp.mgaide.data.model.IdentityCard
import com.sennagiapp.mgaide.data.model.MgUserProfile
import com.sennagiapp.mgaide.data.network.AppHttp
import com.sennagiapp.mgaide.data.radar.RadarPrefs
import com.sennagiapp.mgaide.data.model.BlankFieldsError
import com.sennagiapp.mgaide.data.radar.RadarScanner
import com.sennagiapp.mgaide.viewmodel.CardProfile
import com.sennagiapp.mgaide.viewmodel.sync.AccountSyncActions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient

internal class MusicAccountSession(
    private val app: Application,
    private val scope: CoroutineScope,
    private val mgPrefs: SharedPreferences,
    private val cloudPrefs: SharedPreferences,
    cloudHttpClient: OkHttpClient,
    private val localData: AccountLocalData,
    private val sync: () -> AccountSyncActions,
) {
    private val mgCookieJar = MgCookieJar(mgPrefs, AppJson.gson)
    private val accountHttp = AppHttp.newBuilder().cookieJar(mgCookieJar).build()
    private val gateway = MgAccountGateway(accountHttp, cloudHttpClient)
    private val localAccountStatePrefs = app.getSharedPreferences("local_account_state", Context.MODE_PRIVATE)
    // Serialize the cookie-backed login and logout requests, including their local transition.
    private val authSessionMutex = Mutex()
    private val _cardProfile = MutableStateFlow(loadCardProfileFromPrefs())
    val cardProfile = _cardProfile.asStateFlow()

    private val _mgProfile = MutableStateFlow<MgUserProfile?>(loadMgProfileFromPrefs())
    val mgProfile: StateFlow<MgUserProfile?> = _mgProfile.asStateFlow()

    // ── 开发者模式 / 用户模拟（2026-10-31 用户口径）────────────────────────
    // 账号页输入指令开启开发者模式并自动登录管理员（预置账号，来自远端 DevU.json）。
    // 管理员账号页的 UID 变红可点击，弹「用户模拟」输入任意 UID → 从 2550505.com
    // 取头像/昵称后把全局身份（mgProfile / currentUid）切到该玩家；留空确定即退出模拟。
    private val _devMode = MutableStateFlow(mgPrefs.getBoolean("dev_mode", false))
    val devMode: StateFlow<Boolean> = _devMode.asStateFlow()

    private val _simulatedProfile = MutableStateFlow(loadSimulatedProfileFromPrefs())
    val simulatedProfile: StateFlow<MgUserProfile?> = _simulatedProfile.asStateFlow()

    private fun loadSimulatedProfileFromPrefs(): MgUserProfile? {
        val raw = mgPrefs.getString("simulated_profile", null) ?: return null
        return runCatching { AppJson.gson.fromJson(raw, MgUserProfile::class.java) }
            .getOrNull()
            ?.takeIf { it.uid.isNotBlank() }
    }

    /** 账号页输入指令后调用：开启开发者模式并登录管理员（账号来自远端预置配置） */
    suspend fun enterDeveloperMode(): Result<MgUserProfile> {
        val admin = runCatching { PresetAccounts.resolveAdmin(app) }.getOrNull()
            ?: return Result.failure(IllegalStateException("未找到预置管理员账号"))
        val result = mgLogin(admin.uid, admin.password)
        // 换号清理会清空 mgPrefs，dev_mode 标记必须在登录落盘之后再写一次
        if (result.isSuccess) {
            _devMode.value = true
            mgPrefs.edit().putBoolean("dev_mode", true).apply()
        }
        return result
    }

    /** 模拟任意 UID 登录（头像/昵称由 2550505.com 查询得到，失败时用 UID 当昵称） */
    fun startUserSimulation(uid: String, username: String, avatarUrl: String?) {
        val target = uid.trim()
        if (target.isEmpty()) {
            exitUserSimulation()
            return
        }
        val profile = MgUserProfile(
            uid = target,
            username = username.trim().ifBlank { target },
            avatarUrl = avatarUrl?.takeIf { it.isNotBlank() },
        )
        _simulatedProfile.value = profile
        mgPrefs.edit().putString("simulated_profile", AppJson.gson.toJson(profile)).apply()
        _mgProfile.value = profile
        _currentUid.value = profile.uid
        feed.identityChanged(profile.uid)
        // 雷达广播身份跟随模拟身份（模拟玩家不是管理员）
        runCatching {
            RadarScanner.updateRadarIdentity(
                uid = profile.uid,
                name = profile.username,
                isAdmin = false,
            )
        }
    }

    /** 退出模拟：回到基础档案（管理员 Dev000） */
    fun exitUserSimulation() {
        if (_simulatedProfile.value == null && !mgPrefs.contains("simulated_profile")) return
        _simulatedProfile.value = null
        mgPrefs.edit().remove("simulated_profile").apply()
        val base = loadBaseMgProfileFromPrefs()
        _mgProfile.value = base
        _currentUid.value = base?.uid
        feed.identityChanged(base?.uid)
        runCatching {
            RadarScanner.updateRadarIdentity(
                uid = base?.uid.orEmpty(),
                name = base?.username,
                isAdmin = base?.uid == "Dev000",
            )
        }
    }
    private val _currentUid = MutableStateFlow<String?>(_mgProfile.value?.uid)
    val currentUid: StateFlow<String?> = _currentUid.asStateFlow()

    init {
        // 2026-12-16：登录账号变化时同步「是否绑定毛怪小镇」，未绑定时停用小镇助手快捷方式
        scope.launch {
            _currentUid.collect { uid ->
                runCatching { com.sennagiapp.mgaide.utils.TownAccountBinding.sync(app, uid) }
            }
        }
    }

    private fun setUserInfo(uid: String, username: String) {
        _currentUid.value = uid
        scope.launch {
            gateway.syncUserToCloud(uid, username)
            sync().scheduleCloudSync(500L)
        }
    }


    private val feed = MaobaFeed(scope) { MaobaPostSource(accountHttp) }
    val maobaPosts get() = feed.posts
    val maobaLoading get() = feed.loading
    val maobaError get() = feed.error
    val maobaHasMore get() = feed.hasMore
    fun refreshPosts() = feed.refresh(_mgProfile.value)
    fun loadMorePosts() = feed.loadMore(_mgProfile.value)

    fun restoreProfile(profile: MgUserProfile, updatedAt: Long) {
        _mgProfile.value = profile
        _currentUid.value = profile.uid
        saveMgProfileToPrefs(profile, updatedAt)
        feed.refresh(_mgProfile.value)
    }

    fun restoreCardProfile(profile: CardProfile, updatedAt: Long) {
        _cardProfile.value = profile
        saveCardProfileToPrefs(profile, updatedAt)
    }

    fun syncOnStartup() {
        _mgProfile.value?.let { profile ->
            // ⚠️ 低优先级：启动期云端身份同步。原先用 viewModelScope（Main），
            // 起步就占主线程；且与 library.start / loadColdStorage 等同时起跑，
            // 把 8 核挤满、和首屏渲染抢资源 —— 用户摸到的就是「刚打开那会儿卡」。
            scope.launch(AppDispatchers.Background) {
                gateway.syncUserToCloud(profile.uid, profile.username)
                sync().scheduleCloudSync(2500L)
            }
        }
    }

    /**
     * 预置账号头像对齐（2026-12-18 用户更新了 DevU.json 的字段并补充了头像）：
     * 远端 `pfp` 变了，但已登录设备本地 `mg_profile` 里仍是上次登录时写入的旧头像，
     * 不重新登录就看不到新头像。启动时刷新远端配置后调用一次：当前若是预置账号
     *（含用户模拟的目标是预置账号）且头像与远端不一致，就只替换 `avatarUrl`，不动 uid/用户名。
     */
    fun alignPresetAvatarFromCache() {
        val current = _mgProfile.value ?: return
        val preset = runCatching { PresetAccounts.findByUid(app, current.uid) }.getOrNull() ?: return
        val remoteAvatar = preset.avatarUrl?.trim().orEmpty()
        if (remoteAvatar.isEmpty() || remoteAvatar == current.avatarUrl?.trim()) return
        val updated = current.copy(avatarUrl = remoteAvatar)
        // 用户模拟态：模拟档案也要同步，否则退出再进入模拟会又回到旧头像
        if (_simulatedProfile.value?.uid == current.uid) {
            _simulatedProfile.value = updated
            mgPrefs.edit().putString("simulated_profile", AppJson.gson.toJson(updated)).apply()
        } else {
            saveMgProfileToPrefs(updated)
        }
        _mgProfile.value = updated
    }

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == "mg_profile") {
            val next = loadMgProfileFromPrefs()
            _mgProfile.value = next
            val nextUid = next?.uid
            _currentUid.value = nextUid
            feed.identityChanged(nextUid)

            // 雷达广播身份刷新：登录（含 WebDAV 恢复）/登出/档案变化都会写 mg_profile，
            // 统一在这里切换（登录用账号名，未登录用匿名昵称）
            runCatching {
                // 自动填充雷达昵称：仅在用户未自定义过时用账号名
                if (RadarPrefs.getRadarNickname(app).isBlank() &&
                    !next?.username.isNullOrBlank()
                ) {
                    RadarPrefs.setRadarNickname(app, next.username)
                }
                val radarUid = next?.uid ?: RadarPrefs.resolveRadarUid(app)
                val radarName = RadarPrefs.resolveRadarName(app)
                RadarScanner.updateRadarIdentity(
                    uid = radarUid,
                    name = radarName,
                    isAdmin = radarUid == "Dev000" || radarName == "管理员"
                )
            }

            sync().onProfileChanged(nextUid)
        }
        if (key == "card_profile" || key == "card_profile_updated_at") {
            _cardProfile.value = loadCardProfileFromPrefs()
        }
    }

    fun startObservingPreferences() = mgPrefs.registerOnSharedPreferenceChangeListener(listener)
    fun close() {
        mgPrefs.unregisterOnSharedPreferenceChangeListener(listener)
        feed.reset()
    }

    fun getMyIdentityCard(): IdentityCard? {
        val profile = _mgProfile.value ?: return null
        val cp = _cardProfile.value
        val style = cp.cardStyle

        val backgroundImageUrl = if (style == 3) {
            "https://cdn.lightxi.com/cloudreve/uploads/2026/01/19/5CyCaJ2d_Image_1768754064904_744.png"
        } else {
            null
        }
        val backgroundGradient = if (backgroundImageUrl != null) {
            null
        } else {
            when ((style % 3 + 3) % 3) {
                1 -> listOf("#1565C0", "#42A5F5")
                2 -> listOf("#00C853", "#FFD600")
                else -> listOf("#FF6B00", "#FF9E00")
            }
        }

        return IdentityCard(
            id = profile.uid,
            name = profile.username,
            avatar = profile.avatarUrl.orEmpty(),
            signature = cp.message,
            exchangeDate = System.currentTimeMillis(),
            cardStyle = style,
            backgroundGradient = backgroundGradient,
            backgroundImageUrl = backgroundImageUrl,
            message = cp.message,
            residence = cp.residence
        )
    }
    /** 全局身份：模拟身份优先于基础档案，保证各处读到的都是当前模拟身份 */
    private fun loadMgProfileFromPrefs(): MgUserProfile? =
        loadSimulatedProfileFromPrefs() ?: loadBaseMgProfileFromPrefs()

    private fun loadBaseMgProfileFromPrefs(): MgUserProfile? =
        mgPrefs.getString("mg_profile", null)?.let(::decodeAccountProfile)

    private fun saveMgProfileToPrefs(profile: MgUserProfile) {
        saveMgProfileToPrefs(profile = profile, updatedAt = System.currentTimeMillis())
    }

    private fun saveMgProfileToPrefs(profile: MgUserProfile, updatedAt: Long) {
        // 用户模拟期间不写基础档案：否则退出模拟后管理员身份会被模拟档案顶掉
        if (_simulatedProfile.value != null) {
            mgPrefs.edit().putString("simulated_profile", AppJson.gson.toJson(profile)).apply()
            return
        }
        mgPrefs.edit()
            .putString("mg_profile", AppJson.gson.toJson(profile))
            .putLong("mg_profile_updated_at", updatedAt)
            .apply()
    }

    fun refreshMgProfileFromPrefs() {
        val next = loadMgProfileFromPrefs()
        _mgProfile.value = next
        _currentUid.value = next?.uid
        feed.identityChanged(next?.uid)
    }

    private fun loadCardProfileFromPrefs(): CardProfile =
        mgPrefs.getString("card_profile", null)?.let(::decodeCardProfile) ?: CardProfile()

    private fun saveCardProfileToPrefs(profile: CardProfile, updatedAt: Long) {
        // 使用 commit() 确保数据立即写入磁盘，避免应用被杀死时数据丢失
        mgPrefs.edit()
            .putString("card_profile", AppJson.gson.toJson(profile))
            .putLong("card_profile_updated_at", updatedAt)
            .commit()
    }

    fun updateCardProfile(profile: CardProfile) = restoreCardProfile(profile, System.currentTimeMillis())
    suspend fun mgLogin(account: String, password: String): Result<MgUserProfile> {
        val a = account.trim()
        val p = password
        if (a.isEmpty() || p.isEmpty()) {
            // 2026-12-12 用户「不要在下面显示"请填写账号与密码"，改成栏账号密码输入框
            // 亮起红色描边，哪个没输入亮哪个」：返回一个可识别的空字段标记，
            // 登录表单认出来就跳过文字渲染，改由它按字段判空点亮红框。
            return Result.failure(IllegalArgumentException(BlankFieldsError))
        }

        // 预置账号（2026-12-16 用户「改成读取远端 DevU.json，不内置在程序里」）：
        // 账号列表来自远端配置，用户名/UID 匹配且密码与远端一致即按预置账号登录。
        val preset = runCatching { PresetAccounts.resolve(app, a, p) }.getOrNull()
        if (preset != null) {
            val profile = MgUserProfile(
                uid = preset.uid,
                username = preset.title,
                avatarUrl = preset.avatarUrl
            )
            _mgProfile.value = profile
            saveMgProfileToPrefs(profile)
            applyLoggedInProfile(profile)
            // 管理员凭据登录即进入开发者模式（账号页 UID 可点开「用户模拟」）。
            // 换号清理会 clear mgPrefs，所以放在 applyLoggedInProfile 之后。
            if (profile.uid == "Dev000" || profile.username == "管理员") {
                _devMode.value = true
                mgPrefs.edit().putBoolean("dev_mode", true).apply()
            }
            return Result.success(profile)
        }

        return authSessionMutex.withLock {
            withContext(Dispatchers.IO) {
                runCatching {
                    mgCookieJar.clear()
                    val profile = gateway.authenticate(a, p)
                    _mgProfile.value = profile
                    saveMgProfileToPrefs(profile)
                    applyLoggedInProfile(profile)
                    profile
                }
            }
        }
    }

    /**
     * 轻量登出：保留所有本地个人数据文件（收藏/历史/曲库缓存/厦门收藏/交换名片等），
     * 仅清空内存态与会话 Cookie，并把当前账号 uid 记录到 local_account_state，
     * 以便同账号再次登录时直接从本地文件恢复，无需等待云端同步。
     * 换号隔离由登录流程（applyLoggedInProfile）在检测到 uid 变化时负责清除旧账号数据。
     */
    private fun logoutKeepLocalData() {
        val leavingUid = _currentUid.value
        if (!leavingUid.isNullOrBlank()) {
            localAccountStatePrefs.edit().putString("last_uid", leavingUid).apply()
        }

        clearIdentity()
        localData.hideOnLogout()

        // 会话 Cookie 缓存（不清会导致重新登录携带旧会话，无法登录）
        mgCookieJar.clear()

        // 第三方平台登录态（2026-12-08 用户「点退出账号后，两个平台的绑定还会留在那里，
        // 你要一并清空 cookie 才对」）：
        //
        // 原先只清了 MG 自己的 cookie，哔哩哔哩与网易云的凭据（bili_auth / netease_auth
        // 两个 prefs 里的 Keystore 密文）原封不动，于是账号页上那两个「已绑定」还在，
        // 看起来像没退干净。退出账号的语义是「这台设备不再代表我」——
        // 第三方平台的会话同样代表用户身份，必须一起清掉。
        //
        // 走各自的 clear() 而不是直接清 prefs：它们内部还要同步进程内缓存
        // （NeteaseAuth 有 cached / cachedLoaded）与同步状态记录，绕过会留下脏读。
        runCatching { com.sennagiapp.mgaide.data.bili.BiliAuth.clear(app) }
        runCatching { com.sennagiapp.mgaide.data.bili.BiliSyncStatus.clear(app) }
        runCatching { com.sennagiapp.mgaide.data.netease.NeteaseAuth.clear(app) }

        // 雷达广播身份切换为匿名（持续雷达运行时，对方看到的名字从账号名变为匿名昵称）
        runCatching {
            val anonUid = RadarPrefs.resolveRadarUid(app)
            val anonName = RadarPrefs.resolveRadarName(app)
            RadarScanner.updateRadarIdentity(anonUid, anonName, false)
        }
    }

    /**
     * 登录成功后统一处理：账号切换隔离 + 记录 last_uid + 从本地文件恢复个人数据 + 触发同步。
     */
    private suspend fun applyLoggedInProfile(profile: MgUserProfile) {
        // 重新登录成功：毛怪俱乐部失效标记清掉（动态页顶部的失效平台卡片随之消失）
        runCatching { com.sennagiapp.mgaide.data.auth.LoginExpiredRegistry.clear("hanser") }
        // 登录后解除未登录每日播放上限的提示状态（已登录本就不受限）
        runCatching { com.sennagiapp.mgaide.data.playback.PlaybackLimit.clearLimitState() }
        // 真实登录（含管理员）结束用户模拟：清掉模拟档案，否则下次刷新身份又会被它顶掉
        if (_simulatedProfile.value != null || mgPrefs.contains("simulated_profile")) {
            _simulatedProfile.value = null
            mgPrefs.edit().remove("simulated_profile").apply()
        }
        val prevUid = localAccountStatePrefs.getString("last_uid", null)
        if (prevUid != null && prevUid != profile.uid) {
            // 换号登录：清除旧账号全部本地个人数据，避免与当前账号数据串号
            discardPreviousAccount()
        }
        // 确保当前账号 profile 落盘（换号清数据时可能已清掉 mg_profile）
        localAccountStatePrefs.edit().putString("last_uid", profile.uid).apply()
        saveMgProfileToPrefs(profile)
        setUserInfo(profile.uid, profile.username)
        // 雷达广播身份刷新：登录后从匿名名切回账号名（持续雷达运行中时立即生效）
        runCatching {
            RadarScanner.updateRadarIdentity(
                uid = profile.uid,
                name = profile.username,
                isAdmin = profile.uid == "Dev000" || profile.username == "管理员"
            )
        }
        // 从本地文件重新加载个人数据到内存（覆盖登出时清空的内存态）；
        // 同账号时本地文件仍在，立即可用，无需等待云端同步。
        localData.reloadAfterLogin()
        feed.refresh(_mgProfile.value)
        sync().requestSyncNow()
    }

    private suspend fun discardPreviousAccount() = withContext(Dispatchers.IO) {
        sync().clearPendingAccountSelection()
        mgPrefs.edit().clear().apply()
        cloudPrefs.edit().clear().apply()
        clearIdentity()
        localData.discardPreviousUserData()
        mgCookieJar.clear()
        localData.clearRadarData()
    }

    private fun clearIdentity() {
        _mgProfile.value = null
        _currentUid.value = null
        feed.reset()
    }

    fun requestLogout() {
        scope.launch { mgLogout() }
    }

    suspend fun mgLogout(): Result<Unit> = authSessionMutex.withLock {
        withContext(Dispatchers.IO) {
            // Invalidate in-flight reconciliation before sending the server request.
            runCatching {
                sync().disableCloudSyncNow()
                gateway.logout()
            }.also {
                logoutKeepLocalData()
                _simulatedProfile.value = null
                mgPrefs.edit()
                    .remove("mg_profile")
                    .remove("mg_profile_updated_at")
                    .remove("simulated_profile")
                    .apply()
            }
        }
    }

    @OptIn(coil.annotation.ExperimentalCoilApi::class)
    suspend fun refreshAvatar(): Result<Unit> {
        return withContext(Dispatchers.IO) {
            runCatching {
                val profile = _mgProfile.value ?: throw IllegalStateException("未登录")
                val uid = profile.uid
                val oldAvatarUrl = profile.avatarUrl

                // 1. 清空所有头像相关数据
                // 1.1 清空本地头像缓存（Coil 图片缓存）
                if (!oldAvatarUrl.isNullOrBlank()) {
                    try {
                        val imageLoader = coil.Coil.imageLoader(app)
                        imageLoader.diskCache?.remove(oldAvatarUrl)
                        imageLoader.memoryCache?.remove(coil.memory.MemoryCache.Key(oldAvatarUrl))
                    } catch (_: Exception) {
                        // 忽略缓存清除错误
                    }
                }

                // 1.2 清空本地存储的头像 URL（保留 UID 和用户名）
                val profileWithoutAvatar = profile.copy(avatarUrl = null)
                _mgProfile.value = profileWithoutAvatar
                // 使用当前时间戳作为更新时间，确保云同步时会被识别为更新
                saveMgProfileToPrefs(profileWithoutAvatar, updatedAt = System.currentTimeMillis())

                // 1.3 如果开启了云同步，先触发一次同步以清空云端头像数据
                val backend = com.sennagiapp.mgaide.viewmodel.sync.readSyncBackend(cloudPrefs)
                if (backend != com.sennagiapp.mgaide.viewmodel.sync.SYNC_BACKEND_NONE) {
                    withContext(Dispatchers.Main) {
                        sync().requestSyncNow()
                    }
                    // 等待一小段时间确保同步请求已发出
                    delay(500)
                }

                val avatarUrl = gateway.fetchAvatarUrl(uid)
                // 3. 更新本地头像缓存
                if (!avatarUrl.isNullOrBlank()) {
                    // 添加时间戳参数强制刷新图片，避免 Coil 缓存
                    val avatarUrlWithTimestamp = if (avatarUrl.contains("?")) {
                        "$avatarUrl&t=${System.currentTimeMillis()}"
                    } else {
                        "$avatarUrl?t=${System.currentTimeMillis()}"
                    }
                    val updatedProfile = profile.copy(avatarUrl = avatarUrlWithTimestamp)
                    _mgProfile.value = updatedProfile
                    // 使用新的时间戳确保云同步会触发
                    saveMgProfileToPrefs(updatedProfile, updatedAt = System.currentTimeMillis())

                    // 4. 如果开启了云同步，同步更新头像到云端
                    if (backend != com.sennagiapp.mgaide.viewmodel.sync.SYNC_BACKEND_NONE) {
                        // 触发云同步，将新的头像信息同步到云端
                        withContext(Dispatchers.Main) {
                            sync().requestSyncNow()
                        }
                    }
                }
            }
        }
    }
}
