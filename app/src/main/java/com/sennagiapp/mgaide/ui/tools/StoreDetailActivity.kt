package com.sennagiapp.mgaide.ui.tools

import com.sennagiapp.mgaide.MGAideApplication
import android.content.Context
import android.content.Intent
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Phone
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.data.model.DishItem
import com.sennagiapp.mgaide.data.model.PriceItem
import com.sennagiapp.mgaide.data.model.XiamenNavPreferenceStore
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarHeight
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarHorizontalPadding
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarIconButtonSize
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarIconSize
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarTitleFontSize
import com.sennagiapp.mgaide.ui.components.bounceOverscroll
import com.sennagiapp.mgaide.ui.home.TemplateActionSheet
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.theme.LocalAdvancedMaterialEnabled
import com.sennagiapp.mgaide.ui.theme.MGAideTheme
import com.sennagiapp.mgaide.ui.theme.rgbGradientPageBase
import com.google.gson.Gson
import com.sennagiapp.mgaide.nav.LocalNavController
import com.sennagiapp.mgaide.nav.Route
import com.sennagiapp.mgaide.ui.theme.resolveAppBackgroundArgb
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.utils.MiuixIndication
import com.sennagiapp.mgaide.ui.theme.MgaideIcons



import com.sennagiapp.mgaide.ui.home.viewerThumbRect
import com.sennagiapp.mgaide.ui.home.viewerRoute
import com.sennagiapp.mgaide.ui.home.viewerThumbRectFor
import com.sennagiapp.mgaide.ui.home.openMediaViewer
import com.sennagiapp.mgaide.data.local.AppJson

/**
 * 店铺详情「照片」横向预览最多铺几张。
 *
 * 2026-11-05 用户口径："照片横向显示最多 5 张即可"，超出的不进横向列表 ——
 * 横向列表越长越像在翻相册，而这里只是"这家店长什么样"的取样；全量由图集子页面负责。
 */
private const val StorePhotoPreviewCount = 5

@Composable
@OptIn(ExperimentalFoundationApi::class)
fun StoreDetailScreen(item: DishItem, showReviews: Boolean = true, onBack: () -> Unit) {
    var showMenuSheet by remember { mutableStateOf(false) }
    var showDepartureSheet by remember { mutableStateOf(false) }
    var showPhoneSheet by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val navController = LocalNavController.current
    val config = LocalConfiguration.current
    val density = LocalDensity.current
    val scrollState = rememberScrollState()
    val headerColumnWidthPx = remember(config.screenWidthDp, density) {
        val screenWidth = config.screenWidthDp.dp
        val available = ((screenWidth - 24.dp * 2 - 10.dp) / 2).coerceAtLeast(1.dp)
        with(density) { available.toPx().toInt().coerceAtLeast(1) }
    }
    val collapseThresholdPx = remember(density) {
        with(density) { (300.dp - SecondaryTopBarHeight).toPx() }
    }
    val isCollapsed by remember {
        derivedStateOf { scrollState.value.toFloat() > collapseThresholdPx }
    }
    // 2026-12-12 用户「厦门页的菜单弹窗、出发弹窗没有做初始顶距底距优化」：
    // 两个弹窗的列表都用 `contentPadding = top 0 / bottom 0`，首项被浮层标题栏压住、
    // 末项贴在手势条外。按全工程统一口径补（与 DonateBindDialog、音效弹窗、
    // HanserPickNavSheetList 同一公式）：
    //   顶 = sheetTitleBarInset（手机 58 / 平板 56，NexioUI 标题栏是覆盖层、不参与布局）
    //   底 = 手机「状态栏 + 5dp + 24dp」（NexioUI 把弹窗整体下移了这段），平板只 24dp
    val sheetIsTablet = config.smallestScreenWidthDp >= 600
    val sheetTopInset = if (sheetIsTablet) {
        com.sennagiapp.mgaide.ui.components.sheetTitleBarInsetTablet
    } else {
        com.sennagiapp.mgaide.ui.components.sheetTitleBarInset
    }
    val sheetBottomInset = if (sheetIsTablet) {
        24.dp
    } else {
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 5.dp + 24.dp
    }
    val topBarAlpha by animateFloatAsState(if (isCollapsed) 1f else 0f, label = "storeDetailTopBarAlpha")
    val titleAlpha by animateFloatAsState(if (isCollapsed) 1f else 0f, label = "storeDetailTopBarTitleAlpha")
    val topBarIconButtonColor = MiuixTheme.colorScheme.surfaceContainer
    val scope = rememberCoroutineScope()
    val topBarTapModifier =
        Modifier.combinedClickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = { },
            onDoubleClick = { scope.launch { scrollState.animateScrollTo(0) } }
        )

    val phones = remember(item.phones) {
        item.phones
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
    }
    val query = remember(item.name) { item.name.trim() }
    val clipboardManager = LocalClipboardManager.current

    val music = MGAideApplication.instance.sharedMusicViewModel
    val marks by music.xiamenMarks.collectAsState()
    val markShopId = remember(item.shopId) { item.shopId.trim() }
    val currentMark = remember(marks, markShopId) { marks.firstOrNull { it.shopId == markShopId } }
    val isFavorite = currentMark?.favorite ?: false
    val isCheckedIn = currentMark?.checkedIn ?: false

    LaunchedEffect(Unit) {
        music.reloadXiamenMarks()
    }

    // 底栏高级材质：与其它子页面（MgContentPage 管线）同款 miuix textureBlur，
    // 接入设置里的「高级材质」开关；关闭或 SDK<33 时回退纯色 Surface。
    // 接法必须与 MgContentPage 一致：内容盒挂 layerBackdrop（Scaffold content 槽 + zIndex(1f)），
    // textureBlur 消费端放 Scaffold bottomBar 槽。勿把消费端与来源放进同一个普通 Box、
    // 勿用 onSizeChanged 回写内容布局（此前正是这两种写法组合触发 HWUI 渲染节点 native 崩溃）。
    val advancedMaterial = LocalAdvancedMaterialEnabled.current
    val bottomBarBlurActive = advancedMaterial && Build.VERSION.SDK_INT >= 33
    val bottomBarSurface = MiuixTheme.colorScheme.surface
    val bottomBarBackdrop = if (bottomBarBlurActive) rememberLayerBackdrop(backgroundColor = bottomBarSurface) else null
    val bottomBarBlurColors = BlurDefaults.blurColors(
        blendColors = listOf(
            BlendColorEntry(bottomBarSurface.copy(alpha = 0.7f), BlurBlendMode.SrcOver)
        ),
        brightness = 0f, contrast = 1f, saturation = 1.2f
    )

    Scaffold(
        containerColor = rgbGradientPageBase(MiuixTheme.colorScheme.surface),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            StoreBottomBar(
                isFavorite = isFavorite,
                isCheckedIn = isCheckedIn,
                onFavoriteToggle = { next ->
                    music.updateXiamenMark(item, favorite = next)
                },
                onCheckInToggle = { next ->
                    music.updateXiamenMark(item, checkedIn = next)
                },
                onDepartureClick = {
                    val preferred = when (XiamenNavPreferenceStore.get(context)) {
                        1 -> MapAppKind.Amap
                        2 -> MapAppKind.Baidu
                        else -> null
                    }
                    val installed = installedMapApps(context)
                    val effective = when {
                        preferred != null && isMapAppInstalled(context, preferred) -> preferred
                        installed.size == 1 -> installed.first()
                        else -> null
                    }
                    when {
                        effective != null -> openMapSearch(context = context, kind = effective, query = query)
                        installed.size >= 2 -> showDepartureSheet = true
                        else -> openMapChooser(
                            context = context,
                            uri = Uri.parse("geo:0,0?q=${runCatching { Uri.encode(query) }.getOrElse { query }}"),
                            title = mapChooserTitle()
                        )
                    }
                },
                blurActive = bottomBarBlurActive,
                backdrop = bottomBarBackdrop,
                blurColors = bottomBarBlurColors
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (bottomBarBlurActive && bottomBarBackdrop != null) Modifier.layerBackdrop(bottomBarBackdrop)
                    else Modifier
                )
                .zIndex(1f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .bounceOverscroll()
                            .verticalScroll(scrollState)
                            .padding(bottom = innerPadding.calculateBottomPadding())
                    ) {
                        // Header Image
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(300.dp)
                        ) {
                            val coverUrl = item.images.firstOrNull()?.trim().orEmpty().ifEmpty { item.imageUrl.trim() }
                            AsyncImage(
                                model = coverUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    // 上报窗口坐标 + 点击放大（共享元素入场）
                                    .viewerThumbRect(coverUrl)
                                    .clickable {
                                        openMediaViewer(
                                            viewerRoute(
                                                url = coverUrl,
                                                urls = item.images.filter { it.isNotBlank() }.ifEmpty { listOf(coverUrl) },
                                                startIndex = 0,
                                                title = item.name,
                                            )
                                        )
                                    }
                            )
                        }

                        // Content Body
                        Column(
                            modifier = Modifier
                                .offset(y = (-20).dp)
                                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                                .background(MiuixTheme.colorScheme.surface)
                                .padding(top = 24.dp, bottom = 24.dp) // Horizontal padding handled per section for full-width photos
                        ) {
                    // Title and Basic Info
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        // Left: Name and Address
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            val nameStyle = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 24.sp
                            )
                            // 店名里的 [关闭] / [原店已关] 只是状态信号，标题只显示剥离后的名字
                            val displayName = remember(item.name, item.closedTag) {
                                item.xiamenDisplayName()
                            }
                            val formattedName = rememberBalancedWrapText(
                                text = displayName,
                                textStyle = nameStyle,
                                maxWidthPx = headerColumnWidthPx
                            )
                            Text(
                                text = formattedName,
                                style = nameStyle,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                                ,
                                modifier = Modifier.pointerInput(displayName) {
                                    detectTapGestures(
                                        onLongPress = {
                                            clipboardManager.setText(AnnotatedString(displayName))
                                        }
                                    )
                                }
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            val addressStyle = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp)
                            val formattedAddress = rememberBalancedWrapText(
                                text = item.address.ifEmpty {
                                    tr("暂无地址信息", ja = "住所なし", en = "No address", hk = "暫無地址資訊")
                                },
                                textStyle = addressStyle,
                                maxWidthPx = headerColumnWidthPx
                            )
                            Text(
                                text = formattedAddress,
                                style = addressStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.pointerInput(item.address) {
                                    detectTapGestures(
                                        onLongPress = {
                                            val raw = item.address.trim()
                                            if (raw.isNotBlank()) {
                                                clipboardManager.setText(AnnotatedString(raw))
                                            }
                                        }
                                    )
                                }
                            )
                            // [原店已关]：地址下方补一行强调色小字（2026-10-30 口径）
                            if (item.xiamenClosedTag() == XIAMEN_TAG_ORIGINAL_CLOSED) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = tr("*原店已关", ja = "*閉店済み", en = "*Permanently closed", hk = "*原店已關"),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Right: Stars and Hours
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            horizontalAlignment = Alignment.End
                        ) {
                            val showStarRating = showReviews
                            if (showStarRating) {
                                val rating = (item.starRating ?: 0).coerceIn(0, 5)
                                Row {
                                    repeat(5) { index ->
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = if (index < rating) Color(0xFFFFD700) else MaterialTheme.colorScheme.outlineVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                            } else {
                                Spacer(modifier = Modifier.height(20.dp))
                            }
                            val rawBusinessHours = item.businessHours.trim().ifEmpty {
                                tr("暂无营业时间", ja = "営業時間なし", en = "No hours listed", hk = "暫無營業時間")
                            }
                            val businessHoursParts = rawBusinessHours.split(Regex("\\s+"), limit = 2)
                            val weekdayPart =
                                businessHoursParts.getOrNull(0)?.takeIf { businessHoursParts.size == 2 && it.contains("周") }
                            val timePart =
                                if (weekdayPart != null) businessHoursParts.getOrNull(1).orEmpty() else rawBusinessHours

                            if (weekdayPart != null) {
                                Text(
                                    text = weekdayPart,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                            }
                            Text(
                                text = timePart,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(32.dp))

                    // Menu Section
                    Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                        SectionHeader(title = tr("菜单", ja = "メニュー", en = "Menu", hk = "菜單"), showChevron = true, onChevronClick = { showMenuSheet = true })
                        Spacer(modifier = Modifier.height(12.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    showMenuSheet = true
                                }
                        ) {
                            if (item.prices.isNotEmpty()) {
                                val chunkedPrices = item.prices.take(10).chunked(2)
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    chunkedPrices.forEach { rowItems ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                                        ) {
                                            rowItems.forEach { priceItem ->
                                                Row(
                                                    modifier = Modifier.weight(1f),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = priceItem.name,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                                                        modifier = Modifier.weight(1f, fill = false),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = priceItem.price,
                                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                                    )
                                                }
                                            }
                                            if (rowItems.size < 2) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            } else if (item.intro.isNotEmpty()) {
                                Text(
                                    text = item.intro,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            } else {
                                Text(tr("暂无菜单信息", ja = "メニュー情報なし", en = "No menu info", hk = "暫無菜單資訊"), color = Color.Gray)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Photos Section
                    Column {
                        val photos = remember(item) {
                            item.images.map(String::trim).filter(String::isNotBlank)
                                .ifEmpty { listOf(item.imageUrl.trim()).filter(String::isNotBlank) }
                        }
                        Box(modifier = Modifier.padding(horizontal = 24.dp)) {
                            SectionHeader(
                                title = tr("照片", ja = "写真", en = "Photos", hk = "照片"),
                                showChevron = true,
                                // 进入按钮左侧报总数，横向却只铺 5 张 —— 两者要一起看才知道"还有多少没看到"
                                caption = photos.size.takeIf { it > 0 }?.let {
                                    tr("共%d张", ja = "全%d枚", en = "%d photos", hk = "共%d張").format(it)
                                },
                                onChevronClick = {
                                    navController?.push(Route.StorePhotos(itemJson = AppJson.gson.toJson(item)))
                                }
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyRow(
                            contentPadding = PaddingValues(start = 24.dp, end = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .bounceOverscroll(orientation = androidx.compose.foundation.gestures.Orientation.Horizontal)
                        ) {
                            itemsIndexed(photos.take(StorePhotoPreviewCount)) { index, url ->
                                AsyncImage(
                                    model = url,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(100.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.LightGray)
                                        // 直接进照片子页面（多图铺开），不再弹照片列表弹窗
                                        .clickable {
                                            navController?.push(
                                                Route.StorePhotos(
                                                    itemJson = AppJson.gson.toJson(item),
                                                    startIndex = index,
                                                )
                                            )
                                        }
                                )
                            }
                        }
                    }

                    if (showReviews) {
                        Spacer(modifier = Modifier.height(24.dp))

                        Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                            SectionHeader(title = tr("用户评价", ja = "ユーザー評価", en = "Reviews", hk = "用戶評價"), showChevron = false)
                            Spacer(modifier = Modifier.height(12.dp))
                            if (item.reviews.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                    item.reviews.forEach { review ->
                                        val splitIndex = review.indexOf(": ")
                                        if (splitIndex != -1) {
                                            val name = review.substring(0, splitIndex)
                                            val content = review.substring(splitIndex + 2)
                                            Column {
                                                Text(
                                                    text = name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = content,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        } else {
                                            Text(
                                                text = review,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(100.dp)
                                        .background(
                                            MaterialTheme.colorScheme.surfaceContainerLow,
                                            RoundedCornerShape(12.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(tr("暂无评论", ja = "コメントなし", en = "No comments", hk = "暫無評論"), color = Color.Gray)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))
                    } else {
                        Spacer(modifier = Modifier.height(24.dp))
                    }

                    // Nearby Shops
                    Column {
                        Box(modifier = Modifier.padding(horizontal = 24.dp)) {
                            SectionHeader(title = tr("附近店铺", ja = "近くの店舗", en = "Nearby shops", hk = "附近店鋪"), showChevron = false)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        if (item.nearbyShops.isNotEmpty()) {
                            Column(
                                modifier = Modifier.padding(horizontal = 24.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val chunkedShops = item.nearbyShops.chunked(2)
                                chunkedShops.forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        rowItems.forEach { shop ->
                                            // 附近店铺名同样剥掉 [关闭] / [原店已关] 标签再展示
                                            val shopDisplayName = shop.xiamenDisplayName()
                                            val canOpen =
                                                shop.imageUrl.isNotBlank() ||
                                                    shop.images.isNotEmpty() ||
                                                    shop.intro.isNotBlank() ||
                                                    shop.businessHours.isNotBlank() ||
                                                    shop.address.isNotBlank() ||
                                                    shop.prices.isNotEmpty() ||
                                                    shop.phones.isNotEmpty() ||
                                                    shop.navLinks.isNotEmpty()

                                            val isJsonMatched =
                                                canOpen ||
                                                    shop.category.isNotBlank() ||
                                                    shop.kind != null ||
                                                    shop.starRating != null ||
                                                    shop.reviews.isNotEmpty()

                                            val isHighlightedByName = shopDisplayName.contains("憨推") || shopDisplayName.contains("毛推")
                                            val isHighlighted = isHighlightedByName || isJsonMatched
                                            val canNavigate = canOpen || isJsonMatched || isHighlightedByName
                                            val textColor =
                                                if (isHighlighted) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)

                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .combinedClickable(
                                                        enabled = canNavigate,
                                                        interactionSource = remember { MutableInteractionSource() },
                                                        indication = null,
                                                        onLongClick = {
                                                            clipboardManager.setText(AnnotatedString(shopDisplayName))
                                                        },
                                                        onClick = {
                                                            navController?.push(Route.StoreDetail(itemJson = AppJson.gson.toJson(shop)))
                                                        }
                                                    ),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = shopDisplayName,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = textColor,
                                                    modifier = Modifier.weight(1f, fill = false),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        if (rowItems.size < 2) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(100.dp)
                                    .padding(horizontal = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(tr("暂无附近店铺", ja = "近くに店舗なし", en = "No nearby shops", hk = "暫無附近店鋪"), color = Color.Gray)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(32.dp))
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MiuixTheme.colorScheme.surface.copy(alpha = topBarAlpha))
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(SecondaryTopBarHeight)
                        .padding(horizontal = SecondaryTopBarHorizontalPadding),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(SecondaryTopBarIconButtonSize)
                            .clip(CircleShape)
                            .background(topBarIconButtonColor)
                            .clickable { onBack() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowBackIosNew,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(SecondaryTopBarIconSize)
                        )
                    }

                    Box(
                        modifier = Modifier.weight(1f).then(topBarTapModifier),
                        contentAlignment = Alignment.Center
                    ) {
                        val offsetPx = with(density) { 12.dp.roundToPx() }
                        androidx.compose.animation.AnimatedVisibility(
                            visible = isCollapsed,
                            enter = slideInVertically(initialOffsetY = { offsetPx }) + fadeIn(),
                            exit = slideOutVertically(targetOffsetY = { offsetPx }) + fadeOut()
                        ) {
                            Text(
                                text = item.name,
                                fontSize = SecondaryTopBarTitleFontSize,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (phones.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(SecondaryTopBarIconButtonSize)
                                .clip(CircleShape)
                                .background(topBarIconButtonColor)
                                .clickable {
                                    when (phones.size) {
                                        1 -> openDial(context = context, phone = phones.first())
                                        else -> showPhoneSheet = true
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Phone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(SecondaryTopBarIconSize)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(SecondaryTopBarIconButtonSize))
                    }
                }
            }
        }
    }

    if (showMenuSheet) {
        // 2026-12-12 用户「层级比底栏低」：本页是 Scaffold，弹窗原先声明在 content lambda 尾部，
        // 与 bottomBar 同层 —— 同层兄弟先比 zIndex 再比绘制顺序，bottomBar 后绘制就压住弹窗。
        // 改用根级浮层通道 RootOverlay（NavGraph 末尾的 RootOverlayHost，zIndex 7f），
        // 与投喂打赏页绑定弹窗、「我的」页常识测试弹窗同一套机制。
        com.sennagiapp.mgaide.ui.components.RootOverlay {
        TemplateActionSheet(
            title = tr("菜单", ja = "メニュー", en = "Menu", hk = "菜單"),
            leftIcon = MgaideIcons.Close,
            rightIcon = Icons.Rounded.Close,
            onDismissRequest = { showMenuSheet = false },
            onLeftClick = { showMenuSheet = false },
            onRightClick = { showMenuSheet = false },
            showRightButton = false,
            // 2026-12-12 用户「左右边距不太对，参考首页那三个自定义弹窗（列表宽度、左右边距、
            // 上下边距、圆角都完美）」：
            // 外壳默认会加 `padding(horizontal = 24.dp)`，而首页自定义弹窗的基准是**列表自己**
            // 用 contentPadding 给 16dp。两者差 8dp，卡片明显更窄。
            // `scrollableContent = true` 让外壳不再施加横向 24dp 与底部 padding，
            // 外边距全部交给下面列表的 contentPadding —— 与基准完全同构。
            scrollableContent = true,
            bottomPadding = 0.dp
        ) {
            val screenHeight = LocalConfiguration.current.screenHeightDp.dp
            val maxHeight = minOf(500.dp, screenHeight * 0.75f)
            // 2026-12-15 用户「菜单弹窗不要直接显示为两行的高度，内容多到换行显示再扩高度」：
            // 原先 Box 带 `heightIn(min = 220.dp)`，只有 1~2 条菜单时也会撑成两行高的空弹窗；
            // 去掉最小高度，弹窗高度完全由内容决定（空态 / 单条都按实际行高显示），
            // 只有超过 maxHeight 才封顶滚动。
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxHeight)
            ) {
                // 2026-12-15 高度完全由内容决定：内层不能再 `fillMaxSize()`——外层去掉
                // min 后传下来的仍是「0..maxHeight」的松约束，fillMaxSize 会把 LazyColumn
                // 撑到 maxHeight，等于白改。改成 fillMaxWidth + wrapContentHeight，
                // 列表按实际条目高度测量（空态 1 行就是 1 行），只有超过 maxHeight 才封顶滚动。
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .bounceOverscroll()
                ) {
                    CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .wrapContentHeight(),
                            contentPadding = PaddingValues(
                                // 横向 16dp = 首页自定义弹窗口径（原外壳 24dp 太窄）
                                start = 16.dp,
                                end = 16.dp,
                                top = sheetTopInset,
                                bottom = sheetBottomInset
                            ),
                            // 卡片间隔 10dp，与首页自定义弹窗一致（原 12dp）
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(item.prices) { priceItem ->
                                MenuListItem(priceItem)
                            }
                            if (item.prices.isEmpty() && item.intro.isNotEmpty()) {
                                item {
                                    Text(
                                        text = item.intro,
                                        modifier = Modifier.padding(20.dp),
                                        style = MaterialTheme.typography.bodyLarge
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
        }
    }

    if (showPhoneSheet) {
        TemplateActionSheet(
            title = tr("电话", ja = "電話", en = "Phone", hk = "電話"),
            leftIcon = MgaideIcons.Close,
            rightIcon = Icons.Rounded.Close,
            onDismissRequest = { showPhoneSheet = false },
            onLeftClick = { showPhoneSheet = false },
            onRightClick = { showPhoneSheet = false },
            showRightButton = false,
            bottomPadding = 0.dp
        ) {
            val screenHeight = LocalConfiguration.current.screenHeightDp.dp
            val maxHeight = minOf(420.dp, screenHeight * 0.55f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp, max = maxHeight)
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 0.dp, bottom = 24.dp)
                ) {
                    items(phones) { phone ->
                        Card(
                            onClick = {
                                openDial(context = context, phone = phone)
                                showPhoneSheet = false
                            },
                            colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
                            cornerRadius = 20.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .height(70.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = phone,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDepartureSheet) {
        val mapOptions = buildList {
            if (isMapAppInstalled(context, MapAppKind.Amap)) {
                add(
                    MapAppOption(
                        title = tr("高德地图", ja = "高徳地図", en = "Amap", hk = "高德地圖"),
                        subtitle = tr("跳转到高德进行地点搜索", ja = "高徳で場所を検索", en = "Search this place in Amap", hk = "跳轉到高德進行地點搜尋"),
                        iconResId = R.drawable.gdm,
                        kind = MapAppKind.Amap
                    )
                )
            }
            if (isMapAppInstalled(context, MapAppKind.Baidu)) {
                add(
                    MapAppOption(
                        title = tr("百度地图", ja = "百度地図", en = "Baidu Maps", hk = "百度地圖"),
                        subtitle = tr("跳转到百度进行地点搜索", ja = "百度で場所を検索", en = "Search this place in Baidu Maps", hk = "跳轉到百度進行地點搜尋"),
                        iconResId = R.drawable.bdm,
                        kind = MapAppKind.Baidu
                    )
                )
            }
        }
        // 同菜单弹窗：上浮到根级浮层，否则被 Scaffold 的 bottomBar 压住。
        com.sennagiapp.mgaide.ui.components.RootOverlay {
        TemplateActionSheet(
            title = tr("出发", ja = "出発", en = "Go", hk = "出發"),
            leftIcon = MgaideIcons.Close,
            rightIcon = Icons.Rounded.Close,
            onDismissRequest = { showDepartureSheet = false },
            onLeftClick = { showDepartureSheet = false },
            onRightClick = { showDepartureSheet = false },
            showRightButton = false,
            // 同菜单弹窗：关掉外壳的横向 24dp，改由列表自己给 16dp（对齐首页自定义弹窗）
            scrollableContent = true,
            bottomPadding = 0.dp
        ) {
            StoreSheetList(
                items = mapOptions,
                topInset = sheetTopInset,
                bottomInset = sheetBottomInset,
                onClick = { option ->
                    openMapSearch(context = context, kind = option.kind, query = query)
                    showDepartureSheet = false
                }
            )
        }
        }
    }
}

private fun openDial(context: Context, phone: String) {
    val trimmed = phone.trim()
    if (trimmed.isBlank()) return
    val cleaned = trimmed.filter { it.isDigit() || it == '+' }.ifBlank { trimmed.replace(" ", "") }
    val uri = Uri.parse("tel:${Uri.encode(cleaned)}")
    val intent = Intent(Intent.ACTION_DIAL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

@Composable
private fun SectionHeader(
    title: String,
    showChevron: Boolean,
    onChevronClick: (() -> Unit)? = null,
    caption: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
        // 尾随区：说明文案 + 进入按钮。两者同一行、右对齐，文案靠按钮左侧 4dp，
        // 免得被 IconButton 自带的 12dp 内边距隔开太远。
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!caption.isNullOrBlank()) {
                Text(
                    text = caption,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 4.dp)
                )
            }
            if (showChevron) {
                IconButton(
                    onClick = { onChevronClick?.invoke() },
                    enabled = onChevronClick != null
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "More",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuCard(item: PriceItem) {
    Card(
        cornerRadius = 12.dp,
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        modifier = Modifier.width(140.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = item.name.ifEmpty {
                    tr("未命名", ja = "無題", en = "Untitled", hk = "未命名")
                },
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = item.price,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun MenuListItem(item: PriceItem) {
    Card(
        cornerRadius = 20.dp,
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        // 2026-12-12 对齐首页自定义弹窗：行距由列表的 spacedBy(10dp) 统一给，
        // 卡片自己不再叠 `padding(vertical = 6.dp)` —— 否则两者相加变 22dp，行间过宽。
        // 2026-12-14 用户「左侧菜名宽度只能占 2/3，其余让给价格。如果其中一边或者两边字数超了，
        // 就换行显示」：原先是固定 70dp 高 + SpaceBetween，两边都没有宽度约束，长文本会互相挤压。
        // 改为 2:1 权重分栏，两栏各自换行，卡片高度随内容增长（最低仍是 70dp）。
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 70.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = item.name.ifEmpty {
                    tr("未命名", ja = "無題", en = "Untitled", hk = "未命名")
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(2f)
            )
            Text(
                text = item.price,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StoreBottomBar(
    isFavorite: Boolean,
    isCheckedIn: Boolean,
    onFavoriteToggle: (Boolean) -> Unit,
    onCheckInToggle: (Boolean) -> Unit,
    onDepartureClick: () -> Unit,
    blurActive: Boolean = false,
    backdrop: LayerBackdrop? = null,
    blurColors: BlurColors = BlurDefaults.blurColors()
) {
    val barContent: @Composable () -> Unit = {
        // 三个 miuix Button weight(1f) 水平平分；显式传 MiuixIndication（HyperOS 式整块
        // 压暗 + folme 弹簧）——应用主题未全局提供 LocalIndication 时会落回原生水波纹；
        // 常规卡片配色（surfaceContainer 底 + onSurface 内容），收藏/打卡激活态仅图标文字换色
        val pressIndication = MiuixIndication(MiuixTheme.colorScheme.onBackground)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .navigationBarsPadding(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val favColor = if (isFavorite) Color(0xFFE53935) else MiuixTheme.colorScheme.onSurface
            Button(
                onClick = { onFavoriteToggle(!isFavorite) },
                modifier = Modifier.weight(1f),
                indication = pressIndication,
                colors = ButtonDefaults.buttonColors(
                    color = MiuixTheme.colorScheme.surfaceContainer,
                    contentColor = favColor
                )
            ) {
                Icon(
                    imageVector = MgaideIcons.Favorites,
                    contentDescription = null,
                    tint = favColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = tr("收藏", ja = "お気に入り", en = "Favorite", hk = "收藏"),
                    color = favColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            val checkColor = if (isCheckedIn) Color(0xFF2E7D32) else MiuixTheme.colorScheme.onSurface
            Button(
                onClick = { onCheckInToggle(!isCheckedIn) },
                modifier = Modifier.weight(1f),
                indication = pressIndication,
                colors = ButtonDefaults.buttonColors(
                    color = MiuixTheme.colorScheme.surfaceContainer,
                    contentColor = checkColor
                )
            ) {
                Icon(
                    imageVector = MgaideIcons.Check,
                    contentDescription = null,
                    tint = checkColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = tr("打卡", ja = "チェックイン", en = "Check in", hk = "打卡"),
                    color = checkColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Button(
                onClick = onDepartureClick,
                modifier = Modifier.weight(1f),
                indication = pressIndication,
                colors = ButtonDefaults.buttonColors(
                    color = MiuixTheme.colorScheme.surfaceContainer,
                    contentColor = MiuixTheme.colorScheme.onSurface
                )
            ) {
                Icon(
                    imageVector = MgaideIcons.Send,
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = tr("出发", ja = "出発", en = "Go", hk = "出發"),
                    color = MiuixTheme.colorScheme.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
    if (blurActive && backdrop != null) {
        // 与 MgContentPage 底栏同款磨砂：顶部细线 + textureBlur 采样滚动内容
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .textureBlur(backdrop = backdrop, shape = RectangleShape, colors = blurColors)
        ) {
            HorizontalDivider(
                modifier = Modifier.fillMaxWidth(),
                color = MiuixTheme.colorScheme.outline.copy(alpha = 0.5f)
            )
            barContent()
        }
    } else {
        // 非磨砂回退：底色用页面基色，避免与 surfaceContainer 按钮同色失去对比
        Surface(
            color = MiuixTheme.colorScheme.surface,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            barContent()
        }
    }
}


private data class MapAppOption(
    val title: String,
    val subtitle: String,
    val iconResId: Int,
    val kind: MapAppKind
)

@Composable
private fun StoreSheetList(
    items: List<MapAppOption>,
    // 2026-12-12 用户「出发弹窗没有做初始顶距底距优化」：
    // 原来写死 `top = 0.dp, bottom = 24.dp`，首项被浮层标题栏压住、末项在手机上被手势条切掉。
    // 改由调用方按设备算好传进来（同 DonateBindDialog 口径）。
    topInset: Dp = 0.dp,
    bottomInset: Dp = 24.dp,
    onClick: (MapAppOption) -> Unit
) {
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val maxHeight = minOf(420.dp, screenHeight * 0.55f)
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    Box(modifier = Modifier.fillMaxWidth().heightIn(min = 220.dp, max = maxHeight)) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                // 横向 16dp = 首页自定义弹窗口径（外壳已由 scrollableContent 关掉 24dp）
                start = 16.dp,
                end = 16.dp,
                top = topInset,
                bottom = bottomInset
            ),
            // 卡片间隔 10dp，与首页自定义弹窗一致
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(items = items, key = { it.title }) { option ->
                Card(
                    onClick = { onClick(option) },
                    colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
                    cornerRadius = 20.dp,
                    // 行距统一由上面 spacedBy(10dp) 给，卡片不再叠 vertical padding
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(70.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MiuixTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.size(50.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(id = option.iconResId),
                                    contentDescription = null,
                                    tint = Color.Unspecified,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.title,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = option.subtitle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 13.sp,
                                lineHeight = 20.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberBalancedWrapText(
    text: String,
    textStyle: TextStyle,
    maxWidthPx: Int
): String {
    val textMeasurer = rememberTextMeasurer()
    return remember(text, maxWidthPx, textStyle) {
        val fullText = text
        if (fullText.isBlank()) return@remember fullText

        val availableWidth = maxWidthPx.coerceAtLeast(1)
        val measureResult = textMeasurer.measure(
            text = fullText,
            style = textStyle,
            constraints = androidx.compose.ui.unit.Constraints(maxWidth = availableWidth)
        )

        if (measureResult.lineCount <= 1) {
            fullText
        } else {
            val twoCharWidth = textMeasurer.measure("两个", style = textStyle).size.width // 量宽用的哨兵串，不译
            var bestSplitText = fullText
            var minScore = Float.MAX_VALUE

            for (i in 1 until fullText.length) {
                val top = fullText.substring(0, i)
                val bottom = fullText.substring(i)

                val w1 = textMeasurer.measure(top, style = textStyle).size.width
                val w2 = textMeasurer.measure(bottom, style = textStyle).size.width

                if (w1 <= availableWidth && w2 <= availableWidth) {
                    val diff = w2 - w1
                    val score = kotlin.math.abs(diff - twoCharWidth)

                    if (score < minScore) {
                        minScore = score.toFloat()
                        var cleanBottom = bottom
                        while (cleanBottom.isNotEmpty() && !cleanBottom.first().isLetterOrDigit()) {
                            cleanBottom = cleanBottom.drop(1)
                        }
                        bestSplitText = "$top\n$cleanBottom"
                    }
                }
            }

            if (minScore == Float.MAX_VALUE) {
                for (i in 1 until fullText.length) {
                    val bottom = fullText.substring(i)
                    val w2 = textMeasurer.measure(bottom, style = textStyle).size.width
                    if (w2 <= availableWidth) {
                        var cleanBottom = bottom
                        while (cleanBottom.isNotEmpty() && !cleanBottom.first().isLetterOrDigit()) {
                            cleanBottom = cleanBottom.drop(1)
                        }
                        bestSplitText = "${fullText.substring(0, i)}\n$cleanBottom"
                        break
                    }
                }
            }
            bestSplitText
        }
    }
}
