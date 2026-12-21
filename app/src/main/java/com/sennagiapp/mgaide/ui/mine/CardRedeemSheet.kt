package com.sennagiapp.mgaide.ui.mine

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
import top.yukonga.miuix.kmp.basic.CardDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.MaterialTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.basic.Button
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.consumeAllChanges
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.gson.Gson
import com.google.gson.JsonParser
import com.sennagiapp.mgaide.data.model.WebCardManifest
import com.sennagiapp.mgaide.data.repository.WebCardManifestRepository
import com.sennagiapp.mgaide.ui.components.MgaideWindowDialog
import com.sennagiapp.mgaide.ui.components.MiuixIndicationProvider
import top.yukonga.miuix.kmp.nav.gesture.WindowNavigationEventBridge
import com.sennagiapp.mgaide.ui.components.WindowDialogBackGate
import com.sennagiapp.mgaide.webcard.WebCardRedeemResult
import com.sennagiapp.mgaide.webcard.validateRedeemCode
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import com.sennagiapp.mgaide.ui.theme.MgaideIcons
import com.sennagiapp.mgaide.data.local.AppJson
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.components.MgDialogTextButton

@Composable
fun CardRedeemSheet(
    context: Context,
    catalogUrl: String,
    onDismissRequest: () -> Unit,
    onRedeemSuccess: (manifestId: String, manifestUrl: String?, manifestRawJson: String, manifest: WebCardManifest) -> Unit
) {
    val scope = rememberCoroutineScope()
    val shakeX = remember { Animatable(0f) }
    var showSheet by remember { mutableStateOf(true) }
    var pendingDismiss by remember { mutableStateOf(onDismissRequest) }

    LaunchedEffect(showSheet) {
        if (!showSheet) {
            delay(400)
            pendingDismiss()
        }
    }

    val dismiss: (() -> Unit) -> Unit = { after ->
        pendingDismiss = after
        showSheet = false
    }

    var code by remember { mutableStateOf("") }
    var checking by remember { mutableStateOf(false) }
    var success by remember { mutableStateOf(false) }
    var inputErrorFlash by remember { mutableStateOf(false) }
    var successSubtitle by remember { mutableStateOf<String?>(null) }
    var successStyle by remember { mutableStateOf<Int?>(null) }
    var successCardId by remember { mutableStateOf<String?>(null) }

    val title = if (success) tr("兑换成功", ja = "交換しました", en = "Redeemed", hk = "兌換成功") else tr("兑换卡面", ja = "カードと交換", en = "Redeem card face", hk = "兌換卡面")

    MgaideWindowDialog(
        show = showSheet,
        title = title,
        onDismissRequest = { dismiss(onDismissRequest) }
    ) {
        WindowNavigationEventBridge()
        WindowDialogBackGate { dismiss(onDismissRequest) }
        MiuixIndicationProvider {
            // 不叠 imePadding：本 Activity 已 adjustResize，miuix DialogContent 也自带
            // imePadding，内容再让一次是重复补偿，首次弹键盘会「顶上去又掉回」。
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (!success) {
                        val inputTextColor = if (inputErrorFlash) Color(0xFFD32F2F) else MaterialTheme.colorScheme.onSurface

                        // 与住宅/留言弹窗（MineScreen editField 弹窗）同款 Miuix TextField 配色，
                        // 不用 GlassTextField —— 玻璃输入框的取色底会按动态取色泛绿。
                        // 报错变红仍走 textStyle 覆盖。
                        TextField(
                            value = code,
                            onValueChange = { if (!checking) code = it.take(64) },
                            singleLine = true,
                            textStyle = TextStyle(color = inputTextColor, fontSize = 16.sp),
                            label = tr("请输入兑换码", ja = "コードを入力", en = "Enter a code", hk = "請輸入兌換碼"),
                            useLabelAsPlaceholder = true,
                            enabled = !checking,
                            cornerRadius = 20.dp,
                            colors = TextFieldDefaults.textFieldColors(
                                backgroundColor = MiuixTheme.colorScheme.surface,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .heightIn(min = 56.dp)
                                .graphicsLayer { translationX = shakeX.value },
                        )
                    } else {
                        val style = successStyle ?: 0
                        val titleText = successSubtitle?.takeIf { it.isNotBlank() }
                                ?: tr("新卡面", ja = "新しいカード", en = "New card face", hk = "新卡面")
                        var assetsReady by remember(style, titleText) { mutableStateOf(false) }
                        var spinCompleted by remember(style, titleText) { mutableStateOf(false) }
                        val spinAnim = remember(style, titleText) { Animatable(0f) }
                        val alphaAnim = remember(style, titleText) { Animatable(0f) }
                        val scaleAnim = remember(style, titleText) { Animatable(0.85f) }

                        LaunchedEffect(style, titleText) {
                            spinCompleted = false
                            assetsReady = false
                            spinAnim.snapTo(0f)
                            alphaAnim.snapTo(0f)
                            scaleAnim.snapTo(0.85f)
                            snapshotFlow { assetsReady }.filter { it }.first()
                            launch {
                                alphaAnim.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
                                )
                            }
                            launch {
                                scaleAnim.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
                                )
                            }
                            spinAnim.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing)
                            )
                            spinCompleted = true
                        }

                        val baseRotationY = spinAnim.value * 720f
                        val alpha = alphaAnim.value
                        val scale = scaleAnim.value

                        val context = LocalContext.current
                        val (tiltXRaw, tiltYRaw, touchModifierRaw) = rememberCardTiltState(
                            enabled = spinCompleted,
                            context = context
                        )
                        val tiltX = tiltXRaw
                        val tiltY = tiltYRaw

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val cardVerticalInset = 24.dp
                            Spacer(modifier = Modifier.height(cardVerticalInset))

                            val cardShape = identityCardScaledShape(16.dp)

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.81f)
                                    .aspectRatio(1.6f)
                                    .alpha(alpha)
                                    .graphicsLayer {
                                        rotationY = baseRotationY
                                        scaleX = scale
                                        scaleY = scale
                                    }
                                    .shadow(
                                        elevation = 18.dp,
                                        shape = cardShape,
                                        ambientColor = Color.Black.copy(alpha = 0.5f),
                                        spotColor = Color.Black.copy(alpha = 0.7f)
                                    )
                                    .then(touchModifierRaw),
                                contentAlignment = Alignment.Center
                            ) {
                                IdentityCard(
                                    name = titleText,
                                    uid = "----",
                                    avatarUrl = null,
                                    style = style,
                                    webCardId = successCardId,
                                    message = tr("已解锁新卡面", ja = "新しいカードを解除しました", en = "New card face unlocked", hk = "已解鎖新卡面"),
                                    modifier = Modifier.fillMaxSize(),
                                    shape = cardShape,
                                    enableFlip = true,
                                    enableGlare = true,
                                    enableCraft = true,
                                    tiltXDeg = if (spinCompleted) tiltX else 0f,
                                    tiltYDeg = tiltY,
                                    deferEnterUntilLoaded = false,
                                    onAssetsReadyChanged = { assetsReady = it }
                                )
                            }
                            Spacer(modifier = Modifier.height(cardVerticalInset))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!success) {
                        MgDialogTextButton(
                            text = tr("取消", ja = "キャンセル", en = "Cancel", hk = "取消"),
                            onClick = { dismiss(onDismissRequest) },
                            modifier = Modifier.weight(1f),
                        )
                        MgDialogTextButton(
                            text = tr("确认", ja = "OK", en = "OK", hk = "確認"),
                            modifier = Modifier.weight(1f),
                            onClick = {
                                if (checking) return@MgDialogTextButton
                                if (success) {
                                onDismissRequest()
                                return@MgDialogTextButton
                                }
                                inputErrorFlash = false
                                checking = true
                                scope.launch {
                                    val repo = WebCardManifestRepository(context = context)
                                    val gson = AppJson.gson
                                    val catalogFetch = repo.fetchManifest(catalogUrl)
                                    val rootManifest = catalogFetch.manifest
                                    val rootRaw = catalogFetch.rawJson

                                    val candidates = buildList {
                                        if (!rootRaw.isNullOrBlank()) {
                                            addAll(parseTopLevelCardsCandidates(rootRaw, gson))
                                        }
                                        val rootId = rootManifest?.id?.trim().takeIf { !it.isNullOrBlank() }
                                        if (!rootId.isNullOrBlank() && rootManifest != null && rootRaw != null) {
                                            // Support a catalog that is itself a single manifest object.
                                            if (none { it.manifestId == rootId }) {
                                                add(
                                                    ParsedCandidate(
                                                        manifestId = rootId,
                                                        manifestUrl = catalogUrl,
                                                        manifest = rootManifest,
                                                        manifestRawJson = rootRaw
                                                    )
                                                )
                                            }
                                        }
                                    }

                                    var lastFailure: WebCardRedeemResult.Failure? = null
                                    for (candidate in candidates) {
                                        val (manifest, manifestRaw) =
                                            if (candidate.manifest != null && candidate.manifestRawJson != null) {
                                                candidate.manifest to candidate.manifestRawJson
                                            } else if (!candidate.manifestUrl.isNullOrBlank()) {
                                                val fetched = repo.fetchManifest(candidate.manifestUrl!!)
                                                fetched.manifest to fetched.rawJson
                                            } else {
                                                null to null
                                            }

                                        val result =
                                            if (manifest == null || manifestRaw == null) {
                                                WebCardRedeemResult.Failure(tr("网络错误", ja = "ネットワークエラー", en = "Network error", hk = "網絡錯誤"))
                                            } else {
                                                validateRedeemCode(manifest = manifest, codeInput = code)
                                            }

                                        when (result) {
                                            is WebCardRedeemResult.Success -> {
                                                if (manifest == null || manifestRaw == null) continue
                                                val id = manifest.id?.trim()?.takeIf { it.isNotBlank() } ?: candidate.manifestId
                                                val urlToStore = candidate.manifestUrl?.takeIf { it.isNotBlank() } ?: catalogUrl
                                                onRedeemSuccess(id, urlToStore, manifestRaw, manifest)
                                                successSubtitle = manifest.title
                                                successStyle = manifest.style ?: 3
                                                successCardId = id
                                                success = true
                                                checking = false
                                                return@launch
                                            }

                                            is WebCardRedeemResult.Failure -> lastFailure = result
                                        }
                                    }

                                    checking = false
                                    inputErrorFlash = true
                                    Toast.makeText(context, lastFailure?.reason ?: tr("兑换失败", ja = "交換に失敗しました", en = "Redemption failed", hk = "兌換失敗"), Toast.LENGTH_SHORT).show()
                                    shakeX.snapTo(0f)
                                    shakeX.animateTo(
                                        targetValue = 0f,
                                        animationSpec = keyframes {
                                            durationMillis = 500
                                            16f at 50
                                            -16f at 100
                                            12f at 150
                                            -12f at 200
                                            8f at 260
                                            -8f at 320
                                            4f at 400
                                            -4f at 460
                                            0f at 500
                                        }
                                    )
                                    inputErrorFlash = false
                                }
                            },
                            role = GlassDialogButtonRole.Primary,
                        )
                    } else {
                        MgDialogTextButton(
                            text = tr("确定", ja = "OK", en = "OK", hk = "確定"),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = onDismissRequest,
                            role = GlassDialogButtonRole.Primary,
                        )
                    }
                }
            }
        }
    }

}

private data class ParsedCandidate(
    val manifestId: String,
    val manifestUrl: String?,
    val manifest: WebCardManifest?,
    val manifestRawJson: String?
)

private fun parseRootStyleOrNull(rawJson: String): Int? {
    val obj = runCatching { JsonParser().parse(rawJson).asJsonObject }.getOrNull() ?: return null
    val el = obj.get("style") ?: return null
    return runCatching { el.asInt }.getOrNull()
}

private fun parseTopLevelCardsCandidates(rawJson: String, gson: Gson): List<ParsedCandidate> {
    val root = runCatching { JsonParser().parse(rawJson) }.getOrNull() ?: return emptyList()

    // Catalog formats we support:
    // 1) { "cards": [ { "manifest": { ... } }, ... ] }
    // 2) [ { ...manifest... }, { ...manifest... } ]
    val arr = when {
        root.isJsonArray -> root.asJsonArray
        root.isJsonObject -> root.asJsonObject.getAsJsonArray("cards")
        else -> null
    } ?: return emptyList()

    val out = ArrayList<ParsedCandidate>(arr.size())
    for (el in arr) {
        val item = runCatching { el.asJsonObject }.getOrNull() ?: continue
        val manifestObj = item.get("manifest")?.let { runCatching { it.asJsonObject }.getOrNull() } ?: item
        val manifestId = manifestObj.get("id")?.let { runCatching { it.asString.trim() }.getOrNull() }?.takeIf { it.isNotBlank() }
            ?: continue
        val inlineRaw = gson.toJson(manifestObj)
        val inlineManifest =
            runCatching { gson.fromJson(inlineRaw, WebCardManifest::class.java) }.getOrNull() ?: continue
        out.add(
            ParsedCandidate(
                manifestId = manifestId,
                manifestUrl = null,
                manifest = inlineManifest,
                manifestRawJson = inlineRaw
            )
        )
    }
    return out
}
