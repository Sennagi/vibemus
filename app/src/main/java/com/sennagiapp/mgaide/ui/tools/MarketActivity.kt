package com.sennagiapp.mgaide.ui.tools

import android.app.Activity
import android.app.DownloadManager
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.webkit.URLUtil
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.ChevronRight
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons


import androidx.compose.material.icons.rounded.PlayArrow
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.material3.*
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.LifecycleEventObserver
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.google.gson.Gson
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.data.model.MarketResourceItem
import com.sennagiapp.mgaide.ui.components.MgListPage
import com.sennagiapp.mgaide.ui.components.MorphActionButton
import com.sennagiapp.mgaide.ui.components.bounceOverscroll
import com.sennagiapp.mgaide.nav.LocalNavController
import com.sennagiapp.mgaide.nav.Route
import com.sennagiapp.mgaide.ui.settings.openDownloadFile
import com.sennagiapp.mgaide.ui.theme.MGAideTheme
import com.sennagiapp.mgaide.update.launchApkInstaller
import com.sennagiapp.mgaide.utils.openInExternalBrowser
import com.sennagiapp.mgaide.viewmodel.MarketViewModel
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import com.sennagiapp.mgaide.MGAideApplication
import com.sennagiapp.mgaide.ui.home.viewerThumbRect
import com.sennagiapp.mgaide.ui.home.viewerRoute
import com.sennagiapp.mgaide.ui.home.viewerThumbRectFor
import com.sennagiapp.mgaide.ui.home.openMediaViewer
import com.sennagiapp.mgaide.data.local.AppJson

@Composable
internal fun MarketScreen(onBack: () -> Unit) {
    MarketContent(onBack = onBack)
}

@Composable
fun MarketContent(
    onBack: () -> Unit,
    viewModel: MarketViewModel = viewModel()
) {
    val items by viewModel.marketItems.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val groupedItems = remember(items) { items.groupBy { it.type } }
    val orderedKeys = remember(groupedItems) {
        // Ensure "手机程序" is first if present, others follow
        val keys = groupedItems.keys.toMutableList()
        if (keys.contains("手机程序")) {
            keys.remove("手机程序")
            listOf("手机程序") + keys
        } else {
            keys.toList()
        }
    }
    val showSkeleton = isLoading && items.isEmpty()
    val skeletonAlpha by rememberInfiniteTransition(label = "market_skeleton_alpha")
        .animateFloat(
            initialValue = 0.45f,
            targetValue = 0.85f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "market_skeleton_alpha_anim"
        )

    MgListPage(title = tr("资源市场", ja = "リソース市場", en = "Market", hk = "資源市場"), onBack = onBack) {
        if (showSkeleton) {
            items(3) {
                MarketSectionSkeletonBlock(alpha = skeletonAlpha)
            }
        } else {
            items(orderedKeys) { type ->
                val sectionItems = groupedItems[type] ?: emptyList()
                MarketSectionBlock(title = type, items = sectionItems)
            }
        }
    }
}

/**
 * 市场分区名 → 显示文案。
 *
 * 分区名就是云端条目的 `type` 字段原值，同时是分组键（`groupBy { it.type }`）与
 * 「手机程序优先」「美化才显示标签」这些判断的依据，一律保持中文不动，只在渲染处转一道。
 */
private fun marketTypeLabel(type: String): String = when (type) {
    "手机程序" -> tr("手机程序", ja = "スマホアプリ", en = "Apps", hk = "手機程式")
    "美化" -> tr("美化", ja = "カスタマイズ", en = "Customization", hk = "美化")
    "表情包" -> tr("表情包", ja = "スタンプ", en = "Stickers", hk = "表情包")
    "字体" -> tr("字体", ja = "フォント", en = "Fonts", hk = "字體")
    "主题" -> tr("主题", ja = "テーマ", en = "Themes", hk = "主題")
    "壁纸" -> tr("壁纸", ja = "壁紙", en = "Wallpapers", hk = "壁紙")
    else -> type
}

@Composable
fun MarketSectionBlock(title: String, items: List<MarketResourceItem>) {
    val context = LocalContext.current
    val navController = LocalNavController.current
    val displayItems = remember(items) {
        items.sortedByDescending { it.date }.take(4)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 24.dp)
    ) {
        // Section Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = marketTypeLabel(title),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.weight(1f))
            Icon(
                imageVector = Icons.Rounded.ArrowBackIosNew,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer { scaleX = -1f }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { navController?.push(Route.MarketCategory(title = title, itemsJson = AppJson.gson.toJson(items))) }
            )
        }

        // Section Content
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            displayItems.forEach { item ->
                SmallResourceCard(
                    item = item,
                    modifier = Modifier
                        .fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun MarketSectionSkeletonBlock(alpha: Float) {
    val blockColor = MiuixTheme.colorScheme.surfaceContainer.copy(alpha = alpha)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 24.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .height(20.dp)
                    .fillMaxWidth(0.28f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(blockColor)
            )
            Spacer(modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(blockColor)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            repeat(4) {
                SmallResourceSkeletonCard(alpha = alpha)
            }
        }
    }
}

@Composable
private fun SmallResourceSkeletonCard(alpha: Float) {
    val blockColor = MiuixTheme.colorScheme.surfaceContainer.copy(alpha = alpha)
    Card(
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 16.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(blockColor)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.74f)
                        .height(16.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(blockColor)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.52f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(blockColor)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(blockColor)
            )
        }
    }
}

private fun openMarketDetail(
    context: Context,
    item: MarketResourceItem,
    navController: top.yukonga.miuix.kmp.nav.core.NavController?
) {
    if (isMaoGuaiTownGame(item)) {
        navController?.push(Route.MaoGuaiTown)
        return
    }
    if (item.type == "手机程序") {
        navController?.push(Route.MarketAppDetail(itemJson = AppJson.gson.toJson(item)))
    } else {
        navController?.push(Route.MarketResourceDetail(resourceJson = AppJson.gson.toJson(item)))
    }
}

private fun isMaoGuaiTownGame(item: MarketResourceItem): Boolean {
    val keyword = "毛怪小镇"
    return item.title.contains(keyword) ||
        item.description.contains(keyword) ||
        item.author.contains(keyword) ||
        item.tags.any { it.contains(keyword) }
}

private enum class MarketDownloadState {
    Idle,
    Downloading,
    Success,
    Failed
}

private fun normalizeHttpUrl(rawUrl: String): String? {
    val trimmed = rawUrl.trim()
    if (trimmed.isBlank()) return null
    return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else "https://$trimmed"
}

private fun enqueueMarketDownload(context: Context, url: String, title: String): Long? {
    val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager ?: return null
    runCatching {
        java.io.File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "MG Aide").mkdirs()
    }
    val request = DownloadManager.Request(Uri.parse(url))
        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        .setAllowedOverRoaming(true)
        .setAllowedOverMetered(true)
        .setTitle(title.ifBlank { URLUtil.guessFileName(url, null, null) })

    val rawFileName = URLUtil.guessFileName(url, null, null)
    val fileName = rawFileName.replace(Regex("""[\\/:*?"<>|]"""), "_").ifBlank { "download" }
    if (fileName.endsWith(".apk", ignoreCase = true)) {
        request.setMimeType("application/vnd.android.package-archive")
    }
    request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "MG Aide/$fileName")

    return runCatching { dm.enqueue(request) }.getOrNull()
}

private fun isApkDownloadUrl(rawUrl: String): Boolean {
    val url = normalizeHttpUrl(rawUrl) ?: rawUrl.trim()
    if (url.isBlank()) return false
    val fileName = URLUtil.guessFileName(url, null, null)
    return fileName.endsWith(".apk", ignoreCase = true)
}

private fun shouldAutoInstallApk(cursor: Cursor, fallbackIsApk: Boolean): Boolean {
    if (fallbackIsApk) return true
    val mediaTypeIndex = cursor.getColumnIndex(DownloadManager.COLUMN_MEDIA_TYPE)
    if (mediaTypeIndex >= 0) {
        val mediaType = runCatching { cursor.getString(mediaTypeIndex) }.getOrNull()
        if (mediaType.equals("application/vnd.android.package-archive", ignoreCase = true)) return true
    }

    val localUriIndex = cursor.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)
    if (localUriIndex >= 0) {
        val localUri = runCatching { cursor.getString(localUriIndex) }.getOrNull()
        val local = localUri?.substringBefore('?')?.substringBefore('#')
        if (!local.isNullOrBlank() && local.endsWith(".apk", ignoreCase = true)) return true
    }

    return false
}

private fun startApkInstall(context: Context, apkUri: Uri) {
    if (launchApkInstaller(context, apkUri)) return

    val needsNewTask = context !is Activity
    val baseFlags =
        Intent.FLAG_GRANT_READ_URI_PERMISSION or if (needsNewTask) Intent.FLAG_ACTIVITY_NEW_TASK else 0

    val installIntent =
        Intent(Intent.ACTION_INSTALL_PACKAGE)
            .setData(apkUri)
            .addFlags(baseFlags)

    if (runCatching { context.startActivity(installIntent) }.isSuccess) return

    val viewIntent =
        Intent(Intent.ACTION_VIEW)
            .setDataAndType(apkUri, "application/vnd.android.package-archive")
            .addFlags(baseFlags)
    runCatching { context.startActivity(viewIntent) }
}

/** 在 Downloads/MG Aide 下按文件名查找已下载文件，返回可访问的 content uri。 */
private fun findDownloadedFileUri(context: Context, fileName: String): Uri? {
    if (fileName.isBlank()) return null
    return runCatching {
        val resolver = context.contentResolver
        val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        resolver.query(
            collection,
            arrayOf(MediaStore.MediaColumns._ID),
            "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?",
            arrayOf(fileName, "%${Environment.DIRECTORY_DOWNLOADS}/MG Aide%"),
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID))
                ContentUris.withAppendedId(collection, id)
            } else null
        }
    }.getOrNull()
}

/** 按「我的下载」页的逻辑打开已下载文件：APK 优先装安装器，其余走系统查看。 */
private fun openMarketDownloadedFile(context: Context, fileName: String, isApk: Boolean) {
    val uri = findDownloadedFileUri(context, fileName)
    if (uri == null) {
        Toast.makeText(context, tr("未找到已下载的文件", ja = "ダウンロード済みファイルが見つかりません", en = "Downloaded file not found", hk = "未找到已下載的檔案"), Toast.LENGTH_SHORT).show()
        return
    }
    if (isApk) {
        startApkInstall(context, uri)
    } else {
        openDownloadFile(context, uri, null)
    }
}

@Composable
fun SmallResourceCard(
    item: MarketResourceItem,
    modifier: Modifier = Modifier
        .width(280.dp)
        .heightIn(min = 72.dp)
) {
    val context = LocalContext.current
    val navController = LocalNavController.current
    val tags = remember(item.tags) { item.tags.map { it.trim() }.filter { it.isNotEmpty() } }
    val showTags = item.type == "美化" && tags.isNotEmpty()
    Card(
        onClick = {
            openMarketDetail(context, item, navController)
        },
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 16.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = item.workicon,
                    contentDescription = null,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MiuixTheme.colorScheme.surfaceContainer),
                    contentScale = ContentScale.Crop
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = tr("作者", ja = "作者", en = "Author", hk = "作者") + " : " + item.author.ifBlank { "Unknown" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            if (showTags) {
                Spacer(modifier = Modifier.height(8.dp))
                MarketTagRow(tags = tags)
            }
        }
    }
}

@Composable
private fun MarketTagRow(tags: List<String>, modifier: Modifier = Modifier) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(tags) { tag ->
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MiuixTheme.colorScheme.surfaceContainer
            ) {
                Text(
                    text = tag,
                    style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun LargeResourceCard(item: MarketResourceItem) {
    val context = LocalContext.current
    val navController = LocalNavController.current
    Card(
        onClick = {
            openMarketDetail(context, item, navController)
        },
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 16.dp,
        modifier = Modifier
            .width(280.dp)
            .wrapContentHeight()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Preview Image
            AsyncImage(
                model = item.previewImages.firstOrNull(),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .background(MiuixTheme.colorScheme.surfaceContainer),
                contentScale = ContentScale.Fit
            )
            
            // Info
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tr("作者", ja = "作者", en = "Author", hk = "作者") + " : " + item.author.ifBlank { "Unknown" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MarketAppDetailScreen(item: MarketResourceItem, onBack: () -> Unit) {
    val context = LocalContext.current
    val navController = LocalNavController.current
    val isMaoGuaiTown = remember(item) { isMaoGuaiTownGame(item) }
    
    // Use shared MusicViewModel for multi-task download
    val musicViewModel = remember { (context.applicationContext as MGAideApplication).sharedMusicViewModel }
    val downloadTasks by musicViewModel.downloadTasks.collectAsState()
    
    // Find download task for this item
    // 注意：taskId 必须与 downloadGenericFile 中生成的 taskId 一致
    val originalExtension = remember(item.downloadUrl) {
        URLUtil.guessFileName(item.downloadUrl, null, null).substringAfterLast('.', "")
    }
    val isApk = originalExtension.equals("apk", ignoreCase = true)
    val fileName = remember(item.title, item.version, isApk, originalExtension) {
        if (isApk) {
            "${item.title}_${item.version}.apk"
        } else {
            "${item.title}.$originalExtension"
        }
    }
    val taskId = remember(item.downloadUrl, fileName) { "file_${item.downloadUrl.hashCode()}_${fileName.hashCode()}" }
    val currentTask = remember(downloadTasks, taskId) { downloadTasks.find { it.id == taskId } }
    
    // Collect task state and progress safely
    val taskState by if (currentTask != null) {
        currentTask.state.collectAsState()
    } else {
        remember { mutableStateOf<MusicViewModel.DownloadTaskState?>(null) }
    }
    val taskProgress by if (currentTask != null) {
        currentTask.progress.collectAsState()
    } else {
        remember { mutableStateOf(0f) }
    }
    
    var localDownloadState by remember(item.downloadUrl) { mutableStateOf(MarketDownloadState.Idle) }
    var localDownloadProgress by remember(item.downloadUrl) { mutableFloatStateOf(0f) }
    
    // Sync with multi-task download system
    // 手机程序安装状态（从已下载 APK 反推包名/versionCode；仅 APK 类型使用）
    var installInfo by remember(item.downloadUrl) { mutableStateOf<MarketAppInstallInfo?>(null) }
    var infoTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(item.downloadUrl, fileName, infoTick) {
        if (isApk) {
            installInfo = withContext(Dispatchers.IO) {
                detectMarketAppInstall(context, fileName)
            }
        }
    }
    var downloadedExists by remember(item.downloadUrl) { mutableStateOf(false) }
    LaunchedEffect(item.downloadUrl, fileName, infoTick) {
        downloadedExists = withContext(Dispatchers.IO) {
            findDownloadedFileUri(context, fileName) != null
        }
    }
    val downloading = currentTask != null &&
        (taskState == MusicViewModel.DownloadTaskState.Downloading || taskState == MusicViewModel.DownloadTaskState.Queued)
    val downloadedReady = !downloading &&
        (taskState == MusicViewModel.DownloadTaskState.Success || downloadedExists)
    val scope = rememberCoroutineScope()

    LaunchedEffect(taskState) {
        when (taskState) {
            MusicViewModel.DownloadTaskState.Downloading -> {
                localDownloadState = MarketDownloadState.Downloading
            }
            MusicViewModel.DownloadTaskState.Success -> {
                localDownloadState = MarketDownloadState.Success
                localDownloadProgress = 1f
                // APK 落盘后重新检测安装状态：圆圈沿变形动画涨回胶囊显示"打开"
                infoTick++
            }
            MusicViewModel.DownloadTaskState.Failed -> {
                localDownloadState = MarketDownloadState.Failed
            }
            else -> {}
        }
    }

    LaunchedEffect(taskProgress) {
        localDownloadProgress = taskProgress
    }

    MgListPage(title = item.title, onBack = onBack) {
        // Header Section
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = item.workicon,
                            contentDescription = null,
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(MiuixTheme.colorScheme.surfaceContainer),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = tr("版本", ja = "バージョン", en = "Version", hk = "版本") + " : " + item.version.ifBlank { "Unknown" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isMaoGuaiTown) {
                            Spacer(modifier = Modifier.width(8.dp))
                            DownloadButton(
                                icon = { Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null) }
                            ) {
                                navController?.push(Route.MaoGuaiTown)
                            }
                        } else if (item.jumplink.isNotBlank() || item.downloadUrl.isNotBlank()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            if (item.jumplink.isNotBlank()) {
                                DownloadButton(
                                    icon = { Icon(imageVector = MgaideIcons.Link, contentDescription = null) }
                                ) {
                                    normalizeHttpUrl(item.jumplink)?.let { url ->
                                        openInExternalBrowser(context, url)
                                    }
                                }
                            } else if (isApk) {
                                // 手机程序：检测已装版本 → 下载 / 更新 / 打开（已装则直接打开对应程序）
                                // 下载完成或从安装器返回前台时刷新安装状态
                                val lifecycleOwner = LocalLifecycleOwner.current
                                DisposableEffect(lifecycleOwner) {
                                    val observer = LifecycleEventObserver { _, event ->
                                        if (event == Lifecycle.Event.ON_RESUME) infoTick++
                                    }
                                    lifecycleOwner.lifecycle.addObserver(observer)
                                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                                }

                                val info = installInfo
                                val installedCode = info?.installedVersionCode
                                val apkCode = info?.apkVersionCode
                                val hasPackname = item.packname?.isNotBlank() == true
                                // packname 已装状态：随 infoTick（下载完成/从安装器返回前台）重新检测——
                                // 原先 remember 一次定死，下载装完也一直显示"下载"（用户反馈的 bug）
                                val packnameInstalled = remember(item.packname, infoTick) {
                                    hasPackname && runCatching {
                                        context.packageManager.getPackageInfo(item.packname!!, 0)
                                    }.getOrNull() != null
                                }
                                // 下载完成但未安装 → 「安装」（从已下载 APK 拉起安装器）；
                                // 安装成功（ON_RESUME 回来重新检测到已装）→ 「打开」；已装低版本 → 「更新」
                                val action = when {
                                    downloading -> null
                                    hasPackname && packnameInstalled -> {
                                        when {
                                            apkCode != null && installedCode != null && installedCode < apkCode -> MarketAppAction.Update
                                            else -> MarketAppAction.Open
                                        }
                                    }
                                    hasPackname && !packnameInstalled ->
                                        if (downloadedReady) MarketAppAction.Install else MarketAppAction.Download
                                    info == null -> MarketAppAction.Download
                                    installedCode == null -> MarketAppAction.Install
                                    apkCode != null && installedCode != null && installedCode < apkCode -> MarketAppAction.Update
                                    else -> MarketAppAction.Open
                                }
                                val actionLabel = when (action) {
                                    MarketAppAction.Update -> tr("更新", ja = "更新", en = "Update", hk = "更新")
                                    MarketAppAction.Open -> tr("打开", ja = "開く", en = "Open", hk = "開啟")
                                    MarketAppAction.Install -> tr("安装", ja = "インストール", en = "Install", hk = "安裝")
                                    else -> tr("下载", ja = "ダウンロード", en = "Download", hk = "下載")
                                }

                                MorphActionButton(
                                    label = actionLabel,
                                    downloading = downloading,
                                    progress = localDownloadProgress,
                                    onCancelDownload = { musicViewModel.cancelDownloadTask(taskId) },
                                    onClick = {
                                        when (action) {
                                            MarketAppAction.Open -> {
                                                // 已安装：优先用 packname 启动对应程序，而非安装包
                                                if (hasPackname) {
                                                    val launchIntent = context.packageManager
                                                        .getLaunchIntentForPackage(item.packname)
                                                    if (launchIntent != null) {
                                                        context.startActivity(launchIntent)
                                                    } else {
                                                        Toast.makeText(context, tr("未找到对应的应用程序", ja = "対応するアプリが見つかりません", en = "App not found", hk = "未找到對應的應用程式"), Toast.LENGTH_SHORT).show()
                                                    }
                                                } else {
                                                    // 无 packname：从已下载 APK 检测包名后打开
                                                    scope.launch {
                                                        val fresh = withContext(Dispatchers.IO) {
                                                            detectMarketAppInstall(context, fileName)
                                                        }
                                                        withContext(Dispatchers.Main) {
                                                            val intent = fresh?.packageName?.let {
                                                                context.packageManager.getLaunchIntentForPackage(it)
                                                            }
                                                            if (intent != null) {
                                                                context.startActivity(intent)
                                                            } else {
                                                                openMarketDownloadedFile(context, fileName, true)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            MarketAppAction.Install -> {
                                                // 已下载未安装：直接从已下载的 APK 拉起安装器
                                                scope.launch {
                                                    val uri = withContext(Dispatchers.IO) {
                                                        findDownloadedFileUri(context, fileName)
                                                    }
                                                    withContext(Dispatchers.Main) {
                                                        if (uri != null) {
                                                            startApkInstall(context, uri)
                                                        } else {
                                                            openMarketDownloadedFile(context, fileName, true)
                                                        }
                                                    }
                                                }
                                            }
                                            else -> {
                                                // 下载 / 更新：重新拉取市场包
                                                val url = normalizeHttpUrl(item.downloadUrl)
                                                    ?: return@MorphActionButton
                                                musicViewModel.downloadGenericFile(
                                                    context,
                                                    url,
                                                    fileName,
                                                    "application/vnd.android.package-archive"
                                                ) {}
                                            }
                                        }
                                    }
                                )
                            } else {
                                // 非 APK 通用文件：同一套变形按钮，下载完成变回"打开"
                                MorphActionButton(
                                    label = if (downloadedReady) tr("打开", ja = "開く", en = "Open", hk = "開啟") else tr("下载", ja = "ダウンロード", en = "Download", hk = "下載"),
                                    downloading = downloading,
                                    progress = localDownloadProgress,
                                    onCancelDownload = { musicViewModel.cancelDownloadTask(taskId) },
                                    onClick = {
                                        if (downloadedReady) {
                                            openMarketDownloadedFile(context, fileName, false)
                                        } else {
                                            val url = normalizeHttpUrl(item.downloadUrl)
                                                ?: return@MorphActionButton
                                            musicViewModel.downloadGenericFile(context, url, fileName, null) {}
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                // Introduction Section
                if (item.description.isNotBlank()) {
                    item {
                        DetailSectionHeader(tr("简介", ja = "概要", en = "About", hk = "簡介"))
                        Text(
                            text = item.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            lineHeight = 20.sp
                        )
                    }
                }

                // Preview Section
                if (item.previewImages.isNotEmpty()) {
                    item {
                        DetailSectionHeader(tr("预览图", ja = "プレビュー", en = "Preview", hk = "預覽圖"))
                        CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.bounceOverscroll(orientation = Orientation.Horizontal)
                            ) {
                                items(item.previewImages) { imageUrl ->
                                    val imageIndex = item.previewImages.indexOf(imageUrl)
                                    AsyncImage(
                                        model = imageUrl,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .height(240.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MiuixTheme.colorScheme.surfaceContainer)
                                            // 上报窗口坐标：媒体查看器入场飞行的起点
                                            .viewerThumbRect(imageUrl, cornerRadius = 12.dp)
                                            .clickable {
                                                openMediaViewer(
                                                    viewerRoute(
                                                        url = imageUrl,
                                                        urls = item.previewImages,
                                                        startIndex = imageIndex,
                                                        title = item.title,
                                                        sourceLink = item.morelink?.takeIf { it.isNotBlank() }
                                                    )
                                                )
                                            },
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            }
                        }
                    }
                }

                // More Info Section
                item {
                    DetailSectionHeader(tr("更多信息", ja = "詳細情報", en = "More info", hk = "更多資訊"))
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InfoRow(label = tr("作者", ja = "作者", en = "Author", hk = "作者"), value = item.author.ifBlank { "Unknown" })
                        InfoRow(label = tr("日期", ja = "日付", en = "Date", hk = "日期"), value = item.date.ifBlank { "Unknown" })
                        if (item.tags.isNotEmpty()) {
                             InfoRow(label = tr("标签", ja = "タグ", en = "Tags", hk = "標籤"), value = item.tags.joinToString(", "))
                        }
                        if (!item.source.isNullOrBlank()) {
                            InfoRowLink(
                                label = tr("来源", ja = "出典", en = "Source", hk = "來源"),
                                value = tr("打开链接", ja = "リンクを開く", en = "Open link", hk = "開啟連結"),
                                onClick = {
                                    normalizeHttpUrl(item.source.orEmpty())?.let { url ->
                                        openInExternalBrowser(context, url)
                                    }
                                }
                            )
                        }
                        if (!item.morelink.isNullOrBlank()) {
                            InfoRowLink(
                                label = tr("更多内容", ja = "もっと見る", en = "More", hk = "更多內容"),
                                value = tr("查看详情", ja = "詳細を見る", en = "View details", hk = "查看詳情"),
                                onClick = {
                                    normalizeHttpUrl(item.morelink.orEmpty())?.let { url ->
                                        openInExternalBrowser(context, url)
                                    }
                                }
                            )
                        }
                    }
                }
        }
}

@Composable
internal fun MarketResourceDetailScreen(item: MarketResourceItem, onBack: () -> Unit) {
    val context = LocalContext.current
    val navController = LocalNavController.current
    val scope = rememberCoroutineScope()
    val isMaoGuaiTown = remember(item) { isMaoGuaiTownGame(item) }
    
    // Use shared MusicViewModel for multi-task download
    val musicViewModel = remember { (context.applicationContext as MGAideApplication).sharedMusicViewModel }
    val downloadTasks by musicViewModel.downloadTasks.collectAsState()
    
    // Find download task for this item
    // 注意：taskId 必须与 downloadGenericFile 中生成的 taskId 一致
    val originalExtension = remember(item.downloadUrl) {
        URLUtil.guessFileName(item.downloadUrl, null, null).substringAfterLast('.', "")
    }
    val isApk = originalExtension.equals("apk", ignoreCase = true)
    val fileName = remember(item.title, item.version, isApk, originalExtension) {
        if (isApk) {
            "${item.title}_${item.version}.apk"
        } else {
            "${item.title}.$originalExtension"
        }
    }
    val taskId = remember(item.downloadUrl, fileName) { "file_${item.downloadUrl.hashCode()}_${fileName.hashCode()}" }
    val currentTask = remember(downloadTasks, taskId) { downloadTasks.find { it.id == taskId } }
    
    // Collect task state and progress safely
    val taskState by if (currentTask != null) {
        currentTask.state.collectAsState()
    } else {
        remember { mutableStateOf<MusicViewModel.DownloadTaskState?>(null) }
    }
    val taskProgress by if (currentTask != null) {
        currentTask.progress.collectAsState()
    } else {
        remember { mutableStateOf(0f) }
    }
    
    var localDownloadState by remember(item.downloadUrl) { mutableStateOf(MarketDownloadState.Idle) }
    var localDownloadProgress by remember(item.downloadUrl) { mutableFloatStateOf(0f) }
    
    // Sync with multi-task download system
    LaunchedEffect(taskState) {
        when (taskState) {
            MusicViewModel.DownloadTaskState.Downloading -> {
                localDownloadState = MarketDownloadState.Downloading
            }
            MusicViewModel.DownloadTaskState.Success -> {
                localDownloadState = MarketDownloadState.Success
                localDownloadProgress = 1f
            }
            MusicViewModel.DownloadTaskState.Failed -> {
                localDownloadState = MarketDownloadState.Failed
            }
            else -> {}
        }
    }

    LaunchedEffect(taskProgress) {
        localDownloadProgress = taskProgress
    }

    var downloadedExists by remember(item.downloadUrl) { mutableStateOf(false) }
    var resumeTick by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumeTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(item.downloadUrl, fileName, taskState, resumeTick) {
        downloadedExists = withContext(Dispatchers.IO) {
            findDownloadedFileUri(context, fileName) != null
        }
    }
    // Android 应用类资源（isApk）的安装状态检测：下载完成未安装 → 「安装」，
    // 安装成功（从安装器返回前台）→ 「打开」，已装低版本 → 「更新」；
    // PC 游戏/通用文件（非 APK）无安装概念，下载完成即「打开」
    var apkInstallInfo by remember(item.downloadUrl, fileName) { mutableStateOf<MarketAppInstallInfo?>(null) }
    LaunchedEffect(item.downloadUrl, fileName, taskState, resumeTick) {
        apkInstallInfo = if (isApk) {
            withContext(Dispatchers.IO) { detectMarketAppInstall(context, fileName) }
        } else {
            null
        }
    }
    val downloading = currentTask != null &&
        (taskState == MusicViewModel.DownloadTaskState.Downloading || taskState == MusicViewModel.DownloadTaskState.Queued)
    val downloadedReady = !downloading &&
        (taskState == MusicViewModel.DownloadTaskState.Success || downloadedExists)

    MgListPage(title = item.title, onBack = onBack) {
        // Top Banner Image
                if (item.previewImages.isNotEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(240.dp)
                                .padding(horizontal = 16.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.5f)),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = item.previewImages.first(),
                                contentDescription = null,
                                modifier = Modifier.fillMaxHeight(),
                                contentScale = ContentScale.Fit
                            )
                        }
                    }
                }

                // Title & Download Section
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = tr("作者", ja = "作者", en = "Author", hk = "作者") + " : " + item.author.ifBlank { "Unknown" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isMaoGuaiTown) {
                            Spacer(modifier = Modifier.width(12.dp))
                            DownloadButton(
                                icon = { Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null) }
                            ) {
                                navController?.push(Route.MaoGuaiTown)
                            }
                        } else if (item.jumplink.isNotBlank() || item.downloadUrl.isNotBlank()) {
                            Spacer(modifier = Modifier.width(12.dp))
                            if (item.jumplink.isNotBlank()) {
                                DownloadButton(
                                    icon = { Icon(imageVector = MgaideIcons.Link, contentDescription = null) }
                                ) {
                                    normalizeHttpUrl(item.jumplink)?.let { url ->
                                        openInExternalBrowser(context, url)
                                    }
                                }
                            } else {
                                // 通用资源/游戏：同一套变形按钮。
                                // Android 应用类（isApk）做安装检测：下载完成未安装 → 「安装」，
                                // 安装成功 → 「打开」，已装低版本 → 「更新」；
                                // PC 游戏/通用文件（非 APK）下载完成即「打开」，无安装概念
                                val hasPackname = item.packname?.isNotBlank() == true
                                // packname 已装状态随 resumeTick（从安装器返回前台）重新检测
                                val packnameInstalled = remember(item.packname, resumeTick, downloadedExists) {
                                    hasPackname && runCatching {
                                        context.packageManager.getPackageInfo(item.packname!!, 0)
                                    }.getOrNull() != null
                                }
                                val canLaunchApp = hasPackname && packnameInstalled
                                val apkInfo = if (isApk) apkInstallInfo else null
                                val action = when {
                                    downloading -> MarketAppAction.Download // 下载中变形为进度圆，文案不参与
                                    canLaunchApp -> {
                                        when {
                                            apkInfo != null && apkInfo.installedVersionCode != null &&
                                                apkInfo.apkVersionCode > apkInfo.installedVersionCode ->
                                                MarketAppAction.Update
                                            else -> MarketAppAction.Open
                                        }
                                    }
                                    isApk && apkInfo != null && apkInfo.installedVersionCode == null -> MarketAppAction.Install
                                    isApk && apkInfo != null && apkInfo.installedVersionCode != null &&
                                        apkInfo.apkVersionCode > apkInfo.installedVersionCode -> MarketAppAction.Update
                                    isApk && hasPackname && !packnameInstalled && downloadedReady -> MarketAppAction.Install
                                    downloadedReady -> MarketAppAction.Open
                                    else -> MarketAppAction.Download
                                }
                                val actionLabel = when (action) {
                                    MarketAppAction.Update -> tr("更新", ja = "更新", en = "Update", hk = "更新")
                                    MarketAppAction.Open -> tr("打开", ja = "開く", en = "Open", hk = "開啟")
                                    MarketAppAction.Install -> tr("安装", ja = "インストール", en = "Install", hk = "安裝")
                                    else -> tr("下载", ja = "ダウンロード", en = "Download", hk = "下載")
                                }
                                MorphActionButton(
                                    label = actionLabel,
                                    downloading = downloading,
                                    progress = localDownloadProgress,
                                    onCancelDownload = { musicViewModel.cancelDownloadTask(taskId) },
                                    onClick = {
                                        when (action) {
                                            MarketAppAction.Install -> {
                                                // 已下载未安装：从已下载的 APK 拉起安装器
                                                scope.launch {
                                                    val uri = withContext(Dispatchers.IO) {
                                                        findDownloadedFileUri(context, fileName)
                                                    }
                                                    withContext(Dispatchers.Main) {
                                                        if (uri != null) {
                                                            startApkInstall(context, uri)
                                                        } else {
                                                            openMarketDownloadedFile(context, fileName, true)
                                                        }
                                                    }
                                                }
                                            }
                                            else -> {
                                                if (canLaunchApp) {
                                                    val launchIntent = context.packageManager
                                                        .getLaunchIntentForPackage(item.packname)
                                                    if (launchIntent != null) {
                                                        context.startActivity(launchIntent)
                                                    } else {
                                                        Toast.makeText(context, tr("未找到对应的应用程序", ja = "対応するアプリが見つかりません", en = "App not found", hk = "未找到對應的應用程式"), Toast.LENGTH_SHORT).show()
                                                    }
                                                } else if (downloadedReady) {
                                                    openMarketDownloadedFile(context, fileName, isApk)
                                                } else {
                                                    val url = normalizeHttpUrl(item.downloadUrl)
                                                        ?: return@MorphActionButton
                                                    val mimeType = if (isApk) {
                                                        "application/vnd.android.package-archive"
                                                    } else null
                                                    musicViewModel.downloadGenericFile(context, url, fileName, mimeType) {}
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                // Introduction Section
                if (item.description.isNotBlank()) {
                    item {
                        DetailSectionHeader(tr("简介", ja = "概要", en = "About", hk = "簡介"))
                        Text(
                            text = item.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            lineHeight = 20.sp
                        )
                    }
                }

                // More Info Section
                item {
                    DetailSectionHeader(tr("更多信息", ja = "詳細情報", en = "More info", hk = "更多資訊"))
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InfoRow(label = tr("类型", ja = "種類", en = "Type", hk = "類型"), value = marketTypeLabel(item.type))
                        InfoRow(label = tr("日期", ja = "日付", en = "Date", hk = "日期"), value = item.date.ifBlank { "Unknown" })
                        if (item.tags.isNotEmpty()) {
                            InfoRow(label = tr("标签", ja = "タグ", en = "Tags", hk = "標籤"), value = item.tags.joinToString(", "))
                        }
                         if (!item.source.isNullOrBlank()) {
                            InfoRowLink(
                                label = tr("来源", ja = "出典", en = "Source", hk = "來源"),
                                value = tr("打开链接", ja = "リンクを開く", en = "Open link", hk = "開啟連結"),
                                onClick = {
                                    normalizeHttpUrl(item.source.orEmpty())?.let { url ->
                                        openInExternalBrowser(context, url)
                                    }
                                }
                            )
                        }
                        if (!item.morelink.isNullOrBlank()) {
                            InfoRowLink(
                                label = tr("更多内容", ja = "もっと見る", en = "More", hk = "更多內容"),
                                value = tr("查看详情", ja = "詳細を見る", en = "View details", hk = "查看詳情"),
                                onClick = {
                                    normalizeHttpUrl(item.morelink.orEmpty())?.let { url ->
                                        openInExternalBrowser(context, url)
                                    }
                                }
                            )
                        }
                    }
                }
        }
}

@Composable
private fun DetailSectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 4.dp)
    )
}

/** 手机程序的按钮动作：未安装（下载）/ 已下载未安装（安装）/ 已装低版本（更新）/ 可直接打开 */
private enum class MarketAppAction {
    Download,
    Install,
    Update,
    Open
}

/** 从已下载 APK 反推出的安装信息：包名 + 市场包 versionCode + 本机已装 versionCode */
private data class MarketAppInstallInfo(
    val packageName: String,
    val apkVersionCode: Long,
    val installedVersionCode: Long?
)

/**
 * 检查手机程序安装状态：读取 Downloads/MG Aide 下已下载的 APK 档案信息拿到包名/versionCode，
 * 再与本机已装版本比对。APK 不存在或解析失败返回 null（视为未下载）。
 */
private fun detectMarketAppInstall(context: Context, fileName: String): MarketAppInstallInfo? {
    val uri = findDownloadedFileUri(context, fileName) ?: return null
    val rawPath = runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(MediaStore.MediaColumns.DATA),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()
    // API 29+ DATA 列可能返回相对路径：统一补成绝对路径，getPackageArchiveInfo 需要可读文件路径
    val path = when {
        rawPath.isNullOrBlank() -> null
        rawPath.startsWith("/") -> rawPath
        else -> Environment.getExternalStorageDirectory().absolutePath.trimEnd('/') + "/" + rawPath
    }
    if (path.isNullOrBlank()) return null
    val pm = context.packageManager
    val archive = runCatching { pm.getPackageArchiveInfo(path, 0) }.getOrNull() ?: return null
    val pkg = archive?.packageName?.takeIf { it.isNotBlank() } ?: return null
    val apkVersionCode = PackageInfoCompat.getLongVersionCode(archive)
    val installed = runCatching { pm.getPackageInfo(pkg, 0) }.getOrNull()
    return MarketAppInstallInfo(
        packageName = pkg,
        apkVersionCode = apkVersionCode,
        installedVersionCode = installed?.let { PackageInfoCompat.getLongVersionCode(it) }
    )
}

// 「单表面变形」下载按钮已抽为共享组件 MorphActionButton（ui/components/MorphActionButton.kt），
// 资源市场详情页与更新页共用同一套变形动画。

@Composable
private fun DownloadButton(
    icon: @Composable () -> Unit,
    state: MarketDownloadState = MarketDownloadState.Idle,
    progress: Float = 0f,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val (bg, fg) =
        when (state) {
            MarketDownloadState.Idle -> MiuixTheme.colorScheme.surfaceContainer to MiuixTheme.colorScheme.onSurfaceContainer
            MarketDownloadState.Downloading ->
                MiuixTheme.colorScheme.surfaceContainer to MiuixTheme.colorScheme.onSurfaceContainer
            MarketDownloadState.Success ->
                MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
            MarketDownloadState.Failed -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        }
    FilledIconButton(
        onClick = onClick,
        enabled = enabled,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = bg,
            contentColor = fg
        ),
        modifier = Modifier.size(36.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            icon()
            if (state == MarketDownloadState.Downloading) {
                if (progress < 0f) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(36.dp),
                        color = fg,
                        strokeWidth = 2.6.dp,
                        trackColor = Color.Transparent
                    )
                } else {
                    val animatedProgress by androidx.compose.animation.core.animateFloatAsState(
                        targetValue = progress.coerceIn(0f, 1f),
                        animationSpec = tween(durationMillis = 220, easing = LinearEasing),
                        label = "market_download_progress"
                    )
                    CircularProgressIndicator(
                        progress = { animatedProgress.coerceIn(0f, 1f) },
                        modifier = Modifier.size(36.dp),
                        color = fg,
                        strokeWidth = 2.6.dp,
                        trackColor = Color.Transparent
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(verticalAlignment = Alignment.Top) {
        Text(
            text = "$label : ",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(60.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun InfoRowLink(label: String, value: String, onClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "$label : ",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(60.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clickable(onClick = onClick)
        )
    }
}
