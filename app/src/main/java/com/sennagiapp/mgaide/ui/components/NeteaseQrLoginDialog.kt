package com.sennagiapp.mgaide.ui.components

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.sennagiapp.mgaide.data.netease.NeteaseAuth
import com.sennagiapp.mgaide.data.netease.NeteaseClient
import com.sennagiapp.mgaide.data.netease.NeteaseSession
import com.sennagiapp.mgaide.ui.mine.generateQrBitmap
import com.sennagiapp.mgaide.ui.i18n.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 网易云音乐扫码登录弹窗（与哔哩哔哩同一形式：连底弹窗直接显示二维码，不进子页面）。
 * 容器与 WebDAV / B 站弹窗同款 [MgaideBlurBottomSheet]：小屏贴底滑入、大屏居中悬浮。
 * 标题「请使用网易云音乐扫码登录」，内容只放二维码、不带状态文案；
 * 二维码约 3 分钟失效后自动换新，点击二维码可手动刷新。
 *
 * 轮询容错与 B 站一致：同一张码连续失败 3 次才换新，否则用户手机刚确认完就被换码。
 * 登录成功后补查一次账号资料（昵称/UID/头像），写入 [NeteaseAuth] 并回调 [onLoggedIn]。
 *
 * 2026-12-03 用户「两个扫码登录进后台后会自动刷新，扫完回来是新二维码」：
 * 退后台后系统限网，pollQr 连判 3 次 Failed 就把用户正在扫的码换掉了。
 * 现在按可见性（STARTED）关掉后台期间的失败计数与 175s 配额消耗，后台照样 poll，
 * 回前台第一时间抓 Success / Expired。
 */
@Composable
fun NeteaseQrLoginDialog(
    show: Boolean,
    onLoggedIn: (NeteaseSession) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    var qrUrl by remember { mutableStateOf("") }
    var epoch by remember { mutableIntStateOf(0) }

    // 可见性按 STARTED 判：小窗/分屏只是暂停仍算可见（所以小窗挂着能登录成功），
    // 真正退后台才走到 ON_STOP。用于关掉后台期间的换码计数。
    val lifecycleOwner = LocalLifecycleOwner.current
    var visible by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> visible = true
                Lifecycle.Event.ON_STOP -> visible = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        visible = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 扫码主循环：仅弹窗打开期间运行，关闭随 LaunchedEffect 取消
    LaunchedEffect(show, epoch) {
        if (!show) return@LaunchedEffect
        while (currentCoroutineContext().isActive) {
            qrUrl = ""
            val ticket = NeteaseClient.createQr()
            if (ticket == null) {
                delay(3_000L)
                continue
            }
            qrUrl = ticket.url

            var waited = 0L
            var failures = 0
            var finished = false
            while (waited < 175_000L) {
                delay(2_000L)
                // 后台不推进 175s 配额（退后台的时间不该吃掉这张码的寿命），
                // 但照样 poll：服务端留态，回前台第一时间就能抓到 Success / Expired
                if (visible) waited += 2_000L
                when (val result = NeteaseClient.pollQr(ticket.key)) {
                    NeteaseClient.QrPoll.Waiting -> failures = 0
                    NeteaseClient.QrPoll.Scanned -> failures = 0
                    NeteaseClient.QrPoll.Expired -> break
                    is NeteaseClient.QrPoll.Success -> {
                        // 登录响应不一定带全资料，补查一次账号信息
                        val profile = NeteaseClient.fetchAccount(result.musicU)
                        val session = NeteaseSession(
                            musicU = result.musicU,
                            csrf = result.csrf,
                            uid = profile?.uid.orEmpty(),
                            nickname = profile?.nickname ?: result.nickname,
                            avatarUrl = profile?.avatarUrl ?: result.avatarUrl,
                            // 登录期服务端下发的整罐 Cookie：播放上报要连它一起发，
                            // 服务端据此把日志归属到账号与设备，只塞 MUSIC_U 会被丢弃。
                            cookies = NeteaseClient.cookieJar(),
                        )
                        NeteaseAuth.save(context, session)
                        Toast.makeText(
                            context,
                            tr(
                                "网易云音乐已登录",
                                ja = "NetEase Cloud Music にログインしました",
                                en = "Signed in to NetEase Cloud Music",
                                hk = "網易雲音樂已登入"
                            ),
                            Toast.LENGTH_SHORT
                        ).show()
                        onLoggedIn(session)
                        finished = true
                        break
                    }
                    is NeteaseClient.QrPoll.Failed -> {
                        // 退后台的限网失败不计数，否则用户扫完回来码早被换掉
                        if (visible) failures++
                        // 单次抖动（尤其扫码确认那一拍）继续轮询同一张码
                        if (failures >= 3) break
                    }
                }
            }
            if (finished) return@LaunchedEffect
            delay(1_200L)
        }
    }

    MgaideBlurBottomSheet(
        show = show,
        title = tr(
            "请使用网易云音乐扫码登录",
            ja = "NetEase Cloud Music アプリで QR を読み取ってログイン",
            en = "Scan with NetEase Cloud Music to sign in",
            hk = "請用網易雲音樂掃碼登入"
        ),
        backdrop = null,
        onDismissRequest = onDismissRequest,
        startAction = {
            IconButton(
                onClick = onDismissRequest,
            ) {
                Icon(
                    imageVector = MgaideIcons.Close,
                    contentDescription = tr("关闭", ja = "閉じる", en = "Close", hk = "關閉"),
                    tint = MiuixTheme.colorScheme.onBackground,
                    modifier = Modifier.size(24.dp),
                )
            }
        },
    ) {
        // 内容包裹与 WebDAV / B 站弹窗内容区同款：横 24dp；
        // 小屏贴底时叠导航栏避让，大屏居中悬浮离底有间距不叠
        val isTabletSheet = LocalConfiguration.current.smallestScreenWidthDp >= 600
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .then(if (isTabletSheet) Modifier else Modifier.navigationBarsPadding())
                // 标题栏顶距：内容从浮层标题栏下方开始，否则二维码首项被压住
                //（2026-11-26 用户反馈「登录二维码显示不全」）
                .mgaideSheetContentInset()
                // 2026-12-02 用户「二维码底部没有底距」：写死的 32dp 被 NexioUI 的
                // 「状态栏高度 + 5dp」下移吃掉，改走共享口径（手机 状态栏+60dp / 平板 16dp）。
                .sheetContentBottomInset(isTablet = isTabletSheet)
                .padding(top = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 720px 足够 220dp 显示；编码放后台线程，避免首帧卡顿
            val bitmap by produceState<Bitmap?>(initialValue = null, qrUrl) {
                value = if (qrUrl.isBlank()) {
                    null
                } else {
                    withContext(Dispatchers.Default) { generateQrBitmap(qrUrl, 720) }
                }
            }
            Box(
                modifier = Modifier
                    .size(220.dp)
                    // 二维码必须是白底黑码，扫描器才认得，因此这里不跟随深色主题
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .clickable { epoch++ },
                contentAlignment = Alignment.Center,
            ) {
                val bmp = bitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = tr(
                            "网易云音乐登录二维码",
                            ja = "NetEase Cloud Music ログイン用 QR コード",
                            en = "NetEase Cloud Music sign-in QR code",
                            hk = "網易雲音樂登入二維碼"
                        ),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(204.dp)
                            .padding(4.dp),
                    )
                } else {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        color = Color(0xFFC20C0C),
                        strokeWidth = 3.dp,
                    )
                }
            }
        }
    }
}
