package com.sennagiapp.mgaide.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.text.format.DateUtils
import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.rememberAsyncImagePainter
import com.sennagiapp.mgaide.data.local.CacheMigrator
import com.sennagiapp.mgaide.data.local.CacheMoveState
import com.sennagiapp.mgaide.data.local.CacheStorage
import com.sennagiapp.mgaide.data.local.FieldCache
import com.sennagiapp.mgaide.data.local.cachePathSubtitle
import com.sennagiapp.mgaide.data.local.SongCache
import com.sennagiapp.mgaide.ui.components.MgCheckbox
import com.sennagiapp.mgaide.ui.components.MgInfiniteProgressIndicator
import com.sennagiapp.mgaide.ui.components.MgListPage
import com.sennagiapp.mgaide.ui.components.MiuixIndicationProvider
import com.sennagiapp.mgaide.ui.components.NoneStateGif
import com.sennagiapp.mgaide.ui.components.WindowDialogBackGate
import com.sennagiapp.mgaide.ui.home.EditActionButton
import com.sennagiapp.mgaide.ui.theme.LocalAdvancedMaterialEnabled
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons



import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import com.sennagiapp.mgaide.ui.components.MgaideWindowDialog
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.components.MgDialogTextButton

/**
 * 缓存歌曲管理：列出播放过的歌曲本地缓存（音频 + 完整歌曲 JSON + 封面 + 歌词）。
 * 长按进入批量管理（与"我的下载"一致）：下载（从缓存复制一份到歌曲下载目录）、
 * 收藏、删除（只删缓存，不触碰已下载的文件）。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SettingsSongCacheScreen(onBack: () -> Unit) {
    val context = LocalContext.current

    val musicViewModel: MusicViewModel = remember {
        com.sennagiapp.mgaide.MGAideApplication.instance.sharedMusicViewModel
    }

    var isLoading by remember { mutableStateOf(true) }
    var entries by remember { mutableStateOf<List<SongCache.Entry>>(emptyList()) }
    var fieldStats by remember { mutableStateOf(FieldCache.Stats()) }
    var isEditing by remember { mutableStateOf(false) }
    var selectedKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    val scope = rememberCoroutineScope()

    // ── 缓存路径 ──
    val moveState by CacheMigrator.state.collectAsState()
    var activePath by remember { mutableStateOf(CacheStorage.activeDisplayPath(context)) }
    // 已配置的路径当前够不着（SD 卡拔出 / 目录被删）：此时缓存已停止读写，路径标红提示
    var pathMissing by remember { mutableStateOf(false) }
    var showPathDialog by remember { mutableStateOf(false) }
    // 文案在界面层注入：data 层（CacheMigrator）不允许依赖 ui.i18n（工程规范规则 2）
    val pathSubtitle = cachePathSubtitle(
        state = moveState,
        displayPath = activePath,
        defaultLabel = tr("默认", ja = "既定", en = "Default", hk = "預設"),
        movingFormat = tr(
            "移动缓存中 %d%",
            ja = "キャッシュを移動中 %d%",
            en = "Moving cache %d%",
            hk = "搬緊緩存 %d%"
        ),
    )
    val hasCustomPath = activePath != null

    // 系统目录选择器。回调里必须**立刻**持久化授权，否则重启就失效。
    val treePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        }
        scope.launch {
            when (val result = withContext(Dispatchers.IO) { CacheStorage.selectSaf(context, uri) }) {
                is CacheStorage.SelectResult.Unsupported ->
                    Toast.makeText(context, result.reason, Toast.LENGTH_LONG).show()

                is CacheStorage.SelectResult.Ready -> {
                    activePath = CacheStorage.activeDisplayPath(context)
                    Toast.makeText(
                    context,
                    tr("已经是当前位置", ja = "すでに現在の場所です", en = "Already at this location", hk = "已經係當前位置"),
                    Toast.LENGTH_SHORT
                ).show()
                }

                // 用户刚选完目录 —— 是明确意图，force 掉"上次失败过"那层拦截
                is CacheStorage.SelectResult.NeedMigration ->
                    CacheMigrator.start(context, force = true)
            }
        }
    }

    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val isWideScreen = LocalConfiguration.current.screenWidthDp >= 600

    val cacheUpdated by musicViewModel.songCacheUpdated.collectAsState()

    suspend fun reload() {
        isLoading = true
        entries = withContext(Dispatchers.IO) {
            pathMissing = CacheStorage.activeMissing(context)
            SongCache.loadAll(context)
        }
        fieldStats = withContext(Dispatchers.IO) { musicViewModel.fieldCacheStats() }
        isLoading = false
    }

    // 进入页面时若还有没搬完的缓存（上次被打断），接着搬
    LaunchedEffect(Unit) {
        CacheMigrator.start(context)
        reload()
    }

    // 搬运结束：位置换了要重扫目录；失败要说清原因
    LaunchedEffect(moveState) {
        when (val state = moveState) {
            is CacheMoveState.Done -> {
                activePath = CacheStorage.activeDisplayPath(context)
                reload()
            }

            is CacheMoveState.Failed -> {
                Toast.makeText(
                    context,
                    tr(
                        "缓存搬运失败：${state.reason}",
                        ja = "キャッシュの移動に失敗：${state.reason}",
                        en = "Failed to move cache: ${state.reason}",
                        hk = "緩存搬運失敗：${state.reason}"
                    ),
                    Toast.LENGTH_LONG
                ).show()
                CacheMigrator.reset()
            }

            else -> Unit
        }
    }
    // 有新的歌曲写入缓存时自动刷新列表；后台字段同步会连续 bump，这里靠 LaunchedEffect 重启
    // 天然做 800ms 去抖，避免逐条重扫整个缓存目录
    LaunchedEffect(cacheUpdated) {
        if (cacheUpdated <= 0L) return@LaunchedEffect
        delay(800)
        reload()
    }

    BackHandler(enabled = isEditing) {
        isEditing = false
        selectedKeys = emptySet()
    }

    val barSurface = MiuixTheme.colorScheme.surface
    val barBackdrop = rememberLayerBackdrop(backgroundColor = barSurface)
    val barBlurEnabled = LocalAdvancedMaterialEnabled.current && Build.VERSION.SDK_INT >= 33

    Box(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize().layerBackdrop(barBackdrop)) {
            MgListPage(
                title = tr("缓存歌曲管理", ja = "キャッシュ管理", en = "Cached tracks", hk = "緩存歌曲管理"),
                onBack = onBack,
                showLargeTitle = true,
                itemSpacing = 0.dp,
                bottomContentPadding = if (isEditing) navBarPadding + 20.dp + 56.dp + 20.dp else null,
                // 多选态右上角「全选 / 取消全选」（miuix 的 SelectAll 图标）：
                // 长按进多选后才有，一次把整页缓存选上，再点一次全取消。
                actions = if (isEditing) {
                    {
                        val allSelected = entries.isNotEmpty() && selectedKeys.size == entries.size
                        MiuixIndicationProvider {
                            Surface(
                                onClick = {
                                    selectedKeys = if (allSelected) emptySet()
                                    else entries.mapTo(HashSet()) { it.key }
                                },
                                enabled = entries.isNotEmpty(),
                                shape = CircleShape,
                                color = Color.Transparent,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = MgaideIcons.SelectAll,
                                        contentDescription = if (allSelected) {
                                            tr("取消全选", ja = "選択を解除", en = "Deselect all", hk = "取消全選")
                                        } else {
                                            tr("全选", ja = "すべて選択", en = "Select all", hk = "全選")
                                        },
                                        modifier = Modifier.size(22.dp),
                                        tint = if (entries.isNotEmpty()) {
                                            MiuixTheme.colorScheme.onSurface
                                        } else {
                                            MiuixTheme.colorScheme.onSurfaceContainerVariant
                                        }
                                    )
                                }
                            }
                        }
                    }
                } else null,
                fixedHeaderContent = { }
            ) {
                if (isLoading) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            MgInfiniteProgressIndicator()
                            Spacer(modifier = Modifier.height(12.dp))
                            // 搬运期间路径卡片被 loading 挡住，百分比只能在这里看到
                            Text(
                                text = when (val s = moveState) {
                                    is CacheMoveState.Moving ->
                                        tr(
                                        "正在移动缓存到新位置… ${(s.progress * 100).toInt().coerceIn(0, 100)}%",
                                        ja = "キャッシュを移動中… ${(s.progress * 100).toInt().coerceIn(0, 100)}%",
                                        en = "Moving cache… ${(s.progress * 100).toInt().coerceIn(0, 100)}%",
                                        hk = "正在搬緩存去新位置… ${(s.progress * 100).toInt().coerceIn(0, 100)}%"
                                    )
                                    else -> tr("正在扫描缓存目录…", ja = "キャッシュを検索中…", en = "Scanning cache…", hk = "正在掃描緩存目錄…")
                                },
                                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                fontSize = 13.sp
                            )
                        }
                    }
                    return@MgListPage
                }

                // 缓存路径（列表最上方）
                item {
                    CachePathCard(
                        subtitle = pathSubtitle,
                        moving = moveState is CacheMoveState.Moving,
                        missing = pathMissing,
                        onClick = {
                            if (hasCustomPath) showPathDialog = true else treePicker.launch(null)
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                if (entries.isEmpty()) {
                    item {
                        NoneStateGif(
                            message = tr("暂无缓存", ja = "キャッシュはありません", en = "No cache", hk = "暫無緩存"),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 120.dp)
                        )
                    }
                }

                items(items = entries, key = { it.key }) { entry ->
                    val selected = remember(selectedKeys, entry.key) { entry.key in selectedKeys }
                    val subtitle = remember(
                        entry.hasAudio, entry.hasCover, entry.hasLyrics, entry.cachedAt, entry.item.artist
                    ) {
                        val artist = entry.item.artist?.takeIf { it.isNotBlank() }
                                ?: tr("未知歌手", ja = "不明なアーティスト", en = "Unknown artist", hk = "未知歌手")
                        val parts = buildList {
                            if (entry.hasAudio) add(tr("音频", ja = "音声", en = "Audio", hk = "音訊"))
                            if (entry.hasCover) add(tr("封面", ja = "ジャケット", en = "Cover", hk = "封面"))
                            if (entry.hasLyrics) add(tr("歌词", ja = "歌詞", en = "Lyrics", hk = "歌詞"))
                            add(tr("字段", ja = "フィールド", en = "Fields", hk = "欄位"))
                        }.joinToString("·")
                        val timeText = DateUtils.getRelativeTimeSpanString(
                            entry.cachedAt.coerceAtLeast(0L),
                            System.currentTimeMillis(),
                            DateUtils.MINUTE_IN_MILLIS
                        ).toString()
                        "$artist · $parts · $timeText"
                    }
                    val sizeText = remember(entry.totalSize) {
                        Formatter.formatShortFileSize(context, entry.totalSize.coerceAtLeast(0L))
                    }
                    val coverModel = remember(entry.key, cacheUpdated) {
                        SongCache.coverUri(context, entry.key)
                            ?: FieldCache.cachedOrNull(context, FieldCache.KIND_COVER, entry.coverLink)
                                ?.let { Uri.fromFile(it) }
                            ?: entry.item.cover
                    }

                    val rowShape = when {
                        entries.size == 1 -> RoundedCornerShape(20.dp)
                        entry === entries.first() -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                        entry === entries.last() -> RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)
                        else -> RoundedCornerShape(0.dp)
                    }

                    Box(
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .fillMaxWidth()
                            .clip(rowShape)
                            .background(MiuixTheme.colorScheme.surfaceContainer, rowShape)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = {
                                        if (isEditing) {
                                            selectedKeys =
                                                if (selected) selectedKeys - entry.key else selectedKeys + entry.key
                                        } else {
                                            // 点按直接播放：已缓存的歌曲会直接读本地音频
                                            musicViewModel.playMusic(entry.item, listOf(entry.item))
                                        }
                                    },
                                    onLongClick = {
                                        if (!isEditing) {
                                            isEditing = true
                                            selectedKeys = setOf(entry.key)
                                        }
                                    }
                                )
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = rememberAsyncImagePainter(coverModel),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.item.title
                                        ?: tr("未知标题", ja = "不明なタイトル", en = "Unknown title", hk = "未知標題"),
                                    color = MiuixTheme.colorScheme.onBackground,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = subtitle,
                                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                    fontSize = 13.sp,
                                    lineHeight = 20.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            if (isEditing) {
                                MgCheckbox(
                                    checked = selected,
                                    onCheckedChange = null,
                                    modifier = Modifier.size(26.dp)
                                )
                            } else {
                                Text(
                                    text = sizeText,
                                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                    fontSize = 12.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // 字段缓存池：封面 / 歌词按链接存一份，同一张封面被多首歌引用时只占一份空间
                if (!fieldStats.isEmpty) {
                    item {
                        Spacer(modifier = Modifier.height(12.dp))
                        val poolSubtitle = remember(fieldStats) {
                            val cover = Formatter.formatShortFileSize(
                                context, fieldStats.coverSize.coerceAtLeast(0L)
                            )
                            val lyric = Formatter.formatShortFileSize(
                                context, fieldStats.lyricSize.coerceAtLeast(0L)
                            )
                            tr(
                                "封面 ${fieldStats.coverCount} 个 · $cover   |   歌词 ${fieldStats.lyricCount} 个 · $lyric",
                                ja = "ジャケット ${fieldStats.coverCount} 件 · $cover   |   歌詞 ${fieldStats.lyricCount} 件 · $lyric",
                                en = "${fieldStats.coverCount} covers · $cover   |   ${fieldStats.lyricCount} lyrics · $lyric",
                                hk = "封面 ${fieldStats.coverCount} 個 · $cover   |   歌詞 ${fieldStats.lyricCount} 個 · $lyric"
                            )
                        }
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 16.dp)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(MiuixTheme.colorScheme.surfaceContainer, RoundedCornerShape(20.dp))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        scope.launch {
                                            withContext(Dispatchers.IO) { musicViewModel.pruneFieldCache() }
                                            reload()
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tr("字段缓存", ja = "フィールドキャッシュ", en = "Field cache", hk = "欄位緩存"),
                                        color = MiuixTheme.colorScheme.onBackground,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = poolSubtitle,
                                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                        fontSize = 13.sp,
                                        lineHeight = 20.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = Formatter.formatShortFileSize(
                                        context, fieldStats.totalSize.coerceAtLeast(0L)
                                    ),
                                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                    fontSize = 12.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isEditing,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(tween(220)),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .zIndex(2f)
                .then(if (isWideScreen) Modifier.padding(bottom = 24.dp) else Modifier)
        ) {
            CacheEditActionBar(
                totalSelected = selectedKeys.size,
                blurEnabled = barBlurEnabled,
                backdrop = barBackdrop,
                floating = isWideScreen,
                onDownload = {
                    scope.launch {
                        val targets = entries.filter { it.key in selectedKeys }
                        targets.forEach { musicViewModel.downloadCachedMusic(context, it.item) }
                        isEditing = false
                        selectedKeys = emptySet()
                    }
                },
                onFavorite = {
                    scope.launch {
                        val targets = entries.filter { it.key in selectedKeys }
                        targets.forEach { entry ->
                            if (!musicViewModel.isFavorite(entry.item)) {
                                musicViewModel.toggleFavorite(entry.item)
                            }
                        }
                        isEditing = false
                        selectedKeys = emptySet()
                    }
                },
                onDelete = {
                    scope.launch {
                        val targets = entries.filter { it.key in selectedKeys }
                        withContext(Dispatchers.IO) {
                            targets.forEach { SongCache.delete(context, it.key) }
                        }
                        // 只删缓存目录，Downloads/MG Aide 的下载文件不受影响
                        reload()
                        isEditing = false
                        selectedKeys = emptySet()
                    }
                }
            )
        }

        // 已改过路径时，再点卡片走这个弹窗：恢复 / 修改（与局域网同步断开确认同一套 miuix 居中弹窗）
        if (showPathDialog) {
            MgaideWindowDialog(
                show = true,
                title = tr("路径修改", ja = "保存先の変更", en = "Change location", hk = "路徑修改"),
                onDismissRequest = { showPathDialog = false }
            ) {
                WindowDialogBackGate { showPathDialog = false }
                MiuixIndicationProvider {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = tr("目前路径在 ", ja = "現在の保存先：", en = "Current location: ", hk = "目前路徑喺 ") +
                                (activePath ?: tr("默认", ja = "既定", en = "Default", hk = "預設")),
                            color = MiuixTheme.colorScheme.onSurface,
                            fontSize = 14.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MgDialogTextButton(
                                text = tr("恢复", ja = "戻す", en = "Reset", hk = "恢復"),
                                onClick = {
                                    showPathDialog = false
                                    CacheStorage.markPendingDefault(context)
                                    CacheMigrator.start(context, force = true)
                                },
                                modifier = Modifier.weight(1f),
                            )
                            MgDialogTextButton(
                                text = tr("修改", ja = "変更", en = "Change", hk = "修改"),
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    showPathDialog = false
                                    treePicker.launch(null)
                                },
                                role = GlassDialogButtonRole.Primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 缓存路径卡片：副标题三态 —— 默认 / 移动缓存中 xx% / 新的路径地址。路径不存在时副标题标红。 */
@Composable
private fun CachePathCard(
    subtitle: String,
    moving: Boolean,
    missing: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MiuixTheme.colorScheme.surfaceContainer, RoundedCornerShape(20.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = !moving) { onClick() }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr("缓存路径", ja = "キャッシュの保存先", en = "Cache location", hk = "緩存路徑"),
                    color = MiuixTheme.colorScheme.onBackground,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    color = if (missing) MiuixTheme.colorScheme.error
                    else MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CacheEditActionBar(
    totalSelected: Int,
    onDownload: () -> Unit,
    onFavorite: () -> Unit,
    onDelete: () -> Unit,
    blurEnabled: Boolean = false,
    backdrop: LayerBackdrop? = null,
    floating: Boolean = false,
    modifier: Modifier = Modifier
) {
    val surface = MiuixTheme.colorScheme.surface
    val actionsEnabled = totalSelected > 0
    val barHeight = 64.dp
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val shape = if (floating) RoundedCornerShape(28.dp) else RoundedCornerShape(0.dp)
    Box(
        modifier = modifier
            .then(if (floating) Modifier.wrapContentWidth() else Modifier.fillMaxWidth())
            .then(if (floating) Modifier else Modifier.height(barHeight + navBarPadding))
            .then(
                if (blurEnabled && backdrop != null) {
                    Modifier.textureBlur(
                        backdrop = backdrop,
                        shape = shape,
                        colors = BlurDefaults.blurColors(
                            blendColors = listOf(BlendColorEntry(color = surface.copy(0.8f)))
                        )
                    )
                } else {
                    Modifier.clip(shape).background(surface)
                }
            )
    ) {
        if (!floating) {
            HorizontalDivider(
                modifier = Modifier.fillMaxWidth(),
                color = MiuixTheme.colorScheme.outline.copy(alpha = 0.5f)
            )
        }
        Row(
            modifier = Modifier
                .then(
                    if (floating) Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    else Modifier.fillMaxWidth().height(barHeight)
                ),
            horizontalArrangement = if (floating) Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally) else Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            EditActionButton(
                icon = MgaideIcons.Download,
                label = tr("下载", ja = "ダウンロード", en = "Downloads", hk = "下載"),
                enabled = actionsEnabled,
                onClick = onDownload,
                modifier = if (floating) Modifier else Modifier.weight(1f).height(barHeight)
            )
            EditActionButton(
                icon = MgaideIcons.Favorites,
                label = tr("收藏", ja = "お気に入り", en = "Favorites", hk = "收藏"),
                enabled = actionsEnabled,
                onClick = onFavorite,
                modifier = if (floating) Modifier else Modifier.weight(1f).height(barHeight)
            )
            EditActionButton(
                icon = MgaideIcons.Delete,
                label = tr("删除", ja = "削除", en = "Delete", hk = "刪除"),
                enabled = actionsEnabled,
                onClick = onDelete,
                modifier = if (floating) Modifier else Modifier.weight(1f).height(barHeight)
            )
        }
    }
}
