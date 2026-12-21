package com.sennagiapp.mgaide.ui.tools

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.DropdownArrowEndAction
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.overlay.OverlayCascadingListPopup
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import androidx.compose.material3.*
import com.sennagiapp.mgaide.ui.components.LocalSecondaryPageBackdrop
import com.sennagiapp.mgaide.ui.components.MgGlassDropdownPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons




import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.data.network.RetrofitClient
import com.sennagiapp.mgaide.data.network.TownBalanceEvents
import com.sennagiapp.mgaide.data.network.TownGatewayClient
import com.sennagiapp.mgaide.data.network.TownHomeEntry
import com.sennagiapp.mgaide.data.network.TownPlayerData
import com.sennagiapp.mgaide.data.sync.NearbyCardTransport
import com.sennagiapp.mgaide.data.model.QqGroupItem
import com.sennagiapp.mgaide.ui.components.BackDismissCascadingListPopup
import com.sennagiapp.mgaide.ui.components.MgBottomBar
import com.sennagiapp.mgaide.ui.components.MgBottomBarItem
import com.sennagiapp.mgaide.ui.components.MgListPage
import com.sennagiapp.mgaide.ui.home.BounceIconButton
import com.sennagiapp.mgaide.ui.home.LocalTownShortcutTab
import com.sennagiapp.mgaide.ui.home.rememberIsWideScreenLandscape
import com.sennagiapp.mgaide.ui.home.rememberShimmerState
import com.sennagiapp.mgaide.ui.home.shimmerEffect
import com.sennagiapp.mgaide.ui.mine.MaoGuaiTownCardBackgroundUrl
import com.sennagiapp.mgaide.ui.mine.MineCardBadgeIconUrl
import com.sennagiapp.mgaide.ui.settings.AudioPopupPositionProvider
import com.sennagiapp.mgaide.ui.theme.rememberPredictiveBackEnabledState
import coil.imageLoader
import coil.request.ImageRequest
import com.sennagiapp.mgaide.ui.components.GlassTabTopBarHorizontalPadding
import com.sennagiapp.mgaide.ui.components.MgGlassTabRow
import com.sennagiapp.mgaide.ui.components.TabRowVariant
import com.sennagiapp.mgaide.nav.LocalNavController
import com.sennagiapp.mgaide.nav.Route
import com.sennagiapp.mgaide.utils.TownAssistantShortcut
import com.sennagiapp.mgaide.utils.IdentityConfirmOutcome
import com.sennagiapp.mgaide.utils.TownBiometricGate
import com.sennagiapp.mgaide.utils.openInExternalBrowser
import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Handler
import android.provider.OpenableColumns
import android.os.Looper
import android.util.Base64
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONObject
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.ui.i18n.tr

/** 「进入时验证身份」开关的存储键（mgaide_prefs，与 SettingsPrefs.kt 共用） */
private const val TOWN_ASSISTANT_LOCK_ENABLED_KEY = "town_assistant_lock_enabled"

/** 「直接打开为小镇助手」开关的存储键（mgaide_prefs） */
internal const val TOWN_ASSISTANT_DIRECT_OPEN_KEY = "town_assistant_direct_open"

/**
 * 工具页「毛怪小镇」入口的目标页：开启「直接打开为小镇助手」就直接进小镇助手
 * （返回即回工具页），否则照旧进毛怪小镇介绍页。
 * 在点击时现读一次设置 —— 工具列表是 remember 下来的，闭包里捕获组合时的值会过期。
 */
internal fun maoGuaiTownEntryRoute(context: Context): Route {
    val direct = context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .getBoolean(TOWN_ASSISTANT_DIRECT_OPEN_KEY, false)
    // 2026-12-16 用户「未绑定毛怪小镇的账户不用显示小镇助手入口」：
    // 账号已确认未绑定时即使开过「直接打开」也回介绍页（那里不显示小镇助手入口）。
    val allowed = direct && !com.sennagiapp.mgaide.utils.TownAccountBinding.isConfirmedUnbound(context)
    return if (allowed) Route.TownPlay else Route.MaoGuaiTown
}

private fun copyToClipboard(context: Context, text: String, label: String = "百度网盘链接") {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    android.widget.Toast.makeText(context, "已复制$label", android.widget.Toast.LENGTH_SHORT).show()
}

private fun Context.findHostActivity(): android.app.Activity? {
    var current: Context = this
    while (current is android.content.ContextWrapper) {
        if (current is android.app.Activity) return current
        current = current.baseContext
    }
    return current as? android.app.Activity
}

private object MaoGuaiTownGroupCardCache {
    var initialized: Boolean = false
    var item: QqGroupItem? = null
    var valid: Boolean = false
}

private data class TownGroupState(val item: QqGroupItem, val valid: Boolean)

/** 毛怪小镇群聊行数据：首次进入时拉取群列表并缓存，失败/未找到时置灰不可点。 */
@Composable
private fun rememberMaoGuaiTownGroup(): TownGroupState {
    val placeholder = remember { QqGroupItem(name = "毛怪小镇群聊", description = "加载中…") }
    var state by remember {
        mutableStateOf(
            MaoGuaiTownGroupCardCache.item?.let {
                TownGroupState(it, MaoGuaiTownGroupCardCache.valid)
            }
        )
    }
    LaunchedEffect(Unit) {
        if (MaoGuaiTownGroupCardCache.initialized) return@LaunchedEffect
        state = try {
            val groups = RetrofitClient.apiService.getQqGroupList()
            val found = groups.find { it.cleanedName().contains("毛怪小镇") }
            if (found != null) {
                MaoGuaiTownGroupCardCache.item = found
                MaoGuaiTownGroupCardCache.valid = true
                TownGroupState(found, true)
            } else {
                val unavailable = QqGroupItem(name = "毛怪小镇群聊", description = "当前不可用")
                MaoGuaiTownGroupCardCache.item = unavailable
                MaoGuaiTownGroupCardCache.valid = false
                TownGroupState(unavailable, false)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            val unavailable = QqGroupItem(name = "毛怪小镇群聊", description = "当前不可用")
            MaoGuaiTownGroupCardCache.item = unavailable
            MaoGuaiTownGroupCardCache.valid = false
            TownGroupState(unavailable, false)
        }
        MaoGuaiTownGroupCardCache.initialized = true
    }
    return state ?: TownGroupState(placeholder, false)
}

@Composable
fun MaoGuaiTownScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val navController = LocalNavController.current
    val maxHeaderHeight = 160.dp
    // 2026-12-16 用户「未绑定毛怪小镇的账户，在毛怪小镇页不用显示小镇助手的入口」
    val townBound = com.sennagiapp.mgaide.utils.rememberTownAccountBound()

    MgListPage(
        title = tr("毛怪小镇", ja = "MGタウン", en = "MG Town", hk = "毛怪小鎮"),
        onBack = onBack
    ) {
        // 分组排版对齐 设置-音频页：小标题 + 同 item 内单张融合卡（horizontal 16dp）
        item(key = "town_video_section") {
            TownSectionTitle("视频")
            TownVideoBanner(
                collapseFraction = 0f,
                maxHeight = maxHeaderHeight
            )
        }

        item(key = "town_tools_section") {
            // 融合卡：小镇助手入口 + 毛怪小镇群聊（群聊行不再单独成卡）
            val group = rememberMaoGuaiTownGroup()
            TownSectionTitle("工具")
            Card(
                cornerRadius = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                insideMargin = PaddingValues(0.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // 未绑定毛怪小镇的账号不显示小镇助手入口（群聊行照常保留）
                    if (townBound == true) {
                        ArrowPreference(
                            title = "进入小镇助手",
                            summary = "服务器状态、个人资料、小镇手册与更多",
                            onClick = { navController?.push(Route.TownPlay) }
                        )
                    }
                    GroupRow(
                        item = group.item,
                        onClick = {
                            if (!group.valid) return@GroupRow
                            group.item.cleanedGroupLink()?.let { link ->
                                openGroupLinkInQq(context, link)
                            }
                        },
                        joinEnabledOverride = group.valid && !group.item.cleanedGroupLink().isNullOrBlank(),
                        avatarGray = !group.valid,
                        clickableEnabled = group.valid,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item(key = "town_about_section") {
            TownSectionTitle("简介")
            AboutTabContent()
        }
    }
}

@Composable
private fun TownSectionTitle(text: String) {
    SmallTitle(
        text = text,
        modifier = Modifier
            .padding(start = 16.dp)
            .offset(x = (-16).dp)
    )
}

@Composable
fun AboutTabContent() {
    val context = LocalContext.current
    // 简介整段收进一张大卡片：顶部来源说明 + 正文 + 分节（细分隔线）+ 官网入口
    Card(
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "以下内容取自毛怪俱乐部-毛怪小镇",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = """
                    哔嘟哔嘟~欢迎光临毛怪小镇面板~ 时隔多年，终于在毛吧和小镇的运维同学们的努力合作以及帮助下，和大家见面啦~ 那么在本分区的开头，就来简单介绍一下什么是"毛怪小镇"吧~ 毛怪小镇是一个由毛怪萌自主搭建并运营MC的公益服务器，旨在为毛怪们提供一个休闲交友的游戏娱乐渠道~。毛怪小镇从憨憨在斗鱼直播的时期建服，至今现已运营5年哩。通过毛怪们多年的共同付出，小镇目前设有一个基于 1.21.11 版本的原版插件服。小镇成立的初衷便是 公益 以及 低成本 交友，因此，即使毛怪萌没有正版的MC账号，仍可以通过PCL等启动器加入服务器游玩~
                """.trimIndent(),
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 24.sp
            )

            AboutDivider()
            AboutSubSection(
                title = "🏡 原版插件服",
                content = """
                    "毛怪小镇"的原版插件服，旨在为毛怪萌提供沉浸于原汁原味MC的生存体验，漫步其间，不经意间就会邂逅建筑大毛们精心打造的像素画、雕塑，或是规模宏大的建筑群✨。适合平日里对MC接触较少，又或者是喜欢原版种田体验的毛怪萌。
                    此外，不少MC风格的壁纸作品的取景地，都源自插件服服务器，还包括历年来的生贺与年贺作品。如果你也喜欢探索与打卡，这里一定会让你流连忘返~🎉
                """.trimIndent()
            )

            AboutDivider()
            AboutSubSection(
                title = "🎮 一起来玩吧！",
                content = """
                    此外，服务器中还设置了多种小游戏，无论是休闲娱乐还是竞技对抗，都期待你的加入！
                    🎉 每逢节假日（例如每年的5月15号，亦或是重大节日），小镇还会组织丰富的线上活动，组织毛怪们一同团建，玩小游戏、随机掉落奖励，共同营造热闹欢快的氛围。
                """.trimIndent()
            )

            AboutDivider()
            AboutSubSection(
                title = "🪙 服务器货币 & 实体周边",
                content = """
                    服务器内的货币体系不仅可用于虚拟交易——一些热心毛怪还会不定期上架实体周边，供大家用游戏货币兑换🎁。
                    注：小镇中的各种货币仅做虚拟数据使用，请勿与现实中货币体系挂钩，不然杀了你。（可以免费得到的东西还花钱的话，纯纯大笨猪！哼哼）
                """.trimIndent()
            )

            AboutDivider()
            AboutSubSection(
                title = "致谢",
                content = "放在最后~首先还是要感谢小天使让来自五湖四海的毛怪们得以交流在此~还有毛吧以及小镇的运维同学，共同创造了这样一个板块。同时也感谢多年来支持着，支持过毛怪小镇的毛怪萌~ 小镇欢迎大家的到来~"
            )

            AboutDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { openInExternalBrowser(context, "https://mgtown.cn/") }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "查看官网",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "mgtown.cn",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.OpenInNew,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun AboutSubSection(title: String, content: String) {
    Text(
        text = title,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = content,
        fontSize = 14.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        lineHeight = 23.sp
    )
}

@Composable
private fun AboutDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp)
            .height(0.5.dp)
            .background(MiuixTheme.colorScheme.onSurface.copy(alpha = 0.06f))
    )
}

@Composable
fun InfoCard(title: String, content: String, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = content,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 24.sp
            )
        }
    }
}

// 小镇服务器状态入口 → Route.TownStatus（导航栈子页面）

/** 小镇助手四个 tab 的图标与文案：手机底栏与平板左栏共用这一份定义，避免两处文案/图标走样。
 *  2026-11-05 用户口径：图标统一换 miuix —— 首页 Home / 交易 BankCards / 手册 NotesFill / 更多 All。 */
internal data class TownAssistantTab(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

internal val TownAssistantTabs = listOf(
    TownAssistantTab("首页", MgaideIcons.Home),
    TownAssistantTab("交易", MgaideIcons.BankCards),
    TownAssistantTab("手册", MgaideIcons.NotesFill),
    TownAssistantTab("更多", MgaideIcons.All),
)

@Composable
fun MaoGuaiTownPlayScreen(
    onBack: () -> Unit,
    shortcutEntry: Boolean = false,
    /** 从「我的」页小部件进来时指定的落地 tab（0 首页 / 1 交易 / 2 手册 / 3 更多，2026-11-14）。 */
    initialTab: Int = 0,
    /**
     * 页内跳转出口：在宿主的一镜到底浮层里渲染时由宿主接管
     * （直接 push 会被浮层盖住，见 HomeScreen.navigateFromTownMorph）。
     */
    onNavigate: ((Route) -> Unit)? = null,
) {
    val context = LocalContext.current
    val navController = LocalNavController.current
    // 快捷方式模式下 tab 选中态的真源放在 NavGraph（[LocalTownShortcutTab]）：
    // 平板横屏时四个 tab 由大屏左栏承载（左栏与页面必须读写同一个值），
    // 手机竖屏下左栏不存在，退回页面本地状态。
    val railTabState = if (shortcutEntry) LocalTownShortcutTab.current else null
    var localTabIndex by rememberSaveable { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
    // 页内跳转：宿主接管时先收浮层再 push，否则照旧走导航控制器
    val pushRoute: (Route) -> Unit = { route ->
        if (onNavigate != null) onNavigate(route) else navController?.push(route)
    }
    val tabIndex = railTabState?.value ?: localTabIndex
    fun selectTownTab(index: Int) {
        localTabIndex = index
        railTabState?.value = index
    }

    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // 大屏：tab 已交给左栏（横屏并排侧栏 / 竖屏折叠药丸顶栏），页面不再显示悬浮底栏、也不预留底栏高度。
    // 判据与 NavGraph 的 railMounted 同源（短边 ≥ 600dp 即大屏），两边不一致会出现「既没左栏也没底栏」。
    val tabsOnRail = shortcutEntry && railTabState != null &&
        com.sennagiapp.mgaide.ui.home.rememberIsWideUi()
    // 进出左栏模式时把选中态交棒给当前接管方（大屏→手机：左栏所选带回底栏；手机→大屏：底栏所选交给左栏），
    // 否则转屏那一下会跳回另一个 tab。
    LaunchedEffect(tabsOnRail) {
        val shared = railTabState ?: return@LaunchedEffect
        if (tabsOnRail) shared.value = localTabIndex else localTabIndex = shared.value
    }

    // 快捷方式模式：顶部 tab 栏隐藏，同一份内容改由底栏承载（外观照首页底栏）
    val shortcutBottomItems = remember {
        TownAssistantTabs.mapIndexed { index, tab ->
            MgBottomBarItem(id = index, icon = tab.icon, label = tab.label)
        }
    }
    // 转账弹窗改挂 NavGraph 根层级（zIndex 5.5f）：本页是 showMineSubpageMorph 的 z=1f
    // 覆盖层，mini 播放器（z=3f）恒在其上，页内就地绘制的 Nexio 弹窗盖不过 mini
    //（2026-12-05 用户截图：确认转账按钮被 mini 压住）。入口只写全局开关。
    val showTransferSheet = com.sennagiapp.mgaide.nav.LocalTownTransferSheetOpen.current

    // 「进入时验证身份」（更多 tab 里开启）：开启后每次进页先过系统指纹/锁屏验证，
    // 未通过前四个 tab 一律只显示居中的「重新验证」按钮。
    // 设备没设锁屏/没录指纹时 TownBiometricGate 返回 Unavailable，直接放行不锁人。
    val lockPrefs = remember(context) {
        context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
    }
    var lockEnabled by remember { mutableStateOf(lockPrefs.getBoolean(TOWN_ASSISTANT_LOCK_ENABLED_KEY, false)) }
    // 「直接打开为小镇助手」（更多 tab 里开启）：工具页点「毛怪小镇」跳过介绍页，
    // 入口路由由 [maoGuaiTownEntryRoute] 在点击时现读本机设置。
    var directOpenEnabled by remember {
        mutableStateOf(lockPrefs.getBoolean(TOWN_ASSISTANT_DIRECT_OPEN_KEY, false))
    }

    // 「皮肤模型」三项设置（更多 tab 下方新增的分类列表可改，存同一份 mgaide_prefs）：
    // asset = 皮肤图片素材，model = 手臂模型 / 性别，animation = 动作。
    var skinAsset by remember {
        mutableStateOf(sanitizeTownSkinValue(lockPrefs.getString(TOWN_SKIN_ASSET_KEY, "steve"), TownSkinAssets, "steve"))
    }
    var skinModel by remember {
        // 老版本存过 "auto-detect" 的，sanitize 认不出来会落回 "default"（宽手臂），不用额外迁移
        mutableStateOf(sanitizeTownSkinValue(lockPrefs.getString(TOWN_SKIN_MODEL_KEY, "default"), TownSkinModels, "default"))
    }
    var skinAnimation by remember {
        mutableStateOf(sanitizeTownSkinValue(lockPrefs.getString(TOWN_SKIN_ANIMATION_KEY, "walk"), TownSkinAnimations, "walk"))
    }
    // 自定义皮肤的原文件名：只在「皮肤图片素材」右侧回显用（前 5 个字 + 后缀）
    var skinCustomName by remember { mutableStateOf(lockPrefs.getString(TOWN_SKIN_CUSTOM_NAME_KEY, null)) }
    fun updateSkinCustomName(value: String?) {
        skinCustomName = value
        // commit 而不是 apply：换完肤立刻杀进程（或系统回收）时，apply 的异步落盘可能还没写完，
        // 重启后就只剩图片、名字没了（2026-11-14 用户反馈的「自选皮肤名称素材消失」）
        lockPrefs.edit().putString(TOWN_SKIN_CUSTOM_NAME_KEY, value).commit()
    }
    fun updateSkinAsset(value: String) {
        skinAsset = value
        lockPrefs.edit().putString(TOWN_SKIN_ASSET_KEY, value).commit()
    }
    fun updateSkinModel(value: String) {
        skinModel = value
        lockPrefs.edit().putString(TOWN_SKIN_MODEL_KEY, value).commit()
    }
    fun updateSkinAnimation(value: String) {
        skinAnimation = value
        lockPrefs.edit().putString(TOWN_SKIN_ANIMATION_KEY, value).commit()
    }
    val skinSettings = TownSkinSettings(skinAsset, skinModel, skinAnimation)

    // 长按模型或选「自定义图片」都走同一个系统文件选择器：重编码 PNG 落盘并切到 custom。
    val pickSkinLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        // 进了选择器但没选（返回 null）：什么都不动，右侧文案还是原来的 Steve / Alex
        if (uri == null) return@rememberLauncherForActivityResult
        val pickedName = saveTownSkinImage(context, uri)
        if (pickedName == null) {
            // 以前这里是静默失败，用户只会觉得「点了没反应」
            android.widget.Toast.makeText(
                context,
                "图片读取失败，请换一张 Minecraft 皮肤图片",
                android.widget.Toast.LENGTH_LONG
            ).show()
            return@rememberLauncherForActivityResult
        }
        updateSkinCustomName(pickedName)
        updateSkinAsset("custom")
    }
    val openSkinPicker = { pickSkinLauncher.launch(arrayOf("image/*")) }

    // 「皮肤图片素材」右侧文案：自定义时回显文件名（前 5 个字 + 后缀），否则是选项名。
    // 自定义图片是否真的还在要现查（换机/清数据后可能只剩设置里的名字）
    val skinCustomImageExists = remember(skinAsset, skinCustomName) {
        java.io.File(context.filesDir, TOWN_SKIN_CUSTOM_FILE).exists()
    }
    val skinAssetLabel = townSkinAssetLabel(skinAsset, skinCustomName, skinCustomImageExists)

    // 交易页的名片卡面 / 徽章都是网络图，原来只在切到交易 tab 时才发请求，
    // 每次都看得到「图片刚展开」那一下。进页就把它们塞进 Coil 内存缓存
    // （请求键与 IdentityCard 里的 data(url) 一致），切过去直接命中。
    LaunchedEffect(Unit) {
        val loader = context.applicationContext.imageLoader
        listOf(MaoGuaiTownCardBackgroundUrl, MineCardBadgeIconUrl).forEach { url ->
            loader.enqueue(ImageRequest.Builder(context).data(url).build())
        }
    }

    var verified by rememberSaveable { mutableStateOf(!lockEnabled) }
    var authTick by remember { mutableStateOf(0) }
    LaunchedEffect(lockEnabled, verified, authTick) {
        if (!lockEnabled || verified) return@LaunchedEffect
        val outcome = TownBiometricGate.confirm(context, title = "进入小镇助手需验证身份")
        when (outcome) {
            IdentityConfirmOutcome.Confirmed,
            IdentityConfirmOutcome.Unavailable -> verified = true
            else -> Unit
        }
    }

    // 快捷方式进来时这一页就是入口：返回直接退出，不回到 App 首页；
    // 若当前压着的是交易/状态等子页，仍按常规先返回上一页。
    if (shortcutEntry) {
        BackHandler {
            val controller = navController
            val top = controller?.backStack?.lastOrNull()
            if (controller == null || top == null || top is Route.TownPlayShortcut) {
                context.findHostActivity()?.finish()
            } else {
                controller.pop()
            }
        }
    }

    // 小镇助手页同时是"在线状态"广播方：只有停留在这里时，别人发起憨币交易才能扫描到自己。
    // 不扫描、不触发名片交换，但要挂上可连接的 GATT 服务器，才能收到对方发来的转账指令。
    val presenceViewModel = remember(context) {
        (context.applicationContext as com.sennagiapp.mgaide.MGAideApplication).sharedMusicViewModel
    }
    val presenceProfile by presenceViewModel.mgProfile.collectAsState()
    val presenceUid = presenceProfile?.uid?.trim().orEmpty()
    LaunchedEffect(presenceUid) {
        if (presenceUid.isEmpty()) return@LaunchedEffect
        NearbyCardTransport.initialize(context)
        NearbyCardTransport.startHomeDetection(
            context = context,
            deviceId = presenceUid,
            deviceName = presenceProfile?.username ?: "小镇助手",
            avatarUrl = presenceProfile?.avatarUrl ?: "",
            isAdmin = presenceUid == "Dev000" || presenceProfile?.username == "管理员",
            owner = "town_assistant_presence",
            triggerExchange = false,
            scanEnabled = false,
            hostCommands = true,
        )
    }
    DisposableEffect(Unit) {
        onDispose { NearbyCardTransport.stopHomeDetection("town_assistant_presence") }
    }

    // 手册 tab 直接内嵌手册首页（顶部导航目录），进入页面即预取
    val guideScope = rememberCoroutineScope()
    val guideUrl = TownGuideConfig.ENTRY_URL
    var guideDoc by remember { mutableStateOf(TownGuideRepository.cached(guideUrl)) }
    var guideLoading by remember { mutableStateOf(guideDoc == null) }
    var guideRefreshing by remember { mutableStateOf(false) }

    fun loadGuide() {
        if (guideRefreshing) return
        guideScope.launch {
            guideRefreshing = true
            guideDoc = TownGuideRepository.refresh(guideUrl)
            guideRefreshing = false
            guideLoading = false
        }
    }

    LaunchedEffect(Unit) {
        if (guideDoc == null) loadGuide()
    }

    // 大屏交易 tab：左侧名片/余额常驻、右侧流水独立滚动。
    // 放进 LazyColumn 会整页一起滚，所以改由 MgListPage 的固定内容层承载。
    val isWideLayout = LocalConfiguration.current.smallestScreenWidthDp >= 600
    val usePinnedTrade = isWideLayout && tabIndex == 1 && !(lockEnabled && !verified)

    MgListPage(
        // 首页保留「小镇助手」，其余 tab 的顶栏标题跟随底栏/左栏名称（交易 / 手册 / 更多）。
        // 顶栏 tab 与底栏共用 TownAssistantTabs 的同一份 label，切换时不会两处文案走样。
        title = if (tabIndex == 0) "小镇助手" else TownAssistantTabs[tabIndex].label,
        onBack = onBack,
        // 快捷方式进入时隐藏左上角返回按钮、保留顶栏与标题（2026-11-06 用户口径）：
        // 退出由系统返回/手势走页面的 BackHandler（finish 应用），不需要顶栏返回键
        hideBackButton = shortcutEntry,
        // 快捷方式入口只去掉顶栏下方的滑动 tab（见下面 topBarBottomContent），顶栏照常显示：
        // MgListPage 的 showTopBar 默认 true，不再按 shortcutEntry 关掉（2026-11-05 用户口径）。
        topBarBottomContent = if (shortcutEntry) null else {
            {
                // 连顶轨道 tab（与群聊推荐页一致）
                BoxWithConstraints {
                    // 2026-11-30 用户「小镇助手页和群聊推荐页的轨道 tab 左右边距不对，
                    // 现在他似乎和下面的列表左右边距一致了」：
                    // 这里原来是写死的 20.dp —— 正好等于列表卡片自己的外边距，于是轨道
                    // 贴着卡片边缘，看着就是「跟列表对齐」而不是 miuix 规范的轨道宽度。
                    //
                    // 改用项目已有的 [GlassTabTopBarHorizontalPadding]（= miuix 官方
                    // GlassTopAppBarDefaults.HorizontalPadding，反编译确认为 12dp），
                    // 与返回按钮左边缘对齐，也不再随 miuix 调值而漂移。
                    val tabHorizontalPadding = GlassTabTopBarHorizontalPadding
                    val isTablet = maxWidth > 600.dp
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = tabHorizontalPadding),
                        contentAlignment = if (isTablet) Alignment.TopStart else Alignment.Center
                    ) {
                        // 2026-11-23 工具页子页面 tab 统一换 miuix 玻璃 tab（有轨道 → 玻璃有轨道变体）。
                        // 在 GlassTopAppBar 的 bottomContent 槽位内，backdrop 自动继承顶栏采样背板。
                        MgGlassTabRow(
                            tabs = listOf("首页", "交易", "手册", "更多"),
                            selectedIndex = tabIndex,
                            onSelect = { selectTownTab(it) },
                            modifier = Modifier.fillMaxWidth(),
                            segmented = true,
                        )
                    }
                }
            }
        },
        floatingBottomContent = if (shortcutEntry && !tabsOnRail) {
            { backdrop, blurColors ->
                MgBottomBar(
                    items = shortcutBottomItems,
                    selectedId = tabIndex,
                    selectedPosition = tabIndex.toFloat(),
                    onItemClick = { selectTownTab(it) },
                    modifier = Modifier.align(Alignment.BottomCenter),
                    containerColor = MiuixTheme.colorScheme.background,
                    miuixBackdrop = backdrop,
                    blurColors = blurColors,
                )
            }
        } else null,
        pinnedContent = if (usePinnedTrade) {
            {
                TownTradeTab(
                    selfProfile = presenceProfile,
                    onOpenTransfer = { showTransferSheet.value = true },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        } else null,
        // 悬浮底栏盖在内容上：底部留出 64dp 栏高 + 导航栏 + 呼吸间距（平板左栏模式下没有底栏）
        bottomContentPadding = if (shortcutEntry && !tabsOnRail) 64.dp + navBarPadding + 24.dp else null,
    ) {
        if (lockEnabled && !verified) {
            // 验证未通过：四个 tab 都不渲染，只留居中的「重新验证」按钮
            item(key = "town_assistant_lock") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 120.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "小镇助手已开启身份验证",
                        fontSize = 14.sp,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { authTick++ },
                        modifier = Modifier
                            .width(160.dp)
                            .height(46.dp),
                        colors = ButtonDefaults.buttonColorsPrimary(),
                        cornerRadius = 23.dp
                    ) {
                        Text(
                            text = "重新验证",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White
                        )
                    }
                }
            }
        } else when (tabIndex) {
            0 -> item(key = "town_assistant_home") {
                // 首页：Minecraft 皮肤 3D 模型（摆正、透明）+ 登录 UID 自动查询的三张玩家卡 + 服务器整体状态卡
                val musicViewModel = remember {
                    (context.applicationContext as com.sennagiapp.mgaide.MGAideApplication).sharedMusicViewModel
                }
                val selfUid by musicViewModel.currentUid.collectAsState()

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(top = 12.dp)
                ) {
                    // Minecraft 皮肤 3D 模型：默认官方 Steve 皮肤、直立行走、长按换肤；
                    // 性别 / 素材 / 动作由「更多」页下方分类列表控制，手势旋转与列表滚动分流。
                    TownMinecraftSkinCard(
                        settings = skinSettings,
                        onPickSkinImage = openSkinPicker,
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    TownSelfPlayerCards(selfUid = selfUid)

                    Spacer(modifier = Modifier.height(12.dp))

                    TownStatusSummaryCard(
                        onClick = { pushRoute(Route.TownStatus) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            1 -> if (!usePinnedTrade) item(key = "town_assistant_trade") {
                // 交易：名片（固定毛怪小镇卡面）+ 余额 + 近期交易
                TownTradeTab(
                    selfProfile = presenceProfile,
                    onOpenTransfer = { showTransferSheet.value = true },
                )
            }

            2 -> guideHomeTabContent(
                doc = guideDoc,
                loading = guideLoading,
                onRetry = { loadGuide() },
                onOpenInternal = { target ->
                    pushRoute(Route.TownGuide(url = target))
                },
                onOpenExternal = { target ->
                    openUrlInBrowser(context, target)
                },
            )

            else -> item(key = "town_assistant_more") {
                // 未绑定账号不显示快捷方式相关入口（添加到桌面 / 直接打开为小镇助手）
                val townBound = com.sennagiapp.mgaide.utils.rememberTownAccountBound()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(top = 12.dp)
                ) {
                    Card(
                        cornerRadius = 20.dp,
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // 2026-12-13 用户「更多页把地图下载和官网去掉」：两项入口已移除
                            if (townBound == true) {
                                ArrowPreference(
                                    title = "添加到桌面",
                                    summary = "在系统桌面创建「小镇助手」快捷方式",
                                    onClick = {
                                        val result = TownAssistantShortcut.requestPin(context)
                                        android.widget.Toast.makeText(
                                            context,
                                            TownAssistantShortcut.messageFor(result),
                                            android.widget.Toast.LENGTH_LONG
                                        ).show()
                                    }
                                )
                            }
                            if (townBound == true) {
                                SwitchPreference(
                                    checked = directOpenEnabled,
                                    onCheckedChange = { next ->
                                        directOpenEnabled = next
                                        lockPrefs.edit()
                                            .putBoolean(TOWN_ASSISTANT_DIRECT_OPEN_KEY, next)
                                            .apply()
                                    },
                                    title = "直接打开为小镇助手",
                                    summary = "工具页点「毛怪小镇」时跳过介绍页，直接进入小镇助手"
                                )
                            }
                            SwitchPreference(
                                checked = lockEnabled,
                                onCheckedChange = { next ->
                                    lockEnabled = next
                                    verified = !next
                                    lockPrefs.edit()
                                        .putBoolean(TOWN_ASSISTANT_LOCK_ENABLED_KEY, next)
                                        .apply()
                                },
                                title = "进入时验证身份",
                                summary = "打开小镇助手页时需通过指纹/锁屏验证"
                            )
                        }
                    }

                    // 新增分类：皮肤模型设置（不与原「工具 / 安全」设置混在一张卡里）
                    Spacer(modifier = Modifier.height(20.dp))
                    SmallTitle(
                        text = "皮肤模型",
                        modifier = Modifier.offset(x = (-16).dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        cornerRadius = 20.dp,
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // 三项都改成 miuix 下拉菜单（同设置-音频「歌曲下载命名」），
                            // 不再是连底弹窗（2026-11-13 用户口径）
                            TownSkinDropdownRow(
                                title = "皮肤性别",
                                currentLabel = townSkinLabel(TownSkinModels, skinModel),
                                options = TownSkinModels,
                                current = skinModel,
                                onSelected = { updateSkinModel(it) },
                            )
                            TownSkinDropdownRow(
                                title = "皮肤图片素材",
                                currentLabel = skinAssetLabel,
                                options = TownSkinAssets,
                                current = skinAsset,
                                onSelected = { key ->
                                    // 「自定义图片」要过系统文件选择器，选成功才真的切到 custom
                                    if (key == "custom") openSkinPicker() else updateSkinAsset(key)
                                },
                            )
                            TownSkinDropdownRow(
                                title = "动作",
                                currentLabel = townSkinLabel(TownSkinAnimations, skinAnimation),
                                options = TownSkinAnimations,
                                current = skinAnimation,
                                onSelected = { updateSkinAnimation(it) },
                            )
                        }
                    }
                }
            }
        }
    }

    // 付款或收款：表单/指纹确认/握手/结果都收在同一个连底弹窗里（原「憨币交易」二级页）
    // 本体在 NavGraph 根层级渲染（zIndex 5.5f，盖过 mini 播放器），这里不再重复挂载。

    // 对方在本机发起憨币交易时，靠主页蓝牙通道指令弹出这张收款确认页（本页停留期间才会收到）
    TownIncomingTransferSheet(selfUid = presenceUid)
}

@Composable
private fun TownVideoBanner(
    collapseFraction: Float,
    maxHeight: androidx.compose.ui.unit.Dp,
) {
    val context = LocalContext.current
    val navController = LocalNavController.current
    val height = (maxHeight * (1f - collapseFraction)).coerceAtLeast(0.dp)
    if (height <= 0.dp) return

    Box(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(20.dp))
            .alpha(1f - collapseFraction)
            .clickable {
                navController?.push(Route.VideoPlayer(url = "https://www.bilibili.com/video/BV1y4tfeqEHZ"))
            }
    ) {
        Image(
            painter = painterResource(id = R.drawable.mg_town),
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .background(MiuixTheme.colorScheme.surfaceContainer),
            contentScale = ContentScale.Crop
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.28f))
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.26f),
                modifier = Modifier.size(62.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
        }
    }
}

// ── 小镇助手首页：按登录 UID 自动查询玩家资料 / 钱包 / 家园（Gateway RSA 签名接口） ──

/**
 * 首页玩家卡的进程级缓存：切 tab 回来先贴上一次的数据，再后台刷新
 * （用户口径：不要每次切过去都先空着/转骨架）。
 * 与 [TownStatusRepository] 的 cached 是同一套思路，只是多存一个 uid 做归属校验。
 */
private object TownPlayerCache {
    private var uid: String? = null
    private var data: TownPlayerData? = null

    fun get(uid: String): TownPlayerData? = data.takeIf { this.uid == uid }

    fun put(uid: String, value: TownPlayerData) {
        this.uid = uid
        data = value
    }
}

/** 登录后自动拉取并展示本人的三张卡片；未登录/加载/失败各有对应提示。 */
@Composable
private fun TownSelfPlayerCards(selfUid: String?) {
    val uid = selfUid?.trim().orEmpty()
    // 有缓存就直接以缓存开局：不闪骨架、不空着，随后照常后台刷新（第 6 条口径）
    var loading by remember(uid) { mutableStateOf(uid.isNotEmpty() && TownPlayerCache.get(uid) == null) }
    var error by remember(uid) { mutableStateOf<String?>(null) }
    var data by remember(uid) { mutableStateOf(TownPlayerCache.get(uid)) }
    // 憨币交易成功后自增版本号，回来时重新拉一次余额
    val balanceRefresh by TownBalanceEvents.version.collectAsState()

    LaunchedEffect(uid, balanceRefresh) {
        if (uid.isEmpty()) {
            loading = false
            return@LaunchedEffect
        }
        if (data == null) loading = true
        val result = TownGatewayClient.queryPlayer(uid)
        loading = false
        if (!result.isSuccess) {
            // 静默刷新失败时保留已有数据，不要把卡片打成错误态
            if (data == null) {
                error = buildString {
                    append(result.message ?: "未知错误")
                    result.errorCode?.takeIf { it > 0 }?.let { append("（错误码 $it）") }
                }
            }
        } else if (result.data == null) {
            if (data == null) error = "未获取到玩家数据"
        } else {
            val player = result.data
            error = null
            data = player
            TownPlayerCache.put(uid, player)
        }
    }

    val playerData = data
    when {
        uid.isEmpty() -> InfoCard(
            title = "尚未登录",
            content = "登录 MG Aide 后，这里会自动显示你绑定的毛怪小镇玩家资料、钱包余额与家园传送点。"
        )
        loading -> TownPlayerCardsSkeleton()
        error != null -> InfoCard(title = "查询失败", content = error.orEmpty())
        playerData != null -> TownPlayerSummaryCard(data = playerData)
    }
}

/**
 * 玩家卡骨架：外形与 [TownPlayerSummaryCard] 对齐（玩家名/余额一行、分隔线、传送点两行 + 复制钮），
 * 数据回来时不会出现高度和形状跳变；shimmer 与首页骨架共用同一套。
 */
@Composable
private fun TownPlayerCardsSkeleton() {
    val shimmer = rememberShimmerState()
    Card(
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(110.dp)
                        .height(24.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .shimmerEffect(shimmer)
                )
                Spacer(modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .width(90.dp)
                        .height(24.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .shimmerEffect(shimmer)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp)
                    .height(0.5.dp)
                    .background(MiuixTheme.colorScheme.onSurface.copy(alpha = 0.06f))
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.45f)
                            .height(16.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .shimmerEffect(shimmer)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.32f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .shimmerEffect(shimmer)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .shimmerEffect(shimmer)
                )
            }
        }
    }
}

/** 小镇助手首页的服务器整体状态卡：卡片复用状态页顶部卡，点击进入完整状态页。 */
@Composable
private fun TownStatusSummaryCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var result by remember { mutableStateOf(TownStatusRepository.cached) }
    var loading by remember { mutableStateOf(TownStatusRepository.cached == null) }

    LaunchedEffect(Unit) {
        // 有缓存就别再把卡片打回骨架：先贴旧状态，刷新回来再换（切 tab 不闪）
        if (result == null) loading = true
        result = TownStatusRepository.refresh()
        loading = false
    }

    TownStatusOverallCard(
        result = result,
        loading = loading,
        modifier = modifier,
        onClick = onClick,
    )
}

/** 传送点显示名：取名称/服务器/世界的首尾两串，例如 home | SurvivalWorld。 */
private fun townHomeLabel(home: TownHomeEntry): String {
    val tags = listOfNotNull(home.name, home.server, home.world)
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    val head = tags.firstOrNull().orEmpty()
    val tail = tags.lastOrNull().orEmpty()
    return when {
        head.isBlank() -> "家园传送点"
        head == tail -> head
        else -> "$head | $tail"
    }
}

/** 传送点坐标：取整便于直接拼 /tp 指令。 */
private fun townHomeCoords(home: TownHomeEntry): String =
    String.format("%.0f, %.0f, %.0f", home.x, home.y, home.z)

/** 一张融合卡：上半 玩家名 / 憨币余额，横线下方按数量列出所有家园传送点 + 复制。 */
@Composable
private fun TownPlayerSummaryCard(data: TownPlayerData) {
    val context = LocalContext.current
    val mc = data.minecraft
    val economy = data.economy
    val homes = data.huskhomes
    // 家园传送点：HuskHomes 返回的是列表（玩家可能有多个家），左侧内容按数量自适应排列，
    // 每个家两行（名称 / 坐标）+ 对应复制钮；不再是只显示 firstOrNull 的那一个。
    val homeEntries = if (homes?.available == true) homes.homes else emptyList()

    val balanceText = when {
        economy?.available != true -> "经济服务未就绪"
        else -> economy.formatted?.takeIf { it.isNotBlank() }
            ?: String.format("%.2f %s", economy.balance, economy.currency.orEmpty())
    }
    val homeEmptyText = when {
        homes?.available != true -> "家园服务未就绪"
        else -> "还没有设置家园传送点"
    }

    Card(
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = mc?.username?.takeIf { it.isNotBlank() } ?: "未绑定玩家",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = balanceText,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (economy?.available == true) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp)
                    .height(0.5.dp)
                    .background(MiuixTheme.colorScheme.onSurface.copy(alpha = 0.06f))
            )

            if (homeEntries.isEmpty()) {
                Text(
                    text = homeEmptyText,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                // 多个家园：每行两行文字 + 一枚复制钮，卡片高度随条目数自适应
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    homeEntries.forEach { home ->
                        val coords = townHomeCoords(home)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = townHomeLabel(home),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = coords,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            // 正圆实底按钮：沿用卡片强调色，只放 miuix 的 Copy 图标，不再写「复制」二字
                            BounceIconButton(
                                onClick = { copyToClipboard(context, "/tp $coords", "传送指令") }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = MgaideIcons.Copy,
                                        contentDescription = "复制传送指令",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── 小镇助手首页：Minecraft 皮肤 3D 模型（2026-11-05 用户口径）──────────────
// 离线 assets：skinview3d 3.4.2（MIT, bs-community/skinview3d，从 jsDelivr 下载到本地）
// + Mojang 官方 SkinTemplates/steve.png / alex.png（真实素材，未做任何程序生成/模拟）。
// 官方 viewer.ts 明确：loadSkin 的 model 取 "default"（宽手臂）/ "slim"（窄手臂）。
// 2026-11-14 用户口径「把自动识别性别去掉吧，一直没生效」：不再提供 auto-detect 选项，
// 只留宽 / 窄手臂两种（自动识别那条在打包的 bundle 里跑不出效果，JS 侧自己判也被撤了）。
// 旋转不再用 OrbitControls（它把竖直角度夹在 0..π，且竖直拖动会被外层 LazyColumn 抢走）：
// 起手落在模型上的手势由 Compose 层全部消费，直接累加 playerWrapper.rotation.x/y，两个方向都不夹紧，
// 可连续转满 360°；页面空白处起手的上下滑仍归 LazyColumn。
// 长按模型 / 选「自定义图片」→ 系统文件选择器 → 重编码 PNG 存 filesDir → data URL 注入 WebView；
// 不传皮肤给 file:// 纹理，避免 WebGL 的跨域污染。
private const val TOWN_SKIN_CUSTOM_FILE = "town_minecraft_skin.png"
private const val TOWN_SKIN_ASSET_KEY = "town_skin_asset"
private const val TOWN_SKIN_MODEL_KEY = "town_skin_model"
private const val TOWN_SKIN_ANIMATION_KEY = "town_skin_animation"
// 自定义皮肤的原文件名（只用于「皮肤图片素材」右侧回显，见 townSkinCustomLabel）
private const val TOWN_SKIN_CUSTOM_NAME_KEY = "town_skin_custom_name"

private data class TownSkinSettings(
    val asset: String,
    val model: String,
    val animation: String,
)

private val TownSkinModels = listOf(
    "default" to "经典 / 宽手臂",
    "slim" to "纤细 / 窄手臂（女性）",
)

private val TownSkinAssets = listOf(
    "steve" to "官方 Steve",
    "alex" to "官方 Alex",
    "custom" to "自定义图片（选择文件）",
)

private val TownSkinAnimations = listOf(
    "walk" to "行走",
    "run" to "奔跑",
    "idle" to "待机",
    "fly" to "飞行",
    "swim" to "游泳",
    "crouch" to "潜行",
    "wave" to "挥手",
    "hit" to "受击",
    "none" to "无动作",
)

private fun sanitizeTownSkinValue(value: String?, options: List<Pair<String, String>>, default: String): String =
    if (value != null && options.any { it.first == value }) value else default

private fun townSkinLabel(options: List<Pair<String, String>>, value: String): String =
    options.firstOrNull { it.first == value }?.second ?: options.first().second

/**
 * 「皮肤图片素材」右侧文案的纯函数版（2026-11-14 抽出，设置页与「我的皮肤」小部件共用）。
 *
 * 自定义但图片文件已经不在了（换机、清数据、早期版本写丢）时回落到官方 Steve，
 * 避免出现「名字写着 my_sk.png、模型却画 Steve」的不一致。
 */
internal fun townSkinAssetLabel(
    asset: String?,
    customName: String?,
    customImageExists: Boolean,
): String {
    val safe = sanitizeTownSkinValue(asset, TownSkinAssets, "steve")
    if (safe != "custom") return townSkinLabel(TownSkinAssets, safe)
    if (!customImageExists) return townSkinLabel(TownSkinAssets, "steve")
    // 名字丢了（早期版本用 apply 落盘、被系统清理时可能没写完）但图片还在：
    // 显示「自定义图片」，别把内部文件名 town_.png 露给用户
    return townSkinCustomLabel(customName) ?: "自定义图片"
}

/**
 * 「我的皮肤」小部件的读取入口：直接读 mgaide_prefs，顺带自愈一次 ——
 *
 * 2026-11-14 用户反馈「重启程序之后自选皮肤的名称素材会消失」，旧实现只用 apply() 落盘，
 * 换完肤立刻被系统清理时就可能还没写到磁盘；这里读的时候再兜一层：asset 仍写着 custom
 * 但自定义 PNG 已不存在，就把设置同步修正回 steve，与真实渲染保持一致。
 */
internal fun townSkinAssetSummary(context: Context): String {
    val prefs = context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
    val asset = prefs.getString(TOWN_SKIN_ASSET_KEY, "steve")
    val customName = prefs.getString(TOWN_SKIN_CUSTOM_NAME_KEY, null)
    val exists = java.io.File(context.filesDir, TOWN_SKIN_CUSTOM_FILE).exists()
    val label = townSkinAssetLabel(asset, customName, exists)
    if (asset == "custom" && !exists) {
        prefs.edit().putString(TOWN_SKIN_ASSET_KEY, "steve").commit()
    }
    return label
}

/**
 * 「我的皮肤」小部件的头像（2026-11-14 用户口径「右下角要显示用户的皮肤头像」）。
 *
 * Minecraft 皮肤是标准 64×64 的贴图（旧版 64×32），按官方布局：
 * - 头部正面：左上角 (8, 8) 起的 8×8 区域；
 * - 头部第二层（帽子/发饰，半透明叠层）：(40, 8) 起的 8×8 区域，旧版没有这一层。
 *
 * 高清皮肤（128×128 等）按 64 宽的整数倍缩放。两层按顺序叠到一张 8×8 的位图上，
 * 卡片放大时用最近邻采样，像素画才不会糊。
 */
internal fun townSkinHeadBitmap(context: Context): android.graphics.Bitmap? {
    val prefs = context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
    val asset = sanitizeTownSkinValue(
        prefs.getString(TOWN_SKIN_ASSET_KEY, "steve"),
        TownSkinAssets,
        "steve",
    )
    val source = when (asset) {
        "alex" -> decodeTownSkinAsset(context, "alex.png")
        "custom" -> {
            val file = java.io.File(context.filesDir, TOWN_SKIN_CUSTOM_FILE)
            if (file.exists()) android.graphics.BitmapFactory.decodeFile(file.absolutePath) else null
        }
        else -> null
    } ?: decodeTownSkinAsset(context, "steve.png") ?: return null

    // 64 宽为 1 个单位；宽高都是 64 的整数倍，128 的高清皮直接线性缩放
    val scale = source.width / 64f
    if (scale <= 0f) return null
    val head = runCatching {
        android.graphics.Bitmap.createBitmap(8, 8, android.graphics.Bitmap.Config.ARGB_8888)
    }.getOrNull() ?: return null
    val canvas = android.graphics.Canvas(head)
    val paint = android.graphics.Paint().apply { isFilterBitmap = false }
    fun srcRect(x: Int, y: Int) = android.graphics.Rect(
        (x * scale).toInt(),
        (y * scale).toInt(),
        ((x + 8) * scale).toInt(),
        ((y + 8) * scale).toInt(),
    )
    val dst = android.graphics.Rect(0, 0, 8, 8)
    runCatching { canvas.drawBitmap(source, srcRect(8, 8), dst, paint) }
    // 正方形皮肤才有第二层（旧版 64×32 只有一层）
    if (source.height >= source.width) {
        runCatching { canvas.drawBitmap(source, srcRect(40, 8), dst, paint) }
    }
    return head
}

private fun decodeTownSkinAsset(context: Context, name: String): android.graphics.Bitmap? =
    runCatching {
        context.assets.open(name).use { android.graphics.BitmapFactory.decodeStream(it) }
    }.getOrNull()

/**
 * 「自定义图片」右侧回显：文件名的前 5 个字 + 后缀（2026-11-13 用户口径）。
 * my_minecraft_skin.png → my_mc.png；没有后缀就只留前 5 个字。
 */
private fun townSkinCustomLabel(displayName: String?): String? {
    val raw = displayName?.trim().orEmpty()
    if (raw.isEmpty()) return null
    val dot = raw.lastIndexOf('.')
    if (dot <= 0 || dot == raw.lastIndex) return raw.take(5)
    return raw.take(dot).take(5) + raw.substring(dot)
}

/** 系统选择器返回的文件显示名（用于右侧回显）；拿不到就返回 null */
private fun querySkinDisplayName(context: Context, uri: Uri): String? = runCatching {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
}.getOrNull()

/**
 * 选中的图片统一规范化为合法 Minecraft 皮肤尺寸后重编码为 PNG 落到 filesDir。
 * skinview3d.loadSkin 只接受 width == height 或 width == 2 * height，手机相册里随手选的
 * 3:4 / 9:16 图片会抛 "Bad skin size"，纹理建不起来 → 模型整块空白（自定义皮肤看不到的根因）。
 * 同时先降采样再解码，避免大图 OOM 和 base64 / evaluateJavascript 载荷过大。
 *
 * 返回原文件的显示名（用于「皮肤图片素材」右侧回显），失败返回 null。
 */
private fun saveTownSkinImage(context: Context, uri: Uri): String? {
    val displayName = querySkinDisplayName(context, uri)
    val bytes = runCatching {
        val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: return@runCatching null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
        val legacy = bounds.outWidth == bounds.outHeight * 2
        val targetW = 64
        val targetH = if (legacy) 32 else 64
        var sample = 1
        while (bounds.outWidth / sample > 512 || bounds.outHeight / sample > 512) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = BitmapFactory.decodeByteArray(raw, 0, raw.size, opts) ?: return@runCatching null
        val scaled = if (decoded.width == targetW && decoded.height == targetH) decoded
        else Bitmap.createScaledBitmap(decoded, targetW, targetH, false).also {
            if (it !== decoded) decoded.recycle()
        }
        val out = java.io.ByteArrayOutputStream()
        val ok = scaled.compress(Bitmap.CompressFormat.PNG, 100, out)
        scaled.recycle()
        if (ok) out.toByteArray() else null
    }.getOrNull() ?: return null
    return runCatching {
        java.io.File(context.filesDir, TOWN_SKIN_CUSTOM_FILE).writeBytes(bytes)
        displayName ?: TOWN_SKIN_CUSTOM_FILE
    }.getOrNull()
}

/**
 * 待销毁的皮肤 WebView 队列（2026-12-13 平板竖屏切页签闪退修复）。
 *
 * 不能在组合卸载时同步 `destroy()`：见 [TownMinecraftSkinCard] 里 onDispose 的注释。
 * 这里统一在主线程延后两帧再销毁 —— 在途的那一帧画完后，RenderThread 才会放开 functor。
 */
private val pendingDestroy = java.util.ArrayDeque<WebView>()

private var destroyScheduled = false

private fun scheduleSkinWebViewDestroy() {
    if (destroyScheduled) return
    destroyScheduled = true
    // 等两帧：在途那一帧画完、RenderThread 放开 functor 之后再销毁
    var framesLeft = 2
    val choreographer = android.view.Choreographer.getInstance()
    val callback = object : android.view.Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (framesLeft > 0) {
                framesLeft--
                choreographer.postFrameCallback(this)
                return
            }
            destroyScheduled = false
            while (true) {
                val webView = pendingDestroy.poll() ?: break
                runCatching { webView.destroy() }
            }
        }
    }
    choreographer.postFrameCallback(callback)
}

/** 只加载本地 assets 页面，接口仅暴露「页面就绪」「皮肤已画好」两个动作。 */
private class TownSkinJsBridge(
    private val onReady: () -> Unit,
    private val onSkinLoaded: () -> Unit,
) {
    private val main = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onReady() {
        main.post { onReady() }
    }

    /** 皮肤纹理真正画上模型后的信号：撤骨架 + 播放出场回弹。 */
    @JavascriptInterface
    fun onSkinLoaded() {
        main.post { onSkinLoaded() }
    }
}

/** 按当前设置注入皮肤图片、手臂模型与动作（data URL）。 */
private fun injectTownSkin(webView: WebView, context: Context, settings: TownSkinSettings) {
    val asset = sanitizeTownSkinValue(settings.asset, TownSkinAssets, "steve")
    val model = sanitizeTownSkinValue(settings.model, TownSkinModels, "default")
    val animation = sanitizeTownSkinValue(settings.animation, TownSkinAnimations, "walk")
    val bytes = runCatching {
        when (asset) {
            "alex" -> context.assets.open("alex.png").use { it.readBytes() }
            "custom" -> {
                val custom = java.io.File(context.filesDir, TOWN_SKIN_CUSTOM_FILE)
                if (custom.exists()) custom.readBytes()
                else context.assets.open("steve.png").use { it.readBytes() }
            }
            else -> context.assets.open("steve.png").use { it.readBytes() }
        }
    }.getOrNull() ?: return
    val dataUrl = "data:image/png;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
    // JSONObject.quote 生成合法 JS 字符串字面量并转义特殊字符；注入结果打日志便于实机排查。
    webView.evaluateJavascript(
        "window.applyTownSkin(${JSONObject.quote(dataUrl)},'$model','$animation')"
    ) { result -> Log.d("TownSkin", "inject result=$result asset=$asset") }
}

/** 模型区手势：拖动 → 无夹紧 360° 旋转；静止 500ms → 长按换肤；所有事件消费掉，不让父列表滚动。 */
private fun Modifier.townSkinGestures(
    onDrag: (dx: Float, dy: Float) -> Unit,
    onLongPress: () -> Unit,
): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        down.consume()
        var last = down.position
        var totalDrag = Offset.Zero
        var dragging = false
        var longPressFired = false
        var remaining = 500L
        while (true) {
            // 与 Compose 官方 awaitSecondDown 同款：在受限挂起作用域里用 withTimeoutOrNull 等下一个事件，
            // 超时即长按。一旦开始拖动或长按已触发，就恢复普通 awaitPointerEvent，不再计时。
            val event = if (!longPressFired && !dragging) {
                withTimeoutOrNull(remaining) { awaitPointerEvent() }
            } else {
                awaitPointerEvent()
            }
            if (event == null) {
                if (!longPressFired && !dragging) {
                    longPressFired = true
                    onLongPress()
                }
                continue
            }
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) break
            if (!longPressFired && !dragging) {
                remaining = (down.uptimeMillis + 500L - change.uptimeMillis).coerceAtLeast(0L)
            }
            val delta = change.position - last
            last = change.position
            totalDrag += delta
            if (!dragging && totalDrag.getDistance() > viewConfiguration.touchSlop) {
                dragging = true
                remaining = 0L
            }
            // 起手落在模型上的事件全部消费：LazyColumn 只有在页面空白处起手才滚动
            event.changes.forEach { it.consume() }
            if (dragging) onDrag(delta.x, delta.y)
        }
    }
}

@Suppress("DEPRECATION")
@SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
@Composable
private fun TownMinecraftSkinCard(
    settings: TownSkinSettings,
    onPickSkinImage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var webViewReady by remember { mutableStateOf(false) }
    var skinLoaded by remember { mutableStateOf(false) }

    LaunchedEffect(webViewReady, settings) {
        if (webViewReady) webViewRef?.let { injectTownSkin(it, context, settings) }
    }

    // 骨架兜底：页面完成 1.5s 还没等到 onSkinLoaded（JS 异常 / 解码失败）就直接放行，
    // 不能因为一张坏图把骨架永久挂在首页上。
    LaunchedEffect(webViewReady) {
        if (!webViewReady) return@LaunchedEffect
        delay(1500)
        skinLoaded = true
    }

    // 模型出场：0.55 → 1 的快速非线性弹簧（dampingRatio 0.32 会明显过冲再收缩回 1），
    // 观感是「从小一下子放大、弹过头再回正」，不是线性匀速放大。
    val modelScale = remember { Animatable(0.55f) }
    LaunchedEffect(skinLoaded) {
        if (!skinLoaded) return@LaunchedEffect
        modelScale.snapTo(0.55f)
        modelScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.32f, stiffness = 900f),
        )
    }
    val modelAlpha by animateFloatAsState(
        targetValue = if (skinLoaded) 1f else 0f,
        animationSpec = tween(durationMillis = 140),
        label = "townSkinAlpha",
    )

    // ⚠️ 销毁必须延后，不能在 onDispose 里同步 destroy()（2026-12-13 平板竖屏切页签闪退的根因）：
    // 四个页签共用同一条 LazyColumn，切到「交易 / 手册 / 更多」时本 item 离开组合，
    // onDispose 与「移除节点」发生在同一帧 —— RenderThread 此刻还持着这个 WebView 的
    // 绘制 functor（WebViewFunctor::drawVk），对已销毁的 functor 取内容直接 SIGTRAP，
    // 墓碑 tombstone_19/20 的崩溃栈逐帧一致，全部停在 libwebviewchromium 的 drawVk。
    // 现改为：先让它退出绘制、停掉加载并从视图树摘除，再延后几帧销毁，让在途的那一帧先画完。
    // 不用 LAYER_TYPE_SOFTWARE 规避：软件层下 WebGL 不可用，皮肤模型会永远出不来。
    DisposableEffect(Unit) {
        onDispose {
            val webView = webViewRef
            webViewRef = null
            if (webView != null) {
                // 先退出绘制：后续帧不再请求这个 functor，避免在途帧之外又起新的绘制
                webView.visibility = android.view.View.INVISIBLE
                webView.stopLoading()
                webView.onPause()
                (webView.parent as? ViewGroup)?.removeView(webView)
                // 等在途帧排空：Choreographer 逐帧计数，两帧后 RenderThread 必然已放手机会。
                pendingDestroy.add(webView)
                scheduleSkinWebViewDestroy()
            }
        }
    }

    // 不套 Card：WebView / HTML / canvas 三层透明，模型直接浮在页面背景上，也不放提示文案
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(260.dp)
            .townSkinGestures(
                onDrag = { dx, dy ->
                    webViewRef?.evaluateJavascript("window.rotateTownSkin($dx,$dy)", null)
                },
                onLongPress = onPickSkinImage,
            )
    ) {
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                    // 注意：这里不能关硬件加速。皮肤模型靠 WebGL 渲染，软件层下 WebGL 不可用，
                    // onSkinLoaded 永不回调，骨架会常驻。竖屏切页签闪退由下方「延后销毁」处理。
                    isHorizontalScrollBarEnabled = false
                    isVerticalScrollBarEnabled = false
                    overScrollMode = View.OVER_SCROLL_NEVER
                    isNestedScrollingEnabled = false
                    this.settings.apply {
                        javaScriptEnabled = true
                        allowFileAccess = true
                        allowFileAccessFromFileURLs = true
                        domStorageEnabled = false
                        setSupportZoom(false)
                        builtInZoomControls = false
                        displayZoomControls = false
                    }
                    webChromeClient = object : WebChromeClient() {
                        override fun onConsoleMessage(message: ConsoleMessage): Boolean {
                            Log.d("TownSkin", "console: ${message.message()} @${message.lineNumber()}")
                            return true
                        }
                    }
                    // onReady 是 JS 侧 viewer 建好的信号；onPageFinished 再兜一次，
                    // 避免页面脚本报错时 onReady 永远不来、注入一次都不做。
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            webViewReady = true
                        }
                    }
                    addJavascriptInterface(
                        TownSkinJsBridge(
                            onReady = { webViewReady = true },
                            onSkinLoaded = { skinLoaded = true },
                        ),
                        "Android",
                    )
                    loadUrl("file:///android_asset/town_skin_viewer.html")
                }.also { webViewRef = it }
            },
            modifier = Modifier
                .fillMaxSize()
                // 皮肤真正画出来之前 alpha=0（骨架盖在上面），出来后做一次带过冲的放大回弹
                .graphicsLayer {
                    scaleX = modelScale.value
                    scaleY = modelScale.value
                    alpha = modelAlpha
                },
        )
        if (!skinLoaded) {
            TownSkinSkeleton(modifier = Modifier.fillMaxSize())
        }
    }
}

/**
 * 人物模型占位骨架：用头/躯干/手臂/腿的圆角块拼一个人形剪影，走首页同一条 shimmer。
 * 模型纹理画好后整块被 WebView 的弹簧放大盖住，不会出现「先白后跳」。
 */
@Composable
private fun TownSkinSkeleton(modifier: Modifier = Modifier) {
    val shimmer = rememberShimmerState()
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .shimmerEffect(shimmer)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier
                        .width(22.dp)
                        .height(96.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .shimmerEffect(shimmer)
                )
                Box(
                    modifier = Modifier
                        .width(76.dp)
                        .height(110.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .shimmerEffect(shimmer)
                )
                Box(
                    modifier = Modifier
                        .width(22.dp)
                        .height(96.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .shimmerEffect(shimmer)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .width(32.dp)
                        .height(70.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .shimmerEffect(shimmer)
                )
                Box(
                    modifier = Modifier
                        .width(32.dp)
                        .height(70.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .shimmerEffect(shimmer)
                )
            }
        }
    }
}

/**
 * 皮肤设置的下拉行（2026-11-13 用户口径「全部换成 miuix 下拉菜单式，不要弹窗式，
 * 参考设置-音频 的歌曲下载命名」）。
 *
 * 2026-11-30 用户「小镇助手页的皮肤模型设置里面的三个下拉菜单还没换成 miuix 新的样式，
 * 请更换」：原来用的是 BasicComponent 触发行 + CascadingListPopup（旧版级联浮层）。
 * 现在直接复用设置-音频页那颗 **miuix 官方** `GlassDropdownPreference`
 * （玻璃下拉胶囊 + 锚点形变 + 页面背板采样），与全站最新设置项完全同一套。
 */
@Composable
private fun TownSkinDropdownRow(
    title: String,
    currentLabel: String,
    options: List<Pair<String, String>>,
    current: String,
    onSelected: (String) -> Unit,
) {
    val labels = remember(options) { options.map { it.second } }
    val selectedIndex = remember(options, current) {
        options.indexOfFirst { it.first == current }.coerceAtLeast(0)
    }
    MgGlassDropdownPreference(
        title = title,
        // 副标题显示当前值，让「现在选的是哪个」一眼可见（与设置页其它下拉同口径）
        summary = currentLabel,
        items = labels,
        selectedIndex = selectedIndex,
        onSelectedIndexChange = { index ->
            options.getOrNull(index)?.let { (key, _) -> onSelected(key) }
        },
        // 页面背板由 MgListPage 经 LocalSecondaryPageBackdrop 透出；
        // 未开模糊时为 null，miuix 会回落不透明填充。
        backdrop = LocalSecondaryPageBackdrop.current,
    )
}
