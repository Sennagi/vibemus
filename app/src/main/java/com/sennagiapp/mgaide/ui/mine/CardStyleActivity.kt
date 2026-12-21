package com.sennagiapp.mgaide.ui.mine

import com.sennagiapp.mgaide.MGAideApplication
import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.sennagiapp.mgaide.ui.components.rememberSensorCraftTiltState
import com.sennagiapp.mgaide.ui.components.MgGlassTopBarAction
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons

import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.zIndex
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip

import androidx.compose.ui.graphics.Color

import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.gson.Gson
import com.sennagiapp.mgaide.data.model.WebCardManifest
import com.sennagiapp.mgaide.data.model.parseWebCardManifestOrNull
import com.sennagiapp.mgaide.data.model.parseWebCardManifestWithRawByIdOrNull
import com.sennagiapp.mgaide.ui.components.MgCheckbox
import com.sennagiapp.mgaide.ui.components.MgInfiniteProgressIndicator
import com.sennagiapp.mgaide.ui.components.MgContentPage
import com.sennagiapp.mgaide.ui.components.SecondaryPageContentTopPadding
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarIconButtonSize
import com.sennagiapp.mgaide.ui.mine.CardRedeemSheet
import com.sennagiapp.mgaide.ui.mine.IdentityCard
import com.sennagiapp.mgaide.ui.theme.MGAideTheme
import com.sennagiapp.mgaide.ui.theme.resolveAppBackgroundArgb
import com.sennagiapp.mgaide.ui.tools.enableToolEdgeToEdge
import com.sennagiapp.mgaide.viewmodel.CardProfile
import com.sennagiapp.mgaide.webcard.WebCardDefaults
import com.sennagiapp.mgaide.webcard.WebCardStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.sennagiapp.mgaide.data.local.AppJson
import com.sennagiapp.mgaide.ui.i18n.tr

private const val CardAspectRatio = 1.6f

/** 换卡模糊的最大半径：按卡片短边的比例给（与头像那种模糊过渡的观感同一档）。 */
private const val CardSwapMaxBlurFraction = 0.12f

/**
 * 换卡过渡总时长（ms）：模糊钟形与交叉淡化共用同一条进度。
 * 2026-11-05 用户口径「动画看到已经自然了，但切换速度可以快一点」：800 → 520。
 * 只压时长、不改节奏：模糊钟形与淡化窗口都按进度占比走，曲线形状完全不变。
 */
private const val CardSwapDurationMillis = 520

/**
 * 页面进入动画时长（ms）：miuix-nav 的 programmatic push 全宽滑入
 * （NavDriverSpec.PROGRAMMATIC_DURATION_MILLIS = 500，该常量 internal 不可跨模块引用）。
 * 2026-11-05 用户口径「进入卡面更替页时不要有动画和重力感应，顶部的预览窗口进去时要
 * 纯静态」「进入动画结束后再动」：这段时间内顶部大卡不播任何过渡、不接重力感应，
 * 滑入落位后才恢复正常动效。
 */
private const val PageEnterAnimationMillis = 500L

/** 交叉淡化落在过渡的中段（进度 0.30~0.70，smoothstep 出入）。 */
private const val CardSwapFadeStart = 0.30f
private const val CardSwapFadeEnd = 0.70f

private enum class CardOptionKind { BUILTIN, WEB }

private data class CardOption(
    val kind: CardOptionKind,
    val key: String,
    val title: String,
    val style: Int? = null,
    val id: String? = null
)

/**
 * 顶部大卡预览。更换卡面走「模糊钟形 + 交叉淡化」过渡（2026-11-03 用户口径："做成和小镇选择
 * 转账人那种，做模糊过渡，从清晰（原图）到模糊（原图）到模糊（淡入交换成新图）到清晰（新图）"）：
 * 旧卡清晰→糊起→（中段新旧交叉淡化）→糊落→新卡清晰。
 *
 * 2026-11-05 用户反馈："换的时候会有闪烁问题，然后卡面之间的切换有点生硬，加点淡入淡出吧"。
 * 两个根因与改法：
 * ① 闪烁 —— 旧实现换卡瞬间要把新卡从"临时槽"挪进主槽（composable 重建、图片重进），
 *    连续切卡时淡入中的卡还会被直接替换。现在改成**两个固定槽位（A/B）交替出卡**：
 *    新卡总在空闲槽里以 alpha 0 进组合、预热资源，旧卡留在原槽垫底，动画收尾才移出旧卡
 *    —— 全程没有任何"正在显示的卡被重建/被替换"，层次靠 zIndex 调，不换调用位。
 * ② 生硬 —— 旧实现是"糊满→换图→糊退"三个硬步骤，换图藏在模糊峰值里。现在整段过渡由
 *    **一条进度**驱动：模糊走钟形（sin 曲线，清晰→满→清晰），交叉淡化走中段 smoothstep
 *    （进度 0.30~0.70），两者叠加是连续的淡入淡出，而不是"切一下"。
 *    且淡化只让**新卡** 0→1、旧卡保持不透明垫底：两张半透明卡叠在一起合成 alpha 不满 1，
 *    页面底色会透出来（中间那一下发灰/闪底）。
 *
 * 模糊/淡化都在**绘制阶段**读进度：整段换卡不逐帧重组卡片（IdentityCard 内部有图片/工艺
 * 图层，重组代价高）。模糊半径按卡片短边比例给（[CardSwapMaxBlurFraction]），且必须挂进
 * 卡面**自己的裁切层内侧**（IdentityCard 的 blurRadiusPx）：renderEffect 的模糊扩散不受
 * 节点边界约束，挂外层会糊出卡面轮廓（2026-11-05 用户口径："让他在卡面内进行…现在都跑出来了"）。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CardLargePreview(
    option: CardOption,
    name: String,
    uid: String,
    avatarUrl: String?,
    cardProfile: CardProfile,
    settled: Boolean,
    modifier: Modifier = Modifier
) {
    // 与小镇助手交易页名片同款：全程重力感应（不再按拖动跟手倾斜、也不做按压倾斜），
    // 只驱动工艺光晕；卡片本体是否倾斜由 CardPreviewFace 的 tiltRotatesCard 决定。
    // 页面进入动画期间（settled=false）完全不注册传感器、tilt 恒为 0 ⇒ 预览窗口纯静态；
    // 滑入落位后才注册，内部低通从 0 平滑起步，不会突然跳一下（「进入动画结束后再动」）。
    val craftTilt by rememberSensorCraftTiltState(gateEnabled = settled)

    // 两个固定槽位（A/B）：activeIsA 决定谁是"当前展示的卡"，换卡时新卡进另一个空闲槽
    var slotA by remember { mutableStateOf<CardOption?>(option) }
    var slotB by remember { mutableStateOf<CardOption?>(null) }
    var activeIsA by remember { mutableStateOf(true) }
    // 过渡进度：0 = 当前卡清晰；1 = 新卡清晰。模糊钟形与交叉淡化都从它派生
    val progress = remember { Animatable(0f) }
    // 卡片短边（px）：模糊半径的基准。量到的是本节点真实大小（fillMaxWidth+aspectRatio 撑满）
    var cardSizePx by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(option.key, settled) {
        // 进入动画期间：cardProfile / unlockedIds 异步回填会让 initialSelectedOption 变化，
        // 这类变化直接换卡（无模糊钟形、无淡入），保证「顶部的预览窗口进去时纯静态」。
        // settled 翻 true 时 slotA 已是当前卡，下面的首行判断会直接返回，不会补播一次动画。
        if (!settled) {
            slotA = option
            slotB = null
            activeIsA = true
            progress.snapTo(0f)
            return@LaunchedEffect
        }
        val active = if (activeIsA) slotA else slotB
        if (option.key == active?.key) return@LaunchedEffect
        // 上一轮没跑完就又切：先把上一轮快进收尾（转正淡入中的卡、移出旧卡）。
        // 不收尾就换会让淡入中的卡被直接替换 —— 那正是闪烁来源之一
        if (progress.value > 0f) {
            progress.animateTo(1f, tween(120, easing = FastOutSlowInEasing))
            activeIsA = !activeIsA
            if (activeIsA) slotB = null else slotA = null
            progress.snapTo(0f)
        }
        // 收尾后再判一次：快进可能已经把目标卡转正了
        val now = if (activeIsA) slotA else slotB
        if (option.key == now?.key) return@LaunchedEffect
        // 新卡进空闲槽：此刻 progress=0、它 alpha=0（隐形），只是提前组合好、预热图片
        if (activeIsA) slotB = option else slotA = option
        progress.snapTo(0f)
        progress.animateTo(1f, tween(CardSwapDurationMillis, easing = LinearEasing))
        // 收尾：新卡已 alpha=1、旧卡被完全覆盖，移出旧卡不会闪
        activeIsA = !activeIsA
        if (activeIsA) slotB = null else slotA = null
        progress.snapTo(0f)
    }

    Box(
        modifier = modifier
            .onSizeChanged { cardSizePx = minOf(it.width, it.height).toFloat() }
    ) {
        // 模糊：钟形（清晰→满→清晰）；淡化：中段 smoothstep。都在绘制期读，不触发重组
        val blurFraction: () -> Float = {
            sin(PI.toFloat() * progress.value).coerceIn(0f, 1f)
        }
        val fadeFraction: () -> Float = {
            val t = ((progress.value - CardSwapFadeStart) /
                (CardSwapFadeEnd - CardSwapFadeStart)).coerceIn(0f, 1f)
            t * t * (3f - 2f * t)
        }
        // 模糊半径（px，视觉口径，按卡片短边比例）：交给卡面自己的裁切层去糊
        val blurRadiusPx: () -> Float = {
            if (Build.VERSION.SDK_INT >= 31) {
                cardSizePx * CardSwapMaxBlurFraction * blurFraction()
            } else {
                0f
            }
        }
        // A/B 各占一个固定调用位（不换位 ⇒ composable 不重建）；谁盖谁由 zIndex 决定：
        // 淡入方（非 active）盖上，active 那张保持不透明垫底，合成不会漏底色
        slotA?.let { opt ->
            CardPreviewFace(
                option = opt,
                name = name,
                uid = uid,
                avatarUrl = avatarUrl,
                cardProfile = cardProfile,
                tiltX = craftTilt.pitchDeg,
                tiltY = craftTilt.rollDeg,
                blurRadiusPx = blurRadiusPx,
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(if (activeIsA) 0f else 1f)
                    .graphicsLayer {
                        alpha = if (activeIsA) 1f else fadeFraction()
                    },
            )
        }
        slotB?.let { opt ->
            CardPreviewFace(
                option = opt,
                name = name,
                uid = uid,
                avatarUrl = avatarUrl,
                cardProfile = cardProfile,
                tiltX = craftTilt.pitchDeg,
                tiltY = craftTilt.rollDeg,
                blurRadiusPx = blurRadiusPx,
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(if (activeIsA) 1f else 0f)
                    .graphicsLayer {
                        alpha = if (activeIsA) fadeFraction() else 1f
                    },
            )
        }
    }
}

/** 预览用的一张卡面（大卡与换卡淡入层共用同一套参数，避免两处漂移）。 */
@Composable
private fun CardPreviewFace(
    option: CardOption,
    name: String,
    uid: String,
    avatarUrl: String?,
    cardProfile: CardProfile,
    tiltX: Float,
    tiltY: Float,
    blurRadiusPx: () -> Float = { 0f },
    modifier: Modifier = Modifier,
) {
    IdentityCard(
        name = name,
        uid = uid,
        avatarUrl = avatarUrl,
        style = if (option.kind == CardOptionKind.BUILTIN) (option.style ?: 0) else 3,
        webCardId = if (option.kind == CardOptionKind.WEB) option.id else null,
        message = cardProfile.message ?: "",
        residence = cardProfile.residence,
        modifier = modifier,
        deferEnterUntilLoaded = false,
        enableFlip = true,
        enableGlare = true,
        enableCraft = true,
        tiltXDeg = tiltX,
        tiltYDeg = tiltY,
        blurRadiusPx = blurRadiusPx,
        // 与小镇助手交易页名片同款选项：去按压、卡片本体不跟重力倾斜，
        // 工艺光晕走全程重力感应；唯一保留的是「点击翻转背面」（enableFlip = true）
        tiltRotatesCard = false,
        pressable = false,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CardListItem(
    option: CardOption,
    selected: Boolean,
    name: String,
    uid: String,
    avatarUrl: String?,
    cardProfile: CardProfile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val previewStyle = if (option.kind == CardOptionKind.BUILTIN) (option.style ?: 0) else 3
    val previewWebId = if (option.kind == CardOptionKind.WEB) option.id else null

    IdentityCard(
        name = name,
        uid = uid,
        avatarUrl = avatarUrl,
        style = previewStyle,
        webCardId = previewWebId,
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(CardAspectRatio),
        enableGlare = false,
        enableCraft = false,
        onClick = onClick,
        frontOverlay = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (selected) Color.Black.copy(alpha = 0.4f) else Color.Transparent),
                contentAlignment = Alignment.Center
            ) {
                AnimatedVisibility(
                    visible = selected,
                    enter = androidx.compose.animation.scaleIn() + androidx.compose.animation.fadeIn(),
                    exit = androidx.compose.animation.scaleOut() + androidx.compose.animation.fadeOut()
                ) {
                    MgCheckbox(
                        checked = true,
                        onCheckedChange = null,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    )
}

@Composable
internal fun CardStyleScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val viewModel = MGAideApplication.instance.sharedMusicViewModel
    val mgProfile by viewModel.mgProfile.collectAsState()
    val cardProfile by viewModel.cardProfile.collectAsState()
    val scope = rememberCoroutineScope()

    var showRedeem by remember { mutableStateOf(false) }
    var unlockedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val gson = remember { AppJson.gson }
    var manifestRevision by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        unlockedIds = WebCardStore.getUnlockedCardIdsSuspend(context)
    }

    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    var webManifestMap by remember { mutableStateOf<Map<String, WebCardManifest>>(emptyMap()) }
    LaunchedEffect(unlockedIds, manifestRevision) {
        webManifestMap = buildMap {
            for (id in unlockedIds) {
                val raw = WebCardStore.getStoredManifestJsonByIdSuspend(context, id) ?: continue
                val picked = parseWebCardManifestWithRawByIdOrNull(raw, gson, id)
                val manifest = picked?.first ?: parseWebCardManifestOrNull(raw, gson) ?: continue
                val normalizedRaw = picked?.second
                if (!normalizedRaw.isNullOrBlank() && normalizedRaw.trim() != raw.trim()) {
                    WebCardStore.setManifestJsonByIdSuspend(context, id, normalizedRaw)
                }
                put(id, manifest)
            }
        }
    }

    fun builtinTitle(style: Int): String = when (style) {
        0 -> tr("渐变橙", ja = "オレンジグラデーション", en = "Orange gradient", hk = "漸變橙")
        1 -> tr("渐变蓝", ja = "ブルーグラデーション", en = "Blue gradient", hk = "漸變藍")
        2 -> tr("渐变绿", ja = "グリーングラデーション", en = "Green gradient", hk = "漸變綠")
        else -> tr("卡面$style", ja = "カード$style", en = "Card $style", hk = "卡面$style")
    }

    val options = remember(unlockedIds, webManifestMap) {
        buildList {
            add(CardOption(kind = CardOptionKind.BUILTIN, key = "builtin_0", title = builtinTitle(0), style = 0))
            add(CardOption(kind = CardOptionKind.BUILTIN, key = "builtin_1", title = builtinTitle(1), style = 1))
            add(CardOption(kind = CardOptionKind.BUILTIN, key = "builtin_2", title = builtinTitle(2), style = 2))
            val web = unlockedIds.toList().sorted()
            for (id in web) {
                val t = webManifestMap[id]?.title?.trim().takeIf { !it.isNullOrBlank() }
                ?: tr("卡面", ja = "カード", en = "Card", hk = "卡面")
                add(CardOption(kind = CardOptionKind.WEB, key = "web_$id", title = t, id = id))
            }
        }
    }

    val initialSelectedOption = remember(cardProfile, options) {
        options.find { option ->
            when (option.kind) {
                CardOptionKind.BUILTIN -> cardProfile.cardStyle == option.style && cardProfile.webCardId == null
                CardOptionKind.WEB -> cardProfile.cardStyle == 3 && cardProfile.webCardId == option.id
            }
        } ?: options.firstOrNull()
    }

    var selectedOption by remember { mutableStateOf<CardOption?>(initialSelectedOption) }
    LaunchedEffect(initialSelectedOption) {
        selectedOption = initialSelectedOption
    }

    var isLoading by remember { mutableStateOf(false) }

    val applyOption: (CardOption) -> Unit = { option ->
        selectedOption = option
        val current = viewModel.cardProfile.value
        when (option.kind) {
            CardOptionKind.BUILTIN -> {
                val s = option.style ?: 0
                viewModel.updateCardProfile(current.copy(cardStyle = s, webCardId = null))
            }
            CardOptionKind.WEB -> {
                val id = option.id!!
                viewModel.updateCardProfile(current.copy(cardStyle = 3, webCardId = id))
            }
        }
    }

    val previewName = mgProfile?.username ?: tr("未登录", ja = "未ログイン", en = "Not signed in", hk = "未登入")
    val previewUid = mgProfile?.uid ?: "----"
    val previewAvatar = mgProfile?.avatarUrl

    // 页面进入动画（miuix-nav 500ms 全宽滑入）期间，顶部预览窗口保持纯静态：
    // 不注册重力感应、不播换卡模糊/淡入；滑入落位后才放开动效。
    // 2026-11-05 用户口径：「进入卡面更替页时不要有动画和重力感应，顶部的预览窗口进去时
    // 要纯静态」「进入动画结束后再动」。
    var previewSettled by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(PageEnterAnimationMillis)
        previewSettled = true
    }

    MgContentPage(
        title = tr("卡面", ja = "カード", en = "Card style", hk = "卡面"),
        onBack = onBack,
        showLargeTitle = true,
        blurListState = rememberLazyListState(),
        topBarBottomContent = {
            val opt = selectedOption
            if (opt != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        // 与小镇助手交易页名片同款尺寸口径：16dp 边距内撑满内容宽 + 1.6 比例
                        // 2026-12-06：MgContentPage 已统一按 LocalRailContentInset 让位
                        //（标题就居中于扣除左栏后的区域），这里再手动加一份就是双重让位 ——
                        // 预览卡中心偏右 railInset/2，与大标题中轴错开（用户截图）。
                        .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CardLargePreview(
                        option = opt,
                        name = previewName,
                        uid = previewUid,
                        avatarUrl = previewAvatar,
                        cardProfile = cardProfile,
                        settled = previewSettled,
                        modifier = (if (isLandscape) Modifier.width(240.dp) else Modifier.fillMaxWidth())
                            .aspectRatio(CardAspectRatio)
                    )
                }
            }
        },
        actions = {
            MgGlassTopBarAction(
                // 与「交换记录 / 厦门设置」等顶栏同款图标
                icon = MgaideIcons.Add,
                contentDescription = tr("添加", ja = "追加", en = "Add", hk = "加入"),
            ) { showRedeem = true }
        }
    ) { innerPadding, nestedScroll ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(nestedScroll)
        ) {
            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    MgInfiniteProgressIndicator()
                }
            } else {
                val currentOption = selectedOption
                if (currentOption != null) {
                    if (isLandscape) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = innerPadding.calculateTopPadding() + SecondaryPageContentTopPadding)
                        ) {
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(
                                    // 2026-12-05：横屏卡列随左栏让位
                                    start = 20.dp + com.sennagiapp.mgaide.ui.home.LocalRailContentInset.current,
                                    end = 20.dp,
                                    bottom = 24.dp + navBarPadding
                                ),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(
                                    count = options.size,
                                    key = { options[it].key }
                                ) { index ->
                                    val option = options[index]
                                    Box(modifier = Modifier.width(220.dp)) {
                                        CardListItem(
                                            option = option,
                                            selected = option.key == currentOption.key,
                                            name = previewName,
                                            uid = previewUid,
                                            avatarUrl = previewAvatar,
                                            cardProfile = cardProfile,
                                            onClick = { applyOption(option) }
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                // 2026-12-05：竖屏卡网格随左栏让位
                                start = 20.dp + com.sennagiapp.mgaide.ui.home.LocalRailContentInset.current,
                                top = innerPadding.calculateTopPadding() + SecondaryPageContentTopPadding,
                                end = 20.dp,
                                bottom = 24.dp + navBarPadding
                            ),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(options, key = { it.key }) { option ->
                                CardListItem(
                                    option = option,
                                    selected = option.key == currentOption.key,
                                    name = previewName,
                                    uid = previewUid,
                                    avatarUrl = previewAvatar,
                                    cardProfile = cardProfile,
                                    onClick = { applyOption(option) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRedeem) {
        CardRedeemSheet(
            context = context,
            catalogUrl = WebCardDefaults.DefaultManifestUrl,
            onDismissRequest = { showRedeem = false },
            onRedeemSuccess = { manifestId, manifestUrl, manifestRawJson, _ ->
                scope.launch {
                    WebCardStore.unlockCardSuspend(context, manifestId)
                    if (!manifestUrl.isNullOrBlank()) {
                        WebCardStore.setManifestUrlByIdSuspend(context, manifestId, manifestUrl)
                    }
                    WebCardStore.setManifestJsonByIdSuspend(context, manifestId, manifestRawJson)
                    unlockedIds = WebCardStore.getUnlockedCardIdsSuspend(context)
                }
            }
        )
    }
}
