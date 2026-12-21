package com.sennagiapp.mgaide.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 评论列表拖拽的主轴判定（2026-12-09）。
 *
 * 起因：用户反馈「处于评论区时，任何地方下滑都无法再触发下滑关闭播放界面。请你改成只是
 * 滑动评论列表时不触发，其他位置比如手机竖屏时下滑顶部的歌曲控制区域、平板时的左侧正片
 * 区域都继续正常触发」。
 *
 * 根因不是列表消费了事件，而是宿主把**整屏**下拉手势关掉了
 *（`editPanelOpen` 里带了 `commentsPageActive` 一项）。修法是把屏蔽收窄成
 * 「只有列表这块吃掉竖直拖拽」，于是"这一笔归谁"就变成关键判定 —— 错了会出两种故障：
 * 判宽了列表照样关播放界面，判窄了评论页左右滑不动。
 */
class CommentDragAxisTest {

    @Test
    fun `阈值内继续观察，不归属任何一侧`() {
        // 手指刚落下的抖动不该立刻定性，否则指尖一毫米的横移就把列表的竖直滑动让出去了
        assertEquals(DragAxis.None, commentDragAxis(0f, 0f))
        assertEquals(DragAxis.None, commentDragAxis(1f, 1f))
        assertEquals(
            DragAxis.None,
            commentDragAxis(COMMENT_DRAG_AXIS_SLOP_PX, COMMENT_DRAG_AXIS_SLOP_PX),
        )
    }

    @Test
    fun `竖直为主归列表`() {
        // 典型下滑关播放界面的手势：纯竖直
        assertEquals(DragAxis.Vertical, commentDragAxis(0f, 30f))
        assertEquals(DragAxis.Vertical, commentDragAxis(0f, -120f))
        // 斜着划但竖直占优，也归列表 —— 否则列表滚到顶时斜下滑仍会关掉播放界面
        assertEquals(DragAxis.Vertical, commentDragAxis(10f, 40f))
        assertEquals(DragAxis.Vertical, commentDragAxis(-10f, -40f))
    }

    @Test
    fun `横向为主让给翻页`() {
        // 评论页是 pager 的一页，左右滑必须能翻到控制页 / 歌词页
        assertEquals(DragAxis.Horizontal, commentDragAxis(30f, 0f))
        assertEquals(DragAxis.Horizontal, commentDragAxis(-120f, 0f))
        assertEquals(DragAxis.Horizontal, commentDragAxis(40f, 10f))
    }

    @Test
    fun `一侧越阈另一侧在阈内也立即定性`() {
        // 阈值判定是"任一轴越阈就开始定性"，不是"两轴都越阈"
        assertEquals(DragAxis.Vertical, commentDragAxis(0f, COMMENT_DRAG_AXIS_SLOP_PX + 1f))
        assertEquals(DragAxis.Horizontal, commentDragAxis(COMMENT_DRAG_AXIS_SLOP_PX + 1f, 0f))
    }

    @Test
    fun `等量位移时不归竖直`() {
        // 45° 正斜：判给横向（放手）而不是竖直（吃掉）。
        // 理由：误吃掉横滑 = 评论页翻不动，是个比"斜滑关掉播放界面"更显眼的故障；
        // 而真正的下滑几乎不可能一路维持在 45°，几帧内就会分出主次。
        assertEquals(DragAxis.Horizontal, commentDragAxis(40f, 40f))
    }
}
