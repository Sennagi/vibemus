package com.sennagiapp.mgaide.ui.tools

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.MGAideApplication
import com.sennagiapp.mgaide.ui.components.MgListPage
import com.sennagiapp.mgaide.ui.components.bounceOverscroll
import com.sennagiapp.mgaide.ui.components.sheetTitleBarInset
import com.sennagiapp.mgaide.ui.home.TemplateActionSheet
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.RadioButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons

import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicReference
import com.sennagiapp.mgaide.data.network.AppHttp

/** 音效选项：id = 素材页音频的音源 URL；jsonIndex = 素材 JSON 的 index */
private data class SoundOption(
    val id: String,
    val title: String,
    val summary: String,
    val jsonIndex: Int? = null
)

/** 弹窗试听播放器持有者：MediaPlayer 在 IO 线程创建，经原子引用统一启停 */
private class PreviewPlayer {
    val ref = AtomicReference<MediaPlayer?>(null)

    fun stop() {
        ref.getAndSet(null)?.runCatching {
            stop()
            release()
        }
    }
}

/**
 * 两个分项的显示名。分项键保留中文（[items] 只作位置取用），渲染时经这里现取译文。
 */
private fun ringtoneLabel(key: String): String = when (key) {
    "充电提示音" -> tr("充电提示音", ja = "充電音", en = "Charging sound", hk = "充電提示音")
    "断电提示音" -> tr("断电提示音", ja = "電源切断音", en = "Unplug sound", hk = "斷電提示音")
    else -> key
}

@Composable
internal fun DeviceRingtoneScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val httpClient = remember { AppHttp.client }
    val musicViewModel = remember {
        (context.applicationContext as MGAideApplication).sharedMusicViewModel
    }
    // 音源 = 素材页同一份云端 JSON（getMaterialList），与素材页列表一致
    val materialList by musicViewModel.materialList.collectAsState()

    // 两个分项的标题。内置 CDN 音频已删除（2026-12-02 用户口径「现在没有内置音效的说法」），
    // 所以这里只剩标题，不再需要文件名 / 内置 URL。
    // 这里保留中文原值：下方 items[0] / items[1] 只作位置取用，文案在渲染处经
    // ringtoneLabel() 现取，切语言才会跟着变。
    val items = remember { listOf("充电提示音", "断电提示音") }

    var enabled by remember { mutableStateOf(DeviceRingtoneStore.getEnabled(context)) }
    var chargeEnabled by remember { mutableStateOf(DeviceRingtoneStore.getChargeEnabled(context)) }
    var unplugEnabled by remember { mutableStateOf(DeviceRingtoneStore.getUnplugEnabled(context)) }
    var chargeDownloading by remember { mutableStateOf(false) }
    var unplugDownloading by remember { mutableStateOf(false) }

    // 音效选择：null / 空 = 未选择（此时不播任何声音）；非空 = 素材音频 URL
    var chargeSound by remember { mutableStateOf(DeviceRingtoneStore.getChargeSound(context)) }
    var unplugSound by remember { mutableStateOf(DeviceRingtoneStore.getUnplugSound(context)) }
    var showChargeSheet by remember { mutableStateOf(false) }
    var showUnplugSheet by remember { mutableStateOf(false) }

    // 弹窗内临时选择（点条目只改它 + 试听；点右上角勾勾才落盘，下滑/关闭不保存）
    var chargeTentative by remember { mutableStateOf<String?>(null) }
    var unplugTentative by remember { mutableStateOf<String?>(null) }
    val chargePreview = remember { PreviewPlayer() }
    val unplugPreview = remember { PreviewPlayer() }
    var chargePreviewingId by remember { mutableStateOf<String?>(null) }
    var unplugPreviewingId by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            chargePreview.stop()
            unplugPreview.stop()
        }
    }

    fun startPreview(isCharge: Boolean, option: SoundOption) {
        val preview = if (isCharge) chargePreview else unplugPreview
        fun setId(id: String?) {
            if (isCharge) chargePreviewingId = id else unplugPreviewingId = id
        }
        preview.stop()
        setId(option.id)
        // 现在所有可选项均来自云端 JSON（素材 URL 即 id），直接播其自身 URL
        val url = option.id
        scope.launch(Dispatchers.IO) {
            val mp = MediaPlayer()
            try {
                mp.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                mp.setDataSource(url)
                mp.setOnCompletionListener {
                    preview.ref.compareAndSet(mp, null)
                    scope.launch { setId(null) }
                }
                preview.ref.set(mp)
                mp.prepare()
                mp.start()
            } catch (e: Exception) {
                runCatching { mp.release() }
                preview.ref.compareAndSet(mp, null)
                scope.launch {
                    setId(null)
                    Toast.makeText(context, tr("试听失败", ja = "試聴に失敗しました", en = "Preview failed", hk = "試聽失敗"), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // 各弹窗自己的专属列表：充电弹窗收 tips 含「充电」的条目、断电弹窗收含「断电」的，
    // title 带「推荐」的稳定分区排最前（组内保持 JSON 顺序）；序号直接用 JSON 的 index。
    // 其余素材为「剩余音效」列表（去掉本弹窗已入专属的条目，避免重复）。
    fun ringtoneFeaturedFor(keyword: String): List<SoundOption> {
        val list = materialList.mapNotNull { mi ->
            val url = mi.url?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val tips = mi.tips?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            if (!tips.contains(keyword)) return@mapNotNull null
            SoundOption(
                id = url,
                title = mi.title?.takeIf { it.isNotBlank() } ?: tr("未命名音频", ja = "名称未設定の音声", en = "Untitled audio", hk = "未命名音訊"),
                summary = tips,
                jsonIndex = mi.index
            )
        }
        return list.filter { it.title.contains("推荐") } + list.filterNot { it.title.contains("推荐") }
    }

    fun ringtoneRestFor(featured: List<SoundOption>): List<SoundOption> {
        val featuredUrls = featured.map { it.id }.toSet()
        return materialList.mapNotNull { mi ->
            val url = mi.url?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            if (url in featuredUrls) return@mapNotNull null
            SoundOption(
                id = url,
                title = mi.title?.takeIf { it.isNotBlank() } ?: tr("未命名音频", ja = "名称未設定の音声", en = "Untitled audio", hk = "未命名音訊"),
                summary = mi.artist?.takeIf { it.isNotBlank() } ?: tr("素材音频", ja = "素材音声", en = "Material audio", hk = "素材音訊"),
                jsonIndex = mi.index
            )
        }
    }

    val ringtoneFeaturedCharge = remember(materialList) { ringtoneFeaturedFor("充电") }
    val ringtoneFeaturedUnplug = remember(materialList) { ringtoneFeaturedFor("断电") }

    // 音效候选：专属列表（顶上）+ 剩余素材（url 为音源），全部来自云端 JSON，不再内置预置音效
    val chargeOptions = remember(ringtoneFeaturedCharge) {
        ringtoneFeaturedCharge + ringtoneRestFor(ringtoneFeaturedCharge)
    }
    val unplugOptions = remember(ringtoneFeaturedUnplug) {
        ringtoneFeaturedUnplug + ringtoneRestFor(ringtoneFeaturedUnplug)
    }
    // 2026-12-02 用户口径「未选择时就显示未选择就行了，现在没有内置音效的说法」：
    // 找不到选中项（含从未选过）一律显示「未选择」，不再回落成「内置音效」。
    fun chargeSoundTitle(): String =
        chargeOptions.firstOrNull { it.id == (chargeSound ?: "") }?.title ?: tr("未选择", ja = "未選択", en = "Not selected", hk = "未選擇")
    fun unplugSoundTitle(): String =
        unplugOptions.firstOrNull { it.id == (unplugSound ?: "") }?.title ?: tr("未选择", ja = "未選択", en = "Not selected", hk = "未選擇")

    suspend fun downloadTo(file: File, url: String): Boolean = withContext(Dispatchers.IO) {
        try {
            file.parentFile?.mkdirs()
            val tmp = File(file.parentFile, "${file.name}.tmp")
            val request = Request.Builder().url(url).build()
            httpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext false
                val body = resp.body ?: return@withContext false
                FileOutputStream(tmp).use { out ->
                    body.byteStream().use { input -> input.copyTo(out) }
                }
            }
            if (tmp.length() <= 0L) {
                tmp.delete()
                return@withContext false
            }
            if (file.exists()) file.delete()
            tmp.renameTo(file)
        } catch (_: Throwable) {
            return@withContext false
        }
        true
    }

    /**
     * 预取**用户在弹窗里亲手选中**的那个自定义音效（2026-12-02）。
     *
     * 缓存文件名必须与 [com.sennagiapp.mgaide.service.DeviceRingtoneService] 里
     * `custom_${Integer.toHexString(customUrl.hashCode())}` 完全一致 —— 否则前台服务
     * 到点播放时找不到文件，还会自己重新下一遍，这次预取就白费了。
     *
     * 下载失败**不关开关**：开关的语义是「启用提示音」，一次网络失败不该把用户的启用状态
     * 改掉（旧实现在这里会把开关关掉）；素材确实没下到时，服务侧到点会再试一次。
     */
    fun prefetchCustomSoundAsync(isCharge: Boolean, url: String) {
        val target = File(
            DeviceRingtoneStore.ringtoneDir(context),
            "custom_${Integer.toHexString(url.hashCode())}"
        )
        if (target.exists() && target.length() > 0L) return
        if (isCharge) {
            if (chargeDownloading) return
            chargeDownloading = true
        } else {
            if (unplugDownloading) return
            unplugDownloading = true
        }
        scope.launch {
            val ok = downloadTo(target, url)
            if (isCharge) chargeDownloading = false else unplugDownloading = false
            Toast.makeText(
            context,
            if (ok) tr("已下载", ja = "ダウンロード済み", en = "Downloaded", hk = "已下載")
            else tr("下载失败", ja = "ダウンロード失敗", en = "Download failed", hk = "下載失敗"),
            Toast.LENGTH_SHORT
        ).show()
        }
    }

    // 2026-12-02 用户要求「打开开关时不要下载音频素材，要用户自己选择才下载」：
    // 原先的两个 LaunchedEffect 在「总开关 + 分项开关都开、且还没选过音效」时
    // 就直接下载 featured 第一项。用户只是打开开关，流量就没了，现在已删掉。
    // 只有用户在弹窗里亲手选中某个音效、点勾保存时才下载。

    MgListPage(
        title = tr("响铃音效", ja = "着信音", en = "Ringtone", hk = "鈴聲音效"),
        onBack = onBack
    ) {
        item {
            Card(
                cornerRadius = 20.dp,
                insideMargin = PaddingValues(0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                SwitchPreference(
                    checked = enabled,
                    onCheckedChange = { next ->
                        enabled = next
                        DeviceRingtoneStore.setEnabled(context, next)
                    },
                    title = tr("启用响铃音效", ja = "着信音を有効化", en = "Enable ringtone", hk = "啟用鈴聲音效"),
                    summary = if (enabled) tr("已开启", ja = "オン", en = "On", hk = "已開啟")
                    else tr("已关闭", ja = "オフ", en = "Off", hk = "已關閉")
                )
            }
        }

        item {
            // 2026-12-02：不再有「内置音效」兜底。摘要只表达两件事 ——
            // 正在下 / 未选择。选中项的标题由下面的「音效选择」行表达。
            val subtitle = when {
                chargeDownloading -> tr("下载中...", ja = "ダウンロード中...", en = "Downloading...", hk = "下載中...")
                chargeSound != null -> tr("已选择自定义音效", ja = "カスタム音效を選択済み", en = "Custom sound selected", hk = "已選擇自訂音效")
                else -> tr("未选择", ja = "未選択", en = "Not selected", hk = "未選擇")
            }
            Card(
                cornerRadius = 20.dp,
                insideMargin = PaddingValues(0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column {
                    SwitchPreference(
                        checked = enabled && chargeEnabled,
                        onCheckedChange = { next ->
                            if (!enabled) {
                                Toast.makeText(context, tr("请先开启响铃音效", ja = "先に着信音を有効にしてください", en = "Enable ringtone first", hk = "請先開啟鈴聲音效"), Toast.LENGTH_SHORT).show()
                                return@SwitchPreference
                            }
                            chargeEnabled = next
                            DeviceRingtoneStore.setChargeEnabled(context, next)
                            // 开关只负责「启用」，不替用户拉素材。
                            // 下载只由「音效选择」弹窗里保存具体音效时触发。
                        },
                        title = ringtoneLabel(items[0]),
                        summary = subtitle
                    )
                    ArrowPreference(
                        title = tr("音效选择", ja = "音效を選択", en = "Choose sound", hk = "音效選擇"),
                        summary = chargeSoundTitle(),
                        onClick = {
                            if (enabled) {
                                chargeTentative = chargeSound
                                showChargeSheet = true
                            } else {
                                Toast.makeText(context, tr("请先开启响铃音效", ja = "先に着信音を有効にしてください", en = "Enable ringtone first", hk = "請先開啟鈴聲音效"), Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                }
            }
        }

        item {
            // 同充电项：无内置兜底，摘要只表达「下载中 / 已选 / 未选择」。
            val subtitle = when {
                unplugDownloading -> tr("下载中...", ja = "ダウンロード中...", en = "Downloading...", hk = "下載中...")
                unplugSound != null -> tr("已选择自定义音效", ja = "カスタム音效を選択済み", en = "Custom sound selected", hk = "已選擇自訂音效")
                else -> tr("未选择", ja = "未選択", en = "Not selected", hk = "未選擇")
            }
            Card(
                cornerRadius = 20.dp,
                insideMargin = PaddingValues(0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column {
                    SwitchPreference(
                        checked = enabled && unplugEnabled,
                        onCheckedChange = { next ->
                            if (!enabled) {
                                Toast.makeText(context, tr("请先开启响铃音效", ja = "先に着信音を有効にしてください", en = "Enable ringtone first", hk = "請先開啟鈴聲音效"), Toast.LENGTH_SHORT).show()
                                return@SwitchPreference
                            }
                            unplugEnabled = next
                            DeviceRingtoneStore.setUnplugEnabled(context, next)
                            // 同充电项：开关不自动下载素材。
                        },
                        title = ringtoneLabel(items[1]),
                        summary = subtitle
                    )
                    ArrowPreference(
                        title = tr("音效选择", ja = "音效を選択", en = "Choose sound", hk = "音效選擇"),
                        summary = unplugSoundTitle(),
                        onClick = {
                            if (enabled) {
                                unplugTentative = unplugSound
                                showUnplugSheet = true
                            } else {
                                Toast.makeText(context, tr("请先开启响铃音效", ja = "先に着信音を有効にしてください", en = "Enable ringtone first", hk = "請先開啟鈴聲音效"), Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                }
            }
        }
    }

    if (showChargeSheet) {
        SoundPickSheet(
            title = tr("选择充电提示音", ja = "充電音を選択", en = "Choose charging sound", hk = "選擇充電提示音"),
            options = chargeOptions,
            featured = ringtoneFeaturedCharge,
            featuredLabel = tr("充电提示音", ja = "充電音", en = "Charging sound", hk = "充電提示音"),
            selectedId = chargeTentative ?: "",
            previewingId = chargePreviewingId,
            onOptionClick = { option ->
                chargeTentative = option.id
                startPreview(isCharge = true, option = option)
            },
            onSave = {
                chargeSound = chargeTentative
                DeviceRingtoneStore.setChargeSound(context, chargeSound)
                chargePreview.stop()
                chargePreviewingId = null
                showChargeSheet = false
                // 用户亲手选中音效后才下载并缓存（清空选择则不下载）。
                chargeSound?.takeIf { it.isNotBlank() }?.let { prefetchCustomSoundAsync(true, it) }
            },
            onDismiss = {
                chargePreview.stop()
                chargePreviewingId = null
                showChargeSheet = false
            }
        )
    }

    if (showUnplugSheet) {
        SoundPickSheet(
            title = tr("选择断电提示音", ja = "電源切断音を選択", en = "Choose unplug sound", hk = "選擇斷電提示音"),
            options = unplugOptions,
            featured = ringtoneFeaturedUnplug,
            featuredLabel = tr("断电提示音", ja = "電源切断音", en = "Unplug sound", hk = "斷電提示音"),
            selectedId = unplugTentative ?: "",
            previewingId = unplugPreviewingId,
            onOptionClick = { option ->
                unplugTentative = option.id
                startPreview(isCharge = false, option = option)
            },
            onSave = {
                unplugSound = unplugTentative
                DeviceRingtoneStore.setUnplugSound(context, unplugSound)
                unplugPreview.stop()
                unplugPreviewingId = null
                showUnplugSheet = false
                // 同充电弹窗：选中后下载缓存。
                unplugSound?.takeIf { it.isNotBlank() }?.let { prefetchCustomSoundAsync(false, it) }
            },
            onDismiss = {
                unplugPreview.stop()
                unplugPreviewingId = null
                showUnplugSheet = false
            }
        )
    }
}

/**
 * 音效选择底部弹窗（与「选择绑定」同款列表）：点条目=试听+临时选择（不收起、不落盘），
 * 右上角 miuix 勾勾=保存选择并关闭；下滑与左上角关闭均不保存。试听中该行单选圈左侧
 * 显示动态音谱动画，行内标题自动避让右侧组件。
 * [featured] 非空时置顶展示专属融合卡（[featuredLabel] 为分组标题），其下「剩余音效」卡
 * 只列出未在专属区出现过的素材（避免同一音效重复）；所有可选项均来自云端 JSON，
 * 行首序号直接用素材 JSON 的 index。
 */
@Composable
private fun SoundPickSheet(
    title: String,
    options: List<SoundOption>,
    featured: List<SoundOption> = emptyList(),
    featuredLabel: String = "",
    selectedId: String,
    previewingId: String?,
    onOptionClick: (SoundOption) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    // 平板判定与共享层（MgaideBlurBottomSheet）同口径 smallestScreenWidthDp，
    // 用 screenWidthDp 的话手机横屏会被误判成平板、底距从「状态栏 + 5 + 24dp」掉到 24dp。
    val isTablet = LocalConfiguration.current.smallestScreenWidthDp >= 600
    TemplateActionSheet(
        title = title,
        leftIcon = MgaideIcons.Close,
        rightIcon = MgaideIcons.Ok,
        showRightButton = true,
        onDismissRequest = onDismiss,
        onLeftClick = onDismiss,
        onRightClick = onSave,
        bottomPadding = 0.dp
    ) {
        val hasFeatured = featured.isNotEmpty()
        // 「剩余音效」只显示未在上方专属区出现过的条目，避免同一音效重复列出
        val restOptions = if (hasFeatured) options.filter { it !in featured } else options
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .bounceOverscroll()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                // 2026-12-02 用户要求「两个弹窗列表的初始顶距和底距都没有，参考 WebDAV 弹窗补上」：
                // NexioUI 的标题栏是浮在内容之上的覆盖层，不参与内容布局，顶距必须内容自己给。
                // 原来写死 top = 8.dp（叠上外壳 contentTopSpacing 8dp 也才 16dp），首项仍被
                // 标题栏压住 —— 与「设置 → WebDAV / 局域网同步」弹窗同一处境。
                // 那边（WebDavLanSync.kt SyncMethodSheet）的口径是 sheetTitleBarInset + 底 24dp，
                // 这里照抄：手机 58dp / 平板 56dp，随设备自适应。
                //
                // 底距还要多补一段（用户随后反馈「列表底距还是不对，显示不全」）：
                // NexioUI 把整张弹窗向下偏移了「状态栏高度 + 5dp」，写死的 24dp 正好落进
                // 这段偏移里、被推出屏幕 —— 最后一项的底边就贴在手势条外面。
                // 与 WebDAV 弹窗确认按钮的补偿公式完全相同（WebDavLanSync.kt:1536）：
                // 手机 = 状态栏 + 5dp + 24dp；平板走居中悬浮卡片、没有这段偏移，只留 24dp。
                contentPadding = PaddingValues(
                    top = sheetTitleBarInset,
                    bottom = if (isTablet) {
                        24.dp
                    } else {
                        WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 5.dp + 24.dp
                    },
                )
            ) {
                if (hasFeatured) {
                    item(key = "featured-section") {
                        Column {
                            SoundSectionLabel(featuredLabel)
                            SoundOptionCard(
                                options = featured,
                                selectedId = selectedId,
                                previewingId = previewingId,
                                onOptionClick = onOptionClick
                            )
                        }
                    }
                }
                item(key = "rest-section") {
                    Column {
                        if (hasFeatured) SoundSectionLabel(tr("剩余音效", ja = "その他の音效", en = "More sounds", hk = "剩餘音效"), topPadding = 20.dp)
                        SoundOptionCard(
                            options = restOptions,
                            selectedId = selectedId,
                            previewingId = previewingId,
                            onOptionClick = onOptionClick
                        )
                    }
                }
            }
        }
    }
}

/** 分组小标题 */
@Composable
private fun SoundSectionLabel(text: String, topPadding: Dp = 4.dp) {
    Text(
        text = text,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        color = MiuixTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp, top = topPadding, bottom = 8.dp)
    )
}

/** 融合分组卡：多行拼成一张 miuix 卡片（首行上圆角、末行下圆角），序号用素材 JSON 的 index */
@Composable
private fun SoundOptionCard(
    options: List<SoundOption>,
    selectedId: String,
    previewingId: String?,
    onOptionClick: (SoundOption) -> Unit
) {
    Column {
        options.forEachIndexed { index, option ->
            val isSelected = option.id == selectedId
            val rowShape = when {
                options.size == 1 -> RoundedCornerShape(20.dp)
                index == 0 -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                index == options.lastIndex -> RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)
                else -> RoundedCornerShape(0.dp)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(rowShape)
                    .background(MiuixTheme.colorScheme.surfaceContainer, rowShape)
            ) {
                BasicComponent(
                    title = option.title,
                    summary = option.summary,
                    startAction = {
                        // 序号 = 素材 JSON 的 index；内置选项（无 index）不显示序号
                        if (option.jsonIndex != null) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(MiuixTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${option.jsonIndex}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MiuixTheme.colorScheme.onSurface
                                )
                            }
                        }
                    },
                    endActions = {
                        // 试听中的行：单选圈左侧显示动态音谱（标题列 weight 避让）
                        if (option.id == previewingId) {
                            SoundWaveIndicator(playing = true)
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        RadioButton(
                            selected = isSelected,
                            onClick = { onOptionClick(option) }
                        )
                    },
                    onClick = { onOptionClick(option) }
                )
            }
        }
    }
}

/** 试听中的动态音谱：四根柱子错相位往复起伏，停止时静止矮柱 */
@Composable
private fun SoundWaveIndicator(
    playing: Boolean,
    modifier: Modifier = Modifier,
    color: Color = MiuixTheme.colorScheme.primary
) {
    val transition = rememberInfiniteTransition(label = "soundWave")
    val phaseDelays = listOf(0, 110, 220, 60)
    val animated = phaseDelays.map { delay ->
        transition.animateFloat(
            initialValue = 0.3f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 360, delayMillis = delay, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "soundWaveBar$delay"
        )
    }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        animated.forEachIndexed { index, anim ->
            val barScale = if (playing) anim.value else 0.3f
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(14.dp)
                    .graphicsLayer { scaleY = barScale }
                    .background(color, RoundedCornerShape(2.dp))
            )
        }
    }
}
