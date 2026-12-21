package com.sennagiapp.mgaide.data

/**
 * 发表评论的结果（两个平台共用）。
 *
 * @param ok 是否发送成功
 * @param message 失败原因 / 成功提示，可直接展示给用户
 * @param commentId 服务端返回的评论 id（本地立即插入列表时作 key；取不到由 UI 兜底生成）
 */
data class CommentSendResult(
    val ok: Boolean,
    val message: String,
    val commentId: String? = null,
)
