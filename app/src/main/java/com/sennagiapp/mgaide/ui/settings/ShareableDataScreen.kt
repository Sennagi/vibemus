package com.sennagiapp.mgaide.ui.settings

import com.sennagiapp.mgaide.MGAideApplication
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.sennagiapp.mgaide.data.radar.RadarCaptureStore
import com.sennagiapp.mgaide.data.radar.RadarChat
import com.sennagiapp.mgaide.data.radar.RadarPeerStore
import com.sennagiapp.mgaide.data.radar.RadarPrefs
import com.sennagiapp.mgaide.data.share.MgaBackRecognize
import com.sennagiapp.mgaide.data.share.MgaBackup
import com.sennagiapp.mgaide.data.share.ShareableDataStore
import com.sennagiapp.mgaide.data.share.ShareableUser
import com.sennagiapp.mgaide.ui.components.MgaideTabRow
import com.sennagiapp.mgaide.ui.components.MgInfiniteProgressIndicator
import com.sennagiapp.mgaide.ui.components.MgListPage
import com.sennagiapp.mgaide.ui.components.MiuixIndicationProvider
import com.sennagiapp.mgaide.ui.components.WindowDialogBackGate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.nav.gesture.WindowNavigationEventBridge
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.sennagiapp.mgaide.ui.components.MgaideWindowDialog
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.components.MgDialogTextButton

/** 导入的两阶段状态（Idle → 识别中 → 导入中 → Idle） */
private enum class ImportStage { Idle, Recognizing, Importing }

private data class ImportDialogState(val title: String, val message: String)

/**
 * 可共享数据页（账号页入口）。
 *
 * - 导出：与某用户交换的名片 + 雷达私聊（蓝牙/局域网）+ 擦肩留言，打包成
 *   `.mgaback` 写入 `Download/MG Aide`（页面骨架复制群聊推荐页改造）。
 * - 导入：系统文件选择器选包 → 识别中（完整性/版本/类型/UID 校验）→ 导入中（合并落库）→ 成功弹窗。
 */
@Composable
fun ShareableDataScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val musicViewModel = MGAideApplication.instance.sharedMusicViewModel
    val mgProfile by musicViewModel.mgProfile.collectAsState()

    var tabIndex by rememberSaveable { mutableIntStateOf(0) } // 0=导入 1=导出

    // 落盘数据装载（与雷达页同口径：三个 Store 都要先 load 才有数据）
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { RadarCaptureStore.load(context) }
        RadarPeerStore.ensureLoaded(context)
        RadarChat.init(context)
    }
    val users by remember { ShareableDataStore.observeShareableUsers(context) }
        .collectAsState(initial = emptyList())

    // ── 导出状态 ──
    var exportTarget by remember { mutableStateOf<ShareableUser?>(null) }
    var exportedFileName by remember { mutableStateOf<String?>(null) }

    // ── 导入状态 ──
    var importStage by remember { mutableStateOf(ImportStage.Idle) }
    var importDialog by remember { mutableStateOf<ImportDialogState?>(null) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                handlePickedFile(
                    context = context,
                    uri = uri,
                    currentUid = mgProfile?.uid,
                    onStage = { importStage = it },
                    showDialog = { importDialog = it },
                )
            }
        }
    }

    MgListPage(
        title = tr("可共享数据", ja = "共有データ", en = "Shared data", hk = "可共享數據"),
        onBack = onBack,
        // 融合型列表：行间无间距，相邻行拼成整块卡片（参考我的下载页）
        itemSpacing = 0.dp,
        topBarBottomContent = {
            // 2026-11-27 用户口径「可共享数据页也是」：换成全局统一的玻璃轨道 tab
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = com.sennagiapp.mgaide.ui.components.GlassTabTopBarHorizontalPadding)) {
                com.sennagiapp.mgaide.ui.components.MgGlassTabRow(
                    tabs = listOf(
                        tr("导入", ja = "読み込み", en = "Import", hk = "導入"),
                        tr("导出", ja = "書き出し", en = "Export", hk = "導出"),
                    ),
                    selectedIndex = tabIndex,
                    onSelect = { tabIndex = it },
                    segmented = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    ) {
        if (tabIndex == 0) {
            // ── 导入页：居中的导入按钮；识别/导入两阶段变形成加载动画 ──
            item(key = "import") {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(top = 140.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    when (importStage) {
                        ImportStage.Idle -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            MgDialogTextButton(
                                text = tr("导入", ja = "読み込む", en = "Import", hk = "導入"),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 60.dp)
                                    .height(52.dp),
                                onClick = { filePicker.launch(arrayOf("*/*")) },
                                role = GlassDialogButtonRole.Primary,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = tr(
                                    "仅支持 .mgaback 数据包，且归属 UID 需与当前登录账号一致",
                                    ja = ".mgaback 形式のみ対応。UID がログイン中のアカウントと一致する必要があります",
                                    en = ".mgaback files only, and the owner UID must match your account",
                                    hk = "只支援 .mgaback 數據包，而且歸屬 UID 要同當前登入帳號一致"
                                ),
                                fontSize = 12.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                textAlign = TextAlign.Center,
                            )
                        }
                        ImportStage.Recognizing -> ImportProgress(
                            label = tr("识别中", ja = "確認中", en = "Checking", hk = "識別中")
                        )
                        ImportStage.Importing -> ImportProgress(
                            label = tr("导入中", ja = "読み込み中", en = "Importing", hk = "導入中")
                        )
                    }
                }
            }
        } else {
            // ── 导出页：可导出数据的用户列表（头像 / 用户名 / UID） ──
            if (users.isEmpty()) {
                item(key = "empty") {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 96.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = tr(
                                "暂无可共享的数据\n交换名片或使用雷达后，这里会出现对方",
                                ja = "共有できるデータがありません\n名刺を交換するかレーダーを使うと、ここに相手が表示されます",
                                en = "Nothing to share yet\nExchange a card or use Radar and the person shows up here",
                                hk = "暫無可共享嘅數據\n交換名片或者用雷達之後，呢度會出現對方"
                            ),
                            fontSize = 14.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                // 融合型列表（参考我的下载页）：行间无间距，每行自带分段圆角底色，
                // 相邻行拼成一张合并大卡片
                items(count = users.size, key = { users[it].uid }) { index ->
                    val rowShape = when {
                        users.size == 1 -> RoundedCornerShape(20.dp)
                        index == 0 -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                        index == users.lastIndex -> RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)
                        else -> RoundedCornerShape(0.dp)
                    }
                    ShareableUserRow(
                        user = users[index],
                        rowShape = rowShape,
                        onClick = { exportTarget = users[index] },
                    )
                }
            }
        }
    }

    // ── 导出确认弹窗（与更新弹窗同款：左取消右导出） ──
    exportTarget?.let { target ->
        ShareExportConfirmDialog(
            target = target,
            onDismiss = { exportTarget = null },
            onExport = {
                scope.launch {
                    val result = ShareableDataStore.exportUserData(
                        context = context,
                        uid = target.uid,
                        // 导出方（"我"）的身份与当下面貌：导入方视角镜像时记录的"对方"就是导出方
                        ownerUid = mgProfile?.uid,
                        ownerName = mgProfile?.username,
                        ownerAvatar = mgProfile?.avatarUrl,
                        ownerCard = musicViewModel.getMyIdentityCard(),
                    )
                    exportTarget = null
                    result.onSuccess { exportedFileName = it }
                        .onFailure {
                            Toast.makeText(
                                context,
                                it.message ?: tr("导出失败", ja = "書き出しに失敗", en = "Export failed", hk = "導出失敗"),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                }
            },
        )
    }

    // ── 导出成功弹窗 ──
    exportedFileName?.let { fileName ->
        ShareMessageDialog(
            title = tr("导出成功", ja = "書き出し完了", en = "Export complete", hk = "導出成功"),
            message = tr(
                "已生成 $fileName\n位于 ${ShareableDataStore.DOWNLOAD_DIR_HINT}",
                ja = "$fileName を作成しました\n保存先：${ShareableDataStore.DOWNLOAD_DIR_HINT}",
                en = "Created $fileName\nSaved to ${ShareableDataStore.DOWNLOAD_DIR_HINT}",
                hk = "已生成 $fileName\n喺 ${ShareableDataStore.DOWNLOAD_DIR_HINT}"
            ),
            onDismiss = { exportedFileName = null },
        )
    }

    // ── 导入结果弹窗 ──
    importDialog?.let { dialog ->
        ShareMessageDialog(title = dialog.title, message = dialog.message, onDismiss = { importDialog = null })
    }
}

private suspend fun handlePickedFile(
    context: Context,
    uri: Uri,
    currentUid: String?,
    onStage: (ImportStage) -> Unit,
    showDialog: (ImportDialogState) -> Unit,
) {
    fun fail(title: String, message: String) {
        onStage(ImportStage.Idle)
        showDialog(ImportDialogState(title, message))
    }

    val picked = ShareableDataStore.readPickedFile(context, uri)
    if (picked == null) {
        fail(
            tr("无法导入", ja = "読み込めません", en = "Can't import", hk = "無法導入"),
            tr("文件读取失败，请重试", ja = "ファイルを読み取れませんでした。再試行してください", en = "Couldn't read the file. Try again", hk = "檔案讀取失敗，請重試")
        )
        return
    }
    val (fileName, bytes) = picked
    // 只允许本 app 的后缀：其它文件在扩展名处即被挡下
    if (!fileName.endsWith(MgaBackup.FILE_EXTENSION, ignoreCase = true)) {
        fail(
            tr("无法导入", ja = "読み込めません", en = "Can't import", hk = "無法導入"),
            tr("这个文件不是本app数据包", ja = "このファイルは本アプリのデータではありません", en = "This file isn't an app data package", hk = "呢個檔案唔係本 app 數據包")
        )
        return
    }
    // 「识别中」：完整性（GCM 认证标签）/ 数据版本与类型 / UID 比对
    onStage(ImportStage.Recognizing)
    val outcome = withContext(Dispatchers.Default) {
        ShareableDataStore.recognizeUserData(bytes, currentUid)
    }
    when (outcome) {
        is MgaBackRecognize.Ready -> {
            // 「导入中」：合并落库（名片 upsert / 私聊按时间戳并集 / 擦肩留言并集+墓碑）
            onStage(ImportStage.Importing)
            val counts = ShareableDataStore.applyImport(context, outcome.payload)
            onStage(ImportStage.Idle)
            showDialog(
                ImportDialogState(
                    title = tr("导入成功", ja = "読み込み完了", en = "Import complete", hk = "導入成功"),
                    message = tr(
                        "已导入名片 ${counts.cards} 张、私聊消息 ${counts.messages} 条、" +
                            "擦肩留言 ${counts.captures} 条、媒体文件 ${counts.media} 个。",
                        ja = "名刺 ${counts.cards} 件、メッセージ ${counts.messages} 件、" +
                            "すれ違いメッセージ ${counts.captures} 件、メディア ${counts.media} 件を読み込みました。",
                        en = "Imported ${counts.cards} cards, ${counts.messages} messages, " +
                            "${counts.captures} pass-by notes and ${counts.media} media files.",
                        hk = "已導入名片 ${counts.cards} 張、私聊訊息 ${counts.messages} 條、" +
                            "擦肩留言 ${counts.captures} 條、媒體檔案 ${counts.media} 個。"
                    ),
                ),
            )
        }
        MgaBackRecognize.NotOurPackage -> fail(
            tr("无法导入", ja = "読み込めません", en = "Can't import", hk = "無法導入"),
            tr("这个文件不是本app数据包", ja = "このファイルは本アプリのデータではありません", en = "This file isn't an app data package", hk = "呢個檔案唔係本 app 數據包")
        )
        MgaBackRecognize.Corrupted -> fail(
            tr("无法导入", ja = "読み込めません", en = "Can't import", hk = "無法導入"),
            tr("文件已损坏或已被篡改，无法导入", ja = "ファイルが破損または改ざんされています", en = "The file is damaged or has been tampered with", hk = "檔案已損壞或者俾人改過，無法導入")
        )
        MgaBackRecognize.NotLoggedIn -> fail(
            tr("无法导入", ja = "読み込めません", en = "Can't import", hk = "無法導入"),
            tr("请先在账号页登录后再导入", ja = "先にアカウント画面でログインしてください", en = "Sign in on the Account page first", hk = "請先喺帳號頁登入再導入")
        )
        MgaBackRecognize.NeedsReexport ->
            fail(
                tr("无法导入", ja = "読み込めません", en = "Can't import", hk = "無法導入"),
                tr(
                    "该数据包由旧版本导出、缺少归属信息，请让对方更新后重新导出",
                    ja = "古いバージョンで書き出されたため所有者情報がありません。相手に更新を促し、再書き出ししてもらってください",
                    en = "Exported by an older version without owner info. Ask them to update and export again",
                    hk = "呢個數據包由舊版本導出、缺少歸屬資料，請對方更新之後重新導出"
                )
            )
        is MgaBackRecognize.AccountMismatch ->
            fail(
                tr("无法导入", ja = "読み込めません", en = "Can't import", hk = "無法導入"),
                tr(
                    "该数据包属于 UID${outcome.ownerUid}，与当前登录账号不一致",
                    ja = "このデータは UID${outcome.ownerUid} のもので、ログイン中のアカウントと一致しません",
                    en = "This package belongs to UID ${outcome.ownerUid}, which doesn't match your account",
                    hk = "呢個數據包屬於 UID${outcome.ownerUid}，同當前登入帳號唔一致"
                )
            )
        is MgaBackRecognize.NeedsNewerApp ->
            fail(
                tr("无法导入", ja = "読み込めません", en = "Can't import", hk = "無法導入"),
                if (outcome.requiredVersion.isBlank()) {
                    tr(
                        "该数据包来自更新版本的应用，请更新最新版后导入",
                        ja = "新しいバージョンのデータです。アプリを最新版に更新してから読み込んでください",
                        en = "This package comes from a newer version. Update the app and try again",
                        hk = "呢個數據包來自更新版本嘅 app，請更新到最新版再導入"
                    )
                } else {
                    tr(
                        "请更新最新版后导入，该数据最低要求版本：${outcome.requiredVersion}",
                        ja = "最新版に更新してから読み込んでください。必要なバージョン：${outcome.requiredVersion}",
                        en = "Update the app to import. Required version: ${outcome.requiredVersion}",
                        hk = "請更新到最新版再導入，呢個數據最低要求版本：${outcome.requiredVersion}"
                    )
                },
            )
    }
}

/** 识别/导入阶段的加载动画（文章推荐页同款无限指示器 + 阶段文案） */
@Composable
private fun ImportProgress(label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        MgInfiniteProgressIndicator()
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = label,
            fontSize = 15.sp,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }
}

/** 导出列表行：头像 / 用户名 / UID（融合型列表：按 [rowShape] 分段圆角拼成整卡） */
@Composable
private fun ShareableUserRow(user: ShareableUser, rowShape: RoundedCornerShape, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(rowShape)
            .background(MiuixTheme.colorScheme.surfaceContainer, rowShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MiuixTheme.colorScheme.surface),
                contentAlignment = Alignment.Center,
            ) {
                if (!user.avatarUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(user.avatarUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = null,
                        modifier = Modifier.size(44.dp),
                    )
                } else {
                    Text(
                        text = user.name.trim().firstOrNull()?.toString().orEmpty(),
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = user.name,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onBackground,
                    fontSize = 16.sp,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "UID：${user.uid}",
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    fontSize = 13.sp,
                )
            }
        }
}

/** 导出确认弹窗：与更新弹窗同款（WindowDialog，左取消右导出） */
@Composable
private fun ShareExportConfirmDialog(
    target: ShareableUser,
    onDismiss: () -> Unit,
    onExport: () -> Unit,
) {
    val hapticFeedback = LocalHapticFeedback.current
    var showDialog by remember { mutableStateOf(true) }
    var pendingAction by remember { mutableStateOf<() -> Unit>(onDismiss) }
    // 等退出动画播完再执行动作，避免动画被截断
    LaunchedEffect(showDialog) {
        if (!showDialog) {
            delay(400)
            pendingAction()
        }
    }
    val dismiss: (() -> Unit) -> Unit = { after -> pendingAction = after; showDialog = false }

    MgaideWindowDialog(
        show = showDialog,
        title = tr("导出数据", ja = "データを書き出す", en = "Export data", hk = "導出數據"),
        summary = "${target.name} · UID：${target.uid}",
        onDismissRequest = { pendingAction = onDismiss; showDialog = false },
    ) {
        WindowNavigationEventBridge()
        WindowDialogBackGate { pendingAction = onDismiss; showDialog = false }
        MiuixIndicationProvider {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = tr(
                        "将导出与该用户交换的名片、雷达私聊（蓝牙/局域网，含图片/语音/文件）" +
                            "与擦肩留言记录，生成 .mgaback 数据包保存到 ${ShareableDataStore.DOWNLOAD_DIR_HINT}。",
                        ja = "この相手と交換した名刺、レーダーでのメッセージ（Bluetooth/LAN、画像・音声・ファイルを含む）、" +
                            "すれ違いメッセージを .mgaback として書き出し、${ShareableDataStore.DOWNLOAD_DIR_HINT} に保存します。",
                        en = "Exports the cards you exchanged with this person, Radar chats " +
                            "(Bluetooth/LAN, including images, voice and files) and pass-by notes " +
                            "as a .mgaback package saved to ${ShareableDataStore.DOWNLOAD_DIR_HINT}.",
                        hk = "會導出同呢位用戶交換嘅名片、雷達私聊（藍牙/區域網，包括圖片/語音/檔案）" +
                            "同擦肩留言記錄，生成 .mgaback 數據包存去 ${ShareableDataStore.DOWNLOAD_DIR_HINT}。"
                    ),
                    fontSize = 14.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Spacer(modifier = Modifier.height(20.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MgDialogTextButton(
                        text = tr("取消", ja = "キャンセル", en = "Cancel", hk = "取消"),
                        modifier = Modifier.weight(1f),
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                            dismiss(onDismiss)
                        },
                        role = GlassDialogButtonRole.Normal,
                    )
                    MgDialogTextButton(
                        text = tr("导出", ja = "書き出す", en = "Export", hk = "導出"),
                        modifier = Modifier.weight(1f),
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                            dismiss(onExport)
                        },
                        role = GlassDialogButtonRole.Primary,
                    )
                }
            }
        }
    }
}

/** 单按钮提示弹窗（miuix WindowDialog） */
@Composable
private fun ShareMessageDialog(title: String, message: String, onDismiss: () -> Unit) {
    var showDialog by remember { mutableStateOf(true) }
    var pendingAction by remember { mutableStateOf<() -> Unit>(onDismiss) }
    LaunchedEffect(showDialog) {
        if (!showDialog) {
            delay(400)
            pendingAction()
        }
    }
    val dismiss: (() -> Unit) -> Unit = { after -> pendingAction = after; showDialog = false }

    MgaideWindowDialog(
        show = showDialog,
        title = title,
        onDismissRequest = { pendingAction = onDismiss; showDialog = false },
    ) {
        WindowNavigationEventBridge()
        WindowDialogBackGate { pendingAction = onDismiss; showDialog = false }
        MiuixIndicationProvider {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = message,
                    fontSize = 14.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Spacer(modifier = Modifier.height(20.dp))
                // 2026-11-23 用户要求「悬浮弹窗升级为 miuix 的新样式」：
                // 按钮从旧版 miuix Button 换成 GlassDialogButton（Primary 角色 = 主题强调色），
                // 与 GlassDialog 的玻璃面板配套。
                GlassDialogButton(
                    onClick = { dismiss(onDismiss) },
                    modifier = Modifier.fillMaxWidth(),
                    role = GlassDialogButtonRole.Primary,
                ) {
                    Text(
                        text = tr("知道了", ja = "OK", en = "OK", hk = "知道喇"),
                        style = MiuixTheme.textStyles.button,
                    )
                }
            }
        }
    }
}
