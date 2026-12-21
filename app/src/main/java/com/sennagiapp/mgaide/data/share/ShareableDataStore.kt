package com.sennagiapp.mgaide.data.share

import android.content.ContentValues
import android.content.Context
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.net.Uri
import com.sennagiapp.mgaide.BuildConfig
import com.sennagiapp.mgaide.data.model.IdentityCard
import com.sennagiapp.mgaide.data.radar.RadarCaptureRecord
import com.sennagiapp.mgaide.data.radar.RadarCaptureStore
import com.sennagiapp.mgaide.data.radar.RadarChat
import com.sennagiapp.mgaide.data.radar.RadarPeerProfile
import com.sennagiapp.mgaide.data.radar.RadarPeerStore
import com.sennagiapp.mgaide.data.repository.IdentityCardRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.sennagiapp.mgaide.data.local.AppJson

/** 「可共享数据」导出列表里的一行：一位有数据可导出的用户 */
data class ShareableUser(
    val uid: String,
    val name: String,
    val avatarUrl: String?,
    /** 与该用户相关的各类数据条数 */
    val exchangedCards: Int,
    val chatMessages: Int,
    val captureRecords: Int,
) {
    val hasAnyData: Boolean get() = exchangedCards > 0 || chatMessages > 0 || captureRecords > 0
}

/** 导入「识别」阶段的结果（对应 UI 的「识别中」→「导入中」两阶段流转） */
sealed class MgaBackRecognize {
    /** 识别通过（完整性/版本/类型/UID 全部校验过），等待落库 */
    data class Ready(val payload: MgaBackup.Payload) : MgaBackRecognize()

    /** 不是本 app 的数据包 */
    data object NotOurPackage : MgaBackRecognize()

    /** 数据被破坏或篡改 */
    data object Corrupted : MgaBackRecognize()

    /** 未登录（导入要求与登录账号比对 UID） */
    data object NotLoggedIn : MgaBackRecognize()

    /** 旧版本导出的包，缺少导出方身份（无法做方向镜像），需用最新版重新导出 */
    data object NeedsReexport : MgaBackRecognize()

    /** 数据归属 UID 与当前登录账号不一致 */
    data class AccountMismatch(val ownerUid: String) : MgaBackRecognize()

    /** 数据版本超出本 App 支持范围，需要升级；[requiredVersion] 可能为空（容器超前时给不出） */
    data class NeedsNewerApp(val requiredVersion: String) : MgaBackRecognize()
}

data class MgaBackImportCounts(
    val cards: Int,
    val messages: Int,
    val captures: Int,
    /** 实际落盘的随包媒体文件数 */
    val media: Int = 0,
)

/**
 * 可共享数据的聚合 / 导出 / 导入。
 *
 * 数据范围（与用户口径一致）：
 * - 交换的名片（交换记录页，IdentityCardRepository）
 * - 雷达私聊：蓝牙定向留言（channel="ble"）+ 局域网私聊（channel=null/"lan"），RadarChat
 * - 擦肩留言（雷达「记录」栏，RadarCaptureStore）
 *
 * 三路数据以 **对方 UID** 为键聚合；导出即按 UID 打包成 .mgaback
 * （命名 `UID<uid>_<年.月.日.时.分.秒>.mgaback`，写入 `Download/MG Aide`），
 * 导入时校验包内 UID 与当前登录账号一致后合并入库（三路各自的合并语义见 [applyImport]）。
 */
object ShareableDataStore {

    /** 导出文件的落盘目录提示（真实写入走 MediaStore，相对目录一致） */
    const val DOWNLOAD_DIR_HINT = "Download/MG Aide"

    /** 随包媒体的总预算：超出后剩余媒体跳过（宁缺勿崩；base64 再膨胀 4/3） */
    private const val MEDIA_BUDGET_BYTES = 64L * 1024 * 1024

    // ── 聚合：可导出的用户列表 ────────────────────────────────────────────────

    /**
     * 订阅可共享用户。三路数据源都是响应式流；RadarCaptureStore.records /
     * RadarChat.messages / RadarPeerStore.profiles 需要宿主先 load（与雷达页同口径）。
     */
    fun observeShareableUsers(context: Context): Flow<List<ShareableUser>> {
        val repository = IdentityCardRepository(context)
        return combine(
            repository.observeExchangedCards(),
            RadarChat.messages,
            RadarCaptureStore.records,
            RadarPeerStore.profiles,
        ) { cards, chats, captures, profiles ->
            aggregate(cards, chats, captures, profiles)
        }
    }

    private data class Acc(
        var name: String = "",
        var avatar: String? = null,
        var cards: Int = 0,
        var messages: Int = 0,
        var captures: Int = 0,
    ) {
        val hasAny: Boolean get() = cards > 0 || messages > 0 || captures > 0
    }

    private fun aggregate(
        cards: List<IdentityCard>,
        chats: Map<String, List<RadarChat.ChatMessage>>,
        captures: List<RadarCaptureRecord>,
        profiles: Map<String, RadarPeerProfile>,
    ): List<ShareableUser> {
        val accs = LinkedHashMap<String, Acc>()
        fun accFor(uid: String): Acc = accs.getOrPut(uid) { Acc() }

        // 1) 交换的名片：卡片 id 即对方标识
        cards.forEach { card ->
            if (card.id.isBlank()) return@forEach
            val acc = accFor(card.id)
            acc.cards++
            if (acc.name.isEmpty()) acc.name = card.name
            if (acc.avatar.isNullOrEmpty() && card.avatar.isNotBlank()) acc.avatar = card.avatar
        }
        // 2) 雷达私聊（蓝牙 + 局域网都在同一张 map 里，channel 字段区分）
        chats.forEach { (uid, list) ->
            if (uid.isBlank() || list.isEmpty()) return@forEach
            val acc = accFor(uid)
            acc.messages += list.size
            if (acc.name.isEmpty()) {
                // 对方昵称优先取「对方发来」的消息署名
                acc.name = list.lastOrNull { !it.mine && it.fromName.isNotBlank() }?.fromName.orEmpty()
            }
        }
        // 3) 擦肩记录（记录栏，uid-only）：计数，名字由对端档案补全
        captures.forEach { rec ->
            if (rec.uid.isBlank()) return@forEach
            accFor(rec.uid).captures++
        }
        // 4) 对端档案补全昵称/头像（备注优先，与雷达列表同一显示口径）
        profiles.forEach { (uid, profile) ->
            val acc = accs[uid] ?: return@forEach
            val display = profile.remark?.takeIf { it.isNotBlank() } ?: profile.name.takeIf { it.isNotBlank() }
            if (acc.name.isEmpty() && display != null) acc.name = display
            if (acc.avatar.isNullOrEmpty() && profile.avatarUrl.isNotBlank()) acc.avatar = profile.avatarUrl
        }

        return accs.filterValues { it.hasAny }
            .map { (uid, acc) ->
                ShareableUser(
                    uid = uid,
                    name = acc.name.ifBlank { "MGAide-${uid.takeLast(4)}" },
                    avatarUrl = acc.avatar,
                    exchangedCards = acc.cards,
                    chatMessages = acc.messages,
                    captureRecords = acc.captures,
                )
            }
            .sortedByDescending { it.exchangedCards + it.chatMessages + it.captureRecords }
    }

    // ── 导出 ─────────────────────────────────────────────────────────────────

    /**
     * 导出与 [uid] 相关的全部可共享数据，写入 `Download/MG Aide/UID<uid>_<时间>.mgaback`。
     * 返回生成的文件显示名（成功弹窗展示用）。
     *
     * 私聊消息走 [RadarChat.exportForBackup]：**不做媒体占位化**，保留真实引用，
     * 图片/语音/文件字节由 [collectBackupMedia] 随包携带（总预算 64MB，超出跳过）。
     *
     * owner* 为导出方（"我"）的身份与当下面貌：导入方（= uid 本人）做视角镜像时，
     * 记录的"对方"就是导出方 —— 名片用 [ownerCard] 兜底，
     * 交换当时已随记录记录的（myCardJson / myGreeting）优先。
     */
    suspend fun exportUserData(
        context: Context,
        uid: String,
        ownerUid: String?,
        ownerName: String?,
        ownerAvatar: String?,
        ownerCard: IdentityCard?,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val appContext = context.applicationContext
            val cards = IdentityCardRepository(appContext)
                .getExchangedCards()
                .filter { it.id == uid }
                // dbId 是本机 Room 主键，随包流转会让导入方 update 到别人的行；导入走 cardId+date 去重
                .map { it.copy(dbId = 0) }
            // 备份导出：不占位化，保留真实媒体引用；内联 b64 的旧消息先落盘归一为文件引用
            val messages = RadarChat.exportForBackup(appContext)[uid].orEmpty()
                .map { normalizeBackupMessage(appContext, it) }
            val media = collectBackupMedia(appContext, messages)
            val captures = RadarCaptureStore.load(appContext).filter { it.uid == uid }

            val profile = RadarPeerStore.load(appContext)[uid]
            val name = profile?.remark?.takeIf { it.isNotBlank() }
                ?: profile?.name?.takeIf { it.isNotBlank() }
                ?: messages.lastOrNull { !it.mine && it.fromName.isNotBlank() }?.fromName
                ?: cards.firstOrNull()?.name
                ?: ""
            val avatar = profile?.avatarUrl?.takeIf { it.isNotBlank() }
                ?: cards.lastOrNull()?.avatar?.takeIf { it.isNotBlank() }

            val payload = MgaBackup.Payload(
                dataVersion = 1,
                dataType = MgaBackup.DATA_TYPE_USER_SHARE,
                minAppVersion = BuildConfig.VERSION_NAME,
                exportedAt = System.currentTimeMillis(),
                uid = uid,
                name = name,
                avatar = avatar,
                ownerUid = ownerUid.orEmpty(),
                ownerName = ownerName.orEmpty(),
                ownerAvatar = ownerAvatar,
                ownerCard = ownerCard,
                cards = cards,
                messages = messages,
                captures = captures,
                media = media,
            )
            val bytes = MgaBackup.encode(payload)

            val stamp = SimpleDateFormat("yyyy.M.d.H.m.s", Locale.US).format(Date())
            val displayName = "UID${uid}_${stamp}${MgaBackup.FILE_EXTENSION}"
            writeToDownloads(appContext, displayName, bytes)
            displayName
        }
    }

    /** MediaStore Downloads 写入（minSdk 30，无需旧版分支），相对目录 `Download/MG Aide` */
    private fun writeToDownloads(context: Context, displayName: String, bytes: ByteArray) {
        val resolver = context.contentResolver
        val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/octet-stream")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/MG Aide")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(collection, values) ?: error("无法在下载目录创建文件")
        try {
            resolver.openOutputStream(uri)?.use { it.write(bytes) }
                ?: error("下载目录文件写入失败")
            resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        } catch (e: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            throw e
        }
    }

    /** 内联 b64 的历史消息归一为文件引用（storeMedia 以内容 md5 命名，导入后引用一致） */
    private fun normalizeBackupMessage(
        context: Context,
        msg: RadarChat.ChatMessage,
    ): RadarChat.ChatMessage {
        val body = RadarChat.parseBody(msg.text)
        val fileRef: String = when (body) {
            is RadarChat.MsgBody.Image -> body.file
                ?: body.b64?.let { RadarChat.storeMedia(context, it, "jpg") }
            is RadarChat.MsgBody.Voice -> body.file
                ?: body.b64?.let { RadarChat.storeMedia(context, it, "aac") }
            is RadarChat.MsgBody.File -> body.file
                ?: body.b64?.let { RadarChat.storeMedia(context, it, RadarChat.fileExt(RadarChat.fileName(body.nameB64))) }
            else -> null
        } ?: return msg
        return when (body) {
            is RadarChat.MsgBody.Image -> msg.copy(text = "[img:$fileRef]")
            is RadarChat.MsgBody.Voice -> msg.copy(text = "[voice:$fileRef:${body.seconds}]")
            is RadarChat.MsgBody.File -> {
                val nameB64 = android.util.Base64.encodeToString(
                    RadarChat.fileName(body.nameB64).toByteArray(Charsets.UTF_8),
                    android.util.Base64.NO_WRAP,
                )
                msg.copy(text = "[file:$fileRef:$nameB64]")
            }
            else -> msg
        }
    }

    /** 随包媒体收集：按引用名去重（内容 md5）+ 总量预算，超出预算的媒体跳过 */
    private fun collectBackupMedia(
        context: Context,
        messages: List<RadarChat.ChatMessage>,
    ): List<MgaBackup.MediaEntry> {
        val dir = RadarChat.mediaDir(context)
        val seen = LinkedHashSet<String>()
        var totalBytes = 0L
        val out = mutableListOf<MgaBackup.MediaEntry>()
        messages.forEach { msg ->
            val file = when (val body = RadarChat.parseBody(msg.text)) {
                is RadarChat.MsgBody.Image -> body.file
                is RadarChat.MsgBody.Voice -> body.file
                is RadarChat.MsgBody.File -> body.file
                else -> null
            } ?: return@forEach
            if (file.isBlank() || !seen.add(file)) return@forEach
            val f = java.io.File(dir, file).takeIf { it.isFile } ?: return@forEach
            if (totalBytes + f.length() > MEDIA_BUDGET_BYTES) return@forEach
            totalBytes += f.length()
            val ext = file.substringAfterLast('.', "bin")
                .take(8).filter { it.isLetterOrDigit() }.ifBlank { "bin" }
            out += MgaBackup.MediaEntry(
                file = file,
                ext = ext,
                dataB64 = android.util.Base64.encodeToString(f.readBytes(), android.util.Base64.NO_WRAP),
            )
        }
        return out
    }

    // ── 导入：识别（两阶段中的第一阶段） ─────────────────────────────────────

    /**
     * 「识别中」：解码 + 完整性校验（GCM）+ 数据版本/类型检查 + UID 比对。
     * 全部通过返回 [MgaBackRecognize.Ready]，由调用方进入「导入中」再落库。
     */
    fun recognizeUserData(bytes: ByteArray, currentUid: String?): MgaBackRecognize {
        return when (val decoded = MgaBackup.decode(bytes)) {
            is MgaBackup.DecodeResult.Success -> {
                if (currentUid.isNullOrBlank()) return MgaBackRecognize.NotLoggedIn
                if (decoded.payload.uid != currentUid) {
                    return MgaBackRecognize.AccountMismatch(decoded.payload.uid)
                }
                // 旧版导出的包没有导出方身份，导入侧无法做方向镜像（记录会指向导入者自己）
                if (decoded.payload.ownerUid.isBlank()) return MgaBackRecognize.NeedsReexport
                MgaBackRecognize.Ready(decoded.payload)
            }
            MgaBackup.DecodeResult.NotOurPackage -> MgaBackRecognize.NotOurPackage
            MgaBackup.DecodeResult.Corrupted -> MgaBackRecognize.Corrupted
            is MgaBackup.DecodeResult.NeedsNewerApp ->
                MgaBackRecognize.NeedsNewerApp(decoded.requiredVersion)
        }
    }

    // ── 导入：合并（两阶段中的第二阶段） ─────────────────────────────────────

    /**
     * 「导入中」：把识别通过的载荷做**视角镜像**后合并入库。
     *
     * 包里的三路数据都是"导出方视角下与 uid（= 当前导入者）的交互记录"，直接入库会让
     * 导入方看到自己的名片/自己被捕获的留言。镜像规则（2026-10-24 用户口径）：
     * - 名片：记录的"对方"改为**导出方**；卡面优先用交换当时随记录记录的
     *   （[IdentityCard.myCardJson]），没记录则退导出方当前名片（[MgaBackup.Payload.ownerCard]）。
     *   同 cardId+exchangeDate 已存在的记录（真实交换时导入方自己收到的，更完整）跳过不覆盖。
     * - 私聊：`mine` 翻转（导出方发的在导入方视角是收到的，反之亦然），会话键改为导出方 UID。
     * - 擦肩留言：记录的对方改为导出方；留言优先用捕获当时导出方广播的
     *   （[RadarCaptureRecord.myGreeting]），没记录则退导出方当前留言。
     */
    suspend fun applyImport(context: Context, payload: MgaBackup.Payload): MgaBackImportCounts =
        withContext(Dispatchers.IO) {
            val appContext = context.applicationContext
            val gson = AppJson.gson
            var cardCount = 0
            val repository = IdentityCardRepository(appContext)

            // 先落媒体：消息正文里的 [img:<file>] 引用在导入设备上由同名文件兑现
            //（storeMedia 以内容 md5 命名，与导出方引用名天然一致）
            var mediaCount = 0
            payload.media.forEach { entry ->
                val stored = runCatching {
                    RadarChat.storeMedia(appContext, entry.dataB64, entry.ext)
                }.getOrNull()
                if (stored != null) mediaCount++
            }

            payload.cards.forEach { original ->
                val myCardAtExchange = original.myCardJson
                    ?.takeIf { it.isNotBlank() }
                    ?.let { json -> runCatching { gson.fromJson(json, IdentityCard::class.java) }.getOrNull() }
                val faceCard = myCardAtExchange ?: payload.ownerCard
                val mirrored = IdentityCard(
                    id = payload.ownerUid,
                    name = payload.ownerName.ifBlank { faceCard?.name.orEmpty() },
                    avatar = payload.ownerAvatar ?: faceCard?.avatar.orEmpty(),
                    signature = faceCard?.signature.orEmpty(),
                    exchangeDate = original.exchangeDate,
                    cardStyle = faceCard?.cardStyle,
                    backgroundGradient = faceCard?.backgroundGradient,
                    backgroundImageUrl = faceCard?.backgroundImageUrl,
                    message = faceCard?.message,
                    residence = faceCard?.residence,
                    // 交换地点是双方共享的事件信息，原样保留
                    exchangeCity = original.exchangeCity,
                    exchangeLatitude = original.exchangeLatitude,
                    exchangeLongitude = original.exchangeLongitude,
                )
                if (mirrored.id.isBlank()) return@forEach
                if (repository.findByCardIdAndDate(mirrored.id, mirrored.exchangeDate) != null) {
                    // 导入方已有这条真实交换的记录（当时自己收到的名片）：保留本地，不镜像覆盖
                    return@forEach
                }
                if (repository.saveCard(mirrored.copy(dbId = 0))) cardCount++
            }

            if (payload.messages.isNotEmpty()) {
                val flipped = payload.messages.map { it.copy(mine = !it.mine) }
                // 备份合并：真实媒体优先于本地云同步占位（同一条 at 的占位消息升级为真实消息）
                RadarChat.applyFromBackup(appContext, payload.ownerUid, flipped)
            }

            if (payload.captures.isNotEmpty()) {
                // 记录已降级 uid-only：按导入包的捕获时间重建（名字/头像记录页按 UID 实时解析）
                val mirrored = payload.captures.map { rec ->
                    RadarCaptureRecord(uid = payload.ownerUid, capturedAt = rec.capturedAt)
                }
                RadarCaptureStore.mergeFromSync(appContext, mirrored)
            }

            MgaBackImportCounts(
                cards = cardCount,
                messages = payload.messages.size,
                captures = payload.captures.size,
                media = mediaCount,
            )
        }

    /** 从 SAF Uri 读出文件名与字节（文件名校验扩展名用）；读取失败返回 null */
    fun readPickedFile(context: Context, uri: Uri): Pair<String, ByteArray>? {
        val name = runCatching {
            context.contentResolver.query(
                uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null,
            )?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            }
        }.getOrNull() ?: uri.lastPathSegment.orEmpty()

        val bytes = runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }.getOrNull() ?: return null
        return name to bytes
    }
}
