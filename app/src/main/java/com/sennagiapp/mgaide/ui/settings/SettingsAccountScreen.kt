package com.sennagiapp.mgaide.ui.settings

import com.sennagiapp.mgaide.MGAideApplication
import android.content.Context
import android.os.Build
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ImportExport
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.animation.animateContentSize
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import com.sennagiapp.mgaide.ui.components.MgListPage
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import com.sennagiapp.mgaide.data.sync.DeviceIdentity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.data.bili.BiliAuth
import com.sennagiapp.mgaide.data.bili.BiliSyncStatus
import com.sennagiapp.mgaide.data.netease.NeteaseAuth
import com.sennagiapp.mgaide.ui.components.BiliQrLoginDialog
import com.sennagiapp.mgaide.ui.components.LocalSecondaryPageBackdrop
import com.sennagiapp.mgaide.ui.components.MgGlassDropdownPreference
import com.sennagiapp.mgaide.ui.components.MgLoginForm
import com.sennagiapp.mgaide.ui.components.NeteaseQrLoginDialog
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.sennagiapp.mgaide.nav.Route
import com.sennagiapp.mgaide.nav.LocalNavController
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.input.KeyboardType
import com.sennagiapp.mgaide.ui.components.MgDialogTextButton
import com.sennagiapp.mgaide.ui.components.MiuixIndicationProvider
import com.sennagiapp.mgaide.ui.components.WindowDialogBackGate
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.nav.gesture.WindowNavigationEventBridge
import com.sennagiapp.mgaide.ui.components.MgaideWindowDialog
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.viewmodel.sync.CloudSyncWorker
import com.sennagiapp.mgaide.viewmodel.sync.readSyncEnabled
import com.sennagiapp.mgaide.viewmodel.sync.readWifiOnly
import com.sennagiapp.mgaide.viewmodel.sync.setSyncEnabled
import com.sennagiapp.mgaide.viewmodel.sync.setWifiOnly

@Composable

@OptIn(ExperimentalFoundationApi::class)

internal fun SettingsAccountScreen(onBack: () -> Unit) {


    val context = LocalContext.current

    val scope = rememberCoroutineScope()

    val musicViewModel = MGAideApplication.instance.sharedMusicViewModel

    val navController = LocalNavController.current

    val syncPrefs = remember { context.getSharedPreferences(PrefsFiles.CloudSync, Context.MODE_PRIVATE) }



    val mgProfile by musicViewModel.mgProfile.collectAsState()

    val devMode by musicViewModel.devMode.collectAsState()

    val simulatedProfile by musicViewModel.simulatedProfile.collectAsState()

    var showSimulationDialog by remember { mutableStateOf(false) }

    var simulationLoading by remember { mutableStateOf(false) }


    val lifecycleOwner = LocalLifecycleOwner.current

    // 回到本页（含从重登 / 其它页面返回）时自增：触发毛怪俱乐部 Cookie 可用性重检
    var authCheckTick by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {

        val observer = LifecycleEventObserver { _, event ->

            if (event == Lifecycle.Event.ON_RESUME) {

                musicViewModel.refreshMgProfileFromPrefs()

                authCheckTick++

            }

        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }

    }

    // 毛怪俱乐部 Cookie 可用性检测（2026-12-16 用户「账号页那个毛怪俱乐部账号你是不是没加 cookie
    // 可用检测啊…怎么没显示让我重登的按钮」）：仅毛吧真实账号生效，带 token 请求 /user/info，
    // 明确失效（401 / 本地 Cookie 已过期）就登记 LoginExpiredRegistry → 毛怪俱乐部一行出现「重登」。
    // 网络异常（null）不改状态，避免离线时误报失效。
    LaunchedEffect(authCheckTick, mgProfile?.uid, simulatedProfile?.uid) {
        val p = mgProfile
        val maoba = p != null && simulatedProfile == null &&
            com.sennagiapp.mgaide.data.account.PresetAccounts.isPresetUid(p.uid).not() &&
            com.sennagiapp.mgaide.data.account.PresetAccounts.findByUid(context, p.uid) == null
        if (!maoba) {
            com.sennagiapp.mgaide.data.auth.LoginExpiredRegistry.clear("hanser")
            return@LaunchedEffect
        }
        val prefs = context.applicationContext
            .getSharedPreferences(PrefsFiles.Auth, Context.MODE_PRIVATE)
        val token = runCatching {
            com.sennagiapp.mgaide.data.dynamic.HanserDynamic.mgTokenFromPrefs(prefs)
        }.getOrNull()
        if (token.isNullOrBlank()) {
            com.sennagiapp.mgaide.data.auth.LoginExpiredRegistry.markExpired("hanser")
        } else {
            when (com.sennagiapp.mgaide.data.dynamic.HanserDynamic.checkMgTokenValid(token)) {
                true -> com.sennagiapp.mgaide.data.auth.LoginExpiredRegistry.clear("hanser")
                false -> com.sennagiapp.mgaide.data.auth.LoginExpiredRegistry.markExpired("hanser")
                null -> Unit
            }
        }
    }



    fun syncTextFromMessage(message: String): String? {

        // 2026-12-08：改走 SyncMilestone，不再在这里维护第二份中文子串词表
        // （同步层改一个字这边就匹配不上，与「我的」页那颗灯是同一个坑）。
        // 中文文案由 SyncMilestone 独占，这里只负责翻成当前界面语言。
        return when (com.sennagiapp.mgaide.viewmodel.sync.syncMilestoneOf(message)) {

            com.sennagiapp.mgaide.viewmodel.sync.SyncMilestone.UP_TO_DATE,
            com.sennagiapp.mgaide.viewmodel.sync.SyncMilestone.PUSHED ->
                tr("已同步", ja = "同期済み", en = "Synced", hk = "已同步")

            com.sennagiapp.mgaide.viewmodel.sync.SyncMilestone.FAILED_PULL,
            com.sennagiapp.mgaide.viewmodel.sync.SyncMilestone.FAILED_PUSH,
            com.sennagiapp.mgaide.viewmodel.sync.SyncMilestone.FAILED_EXCEPTION,
            com.sennagiapp.mgaide.viewmodel.sync.SyncMilestone.FAILED_NO_ACCOUNT ->
                tr("同步失败", ja = "同期に失敗", en = "Sync failed", hk = "同步失敗")

            com.sennagiapp.mgaide.viewmodel.sync.SyncMilestone.DISABLED ->
                tr("未开启", ja = "オフ", en = "Off", hk = "未開啟")


            com.sennagiapp.mgaide.viewmodel.sync.SyncMilestone.MAINTENANCE ->
                tr("维护中", ja = "メンテナンス中", en = "Maintenance", hk = "維護中")

            null -> null

        }

    }

    // 初值不硬编码「已同步」：取上次同步事件归一成三态文案，没有记录就是「未同步」。
    // 否则「从没同步过」也会显示已同步，形成假同步观感。
    var syncStatusText by rememberSaveable {
        mutableStateOf(
            syncTextFromMessage(syncPrefs.getString("last_sync_event", null).orEmpty())
                ?: tr("未同步", ja = "未同期", en = "Not synced", hk = "未同步")
        )
    }

    LaunchedEffect(Unit) {

        musicViewModel.syncEvents.collect { msg ->

            syncTextFromMessage(msg)?.let { syncStatusText = it }

        }

    }





    var showLogoutConfirmSheet by remember { mutableStateOf(false) }

    var showAvatarRefreshSheet by remember { mutableStateOf(false) }

    // 哔哩哔哩登录态（2026-11-09 用户口径：入口从设置列表挪进账号页首卡，与用户卡融合）
    var biliSession by remember { mutableStateOf(BiliAuth.session(context)) }

    var showBiliLogoutDialog by remember { mutableStateOf(false) }

    // 扫码登录弹窗（2026-11-10 用户口径：登录不进子页面，WebDAV 同款弹窗直接出码）
    var showBiliQrDialog by remember { mutableStateOf(false) }

    // 抖音 Cookie（2026-12-14 用户「抖音接入用方案1」）：抖音作品接口匿名直连被封，
    // 动态页接入抖音需用户自备浏览器 Cookie，这里提供粘贴入口
    var douyinConfigured by remember { mutableStateOf(com.sennagiapp.mgaide.data.douyin.DouyinAuth.isConfigured(context)) }
    var showDouyinCookieDialog by remember { mutableStateOf(false) }
    // 抖音扫码登录弹窗（2026-12-14）：未登录时「登录」直接走扫码，粘贴弹窗降为备选
    var showDouyinQrDialog by remember { mutableStateOf(false) }
    var showDouyinLogoutDialog by remember { mutableStateOf(false) }

    // 网易云音乐登录态（2026-11-15 用户口径：入口与逻辑跟哔哩哔哩完全同款）
    var neteaseSession by remember { mutableStateOf(NeteaseAuth.session(context)) }

    var showNeteaseLogoutDialog by remember { mutableStateOf(false) }

    var showNeteaseQrDialog by remember { mutableStateOf(false) }

    // 「没有密码」引导弹窗（2026-12-16）：未登录时账号页底部提示文案点开
    var showNoPasswordGuide by remember { mutableStateOf(false) }

    // 毛怪俱乐部重登底部悬浮弹窗（2026-12-16）：身份过期时补输密码刷新 token
    var showMaobaReloginSheet by remember { mutableStateOf(false) }

    // 退出账号时两个平台的绑定必须跟着消失（2026-12-08 用户「点退出账号后，两个平台的绑定
    // 还会留在那里，你要一并清空 cookie 才对」）。
    //
    // 凭据清理在 MusicAccountSession.logoutKeepLocalData 里做（BiliAuth.clear /
    // NeteaseAuth.clear）；但这两个 session 是 `remember` 的**页面内状态**，
    // 不跟着账号态重读就会一直显示「已绑定」—— 用户看到的正是这个。
    // 账号态一变（mgProfile 变 null）就重读一次，界面立刻回到未绑定。
    LaunchedEffect(mgProfile?.uid) {
        biliSession = BiliAuth.session(context)
        neteaseSession = NeteaseAuth.session(context)
    }



    // 2026-12-08 用户「同步要一直开启，不需要用户选择」：
    // selectedBackend / setBackend / cloudServiceLabel 三个符号已随两行 BackendRow 一起删除。
    // 同步开关的唯一出口是登录态本身（登录即同步、登出即停）。

    DisposableEffect(syncPrefs) {

        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->

            // 同步可能运行在其他 MusicViewModel 实例（主页/我的页触发），
            // 通过 last_sync_event 变更感知同步里程碑并回读账号态，保证本页立刻刷新
            if (key == "last_sync_event") {

                musicViewModel.refreshMgProfileFromPrefs()

            }

        }

        syncPrefs.registerOnSharedPreferenceChangeListener(listener)

        onDispose { syncPrefs.unregisterOnSharedPreferenceChangeListener(listener) }

    }

    // 用户模拟：留空确定 = 退出模拟回到管理员；否则查 2550505.com 头像/昵称后切换全局身份
    fun applySimulationInput(raw: String) {

        if (simulationLoading) return

        val target = raw.trim()

        if (target.isEmpty()) {

            musicViewModel.exitUserSimulation()

            showSimulationDialog = false

            return

        }

        simulationLoading = true

        scope.launch {

            val info = runCatching { com.sennagiapp.mgaide.data.radar.RadarScanner.fetchMgUserInfo(target) }

                .getOrNull()

            musicViewModel.startUserSimulation(

                uid = target,

                username = info?.second.orEmpty(),

                avatarUrl = info?.first,

            )

            simulationLoading = false

            showSimulationDialog = false

        }

    }



    MgListPage(

        title = if (mgProfile == null) {
            tr("登录毛怪俱乐部账号", ja = "MG Club にログイン", en = "Sign in to MG Club", hk = "登入毛怪俱樂部帳號")
        } else {
            tr("账号", ja = "アカウント", en = "Account", hk = "帳號")
        },

        onBack = onBack,

        // 「没有密码」提示（2026-12-16）：未登录时固定在页面底部居中，灰色 + 下划线，
        // 点击弹 AccountNoPasswordGuideDialog（与播放界面同款引导弹窗）。
        // 放 pinnedContent 而非列表 item：不随列表滚动、恒贴底（槽位已含 24dp + 导航栏避让）。
        pinnedContentIgnoresIme = true,
        pinnedContent = {
            if (mgProfile == null) {
                Box(
                    modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tr("没有密码", ja = "パスワードはありません", en = "No password", hk = "冇密碼"),
                        fontSize = 14.sp,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = top.yukonga.miuix.kmp.utils.SinkFeedback(),
                                onClick = { showNoPasswordGuide = true },
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        },

    ) {

        item {

            val profile = mgProfile

            val isLoggedIn = profile != null

            if (!isLoggedIn) {

                var account by rememberSaveable { mutableStateOf("") }

                var password by rememberSaveable { mutableStateOf("") }

                var isLoading by remember { mutableStateOf(false) }

                var errorText by remember { mutableStateOf<String?>(null) }



                Column(

                    modifier = Modifier

                        .fillMaxWidth()

                        .padding(horizontal = 16.dp)

                ) {

                    MgLoginForm(

                        account = account,

                        password = password,

                        isLoading = isLoading,

                        errorText = errorText,

                        onTermsClick = { navController?.push(Route.TermsOfService) },
                        onPrivacyClick = { navController?.push(Route.PrivacyPolicy) },

                        onAccountChange = { account = it },

                        onPasswordChange = { password = it },

                        onSubmit = {

                            if (isLoading) return@MgLoginForm

                            isLoading = true

                            errorText = null

                            scope.launch {

                                // 账号栏输入管理员预置账号的密码即开启开发者模式并登录管理员（不需要密码）
                                val isAdminCommand =
                                    com.sennagiapp.mgaide.data.account.PresetAccounts
                                        .isAdminAccessCommand(context, account)
                                val result = if (isAdminCommand) {

                                    musicViewModel.enterDeveloperMode()

                                } else {

                                    musicViewModel.mgLogin(account, password)

                                }

                                val p = result.getOrNull()

                                if (p != null) {

                                    password = ""

                                } else {

                                    errorText = result.exceptionOrNull()?.message
                                        ?: tr("登录失败", ja = "ログインに失敗", en = "Sign-in failed", hk = "登入失敗")

                                }

                                isLoading = false

                            }

                        }

                    )
                }

            } else {

                val avatarUrl = profile?.avatarUrl

                // 哔哩哔哩行（2026-11-09 用户口径：与用户卡同款布局融合进首卡，
                // 右侧按钮换成浅红色「退出」；未登录则是「登录」入口进扫码页）
                val bili = biliSession

                // 网易云音乐行（2026-11-15 用户口径：与哔哩哔哩行同款布局与交互）
                val netease = neteaseSession

                // 失效平台登记（各平台在服务端作废 / Cookie 过期 / Keystore 失效时登记）：
                // 读一次 expiredPlatforms 建立 Compose 订阅，重登成功后各 Auth.save 会清掉。
                val expiredPlatforms =
                    com.sennagiapp.mgaide.data.auth.LoginExpiredRegistry.expiredPlatforms()
                val biliExpired = expiredPlatforms.contains("bili")
                val neteaseExpired = expiredPlatforms.contains("netease")
                val douyinExpired = expiredPlatforms.contains("douyin")
                val hanserExpired = expiredPlatforms.contains("hanser")
                // 毛吧账号判定：预置账号 / 开发者 / 模拟身份不是 2550505 真实账号，
                // 毛怪俱乐部那一行置灰（2026-12-16 用户口径）。
                val isMaobaAccount = profile != null &&
                    simulatedProfile == null &&
                    com.sennagiapp.mgaide.data.account.PresetAccounts.isPresetUid(profile.uid).not() &&
                    com.sennagiapp.mgaide.data.account.PresetAccounts.findByUid(context, profile.uid) == null
                // 平台绑定态：凭据还在或刚失效都算「已绑定」（失效走「重登」而不是「登录」）
                val biliBound = bili != null || biliExpired
                val douyinBound = douyinConfigured || douyinExpired
                val neteaseBound = netease != null || neteaseExpired

                Card(

                    colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),

                    cornerRadius = 20.dp,

                    modifier = Modifier

                        .fillMaxWidth()

                        .padding(horizontal = 16.dp),

                    insideMargin = PaddingValues(0.dp)

                ) {

                    Column(modifier = Modifier.fillMaxWidth()) {

                    Row(

                        modifier = Modifier

                            .fillMaxWidth()

                            .padding(horizontal = 16.dp, vertical = 14.dp),

                        verticalAlignment = Alignment.CenterVertically

                    ) {

                        Box(

                            modifier = Modifier

                                .size(44.dp)

                                .clip(CircleShape)

                                .background(MiuixTheme.colorScheme.surfaceContainer),

                            contentAlignment = Alignment.Center

                        ) {

                            if (!avatarUrl.isNullOrBlank()) {

                                val req = remember(avatarUrl) {

                                    ImageRequest.Builder(context)

                                        .data(avatarUrl)

                                        .crossfade(true)

                                        .build()

                                }

                                AsyncImage(

                                    model = req,

                                    contentDescription = null,

                                    modifier = Modifier.fillMaxSize()

                                )

                            } else {

                                Text(

                                    text = profile?.username.orEmpty().trim().firstOrNull()?.toString().orEmpty(),

                                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,

                                    fontWeight = FontWeight.Bold,

                                    fontSize = 16.sp

                                )

                            }

                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {

                            Text(

                                text = profile?.username.orEmpty(),

                                fontWeight = FontWeight.Bold,

                                color = MiuixTheme.colorScheme.onBackground,

                                fontSize = 16.sp,

                                maxLines = 1,

                                overflow = TextOverflow.Ellipsis

                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            // 开发者模式：管理员 UID（以及模拟中的 UID）标红可点，点开「用户模拟」
                            val canSimulate = devMode && (profile?.uid == "Dev000" || simulatedProfile != null)

                            Text(

                                text = "UID：${profile?.uid}",

                                color = if (canSimulate) Color.Red
                                else MiuixTheme.colorScheme.onSurfaceContainerVariant,

                                fontSize = 13.sp,

                                modifier = if (canSimulate) {
                                    Modifier.clickable {
                                        simulationLoading = false
                                        showSimulationDialog = true
                                    }
                                } else Modifier

                            )

                        }

                        Surface(

                            onClick = {

                                showAvatarRefreshSheet = true

                            },

                            shape = RoundedCornerShape(16.dp),

                            color = MiuixTheme.colorScheme.surface,

                            modifier = Modifier

                                .height(34.dp)

                                .width(72.dp)

                        ) {

                            Box(contentAlignment = Alignment.Center) {

                                Text(

                                    text = tr("编辑", ja = "編集", en = "Edit", hk = "編輯"),

                                    fontWeight = FontWeight.Bold,

                                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,

                                    fontSize = 13.sp

                                )

                            }

                        }

                    }

                    // 毛怪俱乐部行（2026-12-16 用户口径：放在哔哩哔哩上面，是登录渠道，
                    // 保证动态页点赞等操作的毛怪身份不过期）。
                    // 毛吧真实账号：已绑定；失效时右侧出现「重登」→ 底部悬浮密码弹窗补登。
                    // 非毛吧账号（预置/开发者/模拟）：整行置灰，不提供按钮。
                    val hanserBound = isMaobaAccount
                    Row(

                        modifier = Modifier

                            .fillMaxWidth()

                            .padding(horizontal = 16.dp, vertical = 14.dp)

                            .then(if (hanserBound) Modifier else Modifier.alpha(0.38f)),

                        verticalAlignment = Alignment.CenterVertically

                    ) {

                        Box(

                            modifier = Modifier

                                .size(44.dp)

                                .clip(CircleShape)

                                .background(MiuixTheme.colorScheme.surfaceContainer),

                            contentAlignment = Alignment.Center

                        ) {

                            Image(

                                painter = painterResource(id = R.drawable.club),

                                contentDescription = null,

                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)

                            )

                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {

                            Text(

                                text = if (hanserBound) {
                                        tr("已绑定", ja = "連携済み", en = "Linked", hk = "已綁定")
                                    } else {
                                        tr("未绑定", ja = "未連携", en = "Not linked", hk = "未綁定")
                                    },

                                fontWeight = FontWeight.Bold,

                                color = MiuixTheme.colorScheme.onBackground,

                                fontSize = 16.sp,

                                maxLines = 1,

                                overflow = TextOverflow.Ellipsis

                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            if (hanserBound && hanserExpired) {

                                Text(

                                    text = tr(
                                        "登录已过期，请重新登录",
                                        ja = "ログインの有効期限が切れました。再度ログインしてください",
                                        en = "Session expired. Please sign in again",
                                        hk = "登入已過期，請重新登入"
                                    ),

                                    color = MiuixTheme.colorScheme.error,

                                    fontSize = 13.sp,

                                    maxLines = 1,

                                    overflow = TextOverflow.Ellipsis

                                )

                            } else if (hanserBound) {

                                Text(

                                    text = buildString {

                                        val name = profile?.username.orEmpty()
                                        if (name.isNotBlank()) append(name)
                                        val uidText = profile?.uid.orEmpty()
                                        if (uidText.isNotBlank()) {
                                            if (isNotEmpty()) append("  ")
                                            append("UID $uidText")
                                        }

                                    },

                                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,

                                    fontSize = 13.sp,

                                    maxLines = 1,

                                    overflow = TextOverflow.Ellipsis

                                )

                            } else {

                                Text(

                                    text = tr(
                                        "仅支持毛吧账号",
                                        ja = "毛吧アカウントのみ対応",
                                        en = "Maoba accounts only",
                                        hk = "只支援毛吧帳號"
                                    ),

                                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,

                                    fontSize = 13.sp,

                                    maxLines = 1,

                                    overflow = TextOverflow.Ellipsis

                                )

                            }

                        }

                        if (hanserBound && hanserExpired) {

                            Surface(

                                onClick = { showMaobaReloginSheet = true },

                                shape = RoundedCornerShape(16.dp),

                                color = MiuixTheme.colorScheme.primary.copy(alpha = 0.12f),

                                modifier = Modifier

                                    .height(34.dp)

                                    .width(72.dp)

                            ) {

                                Box(contentAlignment = Alignment.Center) {

                                    Text(

                                        text = tr("重登", ja = "再ログイン", en = "Re-sign in", hk = "重新登入"),

                                        fontWeight = FontWeight.Bold,

                                        color = MiuixTheme.colorScheme.primary,

                                        fontSize = 13.sp

                                    )

                                }

                            }

                        }

                    }

                    // 哔哩哔哩行：与用户行同款布局（头像 + 名称/UID + 尾部按钮）；
                    // 头像固定用 B 站图标（2026-11-10 用户口径），名称写绑定状态，
                    // 副行绑定时写用户名+UID、未绑定时富文本提示收益（登录后可同步听歌记录、
                    // 查看评论，两项高亮）；已绑定 → 浅红色「退出」，未绑定 → 「登录」弹扫码弹窗
                    Row(

                        modifier = Modifier

                            .fillMaxWidth()

                            .padding(horizontal = 16.dp, vertical = 14.dp),

                        verticalAlignment = Alignment.CenterVertically

                    ) {

                        // 头像固定 B 站图标（不跟随账号头像）
                        Box(

                            modifier = Modifier

                                .size(44.dp)

                                .clip(CircleShape)

                                .background(Color(0xFF00AEEC)),

                            contentAlignment = Alignment.Center

                        ) {

                            Icon(

                                painter = painterResource(id = R.drawable.ic_bilibili),

                                contentDescription = null,

                                tint = Color.White,

                                modifier = Modifier.size(24.dp)

                            )

                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {

                            Text(

                                text = if (biliBound) {
                                        tr("已绑定", ja = "連携済み", en = "Linked", hk = "已綁定")
                                    } else {
                                        tr("未绑定", ja = "未連携", en = "Not linked", hk = "未綁定")
                                    },

                                fontWeight = FontWeight.Bold,

                                color = MiuixTheme.colorScheme.onBackground,

                                fontSize = 16.sp,

                                maxLines = 1,

                                overflow = TextOverflow.Ellipsis

                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            if (biliBound && biliExpired) {

                                Text(

                                    text = tr(
                                        "登录已过期，请重新登录",
                                        ja = "ログインの有効期限が切れました。再度ログインしてください",
                                        en = "Session expired. Please sign in again",
                                        hk = "登入已過期，請重新登入"
                                    ),

                                    color = MiuixTheme.colorScheme.error,

                                    fontSize = 13.sp,

                                    maxLines = 1,

                                    overflow = TextOverflow.Ellipsis

                                )

                            } else if (bili != null) {

                                Text(

                                    text = buildString {

                                        if (bili.uname.isNotBlank()) append(bili.uname)

                                        if (bili.mid.isNotBlank()) {

                                            if (isNotEmpty()) append("  ")

                                            append("UID ${bili.mid}")

                                        }

                                    },

                                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,

                                    fontSize = 13.sp,

                                    maxLines = 1,

                                    overflow = TextOverflow.Ellipsis

                                )

                            } else {

                                // 未绑定富文本（2026-11-10 用户口径：登录后可同步听歌记录、查看评论）
                                Text(

                                    text = buildAnnotatedString {

                                        append(tr("登录后可", ja = "ログインすると", en = "Sign in to", hk = "登入後可以"))

                                        withStyle(SpanStyle(color = Color(0xFF00AEEC), fontWeight = FontWeight.Medium)) {

                                            append(tr("同步听歌记录", ja = "再生履歴を同期", en = "sync listening history", hk = "同步聽歌記錄"))

                                        }

                                        append("、")

                                        withStyle(SpanStyle(color = Color(0xFF00AEEC), fontWeight = FontWeight.Medium)) {

                                            append(tr("查看评论", ja = "コメントを表示", en = "see comments", hk = "睇評論"))

                                        }

                                        append("。")

                                    },

                                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,

                                    fontSize = 13.sp,

                                    maxLines = 1,

                                    overflow = TextOverflow.Ellipsis

                                )

                            }

                        }

                        Surface(

                            onClick = {

                                if (biliBound && !biliExpired) {

                                    showBiliLogoutDialog = true

                                } else {

                                    showBiliQrDialog = true

                                }

                            },

                            shape = RoundedCornerShape(16.dp),

                            // 浅红色退出按钮（2026-11-09 用户口径「换成浅红色按钮 退出」）：
                            // error 淡化底色 + error 文字，比整卡红底更轻；失效态「重登」改用主色浅底
                            color = when {
                                biliBound && biliExpired -> MiuixTheme.colorScheme.primary.copy(alpha = 0.12f)
                                biliBound -> MiuixTheme.colorScheme.error.copy(alpha = 0.12f)
                                else -> MiuixTheme.colorScheme.surface
                            },

                            modifier = Modifier

                                .height(34.dp)

                                .width(72.dp)

                        ) {

                            Box(contentAlignment = Alignment.Center) {

                                Text(

                                    text = when {
                                        biliBound && biliExpired -> tr("重登", ja = "再ログイン", en = "Re-sign in", hk = "重新登入")
                                        biliBound -> tr("退出", ja = "ログアウト", en = "Sign out", hk = "退出")
                                        else -> tr("登录", ja = "ログイン", en = "Sign in", hk = "登入")
                                    },

                                    fontWeight = FontWeight.Bold,

                                    color = when {
                                        biliBound && biliExpired -> MiuixTheme.colorScheme.primary
                                        biliBound -> MiuixTheme.colorScheme.error
                                        else -> MiuixTheme.colorScheme.onSurfaceContainerVariant
                                    },

                                    fontSize = 13.sp

                                )

                            }

                        }

                    }

                    // 抖音行：与哔哩哔哩行完全同款（2026-12-15 用户口径：文案统一成哔哩哔哩那一套）。
                    // 已登录（已绑定）→ 浅红色「退出」；未登录（未绑定）→ 「登录」进扫码弹窗
                    Row(

                        modifier = Modifier

                            .fillMaxWidth()

                            .padding(horizontal = 16.dp, vertical = 14.dp),

                        verticalAlignment = Alignment.CenterVertically

                    ) {

                        Box(

                            modifier = Modifier

                                .size(44.dp)

                                .clip(CircleShape)

                                .background(Color(0xFF000000)),

                            contentAlignment = Alignment.Center

                        ) {

                            Icon(

                                painter = painterResource(id = R.drawable.ic_douyin),

                                contentDescription = null,

                                tint = Color.White,

                                modifier = Modifier.size(24.dp)

                            )

                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {

                            Text(

                                text = if (douyinBound) {
                                        tr("已绑定", ja = "連携済み", en = "Linked", hk = "已綁定")
                                    } else {
                                        tr("未绑定", ja = "未連携", en = "Not linked", hk = "未綁定")
                                    },

                                fontWeight = FontWeight.Bold,

                                color = MiuixTheme.colorScheme.onBackground,

                                fontSize = 16.sp,

                                maxLines = 1,

                                overflow = TextOverflow.Ellipsis

                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(

                                text = if (douyinBound && douyinExpired) {
                                    tr(
                                        "登录已过期，请重新登录",
                                        ja = "ログインの有効期限が切れました。再度ログインしてください",
                                        en = "Session expired. Please sign in again",
                                        hk = "登入已過期，請重新登入"
                                    )
                                } else {
                                    tr("扫码登录抖音账号", ja = "QR コードで Douyin にログイン", en = "Scan to sign in to Douyin", hk = "掃碼登入抖音帳號")
                                },

                                color = if (douyinBound && douyinExpired) MiuixTheme.colorScheme.error
                                else MiuixTheme.colorScheme.onSurfaceContainerVariant,

                                fontSize = 13.sp,

                                maxLines = 1,

                                overflow = TextOverflow.Ellipsis

                            )

                        }

                        Surface(

                            onClick = {
                                if (douyinBound && !douyinExpired) showDouyinLogoutDialog = true else showDouyinQrDialog = true
                            },

                            shape = RoundedCornerShape(16.dp),

                            color = when {
                                douyinBound && douyinExpired -> MiuixTheme.colorScheme.primary.copy(alpha = 0.12f)
                                douyinBound -> MiuixTheme.colorScheme.error.copy(alpha = 0.12f)
                                else -> MiuixTheme.colorScheme.surface
                            },

                            modifier = Modifier

                                .height(34.dp)

                                .width(72.dp)

                        ) {

                            Box(contentAlignment = Alignment.Center) {

                                Text(

                                    text = when {
                                        douyinBound && douyinExpired -> tr("重登", ja = "再ログイン", en = "Re-sign in", hk = "重新登入")
                                        douyinBound -> tr("退出", ja = "ログアウト", en = "Sign out", hk = "退出")
                                        else -> tr("登录", ja = "ログイン", en = "Sign in", hk = "登入")
                                    },

                                    fontWeight = FontWeight.Bold,

                                    color = when {
                                        douyinBound && douyinExpired -> MiuixTheme.colorScheme.primary
                                        douyinBound -> MiuixTheme.colorScheme.error
                                        else -> MiuixTheme.colorScheme.onSurfaceContainerVariant
                                    },

                                    fontSize = 13.sp

                                )

                            }

                        }

                    }

                    // 网易云音乐行（2026-11-15 用户口径：与哔哩哔哩行完全同款）
                    // 头像固定用网易云图标，名称写绑定状态，副行绑定时写昵称+UID、
                    // 未绑定时提示扫码登录；已绑定 → 浅红色「退出」，未绑定 → 「登录」进扫码弹窗
                    Row(

                        modifier = Modifier

                            .fillMaxWidth()

                            .padding(horizontal = 16.dp, vertical = 14.dp),

                        verticalAlignment = Alignment.CenterVertically

                    ) {

                        // 头像固定网易云图标（不跟随账号头像）：直接用 App 图标原图
                        //（红底圆角方形，2026-11-17 用户提供），不再套圆形底色+白色字形
                        Box(

                            modifier = Modifier

                                .size(44.dp),

                            contentAlignment = Alignment.Center

                        ) {

                            Image(

                                painter = painterResource(id = R.drawable.ic_netease_logo),

                                contentDescription = null,

                                modifier = Modifier

                                    .size(44.dp)

                                    .clip(CircleShape)

                            )

                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {

                            Text(

                                text = if (neteaseBound) {
                                        tr("已绑定", ja = "連携済み", en = "Linked", hk = "已綁定")
                                    } else {
                                        tr("未绑定", ja = "未連携", en = "Not linked", hk = "未綁定")
                                    },

                                fontWeight = FontWeight.Bold,

                                color = MiuixTheme.colorScheme.onBackground,

                                fontSize = 16.sp,

                                maxLines = 1,

                                overflow = TextOverflow.Ellipsis

                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            if (neteaseBound && neteaseExpired) {

                                Text(

                                    text = tr(
                                        "登录已过期，请重新登录",
                                        ja = "ログインの有効期限が切れました。再度ログインしてください",
                                        en = "Session expired. Please sign in again",
                                        hk = "登入已過期，請重新登入"
                                    ),

                                    color = MiuixTheme.colorScheme.error,

                                    fontSize = 13.sp,

                                    maxLines = 1,

                                    overflow = TextOverflow.Ellipsis

                                )

                            } else if (netease != null) {

                                Text(

                                    text = buildString {

                                        if (netease.nickname.isNotBlank()) append(netease.nickname)

                                        if (netease.uid.isNotBlank()) {

                                            if (isNotEmpty()) append("  ")

                                            append("UID ${netease.uid}")

                                        }

                                    },

                                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,

                                    fontSize = 13.sp,

                                    maxLines = 1,

                                    overflow = TextOverflow.Ellipsis

                                )

                            } else {

                                Text(

                                    text = tr("扫码登录网易云音乐账号", ja = "QR コードで NetEase Cloud Music にログイン", en = "Scan to sign in to NetEase Cloud Music", hk = "掃碼登入網易雲音樂帳號"),

                                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,

                                    fontSize = 13.sp,

                                    maxLines = 1,

                                    overflow = TextOverflow.Ellipsis

                                )

                            }

                        }

                        Surface(

                            onClick = {

                                if (neteaseBound && !neteaseExpired) {

                                    showNeteaseLogoutDialog = true

                                } else {

                                    showNeteaseQrDialog = true

                                }

                            },

                            shape = RoundedCornerShape(16.dp),

                            color = when {
                                neteaseBound && neteaseExpired -> MiuixTheme.colorScheme.primary.copy(alpha = 0.12f)
                                neteaseBound -> MiuixTheme.colorScheme.error.copy(alpha = 0.12f)
                                else -> MiuixTheme.colorScheme.surface
                            },

                            modifier = Modifier

                                .height(34.dp)

                                .width(72.dp)

                        ) {

                            Box(contentAlignment = Alignment.Center) {

                                Text(

                                    text = when {
                                        neteaseBound && neteaseExpired -> tr("重登", ja = "再ログイン", en = "Re-sign in", hk = "重新登入")
                                        neteaseBound -> tr("退出", ja = "ログアウト", en = "Sign out", hk = "退出")
                                        else -> tr("登录", ja = "ログイン", en = "Sign in", hk = "登入")
                                    },

                                    fontWeight = FontWeight.Bold,

                                    color = when {
                                        neteaseBound && neteaseExpired -> MiuixTheme.colorScheme.primary
                                        neteaseBound -> MiuixTheme.colorScheme.error
                                        else -> MiuixTheme.colorScheme.onSurfaceContainerVariant
                                    },

                                    fontSize = 13.sp

                                )

                            }

                        }

                    }

                    }

                }

            }

        }

        item {

            val isLoggedIn = mgProfile != null

            if (isLoggedIn) {

                Card(

                    colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),

                    cornerRadius = 20.dp,

                    modifier = Modifier

                        .fillMaxWidth()

                        .padding(horizontal = 16.dp)

                        .animateContentSize(),

                    insideMargin = PaddingValues(0.dp)

                ) {

                    Column(modifier = Modifier.fillMaxWidth()) {

                        // 2026-12-08 用户「账号页去掉单独使用和官方云同步，同步要一直开启，
                        // 不需要用户选择」：原先那两行 BackendRow 已删除。
                        //
                        // 同步从此是常开的 —— 登录即同步，登出即停（清 token）。
                        // 想彻底不参与同步，唯一手段是不登录；给出「单独使用」这个选项
                        // 反而制造了一种「登录了但不同步」的中间态，用户根本分不清自己
                        // 的数据到底在不在云上。
                        //
                        // 存量数据：老版本写过 sync_enabled=false 的，这里在进页面时
                        // 归一成 true（见 [forceSyncAlwaysOn]），否则那些用户升级后
                        // 仍然不会同步，而页面上已经找不到能打开它的开关了。
                        forceSyncAlwaysOn(syncPrefs, musicViewModel)

                        // 仅 WiFi（2026-12-08）：同步常开后它仍是有效选项 ——
                        // 落到 WorkManager 的 NetworkType.UNMETERED，只管后台周期任务，
                        // 手动下拉刷新与前台的改动即推不受它限制。
                        var wifiOnly by remember { mutableStateOf(readWifiOnly(syncPrefs)) }

                        SwitchPreference(

                            checked = wifiOnly,

                            onCheckedChange = { next ->

                                wifiOnly = next

                                setWifiOnly(syncPrefs, next)

                                // 立刻按新约束重建周期任务，不用等下次冷启动
                                CloudSyncWorker.reconcile(context, syncPrefs)

                            },

                            title = tr("仅 WiFi 同步", ja = "Wi-Fi のみで同期", en = "Wi-Fi only", hk = "只限 Wi-Fi 同步"),

                            summary = tr(
                                "后台只在 Wi-Fi 下自动同步",
                                ja = "バックグラウンド同期は Wi-Fi のみ",
                                en = "Background sync on Wi-Fi only",
                                hk = "後台只喺 Wi-Fi 下自動同步"
                            )

                        )

                        // 设备列表 / 版本历史（2026-12-08）：
                        // 服务端每次覆盖前都归档上一版（保留 30 份），这里给入口。
                        // 2026-12-12 用户「那个"同步设备与版本"改名为"云数据管理"」。
                        ArrowPreference(

                            title = tr("云数据管理", ja = "クラウドデータ管理", en = "Cloud data", hk = "雲數據管理"),

                            summary = tr(
                                "查看同步设备或恢复历史版本",
                                ja = "同期デバイスの確認と過去版への復元",
                                en = "See devices or restore a version",
                                hk = "睇同步裝置或者還原歷史版本"
                            ),

                            onClick = { navController?.push(Route.SettingsSyncDevices) }

                        )

                    }

                }

            }

        }



        // 可共享数据入口（2026-10-24 用户口径）：音频设置列表同款卡片设计——
        // 无图标，ArrowPreference 单行；置于同步卡片之下、退出账号之上。
        // 导出/导入与他人交换的名片、雷达私聊（蓝牙/局域网）与擦肩留言记录（.mgaback 数据包）
        // ⚠️ 仅登录后显示：数据包以登录账号 UID 为身份校验（导入要求包内 UID 与当前账号一致），
        // 未登录时该功能无意义，入口直接不渲染。
        //
        // 2026-12-02 用户「音频页的数据迁移功能搬到账号页的可共享数据下面，
        // 不单开，融合在一个列表下」：两行塞进同一张 Card（共用一个分组卡），
        // 不再各自一张卡 —— 它们都是「本机数据进出的包」，语义本来就该在一组。
        if (mgProfile != null) item {

            Card(

                cornerRadius = 20.dp,

                modifier = Modifier

                    .fillMaxWidth()

                    .padding(horizontal = 16.dp),

                insideMargin = PaddingValues(0.dp)

            ) {

                Column(modifier = Modifier.fillMaxWidth()) {

                    ArrowPreference(

                        title = tr("可共享数据", ja = "共有データ", en = "Shared data", hk = "可共享數據"),

                        summary = tr(
                            "导出或导入名片、私聊与留言记录",
                            ja = "名刺・メッセージ・足あとを書き出し／読み込み",
                            en = "Export or import cards, chats and notes",
                            hk = "導出或導入名片、私聊同留言記錄"
                        ),

                        onClick = { navController?.push(Route.ShareableData) }

                    )

                }

            }

        }

        if (mgProfile != null) item {

            // 本设备身份（2026-11-11 用户需求）：设备名 + 设备类型，默认自动识别、可改。
            // 同步时带上是哪台设备，以后年度总结可以回答"哪些数据来自哪里、哪台设备听得最多"。
            // 2026-11-14 用户口径：登录成功之前不显示这一块（没登录就没有"同步设备身份"可言）。
            DeviceIdentityCard()

        }

        // 2026-12-18 用户「年度总结到 2027 年 1 月 1 日的 00:00 之后用户启动才显示。
        // 包括账号页里的入口也是」：开放前整个 item 不挂载（与启动直进同一道 isOpen 门）。
        if (mgProfile != null && com.sennagiapp.mgaide.data.history.AnnualReviewGate.isOpen()) item {

            // 年度总结（2026-12-06 用户「入口放在账号页的本设备名称和设备类型下面，
            // 注意是单开一个列表，不做进它俩的融合性列表」）。
            //
            // 所以这里**单独占一个 item**，没有塞进上面的 DeviceIdentityCard ——
            // 那张卡是「设备身份设置」（可改的名字/类型），年度总结是「数据回顾」，
            // 性质不同；混在一张卡里会让那一行变成一半可编辑一半可跳转。
            // 长按 = 清除今年的「已完整观看」记录（2026-12-06 用户需求：
            // 「可以在账号页底部长按年度总结来清除记录，下次启动可以再观看」）。
            // miuix 的 ArrowPreference 没有 onLongClick 参数（同 2026-11-06
            // BasicComponent 的坑），外层 combinedClickable 接管长按。
            val reviewGateContext = LocalContext.current
            // 2026-12-07 用户「账号页的年度总结卡片怎么没有套上 miuix 的列表」：
            // 原来这个 ArrowPreference 是裸的，没有 Card 外壳，跟本页其它列表项
            //（可共享数据 / 设备身份 / 退出账号）长得不一样。套上同款 20dp 圆角卡。
            Card(

                cornerRadius = 20.dp,

                modifier = Modifier

                    .fillMaxWidth()

                    .padding(horizontal = 16.dp),

                insideMargin = PaddingValues(0.dp)

            ) {

                ArrowPreference(

                    title = tr("年度总结", ja = "年間まとめ", en = "Year in review", hk = "年度總結"),

                    summary = tr(
                        "回顾这一年的收听时长、最爱曲目与设备分布",
                        ja = "この一年の再生時間・よく聴いた曲・端末の内訳を振り返る",
                        en = "Look back on your listening time, top tracks and device breakdown",
                        hk = "回顧呢一年嘅收聽時長、最愛曲目同裝置分佈"
                    ),

                    onClick = null,

                    modifier = Modifier.combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { AnnualReviewActivity.launch(reviewGateContext) },
                        onLongClick = {
                            com.sennagiapp.mgaide.data.history.AnnualReviewGate.clearWatched(reviewGateContext)
                            android.widget.Toast.makeText(
                                reviewGateContext,
                                tr("已清除观看记录，下次启动将重新播放", ja = "視聴済み記録を消しました", en = "Watch record cleared", hk = "已清除觀看記錄，下次啟動將重新播放"),
                                android.widget.Toast.LENGTH_SHORT,
                            ).show()
                        },
                    ),

                )

            }

        }

        item {

            if (mgProfile != null) {

                Card(

                    colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.error),

                    cornerRadius = 20.dp,

                    modifier = Modifier

                        .fillMaxWidth()

                        .padding(horizontal = 16.dp)

                        .clickable { showLogoutConfirmSheet = true }

                ) {

                    Box(

                        modifier = Modifier

                            .fillMaxWidth()

                            .padding(vertical = 16.dp),

                        contentAlignment = Alignment.Center

                    ) {

                        Text(

                            text = tr("退出账号", ja = "ログアウト", en = "Sign out", hk = "退出帳號"),

                            fontWeight = FontWeight.Bold,

                            color = MiuixTheme.colorScheme.onError,

                            fontSize = 16.sp

                        )

                    }

                }

            }

        }

    }



    if (showLogoutConfirmSheet && mgProfile != null) {

        LogoutConfirmSheet(

            username = mgProfile?.username.orEmpty(),

            avatarUrl = mgProfile?.avatarUrl,

            onDismissRequest = { showLogoutConfirmSheet = false },

            onDisableSync = { musicViewModel.disableCloudSyncNow() },

            onLogout = musicViewModel::requestLogout

        )

    }



    if (showAvatarRefreshSheet && mgProfile != null) {

        AvatarRefreshSheet(

            avatarUrl = mgProfile?.avatarUrl,

            username = mgProfile?.username.orEmpty(),

            onDismissRequest = { showAvatarRefreshSheet = false },

            onRefreshAvatar = { musicViewModel.refreshAvatar() }

        )

    }

    UserSimulationDialog(

        show = showSimulationDialog,

        currentUid = mgProfile?.uid,

        submitting = simulationLoading,

        onConfirm = { applySimulationInput(it) },

        onDismiss = { if (!simulationLoading) showSimulationDialog = false },

    )

    // 未登录账号页底部「没有密码」引导（2026-12-16）：与播放界面同一款引导悬浮弹窗
    com.sennagiapp.mgaide.ui.home.AccountNoPasswordGuideDialog(
        show = showNoPasswordGuide,
        backdrop = LocalSecondaryPageBackdrop.current,
        onFinish = { showNoPasswordGuide = false },
    )

    // 哔哩哔哩退出确认（与 SettingsBiliScreen 同款 WindowDialog 范式）。
    // 2026-12-05 用户「退出登录弹窗没有收起动画」：`if(x){dialog(show=true)}` 写法让
    // 组合整体销毁，GlassDialog 的收起动画没机会播；改成常驻组合 + show 跟随状态。
    MgaideWindowDialog(

        show = showBiliLogoutDialog,

        title = tr("退出哔哩哔哩", ja = "bilibili からログアウト", en = "Sign out of bilibili", hk = "退出嗶哩嗶哩"),

            summary = tr(
                "退出后将不再同步观看记录，重新扫码即可恢复",
                ja = "ログアウトすると視聴履歴の同期が止まります。再度 QR を読み取れば戻せます",
                en = "Viewing history stops syncing. Scan again to restore",
                hk = "退出之後唔會再同步觀看記錄，重新掃碼就可以恢復"
            ),

            onDismissRequest = { showBiliLogoutDialog = false },

        ) {

            WindowNavigationEventBridge()

            WindowDialogBackGate { showBiliLogoutDialog = false }

            MiuixIndicationProvider {

                Row(

                    modifier = Modifier.fillMaxWidth(),

                    horizontalArrangement = Arrangement.spacedBy(12.dp),

                ) {

                    MgDialogTextButton(
                        text = tr("取消", ja = "キャンセル", en = "Cancel", hk = "取消"),
                        onClick = { showBiliLogoutDialog = false },
                        modifier = Modifier.weight(1f),
                    )
                    MgDialogTextButton(
                        text = tr("退出", ja = "ログアウト", en = "Sign out", hk = "退出"),
                        modifier = Modifier.weight(1f),
                        onClick = {

                            BiliAuth.clear(context)

                            BiliSyncStatus.clear(context)

                            com.sennagiapp.mgaide.data.auth.LoginExpiredRegistry.clear("bili")

                            biliSession = null

                            showBiliLogoutDialog = false

                            android.widget.Toast.makeText(
                                context,
                                tr("已退出哔哩哔哩", ja = "bilibili からログアウトしました", en = "Signed out of bilibili", hk = "已退出嗶哩嗶哩"),
                                android.widget.Toast.LENGTH_SHORT
                            ).show()

                        },
                        role = GlassDialogButtonRole.Primary,
                    )

                }

            }

        }

    // 哔哩哔哩扫码登录弹窗（2026-11-10 用户口径：登录不进子页面，WebDAV 同款底部弹窗
    // 直接显示二维码，标题「请使用哔哩哔哩扫码登录」，无其他文案）
    BiliQrLoginDialog(

        show = showBiliQrDialog,

        onLoggedIn = { session ->

            biliSession = session

            showBiliQrDialog = false

        },

        onDismissRequest = { showBiliQrDialog = false },

    )

    // 抖音扫码登录弹窗（2026-12-14）：WebView 加载抖音网页版自带二维码，
    // 扫码后从 CookieManager 取 Cookie 存入 DouyinAuth；底部保留手动粘贴入口
    com.sennagiapp.mgaide.ui.components.DouyinQrLoginSheet(
        show = showDouyinQrDialog,
        onLoggedIn = {
            douyinConfigured = true
            showDouyinQrDialog = false
        },
        onManualPaste = {
            showDouyinQrDialog = false
            showDouyinCookieDialog = true
        },
        onDismissRequest = { showDouyinQrDialog = false },
        // 已登录（补 sec_uid）时保留 Cookie；首次登录才清
        clearCookies = !douyinConfigured,
    )

    // 抖音 Cookie 粘贴弹窗（2026-12-14 用户「抖音接入用方案1」；现为扫码登录的备选）
    var douyinCookieDraft by remember { mutableStateOf("") }
    LaunchedEffect(showDouyinCookieDialog) {
        if (showDouyinCookieDialog) douyinCookieDraft = ""
    }

    MgaideWindowDialog(

        show = showDouyinCookieDialog,

        title = tr("登录抖音", ja = "Douyin にログイン", en = "Sign in to Douyin", hk = "登入抖音"),

        summary = tr(
            "在浏览器登录抖音后复制 Cookie 粘贴到此处，仅用于读取 Hanser 的公开作品",
            ja = "ブラウザで Douyin にログイン後 Cookie をコピーして貼り付けてください。Hanser の公開作品の取得にのみ使用します",
            en = "Sign in to Douyin in a browser, copy the Cookie and paste it here. Only used to read Hanser's public posts",
            hk = "喺瀏覽器登入抖音後複製 Cookie 貼到此處，只用於讀取 Hanser 嘅公開作品"
        ),

        onDismissRequest = { showDouyinCookieDialog = false },

    ) {
        WindowNavigationEventBridge()
        WindowDialogBackGate { showDouyinCookieDialog = false }
        MiuixIndicationProvider {
            Column(modifier = Modifier.fillMaxWidth()) {
                TextField(
                    value = douyinCookieDraft,
                    onValueChange = { douyinCookieDraft = it },
                    label = tr("粘贴 Cookie", ja = "Cookie を貼り付け", en = "Paste Cookie", hk = "貼上 Cookie"),
                    useLabelAsPlaceholder = true,
                    singleLine = true,
                    cornerRadius = 20.dp,
                    colors = TextFieldDefaults.textFieldColors(backgroundColor = MiuixTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .heightIn(min = 56.dp),
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MgDialogTextButton(
                        text = tr("取消", ja = "キャンセル", en = "Cancel", hk = "取消"),
                        onClick = { showDouyinCookieDialog = false },
                        modifier = Modifier.weight(1f),
                    )
                    MgDialogTextButton(
                        text = tr("保存", ja = "保存", en = "Save", hk = "儲存"),
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (douyinCookieDraft.isNotBlank()) {
                                com.sennagiapp.mgaide.data.douyin.DouyinAuth.save(context, douyinCookieDraft)
                                douyinConfigured = true
                                douyinCookieDraft = ""
                                showDouyinCookieDialog = false
                            }
                        },
                        role = GlassDialogButtonRole.Primary,
                    )
                }
            }
        }
    }

    // 抖音退出确认（与哔哩哔哩同款 WindowDialog 范式）
    MgaideWindowDialog(
        show = showDouyinLogoutDialog,
        title = tr("退出抖音", ja = "Douyin からログアウト", en = "Sign out of Douyin", hk = "退出抖音"),
        summary = tr(
            "退出后将不再显示抖音作品，重新扫码即可恢复",
            ja = "ログアウトすると Douyin の作品は表示されなくなります。再度 QR を読み取れば戻せます",
            en = "Douyin posts will no longer appear. Scan again to restore",
            hk = "退出之後唔再顯示抖音作品，重新掃碼就可以恢復"
        ),
        onDismissRequest = { showDouyinLogoutDialog = false },
    ) {
        WindowNavigationEventBridge()
        WindowDialogBackGate { showDouyinLogoutDialog = false }
        MiuixIndicationProvider {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MgDialogTextButton(
                    text = tr("取消", ja = "キャンセル", en = "Cancel", hk = "取消"),
                    onClick = { showDouyinLogoutDialog = false },
                    modifier = Modifier.weight(1f),
                )
                MgDialogTextButton(
                    text = tr("退出", ja = "ログアウト", en = "Sign out", hk = "退出"),
                    modifier = Modifier.weight(1f),
                    onClick = {
                        com.sennagiapp.mgaide.data.douyin.DouyinAuth.clear(context)
                        com.sennagiapp.mgaide.data.auth.LoginExpiredRegistry.clear("douyin")
                        douyinConfigured = false
                        showDouyinLogoutDialog = false
                        android.widget.Toast.makeText(
                            context,
                            tr("已退出抖音", ja = "Douyin からログアウトしました", en = "Signed out of Douyin", hk = "已退出抖音"),
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    },
                    role = GlassDialogButtonRole.Primary,
                )
            }
        }
    }

    // 网易云音乐退出确认（与哔哩哔哩同款 WindowDialog 范式，收起动画同上常驻化）
    MgaideWindowDialog(

        show = showNeteaseLogoutDialog,

        title = tr("退出网易云音乐", ja = "NetEase Cloud Music からログアウト", en = "Sign out of NetEase Cloud Music", hk = "退出網易雲音樂"),

            summary = tr(
                "退出后将清除本机保存的登录凭据，重新扫码即可恢复",
                ja = "ログアウトすると本機の認証情報が消えます。再度 QR を読み取れば戻せます",
                en = "Saved credentials on this device are cleared. Scan again to restore",
                hk = "退出之後會清除本機儲存嘅登入憑據，重新掃碼就可以恢復"
            ),

            onDismissRequest = { showNeteaseLogoutDialog = false },

        ) {

            WindowNavigationEventBridge()

            WindowDialogBackGate { showNeteaseLogoutDialog = false }

            MiuixIndicationProvider {

                Row(

                    modifier = Modifier.fillMaxWidth(),

                    horizontalArrangement = Arrangement.spacedBy(12.dp),

                ) {

                    MgDialogTextButton(
                        text = tr("取消", ja = "キャンセル", en = "Cancel", hk = "取消"),
                        onClick = { showNeteaseLogoutDialog = false },
                        modifier = Modifier.weight(1f),
                    )
                    MgDialogTextButton(
                        text = tr("退出", ja = "ログアウト", en = "Sign out", hk = "退出"),
                        modifier = Modifier.weight(1f),
                        onClick = {

                            NeteaseAuth.clear(context)

                            com.sennagiapp.mgaide.data.auth.LoginExpiredRegistry.clear("netease")

                            neteaseSession = null

                            showNeteaseLogoutDialog = false

                            android.widget.Toast.makeText(
                                context,
                                tr("已退出网易云音乐", ja = "NetEase Cloud Music からログアウトしました", en = "Signed out of NetEase Cloud Music", hk = "已退出網易雲音樂"),
                                android.widget.Toast.LENGTH_SHORT
                            ).show()

                        },
                        role = GlassDialogButtonRole.Primary,
                    )

                }

            }

        }

    // 网易云音乐扫码登录弹窗（与哔哩哔哩同款连底弹窗直接显示二维码）
    NeteaseQrLoginDialog(

        show = showNeteaseQrDialog,

        onLoggedIn = { session ->

            neteaseSession = session

            showNeteaseQrDialog = false

        },

        onDismissRequest = { showNeteaseQrDialog = false },

    )

    // 毛怪俱乐部重登弹窗（2026-12-16）：底部悬浮弹窗，UID 已填好且不可改，只输密码
    MaobaReloginSheet(
        show = showMaobaReloginSheet,
        uid = mgProfile?.uid.orEmpty(),
        onDismissRequest = { showMaobaReloginSheet = false },
        onSubmit = { password ->
            val uid = mgProfile?.uid.orEmpty()
            musicViewModel.mgLogin(uid, password).map { }
        },
    )

}

/**
 * 用户模拟弹窗：与「居住」编辑弹窗同款 miuix WindowDialog（输入框 + 取消/确定）。
 * 输入任意 UID → 查 2550505.com 头像/昵称后切换全局身份；留空确定 → 退出模拟回到管理员 Dev000。
 */
@Composable
private fun UserSimulationDialog(
    show: Boolean,
    currentUid: String?,
    submitting: Boolean,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember { mutableStateOf("") }

    // 每次打开都从空开始：留空 = 恢复管理员，语义最直观
    LaunchedEffect(show) {
        if (show) draft = ""
    }

    MgaideWindowDialog(
        show = show,
        title = tr("用户模拟", ja = "ユーザー切り替え", en = "Impersonate user", hk = "用戶模擬"),
        summary = tr(
            "输入任意 UID 模拟登录；留空确定则恢复管理员身份",
            ja = "任意の UID でログインを再現します。空欄で確定すると管理者に戻ります",
            en = "Sign in as any UID. Confirm with an empty field to return to admin",
            hk = "輸入任意 UID 模擬登入；留空確定就恢復管理員身份"
        ),
        onDismissRequest = { if (!submitting) onDismiss() }
    ) {
        WindowNavigationEventBridge()
        WindowDialogBackGate { if (!submitting) onDismiss() }
        MiuixIndicationProvider {
            // 不叠 imePadding：本 Activity 已 adjustResize，miuix DialogContent 也自带
            // imePadding，内容再让一次是重复补偿，首次弹键盘会「顶上去又掉回」。
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                TextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = tr("输入要模拟的 UID", ja = "切り替える UID", en = "UID to impersonate", hk = "輸入要模擬嘅 UID"),
                    useLabelAsPlaceholder = true,
                    singleLine = true,
                    cornerRadius = 20.dp,
                    enabled = !submitting,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    colors = TextFieldDefaults.textFieldColors(
                        backgroundColor = MiuixTheme.colorScheme.surface,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .heightIn(min = 56.dp)
                )
                Text(
                    text = if (currentUid == "Dev000") tr(
                        "当前身份：管理员 Dev000",
                        ja = "現在の身分：管理者 Dev000",
                        en = "Current: admin Dev000",
                        hk = "當前身份：管理員 Dev000"
                    )
                    else tr(
                        "当前模拟身份：${currentUid.orEmpty()}",
                        ja = "現在の身分：${currentUid.orEmpty()}",
                        en = "Impersonating ${currentUid.orEmpty()}",
                        hk = "當前模擬身份：${currentUid.orEmpty()}"
                    ),
                    fontSize = 12.sp,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MgDialogTextButton(
                        text = tr("取消", ja = "キャンセル", en = "Cancel", hk = "取消"),
                        onClick = { if (!submitting) onDismiss() },
                        modifier = Modifier.weight(1f),
                    )
                    MgDialogTextButton(
                        text = if (submitting) {
                            tr("获取中…", ja = "取得中…", en = "Working…", hk = "獲取中…")
                        } else {
                            tr("确定", ja = "OK", en = "OK", hk = "確定")
                        },
                        modifier = Modifier.weight(1f),
                        onClick = { if (!submitting) onConfirm(draft) },
                        role = GlassDialogButtonRole.Primary,
                    )
                }
            }
        }
    }
}

/**
 * 把「同步常开」这个口径落到存量数据上（2026-12-08）。
 *
 * 背景：同步选择项已从界面上删除，但老版本可能给用户写过
 * `sync_enabled = false`（那时用户点过「单独使用」）。若不管它，那些用户
 * 升级后**既不会同步、也没有任何开关能打开它** —— 界面上已经找不到这一项了。
 *
 * 所以进账号页时把它强制归一到 true，并立刻触发一次同步。
 * 只在真的读到 false 时才写盘 + 触发，避免每次进页面都白跑一次同步。
 */
private fun forceSyncAlwaysOn(
    prefs: android.content.SharedPreferences,
    musicViewModel: MusicViewModel,
) {
    if (readSyncEnabled(prefs)) return
    setSyncEnabled(prefs, true)
    musicViewModel.requestSyncNow()
}

/**
 * 设备类型展示名的多语言映射。
 *
 * `DeviceIdentity.kindLabel` 在 data 层、返回的是固定中文（那个值还会随同步数据发给别的设备，
 * 不能跟着界面语言变），所以界面这里另做一层本地化，只影响显示。
 */
private fun deviceKindLabel(kind: String): String = when (kind) {
    DeviceIdentity.KIND_PHONE -> tr("手机", ja = "スマートフォン", en = "Phone", hk = "手機")
    DeviceIdentity.KIND_TABLET -> tr("平板", ja = "タブレット", en = "Tablet", hk = "平板")
    DeviceIdentity.KIND_WATCH -> tr("手表", ja = "ウォッチ", en = "Watch", hk = "手錶")
    DeviceIdentity.KIND_DESKTOP -> tr("桌面端", ja = "デスクトップ", en = "Desktop", hk = "桌面端")
    DeviceIdentity.KIND_OTHER -> tr("其他", ja = "その他", en = "Other", hk = "其他")
    else -> tr("未知", ja = "不明", en = "Unknown", hk = "未知")
}

/**
 * 本设备身份卡（2026-11-11 用户需求）：设备名称 + 设备类型。
 * 默认值由 DeviceIdentity 自动识别（本机设备名 / 手机·平板·手表），用户可改；
 * 改动只影响"这台设备在同步里怎么显示"，不改动任何已记录数据。
 *
 * 2026-12-08 用户两处调整：
 * 1. **不再显示设备标识**（原来那行「设备标识 xxxxxxxx（仅用于同步识别）」）。
 *    那个 UUID 是内部机制：用户看到一串十六进制只会产生「这是什么、能不能关掉」的疑问，
 *    而且它重装就会变 —— 展示出来反而暗示它是个稳定身份。id 照旧存在 prefs、照旧随同步上报。
 * 2. **设备类型的副文本改为说明它真正的作用**：记录当前数据存在哪台设备上。
 *    原文案「只影响显示与统计分组」是从「它不会改数据」的防御角度写的，用户看不懂那是什么。
 */
@Composable
private fun DeviceIdentityCard() {
    val context = LocalContext.current
    val initial = remember { DeviceIdentity.snapshot(context) }
    var deviceName by remember { mutableStateOf(initial.name) }
    var deviceKind by remember { mutableStateOf(initial.kind) }
    var showNameDialog by remember { mutableStateOf(false) }
    var nameDraft by remember { mutableStateOf(initial.name) }

    Card(
        cornerRadius = 20.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        insideMargin = PaddingValues(0.dp),
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 设备名与类型合成**一行**（2026-12-08）：
            // 两者是同一件事的两个属性（这台设备叫什么、是哪类设备），
            // 原来拆成两行各带 16dp 上下内边距，整张卡高达 130dp 却只放了两条信息。
            // 现在右侧显示「名称 · 类型」，点一下进改名的弹窗；类型改走同一行的说明。
            BasicComponent(
                title = tr("本设备", ja = "この端末", en = "This device", hk = "本裝置"),
                summary = tr(
                    "数据的来源标记",
                    ja = "データの取得元の表示名",
                    en = "Label for this device's data",
                    hk = "數據嘅來源標記"
                ),
                endActions = {
                    // 只显示名称：类型紧接在下一行「设备类型」里，这里再写一遍是重复。
                    Text(
                        text = deviceName,
                        fontSize = MiuixTheme.textStyles.body2.fontSize,
                        color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    // 可点暗示（2026-12-08）：原先只有文字、没有箭头，用户不知道这一行能点开改名。
                    // 与设置页其它可跳转行的箭头保持同一位置和尺寸。
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                        modifier = Modifier
                            .padding(start = 4.dp)
                            .size(18.dp),
                    )
                },
                onClick = {
                    nameDraft = deviceName
                    showNameDialog = true
                },
            )
            // 设备类型单独留一行（用户仍要能改）：下拉换成 miuix 玻璃浮层，
            // 副文本说明它记录的是「数据来自哪台设备」，与上面的名称行不重复。
            MgGlassDropdownPreference(
                title = tr("设备类型", ja = "端末の種類", en = "Device type", hk = "裝置類型"),
                summary = tr(
                    "记录当前数据所在设备",
                    ja = "現在のデータがある端末を記録します",
                    en = "Records which device holds this data",
                    hk = "記錄目前數據喺邊部裝置"
                ),
                items = DeviceIdentity.KINDS.map { deviceKindLabel(it) },
                selectedIndex = DeviceIdentity.KINDS.indexOf(deviceKind).coerceAtLeast(0),
                onSelectedIndexChange = { index ->
                    DeviceIdentity.KINDS.getOrNull(index)?.let { kind ->
                        DeviceIdentity.setKind(context, kind)
                        deviceKind = kind
                    }
                },
                backdrop = LocalSecondaryPageBackdrop.current,
            )
        }
    }

    MgaideWindowDialog(
        show = showNameDialog,
        title = tr("本设备名称", ja = "この端末の名前", en = "Device name", hk = "本裝置名稱"),
        summary = tr(
            "会随同步数据一起发出去，便于区分是哪台设备",
            ja = "同期データと一緒に送信され、どの端末かの判別に使われます",
            en = "Sent with sync data so devices can be told apart",
            hk = "會跟同步數據一齊發出去，方便分辨係邊部裝置"
        ),
        onDismissRequest = { showNameDialog = false },
    ) {
        WindowNavigationEventBridge()
        WindowDialogBackGate { showNameDialog = false }
        MiuixIndicationProvider {
            // 不叠 imePadding（口径同上：adjustResize + miuix DialogContent 已让位）
            Column(modifier = Modifier.fillMaxWidth()) {
                TextField(
                    value = nameDraft,
                    onValueChange = { if (it.length <= 24) nameDraft = it },
                    label = DeviceIdentity.defaultName(context),
                    useLabelAsPlaceholder = true,
                    singleLine = true,
                    cornerRadius = 20.dp,
                    colors = TextFieldDefaults.textFieldColors(backgroundColor = MiuixTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .heightIn(min = 56.dp),
                )
                MgDialogTextButton(
                    text = tr("恢复自动识别", ja = "自動判定に戻す", en = "Auto-detect", hk = "恢復自動識別"),
                    onClick = {
                        DeviceIdentity.resetToAuto(context)
                        val snap = DeviceIdentity.snapshot(context)
                        deviceName = snap.name
                        deviceKind = snap.kind
                        nameDraft = snap.name
                        showNameDialog = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    role = GlassDialogButtonRole.Normal,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MgDialogTextButton(
                        text = tr("取消", ja = "キャンセル", en = "Cancel", hk = "取消"),
                        onClick = { showNameDialog = false },
                        modifier = Modifier.weight(1f),
                    )
                    MgDialogTextButton(
                        text = tr("保存", ja = "保存", en = "Save", hk = "儲存"),
                        modifier = Modifier.weight(1f),
                        onClick = {
                            DeviceIdentity.setName(context, nameDraft)
                            deviceName = DeviceIdentity.snapshot(context).name
                            showNameDialog = false
                        },
                        role = GlassDialogButtonRole.Primary,
                    )
                }
            }
        }
    }
}
