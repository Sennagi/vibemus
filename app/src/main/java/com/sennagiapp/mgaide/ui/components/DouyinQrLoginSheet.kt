package com.sennagiapp.mgaide.ui.components

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.sennagiapp.mgaide.data.douyin.DouyinAuth
import com.sennagiapp.mgaide.ui.i18n.tr
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 抖音扫码登录弹窗（2026-12-14 用户「抖音扫码登录」）。
 *
 * 抖音 Web 没有像 B 站那样公开的二维码轮询接口，但网页版自带登录二维码：
 * 这里直接用可见 WebView 加载抖音首页，页面自己渲染二维码，用户用抖音 App 扫码即可。
 * 扫码确认后 [CookieManager] 里会出现登录态 Cookie（判据：`sessionid` 非空），
 * 把整串 Cookie 写入 [DouyinAuth]，与手动粘贴链路完全同源。
 *
 * 容器与 [BiliQrLoginDialog] 同款 [MgaideBlurBottomSheet]：小屏贴底、大屏居中。
 * 底部留「手动粘贴 Cookie」入口，网页登录失败时仍有备选。
 */
@Composable
fun DouyinQrLoginSheet(
    show: Boolean,
    onLoggedIn: () -> Unit,
    onManualPaste: () -> Unit,
    onDismissRequest: () -> Unit,
    /** true = 切换账号（先清 WebView Cookie）；false = 已登录态下打开，保留 Cookie 只补 uifid。 */
    clearCookies: Boolean = true,
) {
    val context = LocalContext.current
    // 每次打开换一个新 WebView，避免复用上一个已登录的会话
    var epoch by remember { mutableIntStateOf(0) }
    LaunchedEffect(show) { if (show) epoch++ }
    var pageLoaded by remember { mutableStateOf(false) }
    var handled by remember { mutableStateOf(false) }

    // 登录检测：页面加载完成后每 800ms 读一次 CookieManager。
    // 登录态（sessionid）和设备指纹（uifid）要**同时**到位才算完成：
    // uifid 由抖音页面脚本生成，通常比 sessionid 晚几秒；缺了它接口会报
    // "Uifid Not Found"。登录后若迟迟拿不到 uifid，刷新页面让脚本重新生成。
    var reloadCount by remember { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<android.webkit.WebView?>(null) }
    LaunchedEffect(show, epoch) {
        if (!show) return@LaunchedEffect
        pageLoaded = false
        handled = false
        var loginSeenAt = 0L
        while (!handled) {
            delay(800L)
            if (!pageLoaded) continue
            val raw = runCatching { CookieManager.getInstance().getCookie("https://www.douyin.com") }
                .getOrNull().orEmpty()
            val hasLogin = raw.split(";").any { it.trim().startsWith("sessionid=") && it.trim().length > "sessionid=".length }
            if (!hasLogin) continue
            val hasUifid = raw.split(";").any { p ->
                val t = p.trim()
                t.startsWith("uifid=", ignoreCase = true) && t.length > "uifid=".length
            }
            if (hasUifid) {
                handled = true
                DouyinAuth.save(context, raw)
                Toast.makeText(
                    context,
                    tr(
                        "抖音已登录",
                        ja = "Douyin にログインしました",
                        en = "Signed in to Douyin",
                        hk = "抖音已登入"
                    ),
                    Toast.LENGTH_SHORT
                ).show()
                onLoggedIn()
                break
            }
            // 已登录但 uifid 没来：8s 后刷新页面重试，最多 3 次
            if (loginSeenAt == 0L) loginSeenAt = System.currentTimeMillis()
            else if (System.currentTimeMillis() - loginSeenAt > 8_000L && reloadCount < 3) {
                reloadCount++
                loginSeenAt = 0L
                pageLoaded = false
                webViewRef?.reload()
            }
        }
    }

    MgaideBlurBottomSheet(
        show = show,
        title = tr(
            "请使用抖音扫码登录",
            ja = "Douyin アプリで QR を読み取ってログイン",
            en = "Scan with Douyin to sign in",
            hk = "請用抖音掃碼登入"
        ),
        backdrop = null,
        onDismissRequest = onDismissRequest,
        startAction = {
            IconButton(onClick = onDismissRequest) {
                Icon(
                    imageVector = MgaideIcons.Close,
                    contentDescription = tr("关闭", ja = "閉じる", en = "Close", hk = "關閉"),
                    tint = MiuixTheme.colorScheme.onBackground,
                    modifier = Modifier.size(24.dp),
                )
            }
        },
    ) {
        val isTabletSheet = LocalConfiguration.current.smallestScreenWidthDp >= 600
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .then(if (isTabletSheet) Modifier else Modifier.navigationBarsPadding())
                .mgaideSheetContentInset()
                .sheetContentBottomInset(isTablet = isTabletSheet)
                .padding(top = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (show) {
                    DouyinLoginWebView(
                        epoch = epoch,
                        onPageLoaded = { pageLoaded = true },
                        onWebViewReady = { webViewRef = it },
                        clearCookies = clearCookies,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(420.dp),
                    )
                }
                if (!pageLoaded) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        color = Color(0xFFFE2C55),
                        strokeWidth = 3.dp,
                    )
                }
            }
            // 抖音是 SPA，登录入口由页面 JS 渲染、选择器不固定，不自动点；
            // 页面本身可见可交互，提示用户点页面上的「登录」即可（扫码 / 验证码都可以）
            Text(
                text = tr(
                    "点击网页上的「登录」，扫码或验证码登录均可",
                    ja = "ページ上の「ログイン」から QR または認証コードでログイン",
                    en = "Tap \"Login\" on the page; QR code or SMS verification both work",
                    hk = "點擊網頁上嘅「登錄」，掃碼或驗證碼登入都得"
                ),
                fontSize = 12.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(top = 10.dp),
            )
            TextButton(
                text = tr(
                    "无法扫码？手动粘贴 Cookie",
                    ja = "QR を読み取れない場合は Cookie を手動で貼り付け",
                    en = "Can't scan? Paste Cookie manually",
                    hk = "無法掃碼？手動貼上 Cookie"
                ),
                onClick = onManualPaste,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

/** 桌面版 Chrome UA（抖音 Web 桌面版才有扫码登录弹层）。 */
internal const val DESKTOP_UA =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun DouyinLoginWebView(
    epoch: Int,
    onPageLoaded: () -> Unit,
    onWebViewReady: (WebView) -> Unit,
    clearCookies: Boolean,
    modifier: Modifier = Modifier,
) {
    var webView by remember { mutableStateOf<WebView?>(null) }
    // key(epoch)：epoch 变化时整棵 AndroidView 重新组合，factory 才会新建 WebView
    androidx.compose.runtime.key(epoch) {
        AndroidView(
            modifier = modifier,
            factory = { ctx ->
            CookieManager.getInstance().setAcceptCookie(true)
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = true
                // 必须用桌面版 UA：移动版页面只引导「下载 APP」不出二维码；
                // 桌面版首页右上角有「登录」，点开后弹层即扫码登录
                settings.userAgentString = DESKTOP_UA
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView, url: String?) {
                        onPageLoaded()
                    }
                }
                webView = this
                onWebViewReady(this)
                // 只有切换账号时才清 Cookie。已登录但缺 uifid 时打开，必须保留现有 Cookie：
                // uifid 由抖音页面脚本生成，带着登录态再访问一次页面就会补上。
                if (clearCookies) {
                    CookieManager.getInstance().removeAllCookies {
                        CookieManager.getInstance().flush()
                        loadUrl("https://www.douyin.com/")
                    }
                } else {
                    loadUrl("https://www.douyin.com/")
                }
            }
            },
            update = { },
        )
    }
    // 弹窗关闭 / 重新打开时销毁旧 WebView，释放内存并彻底清掉会话
    DisposableEffect(epoch) {
        onDispose {
            webView?.stopLoading()
            webView?.destroy()
            webView = null
        }
    }
}
