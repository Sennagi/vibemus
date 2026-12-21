package com.sennagiapp.mgaide.viewmodel.sync

/**
 * 同步里程碑文案的唯一出处（2026-12-08）。
 *
 * ## 为什么单独抽一个文件
 *
 * 「我的」页那颗同步灯靠**匹配中文字符串**判状态（`syncPillStateFromSyncEvent`），
 * 而同步层各处 emit 的文案是散着写的。两边的词表一旦对不上，
 * 灯就永远停在「同步中」—— 用户以为卡死，实际同步早完成了。
 *
 * 这不是假设：我第一版写了个「同步未开启」，不含任何 token，
 * 界面当场卡住。所以文案必须收敛成常量，并让状态判定直接认代码而不是认字。
 *
 * ## 判据
 *
 * 每个出口只 emit 一个 [SyncMilestone]，UI 直接按枚举上灯，
 * 不再对文案做子串匹配。文案本身只作展示与线上取证用。
 */
internal enum class SyncMilestone(
    /** 落库/展示用的中文文案（同步层内部文案，不跟界面语言翻译）。 */
    val message: String,
) {
    /** 拉取后判定云端与本机一致，没有要传的东西。 */
    UP_TO_DATE("同步完成：已是最新"),

    /** 本机独有数据已成功上传。 */
    PUSHED("同步成功：本机改动已上传"),

    /** 拉取失败（网络 / 鉴权 / 服务端异常），本轮不推送。 */
    FAILED_PULL("同步失败：拉取不到云端数据，稍后自动重试"),

    /** 推送失败。 */
    FAILED_PUSH("同步失败：上传未成功，稍后自动重试"),

    /** 同步异常（代码层抛错，不是网络问题）。 */
    FAILED_EXCEPTION("同步失败：出现异常，稍后自动重试"),

    /** 该同步时发现没有账号上下文（未登录）。 */
    FAILED_NO_ACCOUNT("同步失败：账号未登录"),

    /** 用户自己在设置里关了同步。 */
    DISABLED("同步已关闭：请到设置里开启"),

    /** 停机维护期间：只拉不推，本地改动留到维护结束后再上传。 */
    MAINTENANCE("同步维护中：本地改动暂不上传云端"),
}

/**
 * 文案 → 里程碑。给存量 prefs 里的旧文案与线上日志用。
 *
 * 边界值（空串、未知文案、旧版 WebDAV 时代的文案）一律返回 null，
 * 表示「这条不是终态」，UI 不要拿它上灯 —— 停在原状比瞎猜安全。
 */
internal fun syncMilestoneOf(message: String?): SyncMilestone? {
    val m = message?.trim().orEmpty()
    if (m.isBlank()) return null
    // 先精确命中常量（新代码走这条）
    SyncMilestone.entries.firstOrNull { it.message == m }?.let { return it }

    // ── 下面是存量兼容（8.6.667 之前的 emit 没有常量）──
    //
    // ⚠️ 先排掉**过程态**：「拉取中」「上传中」这类是进度播报，不是终态。
    // 第一版没排，「拉取中」被当成「拉取」判成失败，灯直接错色。
    val progressTokens = listOf("同步中", "拉取中", "上传中", "恢复中", "合并中")
    if (progressTokens.any { it in m }) return null

    return when {
        m.contains("无变化") || m.contains("已是最新") ||
            m.contains("同步完成") || m.contains("同步成功") ->
            if (m.contains("上传")) SyncMilestone.PUSHED else SyncMilestone.UP_TO_DATE

        m.contains("未登录") -> SyncMilestone.FAILED_NO_ACCOUNT
        m.contains("关闭") -> SyncMilestone.DISABLED
        m.contains("拉取") -> SyncMilestone.FAILED_PULL
        m.contains("失败") || m.contains("错误") || m.contains("无效") ||
            m.contains("无权限") || m.contains("认证失败") || m.contains("服务器错误") ->
            SyncMilestone.FAILED_PULL
        else -> null
    }
}
