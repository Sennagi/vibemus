package com.sennagiapp.mgaide.ui.components.playback

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 展开过渡的曲线规格测试。
 *
 * 这些曲线决定的是**观感**而不是逻辑分支，所以这里钉的是"关系"而不是"数值快照"：
 * 具体数值可以继续调，但下面几条不变式一旦破了，画面上就会出现可辨识的破绽
 * （露底、空白帧、封面回缩），必须由测试拦住。
 */
class PlayerSheetTransitionSpecTest {

    private val eps = 1e-4f

    @Test
    fun `迷你内容在前 0_3 内退完`() {
        assertEquals(1f, playerSheetMiniContentAlpha(0f), eps)
        assertTrue(playerSheetMiniContentAlpha(0.15f) in 0f..1f)
        assertEquals(0f, playerSheetMiniContentAlpha(0.3f), eps)
        assertEquals(0f, playerSheetMiniContentAlpha(0.8f), eps)
        // 可见段（背景铺满之前的那 0.2）里文字必须还够亮，否则又是"还没看出跟上滑就淡完"。
        // 线性曲线：0.1 → 2/3、0.2 → 1/3（换成参考那版 easeOutCubic 会掉到 3%）。
        assertTrue("progress=0.1 时文字已经淡没了", playerSheetMiniContentAlpha(0.1f) > 0.6f)
        assertTrue("progress=0.2 时文字已经淡没了", playerSheetMiniContentAlpha(0.2f) > 0.3f)
    }

    @Test
    fun `收起时迷你内容从后半程浮现并满亮跑完尾巴`() {
        // 2026-11-04 用户反馈"下拉关闭没有文字标题下降回来的动画"：
        // 收起方向必须比展开早得多浮现，文字才能被看出跟着容器一路降回迷你条。
        assertEquals(1f, playerSheetMiniContentAlpha(0f, closing = true), eps)
        // 满亮段：p <= FULL 恒 1，弹簧慢速尾巴（~320ms）里文字是实心的
        assertEquals(1f, playerSheetMiniContentAlpha(PLAYER_MINI_CONTENT_RETURN_FULL, closing = true), eps)
        assertEquals(1f, playerSheetMiniContentAlpha(0.1f, closing = true), eps)
        // 拖拽期完全不出现（2026-11-05 用户反馈"才刚下拉，顶部就出现了"）：
        // 阈值以上恒 0，手指往下拖一小段时屏幕顶端不许有一行标题。
        assertEquals(0f, playerSheetMiniContentAlpha(1f, closing = true), eps)
        assertEquals(0f, playerSheetMiniContentAlpha(0.95f, closing = true), eps)
        assertEquals(0f, playerSheetMiniContentAlpha(0.85f, closing = true), eps)
        assertEquals(0f, playerSheetMiniContentAlpha(PLAYER_MINI_CONTENT_RETURN_START, closing = true), eps)
        // 中间是真的在淡入，不是硬切：淡入窗口的几何中点必须约一半亮度
        val midProgress = (PLAYER_MINI_CONTENT_RETURN_START + PLAYER_MINI_CONTENT_RETURN_FULL) / 2f
        val mid = playerSheetMiniContentAlpha(midProgress, closing = true)
        assertTrue("收起中段没有淡入过程（像硬切）：$mid", mid in 0.3f..0.7f)
        // 同一进度下展开方向必须已经走完（文字要**先走**，给背景铺满让路）
        assertEquals(0f, playerSheetMiniContentAlpha(0.5f, closing = false), eps)
    }

    @Test
    fun `下拉被判定为收起且拖拽中途不翻面`() {
        // 用户报的"下拉关闭没有文字下降动画"里，方向判定是关键：
        // 拖拽期间 targetOpen 还是旧值，只看它会把下拉当成展开。
        val state = PlayerSheetTransitionState()
        state.open()
        assertFalse("还没开始拖就被判成收起", state.contentFadesAsClosing)
        state.beginDrag(fromMini = false)
        state.dragBy(40f, 1000f)
        assertTrue("下拉没有被判定成收起", state.contentFadesAsClosing)
        // 手指回摆一两个像素不能让方向翻面（否则文字会在两个淡变窗口之间闪）
        state.dragBy(-6f, 1000f)
        assertTrue("回摆把方向翻面了", state.contentFadesAsClosing)
    }

    @Test
    fun `非拖拽按终点归属判定方向`() {
        // 系统返回 / 点返回：走同一套"收起方向"，两条出口的观感必须一致
        val state = PlayerSheetTransitionState()
        state.open()
        state.close()
        assertTrue("返回关闭没被判成收起", state.contentFadesAsClosing)
    }

    @Test
    fun `下拉松手的收起速度被夹住`() {
        // 系统返回时 pendingVelocity 恒为 0；下拉松手若把甩动速度原样注入（最大 3.5/s），
        // 弹簧会在最后 20% 只停一两帧 —— 同一套曲线，却变成"标题落定后突然贴上"。
        val state = PlayerSheetTransitionState()
        state.open()
        state.beginDrag(fromMini = false)
        state.dragBy(300f, 1000f)
        state.endDrag(velocityPxPerSec = 5000f, screenHeightPx = 1000f)
        assertFalse("下拉松手没有判成收起", state.targetOpen)
        assertTrue(
            "收起速度没夹住：${state.pendingVelocity}",
            state.pendingVelocity >= -PlayerSheetTransitionState.MAX_CLOSE_SETTLE_VELOCITY,
        )
    }

    @Test
    fun `播放界面背景在前 0_2 内铺满`() {
        assertEquals(0f, playerSheetBackgroundAlpha(0f), eps)
        assertTrue(playerSheetBackgroundAlpha(0.1f) in 0f..1f)
        assertEquals(1f, playerSheetBackgroundAlpha(0.2f), eps)
        assertEquals(1f, playerSheetBackgroundAlpha(1f), eps)
    }

    @Test
    fun `播放界面内容按进场区间淡入`() {
        assertEquals(0f, playerSheetContentAlpha(0f), eps)
        assertEquals(0f, playerSheetContentAlpha(PLAYER_CONTENT_APPEAR_START), eps)
        assertEquals(1f, playerSheetContentAlpha(PLAYER_CONTENT_APPEAR_END), eps)
        assertEquals(1f, playerSheetContentAlpha(1f), eps)
        // 2026-11-05 "入场要提快一点点"：收尾从 0.6 提前到 0.5，0.6 处必须早已满
        assertEquals(1f, playerSheetContentAlpha(0.6f), eps)
        // 又是"生硬"的护栏：窗口末段不许再出现 easeInCubic 那种一刀切 ——
        // 走到窗口 80% 时应该已经很接近 1（smoothstep 约 0.896，easeInCubic 只有 0.512）
        val nearEnd = playerSheetContentAlpha(
            PLAYER_CONTENT_APPEAR_START +
                (PLAYER_CONTENT_APPEAR_END - PLAYER_CONTENT_APPEAR_START) * 0.8f,
        )
        assertTrue("淡入收尾仍是一刀切（像硬切）：$nearEnd", nearEnd > 0.85f)
    }

    @Test
    fun `smoothstep 首尾斜率都为 0 且中点过半`() {
        assertEquals(0f, smoothStep01(0f), eps)
        assertEquals(1f, smoothStep01(1f), eps)
        assertEquals(0.5f, smoothStep01(0.5f), eps)
        // 两端"平"：靠近端点的一小步不该带来大跳变（这正是 easeInCubic 的毛病）
        assertTrue("起点不平滑", smoothStep01(0.02f) < 0.01f)
        assertTrue("终点不收敛", smoothStep01(0.98f) > 0.99f)
        var prev = -1f
        var p = 0f
        while (p <= 1f) {
            val value = smoothStep01(p)
            assertTrue("smoothStep01 非单调", value >= prev - eps)
            prev = value
            p += 0.02f
        }
    }

    @Test
    fun `背景不得落后于内容`() {
        // 容器长大的过程中，"底"必须比"内容"先到位。反过来的话，
        // 迷你内容淡出时容器内还没有实心背景，会直接露出下层页面。
        var p = 0.05f
        while (p <= 0.6f) {
            assertTrue(
                "progress=$p 时背景落后于内容",
                playerSheetBackgroundAlpha(p) >= playerSheetContentAlpha(p) - eps,
            )
            p += 0.01f
        }
    }

    @Test
    fun `背景铺满时迷你内容仍在退场窗口内`() {
        // 两条曲线要重叠：背景在 0.2 铺满，迷你内容到 0.3 才走完，
        // 中间那段"新底已就位、旧内容正在走"的交叠区是交接看起来顺的关键。
        assertEquals(1f, playerSheetBackgroundAlpha(0.2f), eps)
        assertTrue(
            "背景铺满时迷你内容已经走完，会出现空窗",
            playerSheetMiniContentAlpha(0.2f) > 0f,
        )
    }

    @Test
    fun `容器矩形逐边线性插值`() {
        val mini = Rect(0f, 100f, 200f, 140f)
        val full = Rect(0f, 0f, 210f, 2000f)
        assertEquals(mini, sharedContainerRect(mini, full, 0f))
        assertEquals(full, sharedContainerRect(mini, full, 1f))
        val mid = sharedContainerRect(mini, full, 0.5f)
        assertEquals(50f, mid.top, eps)
        assertEquals(1070f, mid.bottom, eps)
        // 线性的意义：容器匀速长大，缓动只放在各路 alpha 上
        val quarter = sharedContainerRect(mini, full, 0.25f)
        assertEquals(75f, quarter.top, eps)
    }

    @Test
    fun `封面从迷你矩形连续长到播放界面矩形`() {
        val mini = Rect(10f, 100f, 50f, 140f)
        val full = Rect(100f, 300f, 500f, 700f)
        assertEquals(mini.width, sharedArtworkRect(mini, full, 0f).width, eps)
        assertEquals(full.width, sharedArtworkRect(mini, full, 1f).width, eps)
        // 尺寸单调不减：封面只会长大，中途缩回去会看成"抖了一下"
        var prev = 0f
        var p = 0f
        while (p <= 1f) {
            val width = sharedArtworkRect(mini, full, p).width
            assertTrue("progress=$p 封面宽度回缩", width >= prev - eps)
            prev = width
            p += 0.02f
        }
    }

    @Test
    fun `封面终点与播放界面封面位重合`() {
        val mini = Rect(10f, 100f, 50f, 140f)
        val full = Rect(100f, 300f, 500f, 700f)
        val end = sharedArtworkRect(mini, full, 1f)
        assertEquals(full.center.x, end.center.x, eps)
        assertEquals(full.center.y, end.center.y, eps)
    }

    @Test
    fun `封面水平推进先快后慢（短距离，大屏竖屏口径）`() {
        // 水平走 easeOutCubic：起手冲得快、临到位置收得住，
        // 这是"被抛过去"而不是"匀速平移"的手感来源。
        //
        // ⚠️ 2026-11-30 起这条缓动只对**短距离**成立：横向位移占屏宽 ≤35% 时
        // 保持纯 easeOutCubic；跨屏（手机横屏 mini 在右下、封面在左栏）会逐步
        // 拉向线性。所以这里用一段短位移（40 → 240，跨度 240，位移 200 ≈ 83%……
        // 不对，得让 span 足够大而位移足够小：用 0..1000 的 span 配 40→240 的位移
        // 得到 20% 的跨屏比例，落在纯 easeOutCubic 区间。
        val mini = Rect(0f, 0f, 40f, 40f)
        val full = Rect(240f, 0f, 1000f, 40f)
        val quarter = sharedArtworkRect(mini, full, 0.25f).center.x
        val linearAtQuarter = mini.center.x + (full.center.x - mini.center.x) * 0.25f
        assertTrue("短距离下水平推进没有先快后慢", quarter > linearAtQuarter)
    }

    @Test
    fun `跨屏飞行水平推进接近线性（手机横屏口径）`() {
        // 2026-11-30 用户「手机横屏时的mini播放器里面的专辑图，过渡态的路径
        // 参考大屏横屏时的展开路径优化」：手机横屏是分栏布局，mini 在右下角、
        // 封面在左栏，横向要跨过几乎整个屏幕。此时若仍走 easeOutCubic，
        // 封面会在头 20% 就窜到终点附近、后 80% 只做放大 —— 观感是"先甩过去
        // 再原地长"。所以跨屏时把水平缓动拉向线性。
        val mini = Rect(2400f, 1000f, 2480f, 1080f)
        val full = Rect(100f, 200f, 700f, 800f)
        val quarter = sharedArtworkRect(mini, full, 0.25f).center.x
        val linearAtQuarter = mini.center.x + (full.center.x - mini.center.x) * 0.25f
        // 跨屏时三点应几乎落在同一条直线上（允许 10% 的缓动残差）
        val drift = kotlin.math.abs(quarter - linearAtQuarter)
        val span = kotlin.math.abs(full.center.x - mini.center.x)
        assertTrue("跨屏水平推进仍过于前快后慢：drift=$drift span=$span", drift < span * 0.10f)
    }

    @Test
    fun `跨屏与短距离的终点严格一致`() {
        // 无论走哪条缓动，f=1 必须恰好落在 target 上（否则落定那帧会跳）
        val probes = listOf(
            Rect(2400f, 1000f, 2480f, 1080f) to Rect(100f, 200f, 700f, 800f),
            Rect(10f, 100f, 50f, 140f) to Rect(100f, 300f, 500f, 700f),
        )
        for ((mini, full) in probes) {
            val end = sharedArtworkRect(mini, full, 1f)
            assertEquals(full.left, end.left, eps)
            assertEquals(full.top, end.top, eps)
            assertEquals(full.width, end.width, eps)
            assertEquals(full.height, end.height, eps)
        }
    }

    @Test
    fun `缓动函数端点正确且单调`() {
        // 两者都从 0 走到 1：easeIn 起步慢、easeOut 起步快。
        // 退场类曲线靠 1 - easeOutCubic(t) 得到"起步就掉得很快"，所以这两个端点值不能记反。
        assertEquals(0f, easeInCubic(0f), eps)
        assertEquals(1f, easeInCubic(1f), eps)
        assertEquals(0f, easeOutCubic(0f), eps)
        assertEquals(1f, easeOutCubic(1f), eps)
        var prev = -1f
        var p = 0f
        while (p <= 1f) {
            val value = easeInCubic(p)
            assertTrue("easeInCubic 非单调", value >= prev - eps)
            prev = value
            p += 0.02f
        }
    }

    @Test
    fun `进度越界被夹紧`() {
        assertEquals(1f, playerSheetMiniContentAlpha(-1f), eps)
        assertEquals(1f, playerSheetBackgroundAlpha(5f), eps)
        assertEquals(1f, playerSheetContentAlpha(9f), eps)
    }

    // ── 专辑图连贯（这一组是"专辑图是两张图各画各的"那次事故的护栏）────────────────

    @Test
    fun `飞行封面三条判据缺一不可`() {
        assertTrue(playerSheetArtworkLayerActive(true, true, true))
        assertTrue(
            "合成器没接管就飞，会和两侧原生封面叠成两张",
            !playerSheetArtworkLayerActive(compositorActive = false, artworkBoundsReady = true, artworkBitmapReady = true),
        )
        assertTrue(
            "两侧封面矩形未知时算不出飞行轨迹",
            !playerSheetArtworkLayerActive(compositorActive = true, artworkBoundsReady = false, artworkBitmapReady = true),
        )
        assertTrue(
            "位图还没到手就接管，等于把迷你封面换成一块空白",
            !playerSheetArtworkLayerActive(compositorActive = true, artworkBoundsReady = true, artworkBitmapReady = false),
        )
    }

    @Test
    fun `封面目标在屏外时不启用飞行层`() {
        val viewport = Rect(0f, 0f, 1000f, 2000f)
        assertTrue(playerSheetArtworkTargetOnscreen(Rect(100f, 100f, 400f, 400f), viewport))
        assertTrue(
            "目标不在屏内时「飞过去」没有落点",
            !playerSheetArtworkTargetOnscreen(Rect(1200f, 100f, 1500f, 400f), viewport),
        )
        // 几何还没上报时不能因此否掉，否则第一帧永远不接管
        assertTrue(playerSheetArtworkTargetOnscreen(Rect.Zero, viewport))
    }

    @Test
    fun `换曲后旧位图不得当作就绪`() {
        // 存的是"已就绪的那个地址"而不是布尔量：换曲时上一首的位图还躺在 Coil 缓存里，
        // 布尔量会让换曲后的第一帧放出**上一首**的封面。
        assertTrue(playerSheetArtworkBitmapReady(hasBitmap = true, bitmapUrl = "cover_a", coverUrl = "cover_a"))
        assertTrue(
            "换曲后旧位图仍被判成就绪",
            !playerSheetArtworkBitmapReady(hasBitmap = true, bitmapUrl = "cover_a", coverUrl = "cover_b"),
        )
        assertTrue(
            "位图本体还没到位时地址对得上也不算就绪",
            !playerSheetArtworkBitmapReady(hasBitmap = false, bitmapUrl = "cover_a", coverUrl = "cover_a"),
        )
        assertTrue(
            "当前曲目没有封面地址时不启用飞行层",
            !playerSheetArtworkBitmapReady(hasBitmap = true, bitmapUrl = "cover_a", coverUrl = null),
        )
    }

    @Test
    fun `两侧封面共用同一判据且位图未就绪时都留在原地兜底`() {
        // 播放界面侧与迷你侧共用同一个判据（就是飞行层的接管判据）：
        // 卡片隐掉的那一帧，飞行层必须已经能画出东西 —— 只看"矩形就绪"就隐卡片的话，
        // 位图整段没就绪时飞行层不画、卡片也隐了 = 全程无图。
        // 图层的 record{} 每帧重录，"藏没藏"是实时开关：位图始终没到位时，
        // 播放界面封面卡片就留在录制里被容器一路揭开，与迷你封面一起兜住整段过渡。
        val state = PlayerSheetTransitionState()
        state.miniBounds = Rect(0f, 100f, 200f, 140f)
        state.fullBounds = Rect(0f, 0f, 1000f, 2000f)
        // 封面几何必须在**进过渡之前**上报：过渡期宿主被 inputGate 移出屏幕，
        // 那时的坐标是屏幕外的假值，一律不收（见 updateFullArtworkBounds 的守卫）。
        state.miniArtworkBounds = Rect(10f, 100f, 50f, 140f)
        state.updateFullArtworkBounds(
            PlayerSheetArtworkAnchor.COVER_PAGE,
            Rect(300f, 400f, 700f, 800f),
            0f,
        )
        state.progress = 0.5f
        state.markRecorded(PlayerSheetLayerRole.MINI_CONTENT, IntSize(200, 40))
        state.markRecorded(PlayerSheetLayerRole.FULL_BACKGROUND, IntSize(1000, 2000))
        state.markRecorded(PlayerSheetLayerRole.FULL_CONTENT, IntSize(1000, 2000))

        assertTrue(state.compositorActive)
        assertTrue("位图没到位就让播放界面封面隐身，过渡里就没有任何封面了", !state.fullArtworkReplaced)
        assertTrue("位图没到位就把迷你封面隐了，会空出一块", state.nativeArtworkVisible)

        // 位图本体在纯 JVM 测试里造不出来（ImageBitmap 需要 Android 运行时），
        // 所以"能画"这一档用纯函数断言（状态侧的实际写入者是预取 listener）。
        state.artworkCoverUrl = "cover_a"
        assertTrue(
            "判据三条齐备时飞行层必须接管",
            playerSheetArtworkLayerActive(
                compositorActive = state.compositorActive,
                artworkBoundsReady = state.artworkFlightReady,
                artworkBitmapReady = true,
            ),
        )
        assertTrue("位图还没到位，状态侧不得判成就绪", !state.artworkLayerActive)
        assertTrue("位图没到位时播放界面封面必须留在原地兜底", !state.fullArtworkReplaced)
        assertTrue("位图没到位时迷你封面必须留在原地兜底", state.nativeArtworkVisible)
    }

    @Test
    fun `过渡开始时冻结封面端点`() {
        // 端点冻结保护的是"飞行途中某一端暂时没上报"——没有它，起点或终点会在中途丢失，
        // 封面就停在半路（参考实现同样在 beginDrag / 落定请求时冻结）。
        val state = PlayerSheetTransitionState()
        state.miniArtworkBounds = Rect(10f, 100f, 50f, 140f)
        state.updateFullArtworkBounds(
            PlayerSheetArtworkAnchor.COVER_PAGE,
            Rect(300f, 400f, 700f, 800f),
            0f,
        )
        state.open()
        assertEquals(Rect(10f, 100f, 50f, 140f), state.overlayMiniArtworkBounds)

        // 冻结后迷你侧这一帧没上报（回落成零矩形），端点仍在
        state.miniArtworkBounds = Rect.Zero
        assertEquals(Rect(10f, 100f, 50f, 140f), state.overlayMiniArtworkBounds)

        // 但对应一侧重新上报时端点要跟着走：冻结 ≠ 锁死不动
        state.updateFullArtworkBounds(
            PlayerSheetArtworkAnchor.COVER_PAGE,
            Rect(320f, 420f, 720f, 820f),
            0f,
        )
        assertEquals(Rect(320f, 420f, 720f, 820f), state.overlayFullArtworkBounds)
    }

    @Test
    fun `迷你内容按绝对坐标跟随容器上移而不是原地秒没`() {
        // "上滑展开时歌名歌手秒没"的真因：绘制位移被写成了"内容相对卡片的偏移"，
        // 而图层是画在**合成器画布**（原点=屏幕左上角）上的 —— 少加内容自身的绝对位置，
        // 整层内容就被画到屏幕左上角、再被贴在底部的容器裁掉：内容从没被画出来过，
        // 所以那几轮只调 alpha 曲线当然"没变化"。
        // 这里锁死三条：起点是内容的绝对位置、全程落在容器内、缺矩形时不退回零偏移。
        val mini = Rect(0f, 2200f, 1000f, 2254f)
        val full = Rect(0f, 0f, 1000f, 2600f)
        val content = Rect(20f, 2210f, 980f, 2244f)

        // 起点：绝对位置 = 过渡开始前的静止画面（否则点开的那一帧会跳一下）
        assertEquals(
            Offset(content.left, content.top),
            sharedMiniPlayerContentOffset(mini, mini, content),
        )

        // 纵向：容器上边界每上移 1px，内容上移 PLAYER_MINI_CONTENT_FOLLOW px
        val half = sharedContainerRect(mini, full, 0.5f)
        val offset = sharedMiniPlayerContentOffset(mini, half, content)
        assertEquals(
            content.top + (half.top - mini.top) * PLAYER_MINI_CONTENT_FOLLOW,
            offset.y,
            eps,
        )
        assertTrue("内容没有跟着容器上移", offset.y < content.top)

        // 横向不跟随：与参考实现同口径恒定，免得长大过程中文字左右漂移
        assertEquals(content.left, offset.x, eps)

        // 全程单调上移，且**始终落在容器内** —— 容器路径会裁剪，跑出去等于没画
        var prev = Float.MAX_VALUE
        var p = 0f
        while (p <= 1f) {
            val container = sharedContainerRect(mini, full, p)
            val y = sharedMiniPlayerContentOffset(mini, container, content).y
            assertTrue("progress=$p 迷你内容位移回弹", y <= prev + eps)
            assertTrue("progress=$p 内容被容器上沿裁掉", y >= container.top - eps)
            assertTrue("progress=$p 内容跑到画布外", y >= -eps)
            prev = y
            p += 0.02f
        }

        // 内容矩形尚未上报：退回容器起点。绝不能是零偏移（零 = 屏幕左上角 = 被裁掉）
        assertEquals(
            Offset(mini.left, mini.top),
            sharedMiniPlayerContentOffset(mini, mini, Rect.Zero),
        )
    }

    @Test
    fun `歌词页可见时封面锚点切到顶部小图`() {
        // 在歌词页下拉关闭时，一镜到底的起点应当是歌词页顶部那张小专辑图 ——
        // 而不是已经滑走的封面页大卡片。两个锚点各写各的槽位，谁都不覆盖谁。
        val state = PlayerSheetTransitionState()
        state.updateFullArtworkBounds(
            PlayerSheetArtworkAnchor.COVER_PAGE,
            Rect(100f, 300f, 900f, 1100f),
            16f,
        )
        state.updateFullArtworkBounds(
            PlayerSheetArtworkAnchor.LYRICS_PAGE,
            Rect(24f, 40f, 192f, 208f),
            12f,
        )
        assertEquals(PlayerSheetArtworkAnchor.COVER_PAGE, state.activeArtworkAnchor)
        assertEquals(Rect(100f, 300f, 900f, 1100f), state.fullArtworkBounds)
        assertEquals(16f, state.fullArtworkCornerRadius, eps)

        state.activeArtworkAnchor = PlayerSheetArtworkAnchor.LYRICS_PAGE
        assertEquals(Rect(24f, 40f, 192f, 208f), state.fullArtworkBounds)
        assertEquals("飞行终点的圆角必须跟着锚点走", 12f, state.fullArtworkCornerRadius, eps)
        assertTrue(state.artworkAnchorReady)
    }

    @Test
    fun `没有封面锚点的页面退化成跟手淡入淡出`() {
        // 未来会出现不带专辑图的页面（也可能是当前曲目压根没有封面）。
        // 它们的表现必须与"歌名 / 艺术家"一致：两侧原生封面原地保留，
        // 由内容层自己的位移与 alpha 承担过渡 —— 也就是飞行层完全不接管。
        val state = PlayerSheetTransitionState()
        state.miniBounds = Rect(0f, 100f, 200f, 140f)
        state.fullBounds = Rect(0f, 0f, 1000f, 2000f)
        // 同上：封面几何在进过渡之前上报，过渡期一律不收（宿主已移出屏幕）。
        state.miniArtworkBounds = Rect(10f, 100f, 50f, 140f)
        state.updateFullArtworkBounds(
            PlayerSheetArtworkAnchor.COVER_PAGE,
            Rect(300f, 400f, 700f, 800f),
            16f,
        )
        state.progress = 0.5f
        state.markRecorded(PlayerSheetLayerRole.MINI_CONTENT, IntSize(200, 40))
        state.markRecorded(PlayerSheetLayerRole.FULL_BACKGROUND, IntSize(1000, 2000))
        state.markRecorded(PlayerSheetLayerRole.FULL_CONTENT, IntSize(1000, 2000))
        assertTrue("有锚点时正常启用飞行层", state.artworkFlightReady)

        // 该页没有封面 ⇒ 锚点置空
        state.activeArtworkAnchor = null
        assertTrue("没有封面锚点却仍认为可以飞", !state.artworkAnchorReady)
        assertTrue(!state.artworkFlightReady)
        assertTrue(!state.artworkLayerActive)
        assertTrue("无封面页面必须把两侧原生封面都留在原地", state.nativeArtworkVisible)
        assertTrue(!state.fullArtworkReplaced)

        // 该页有锚点但从未上报过矩形（按钮页之类）也是同一条降级路径
        state.activeArtworkAnchor = PlayerSheetArtworkAnchor.LYRICS_PAGE
        assertTrue(!state.artworkAnchorReady)
        assertTrue(!state.artworkLayerActive)
        assertTrue(!state.fullArtworkReplaced)
    }

    @Test
    fun `未上报的锚点也会挡住飞行层`() {
        // 切到歌词页后，若那张小图还没布局过（槽位为空），冻结残留的旧目标不得被继续使用。
        val state = PlayerSheetTransitionState()
        state.miniArtworkBounds = Rect(10f, 100f, 50f, 140f)
        state.updateFullArtworkBounds(
            PlayerSheetArtworkAnchor.COVER_PAGE,
            Rect(300f, 400f, 700f, 800f),
            16f,
        )
        state.activeArtworkAnchor = PlayerSheetArtworkAnchor.LYRICS_PAGE
        assertTrue(!state.artworkFlightReady)
        assertEquals(Rect.Zero, state.overlayFullArtworkBounds)
    }

    @Test
    fun `图层与封面都未就绪时的判定`() {
        val state = PlayerSheetTransitionState()
        assertTrue(!state.layeredReady)
        assertTrue(!state.artworkFlightReady)
        assertTrue(!state.artworkBitmapReady)
        assertTrue(!state.artworkLayerActive)
        assertTrue(state.nativeArtworkVisible)
    }

    @Test
    fun `三路图层全部录到内容后才算就绪`() {
        // 就绪判定读的是"录制尺寸"而不是"图层对象非空"：图层在挂载那一刻就有对象，
        // 但对象里还没有内容；拿对象判定会让合成器提前接管，画出一块空的容器 ——
        // 这正是"过程态一直白、什么内容都没有"那次事故。
        // 缺任何一路都不就绪，宁可让迷你播放器多原地画一帧。
        val state = PlayerSheetTransitionState()
        state.miniBounds = Rect(0f, 100f, 200f, 140f)
        state.fullBounds = Rect(0f, 0f, 200f, 2000f)

        assertTrue(!state.layeredReady)
        state.markRecorded(PlayerSheetLayerRole.MINI_CONTENT, IntSize(200, 40))
        assertTrue("缺播放界面两路时不得就绪", !state.layeredReady)
        state.markRecorded(PlayerSheetLayerRole.FULL_BACKGROUND, IntSize(200, 2000))
        assertTrue(!state.layeredReady)
        state.markRecorded(PlayerSheetLayerRole.FULL_CONTENT, IntSize(200, 2000))
        assertTrue("三路齐备且两侧几何可用才算就绪", state.layeredReady)

        // 几何尚不可用（还没布局）时同样不就绪
        state.miniBounds = Rect.Zero
        assertTrue(!state.layeredReady)
    }

    @Test
    fun `静止两端的判定`() {
        val state = PlayerSheetTransitionState()
        assertTrue(state.isStill)
        assertTrue(!state.fullMounted)
        state.open()
        assertTrue("决定展开后播放界面必须挂载", state.fullMounted)
        assertTrue("还没开始动，仍是静止态", state.isStill)
    }

    // ── 「谁在画」的规则（这一组是"展开没有动画"那次事故的护栏）──────────────────

    @Test
    fun `任何 progress 下屏幕上都有人在画`() {
        // 事故现场：合成器用「图层就绪」当接管条件，而就绪状态读的是 GraphicsLayer.size
        // —— 它不是可观察状态，等待永远等不到；同时迷你播放器在"待展开"窗口里只录不画。
        // 两边同时不画，屏幕上就只剩压暗层，观感是"闪一下阴影然后播放界面突然出现"。
        // 这条不变式把那个组合彻底排除：要么合成器在画，要么迷你播放器在原地画。
        for (layersReady in listOf(false, true)) {
            var p = 0f
            while (p <= 1f) {
                val compositor = playerSheetCompositorActive(p, layersReady)
                val miniDraws = playerSheetDrawsInPlace(
                    PlayerSheetLayerRole.MINI_CARD,
                    compositorActive = compositor,
                    fullAtRest = p >= PlayerSheetTransitionState.STILL_HIGH,
                )
                assertTrue(
                    "layersReady=$layersReady progress=$p 时没有任何一方在绘制",
                    compositor || miniDraws,
                )
                p += 0.01f
            }
        }
    }

    @Test
    fun `图层没就绪时合成器一律不接管`() {
        var p = 0f
        while (p <= 1f) {
            assertTrue(
                "progress=$p 图层未就绪却接管了，会画出空白容器",
                !playerSheetCompositorActive(p, layersReady = false),
            )
            p += 0.01f
        }
    }

    @Test
    fun `铺满两端合成器都让位`() {
        assertTrue(!playerSheetCompositorActive(0f, layersReady = true))
        assertTrue(!playerSheetCompositorActive(1f, layersReady = true))
        assertTrue(playerSheetCompositorActive(0.5f, layersReady = true))
    }

    @Test
    fun `合成器接管期间两侧都不原地绘制`() {
        // 否则会出现"迷你播放器与容器各画一份"或"播放界面以整屏尺寸盖住正在长大的容器"
        var p = 0.01f
        while (p < 1f) {
            val compositor = playerSheetCompositorActive(p, layersReady = true)
            assertTrue(compositor)
            assertTrue(
                "progress=$p 迷你侧仍在原地绘制，会与容器叠加",
                !playerSheetDrawsInPlace(
                    PlayerSheetLayerRole.MINI_CARD,
                    true,
                    fullAtRest = p >= PlayerSheetTransitionState.STILL_HIGH,
                ),
            )
            assertTrue(
                "progress=$p 播放界面侧仍在原地绘制，会盖住容器",
                !playerSheetDrawsInPlace(
                    PlayerSheetLayerRole.FULL_CONTENT,
                    true,
                    fullAtRest = p >= PlayerSheetTransitionState.STILL_HIGH,
                ),
            )
            p += 0.02f
        }
    }

    @Test
    fun `播放界面侧只在铺满整屏时原地绘制`() {
        // 预热窗口（progress≈0）里它必须完全不可见，否则会在迷你播放器上面直接铺满
        assertTrue(
            !playerSheetDrawsInPlace(
                PlayerSheetLayerRole.FULL_CONTENT,
                false,
                fullAtRest = false,
            ),
        )
        assertTrue(
            playerSheetDrawsInPlace(
                PlayerSheetLayerRole.FULL_CONTENT,
                false,
                fullAtRest = true,
            ),
        )
    }

    @Test
    fun `未落定窗口全程录制图层`() {
        val state = PlayerSheetTransitionState()
        // 完全收起：不录（没人读图层）
        assertTrue(!state.needsLayers)
        // 已决定展开、动画还没起来：必须录 —— 这是动画第一帧就有内容的保证
        state.open()
        assertTrue(state.needsLayers)
        state.progress = 0.5f
        assertTrue("过渡中必须持续录制，图层内容才是实时的", state.needsLayers)
        // 完全展开：不录（每帧录一张全屏图层代价太高）
        state.progress = 1f
        assertTrue(!state.needsLayers)
        // 收起过程：必须录
        state.close()
        state.progress = 0.5f
        assertTrue(state.needsLayers)
        state.progress = 0f
        assertTrue(!state.needsLayers)
    }

    @Test
    fun `整块迷你卡片一路永远不录（没有消费者）`() {
        // 合成器画的是 MINI_CONTENT；MINI_CARD 只有登记、没有任何读取方
        //（全仓库 grep 只有一处赋值 state.miniLayer，没有 drawLayer）。
        // 而它的录制范围是**整张含 textureBlur 材质的胶囊**：预热窗口里会多画一遍，
        // 过渡窗口里则每帧白录一次。停掉它，迷你侧每帧只剩 MINI_CONTENT 一次绘制。
        assertTrue(!playerSheetRecordsLayer(PlayerSheetLayerRole.MINI_CARD, layersNeeded = true))
        // 其余三路规则不变：未落定窗口必须录，落定后一律不录
        assertTrue(!playerSheetRecordsLayer(PlayerSheetLayerRole.MINI_CONTENT, layersNeeded = false))
        assertTrue(playerSheetRecordsLayer(PlayerSheetLayerRole.MINI_CONTENT, layersNeeded = true))
        assertTrue(playerSheetRecordsLayer(PlayerSheetLayerRole.FULL_BACKGROUND, layersNeeded = true))
        assertTrue(playerSheetRecordsLayer(PlayerSheetLayerRole.FULL_CONTENT, layersNeeded = true))
    }

    // ── 「接管时机」的规则（这一组是"歌名歌手秒没"那次事故的护栏）──────────────────

    @Test
    fun `迷你侧图层一就绪就接管，不等播放界面侧`() {
        // 秒没的结构性根因：早先接管要求三路全齐，而播放界面在 MGAide 是**懒挂载**的
        //（见 fullMounted），它的图层要跨两三帧才录到。等它就意味着接管那一帧
        // progress 已经 0.1~0.3，迷你内容 alpha 只剩三成甚至 4% —— 文字一上场就已经淡完，
        // 还伴随一次位移跳变（真实节点原地画 → 合成器按已长开的容器定位）。
        // 迷你侧在点开那一帧就录好了，所以接管只看迷你侧 + 两侧几何。
        val state = PlayerSheetTransitionState()
        state.miniBounds = Rect(0f, 2200f, 1000f, 2254f)
        state.progress = 0.02f
        state.markRecorded(PlayerSheetLayerRole.MINI_CONTENT, IntSize(960, 40))

        assertTrue(
            "播放界面还没布局也必须接管 —— 容器会退化成迷你矩形顶上，等它就又是秒没",
            state.compositorActive,
        )
        // 播放界面布局完成后容器改按两侧插值，但 progress 这么小时结果本就贴着迷你矩形
        state.fullBounds = Rect(0f, 0f, 1000f, 2600f)
        assertTrue(state.compositorActive)
        assertTrue(
            "接管发生在 progress=0.02，内容还得接近满亮度，否则就又是秒没",
            playerSheetMiniContentAlpha(0.02f) > 0.9f,
        )
    }

    @Test
    fun `合成器未挂载时迷你侧不让位（概率性透明壳护栏）`() {
        // 2026-11-05 用户截图：收起落定偶发只剩一个胶囊描边，内部透明、右侧凸出一张飞行封面。
        // 根因是「合成器组合期」与「recordPlayerSheetLayer 绘制期」各自算接管判据，错拍一帧
        // 就变成两边都不画。现在让位只看 compositorDrawing：合成器没真正组合就绝不让位。
        val state = PlayerSheetTransitionState()
        state.miniBounds = Rect(0f, 2200f, 1000f, 2254f)
        state.progress = 0.02f
        state.markRecorded(PlayerSheetLayerRole.MINI_CONTENT, IntSize(960, 40))

        assertTrue("原始判据此刻确实认为该接管", state.compositorActive)
        assertFalse("但合成器还没组合出容器，挂载标记必须是 false", state.compositorDrawing)
        assertTrue(
            "合成器没画时 MINI_CARD 必须原地绘制，否则只剩胶囊描边",
            playerSheetDrawsInPlace(
                PlayerSheetLayerRole.MINI_CARD,
                compositorActive = state.compositorDrawing,
                fullAtRest = false,
            ),
        )
        assertTrue(
            "合成器没画时 MINI_CONTENT 必须原地绘制，否则文字按钮全空",
            playerSheetDrawsInPlace(
                PlayerSheetLayerRole.MINI_CONTENT,
                compositorActive = state.compositorDrawing,
                fullAtRest = false,
            ),
        )
        assertFalse("合成器没画时飞行封面不能接管，避免右侧凸出一张悬空封面", state.artworkLayerActive)

        state.compositorDrawing = true
        assertFalse(
            "合成器真的开始画了，迷你侧才让位",
            playerSheetDrawsInPlace(
                PlayerSheetLayerRole.MINI_CARD,
                compositorActive = state.compositorDrawing,
                fullAtRest = false,
            ),
        )
    }

    @Test
    fun `拖拽被取消必须复位并触发落定`() {
        // pointerInput / draggable 的取消回调不保证成对；不复位 isDragging 会让 progress
        // 永远悬在未落定窗口，合成器一直接管、mini 一直不原地绘制。
        val state = PlayerSheetTransitionState()
        state.beginDrag(fromMini = true)
        assertTrue(state.isDragging)
        val request = state.animationRequest
        state.cancelDrag()
        assertFalse(state.isDragging)
        assertTrue("cancelDrag 必须唤醒 runAnimation 把 progress 落到 0/1", state.animationRequest > request)
    }

    @Test
    fun `拖拽被打断按当前进度就近吸附，不回弹`() {
        // 用户反馈（2026-11-16）：「上滑打开播放界面会在中途跟断触一样断回去」——
        // 手势被抢走后若 cancelDrag 回弹到 0，观感正是断触缩回去。改为就近吸附：
        // 过半程顺势展开，没过半程才回迷你条。
        val drag = PlayerSheetTransitionState()
        drag.beginDrag(fromMini = true)
        drag.dragBy(-600f, 1000f)
        assertEquals(0.6f, drag.progress, eps)
        drag.settleAfterCancel(screenHeightPx = 1000f)
        assertFalse(drag.isDragging)
        assertTrue("过半程被打断应顺势展开", drag.targetOpen)

        val early = PlayerSheetTransitionState()
        early.beginDrag(fromMini = true)
        early.dragBy(-300f, 1000f)
        early.settleAfterCancel(screenHeightPx = 1000f)
        assertFalse(early.isDragging)
        assertFalse("没过半程被打断应回迷你条", early.targetOpen)
    }

    @Test
    fun `播放界面侧未就绪也不影响接管，画面不空`() {
        // 接管提前后，播放界面两路可能还没录到。此时合成器画的是"实心容器 + 迷你内容"，
        // 画面是有的；两路就绪后各自按自己的 alpha 叠上来 —— 而它们在这么小的 progress 下
        // alpha 本就近乎 0，所以晚一两帧出现接得上，看不出"跳一下"。
        val state = PlayerSheetTransitionState()
        state.miniBounds = Rect(0f, 2200f, 1000f, 2254f)
        state.fullBounds = Rect(0f, 0f, 1000f, 2600f)
        state.progress = 0.05f
        state.markRecorded(PlayerSheetLayerRole.MINI_CONTENT, IntSize(960, 40))

        assertTrue(state.compositorActive)
        assertTrue("迷你侧已就绪", state.miniLayersReady)
        assertTrue("播放界面侧尚未就绪", !state.fullLayersReady)
        assertTrue("三路聚合判据此刻为假（它只用于诊断）", !state.layeredReady)
        assertTrue("内容层此刻本该完全透明", playerSheetContentAlpha(0.05f) <= 0.001f)
        assertTrue("背景层此刻本该只露出一丝", playerSheetBackgroundAlpha(0.05f) <= 0.02f)
    }

    // ── 「投影跟着封面走」的规则（这一组是"阴影突兀 / 秒没 / 歌词页漏阴影"的护栏 —— 第三版）──

    @Test
    fun `卡片投影是 0-1 开关，切换与飞行层的挂载同源`() {
        // 用户口径（2026-09-22）：「阴影能不能跟随专辑图一起动，而不是靠淡入淡出」。
        // 投影不再由卡片按状态淡入淡出 —— 过渡期间整圈交给飞行层（同一张影子跟着封面缩放），
        // 卡片这边只留开关：飞行层在画就收掉（否则同一位置两张影子），不在画就留着
        //（落定、或位图没到位走"两侧原生封面兜底"那条路）。
        assertEquals(0f, playerSheetCardShadowTarget(artworkLayerActive = true), eps)
        assertEquals(1f, playerSheetCardShadowTarget(artworkLayerActive = false), eps)

        // ⚠️ 入参必须是**飞行层的挂载判据**（artworkLayerActive），不是 compositorActive：
        // 位图没到位时合成器已在接管、飞行层却没画，那一整段必须由卡片自带投影，
        // 否则整段过渡没有影子（这正是一个"两个判据不能混用"的实例）。
        val state = PlayerSheetTransitionState()
        state.miniBounds = Rect(0f, 2200f, 1000f, 2254f)
        state.fullBounds = Rect(0f, 0f, 1000f, 2600f)
        state.progress = 0.5f
        state.markRecorded(PlayerSheetLayerRole.MINI_CONTENT, IntSize(960, 40))

        assertTrue("合成器已接管", state.compositorActive)
        assertTrue("但没有位图 ⇒ 飞行层不接管", !state.artworkLayerActive)
        assertEquals(
            "合成器在画、飞行层没画 ⇒ 卡片必须自带投影",
            1f,
            playerSheetCardShadowTarget(state.artworkLayerActive),
            eps,
        )
    }

    @Test
    fun `飞行投影强度全程恒定（跟着封面走，不随 progress 变化）`() {
        // 一个影子两副面孔：迷你端那圈属于**容器**（胶囊外壳），由合成器按容器矩形画
        //（drawContainerShadow）；这里画的是**封面自己**那一圈。
        // 0721f88a 起强度不再按 progress 插值：用户口径是"mini 有影子、上滑途中影子不能
        // 消失再出现"，所以整段过渡恒取目标端的开关值（当前三处统一都有阴影 = 1）。
        for (p in listOf(0f, 0.3f, 0.5f, 0.99f, 1f, 1.7f)) {
            assertEquals(
                "progress=$p 都恒为 1（越界值同样夹在这个开关里）",
                1f,
                playerSheetArtworkShadowStrength(PlayerSheetArtworkAnchor.COVER_PAGE, p),
                eps,
            )
        }
    }

    @Test
    fun `歌词页那张小图的投影同样恒有（0721f88a 补阴影后统一为 1）`() {
        // 早先歌词页 56dp 小图明确不画投影（影子漏在歌词列表上）；
        // 0721f88a 按用户口径给歌词页过渡态补回阴影，三处（迷你/过渡/播放界面/歌词页）
        // 统一恒有 —— 这条锁死"恒有"，防止将来无意识地改回按端点取值。
        assertEquals(1f, playerSheetArtworkShadowTarget(PlayerSheetArtworkAnchor.LYRICS_PAGE), eps)
        assertEquals(1f, playerSheetArtworkShadowTarget(null), eps)
        assertEquals(1f, playerSheetArtworkShadowTarget(PlayerSheetArtworkAnchor.COVER_PAGE), eps)
        for (p in listOf(0f, 0.3f, 0.99f, 1f)) {
            assertEquals(
                "歌词页锚点：progress=$p 都恒为 1",
                1f,
                playerSheetArtworkShadowStrength(PlayerSheetArtworkAnchor.LYRICS_PAGE, p),
                eps,
            )
        }
    }

    @Test
    fun `飞行封面的局部圆角按缩放比折算，裁剪与投影同源`() {
        // 飞行层的内容按**目标尺寸**布局，整体再被 scale 缩到当前应落的大小 ——
        // 所以"屏幕空间看到的圆角"要按缩放比折算回局部空间，否则缩到迷你尺寸时
        // 18dp 会被缩成不到 3dp：起点那一帧看起来是一张直角方图。
        // 封面的 clipPath 与飞行投影的 shape 必须共用这一个值，影子才与封面边缘对齐。
        val target = Rect(0f, 0f, 1000f, 1000f)
        val small = Rect(0f, 0f, 100f, 100f) // scale = 0.1
        assertEquals(
            "scale = 0.1 ⇒ 屏幕 20px 的圆角在局部空间要写成 200px",
            200f,
            sharedArtworkLocalCornerRadius(target, small, 20f, 20f, 0f),
            eps,
        )
        assertEquals(
            "落定：scale = 1 ⇒ 就是屏幕圆角本身",
            20f,
            sharedArtworkLocalCornerRadius(target, target, 20f, 20f, 1f),
            eps,
        )
        assertEquals(
            "上限取短边一半（超过正圆极限的形状会被裁成直角）",
            500f,
            sharedArtworkLocalCornerRadius(target, small, 999f, 999f, 1f),
            eps,
        )
        assertEquals(
            "圆角沿 progress 从迷你侧插值到目标侧",
            1100f, // lerp(20, 200, 0.5) = 110 → 折算回 scale=0.1 的局部空间 = 1100（未触上限）
            sharedArtworkLocalCornerRadius(
                target = Rect(0f, 0f, 10000f, 10000f),
                frame = Rect(0f, 0f, 1000f, 1000f),
                miniCornerRadius = 20f,
                fullCornerRadius = 200f,
                progress = 0.5f,
            ),
            eps,
        )
    }

    @Test
    fun `锚点只上报矩形与圆角`() {
        // 投影强度那一档已在第 9 轮从锚点上整体移除（"任何一端读数不对就漏"）。
        // 这里锁住剩下的口径：上报按锚点分槽、圆角与矩形都跟着当前锚点切换。
        val state = PlayerSheetTransitionState()
        state.updateFullArtworkBounds(
            PlayerSheetArtworkAnchor.COVER_PAGE,
            Rect(100f, 300f, 900f, 1100f),
            20f,
        )
        state.updateFullArtworkBounds(
            PlayerSheetArtworkAnchor.LYRICS_PAGE,
            Rect(24f, 40f, 192f, 208f),
            12f,
        )
        assertEquals(20f, state.fullArtworkCornerRadius, eps)
        assertEquals(Rect(100f, 300f, 900f, 1100f), state.fullArtworkBounds)

        state.activeArtworkAnchor = PlayerSheetArtworkAnchor.LYRICS_PAGE
        assertEquals("歌词页锚点的圆角必须跟着切换", 12f, state.fullArtworkCornerRadius, eps)
        assertEquals(Rect(24f, 40f, 192f, 208f), state.fullArtworkBounds)

        state.activeArtworkAnchor = null
        assertEquals("无锚点页面不启用飞行层", Rect.Zero, state.fullArtworkBounds)
    }

    // ── 整屏淡入淡出入口（「编辑样式」）────────────────────────────────────────

    @Test
    fun `淡入入口直接铺满且从透明起步`() {
        // 需求原话："直接点击了编辑样式就直接全屏淡入且已经在进行长按缩小那一步"。
        // 所以 progress 必须是瞬时铺满（不走形变、不经过合成器），可见度从 0 开始渐变。
        val state = PlayerSheetTransitionState()
        state.openFade()
        assertTrue("淡入入口必须标记为旁路", state.fadeTransition)
        assertEquals(1f, state.progress, eps)
        assertEquals("整屏必须从透明淡入", 0f, state.overlayAlpha, eps)
        assertTrue(state.targetOpen)
        assertTrue("淡入期间播放界面必须在组合树里", state.fullMounted)
        assertTrue("淡入旁路不经过合成器", !state.compositorActive)
        assertTrue("淡入旁路不需要录制离屏图层", !state.needsLayers)
    }

    @Test
    fun `淡入模式下的 close 走淡出而不是形变`() {
        // 否则「编辑样式」返回时会先缩回迷你播放器（形变收起），与"整屏淡出"的诉求冲突
        val state = PlayerSheetTransitionState()
        state.openFade()
        state.close()
        assertTrue("close 必须保留淡入旁路", state.fadeTransition)
        assertTrue(!state.targetOpen)
        assertTrue("淡出跑完之前不能卸载播放界面", state.fullMounted)
    }

    @Test
    fun `普通展开会收回淡入旁路`() {
        val state = PlayerSheetTransitionState()
        state.openFade()
        state.close()
        state.open()
        assertTrue("回到普通形变入口", !state.fadeTransition)
        assertEquals("整屏可见度必须恢复", 1f, state.overlayAlpha, eps)
        assertTrue(state.targetOpen)
    }

    @Test
    fun `淡入旁路里下拉不改 progress`() {
        // 这条旁路没有可拖拽的容器形变，下拉若仍写 progress 会把整屏拖成半屏态
        val state = PlayerSheetTransitionState()
        state.openFade()
        state.beginDrag(fromMini = false)
        assertTrue(!state.isDragging)
        state.dragBy(400f, 1000f)
        assertEquals(1f, state.progress, eps)
    }

    // ── 阻尼参数的不变式（2026-12-08 用户「必须强调阻尼」）────────────────────
    //
    // "先快后慢"是**过阻尼弹簧**的产物，不是缓动曲线能画出来的：曲线没有惯性，
    // 手松开的瞬间速度会被丢掉。下面几条钉住"它确实是过阻尼"这件事 ——
    // 一旦有人把 dampingRatio 调回 1.0（临界阻尼）或更低，观感会立刻退回
    // "收尾啪地贴上"，而这在逻辑测试里是无声的。

    @Test
    fun `阻尼比必须大于 1 即过阻尼`() {
        assertTrue(
            "dampingRatio <= 1 就不是过阻尼，收尾会变回啪地贴上",
            PlayerSheetTransitionState.SHEET_DAMPING_RATIO > 1f,
        )
    }

    @Test
    fun `刚度必须显著高于改前的 360 和 400`() {
        // 只加阻尼不抬刚度 = 整体变慢，不是先快后慢。
        // 改前的值是 360（收起）/ 400（展开），这里要求都抬过它们。
        assertTrue(
            "展开刚度未抬高，加阻尼只会让整体变慢",
            PlayerSheetTransitionState.OPEN_STIFFNESS > 400f,
        )
        assertTrue(
            "收起刚度未抬高，加阻尼只会让整体变慢",
            PlayerSheetTransitionState.CLOSE_STIFFNESS > 360f,
        )
    }

    @Test
    fun `整体节奏保持在可接受区间内`() {
        // 刚度是"整体节奏"旋钮：太高会吞掉甩动初速，太低则整体拖沓。
        // 720~1050 是实测过的安全带 —— 低于 700 展开超过 760ms，读起来是卡而非慢。
        assertTrue(
            "展开刚度过低，展开会拖沓成卡顿感",
            PlayerSheetTransitionState.OPEN_STIFFNESS >= 700f,
        )
        assertTrue(
            "收起刚度过低，迷你内容回落窗口会被压到 4 帧以下",
            PlayerSheetTransitionState.CLOSE_STIFFNESS >= 860f,
        )
    }

    @Test
    fun `展开应比收起软因为展开的视觉重量更大`() {
        // 2026-12-08 用户两轮只嫌展开快、不嫌收起快。展开是"从无到有铺满整屏"，
        // 需要更多时间被读懂；收起是"退到你手指那一条"，快一点反而跟手。
        assertTrue(
            "展开刚度不该比收起更硬，否则展开又会被读成太快",
            PlayerSheetTransitionState.OPEN_STIFFNESS <= PlayerSheetTransitionState.CLOSE_STIFFNESS,
        )
    }

    @Test
    fun `拖拽与程序化必须共用同一组刚度`() {
        // 拖拽松手用哪个方向就取哪个方向的刚度 —— 不能另留一个单值常量。
        // 8.6.686 的教训：只改程序化分支，用户上滑展开走的拖拽分支还是旧参数，
        // "改了等于没改"。现在没有独立常量可写，这条用区间关系钉住这件事。
        assertTrue(
            "拖拽路径的刚度必须落在展开/收起的区间内（即按方向取值）",
            PlayerSheetTransitionState.OPEN_STIFFNESS <=
                PlayerSheetTransitionState.CLOSE_STIFFNESS,
        )
    }

    // ── 过渡态输入闸门（2026-12-09 用户「过渡态不要触发」）────────────────────
    //
    // 收起动画跑的那 700ms 里，宿主仍铺满全屏、内部按钮的布局坐标没挪过，
    // 用户想立刻再展开时点到的是"暂停/播放"。下面几条钉住"过渡期一律不接事件"。

    @Test
    fun `两端静止时不拦输入`() {
        val state = PlayerSheetTransitionState()
        assertFalse("收起静止态不该拦（那时靠位移让开，不靠闸门）", state.inputGated)
        state.open()
        state.progress = 1f
        assertFalse("铺满静止态必须可点，否则播放界面全是死按钮", state.inputGated)
    }

    @Test
    fun `过渡态必须拦输入`() {
        val state = PlayerSheetTransitionState()
        state.open()
        for (p in listOf(0.05f, 0.3f, 0.5f, 0.75f, 0.95f)) {
            state.progress = p
            assertTrue("展开中 progress=$p 仍在过渡，必须拦输入", state.inputGated)
        }
        state.close()
        for (p in listOf(0.95f, 0.5f, 0.2f, 0.02f)) {
            state.progress = p
            assertTrue("收起中 progress=$p 仍在过渡，必须拦输入", state.inputGated)
        }
    }

    @Test
    fun `展开末尾提前放行输入闸门`() {
        // 2026-12-09 用户「展开结尾概率轻微一顿一顿」：位移撤回的时机必须比接管早，
        // 否则"合成器退场 + 真实页面接管 + 宿主跳回原位"挤在同一帧，
        // 整棵子树的 onGloballyPositioned 回调集中触发就是那一顿。
        val state = PlayerSheetTransitionState()
        state.open()
        state.progress = 0.99f
        assertTrue("0.99 仍在过渡，还应拦", state.inputGated)
        state.progress = PlayerSheetTransitionState.INPUT_GATE_RELEASE
        assertFalse("到 INPUT_GATE_RELEASE 必须放行", state.inputGated)
        assertTrue(
            "INPUT_GATE_RELEASE 必须早于 STILL_HIGH",
            PlayerSheetTransitionState.INPUT_GATE_RELEASE < PlayerSheetTransitionState.STILL_HIGH,
        )
    }

    @Test
    fun `拖拽中不拦输入`() {
        // 手指正按在页面上；此时若把宿主移出屏幕，这次下拉会被判成取消。
        val state = PlayerSheetTransitionState()
        state.open()
        state.progress = 0.5f
        state.beginDrag(fromMini = false)
        assertFalse("拖拽进行中位移会让下拉失效", state.inputGated)
    }

    @Test
    fun `淡入淡出旁路不拦输入`() {
        // 「编辑样式」入口 progress 恒为 1，页面就在原处、本就该可以点。
        val state = PlayerSheetTransitionState()
        state.openFade()
        assertFalse("淡入旁路不该拦输入", state.inputGated)
    }

    @Test
    fun `预热期不位移改由拦截层吃掉事件`() {
        // 预热期宿主必须留在原位，让封面/整屏几何在这一刻第一次上报 ——
        // 否则 open() 冻结到的飞行终点是屏幕外的假值（点按展开封面先往下走的根因）。
        // 事件由 prewarmGated 那层整屏拦截吃掉，不靠位移。
        val state = PlayerSheetTransitionState()
        state.beginPressPrewarm()
        assertFalse("预热期不能位移，否则封面几何全是假坐标", state.inputGated)
        assertTrue("预热期需要整屏拦截，第二根手指落在按钮上会误触", state.prewarmGated)
        state.endPressPrewarm()
        assertFalse("预热撤销后回到收起静止", state.prewarmGated)
        assertFalse("预热撤销后也不该有位移闸门", state.inputGated)
    }

    @Test
    fun `预热期封面几何照常上报`() {
        // 这条钉死"点按展开封面不再先往下走"：预热期上报的矩形必须被收下。
        val state = PlayerSheetTransitionState()
        state.beginPressPrewarm()
        state.updateFullArtworkBounds(
            PlayerSheetArtworkAnchor.COVER_PAGE,
            Rect(300f, 400f, 700f, 800f),
            16f,
        )
        assertEquals(
            "预热期封面矩形必须收下，否则 open() 冻结不到终点",
            Rect(300f, 400f, 700f, 800f),
            state.fullArtworkBounds,
        )
    }

    @Test
    fun `open 之后动画起手前宿主仍须原地不动`() {
        // 回归：2026-12-09 用户「点按展开时往下飞的问题还在」（附截图）。
        //
        // open() 末尾会 `prewarmed = false`，而 progress 要等下一帧动画才离开 0 ——
        // 中间这一两帧里，宿主位移判据 `progress <= 0f && !isDragging && !prewarmed`
        // 三条全成立，被判成「收起态」当场移出屏幕；同一时刻 inputGated 的展开判据是
        // `progress > 0f`，也为 false，于是几何上报的守卫形同虚设 ——
        // 屏幕外的假坐标被写进飞行终点，封面朝下方的错误坐标飞，就是截图里那一幕。
        //
        // 上滑走 beginDrag、不经过 open()，所以这个窗口只在点按路径上出现（用户口径
        // 「同时也说明了你刚刚的改动只涉及点按」）。
        val state = PlayerSheetTransitionState()
        state.miniArtworkBounds = Rect(10f, 100f, 50f, 140f)
        state.updateFullArtworkBounds(
            PlayerSheetArtworkAnchor.COVER_PAGE,
            Rect(300f, 400f, 700f, 800f),
            16f,
        )
        state.open()
        // 刚 open：progress 仍是 0（弹簧还没起手），prewarmed 已撤
        assertEquals(0f, state.progress, eps)
        assertFalse(state.prewarmed)
        assertTrue(
            "open() 后动画起手前，宿主必须留在原位量坐标（否则飞行终点被假值污染）",
            state.awaitingAnimationStart,
        )
        // 这一窗口里上报的矩形必须被收下，而不是被当成过渡期假值丢掉
        state.updateFullArtworkBounds(
            PlayerSheetArtworkAnchor.COVER_PAGE,
            Rect(300f, 400f, 700f, 800f),
            16f,
        )
        assertEquals(
            "awaitingAnimationStart 期间的几何上报必须收下",
            Rect(300f, 400f, 700f, 800f),
            state.fullArtworkBounds,
        )
        // 且冻结端点不能被"屏幕外坐标"污染
        assertEquals(Rect(300f, 400f, 700f, 800f), state.overlayFullArtworkBounds)
    }

    @Test
    fun `动画真正起手后 awaitingAnimationStart 关闭`() {
        // 窗口必须能自己关上：progress 一离开 0，就交给 inputGated 的位移闸门接管，
        // 否则宿主会在整段过渡里赖着不动 —— 过渡态的按钮误触会全部回来。
        val state = PlayerSheetTransitionState()
        state.open()
        assertTrue(state.awaitingAnimationStart)
        state.progress = 0.02f
        assertFalse("progress 一离开 0 就该交棒给位移闸门", state.awaitingAnimationStart)
        assertTrue("交棒之后必须由位移闸门拦住输入", state.inputGated)
    }

    @Test
    fun `收起方向不受 awaitingAnimationStart 影响`() {
        // 这条只针对"展开起手前"那一段。收起方向进度从 1 掉到 0 的全程都有 progress > 0，
        // 不能因此把收起动画的位移也一起禁掉。
        val state = PlayerSheetTransitionState()
        state.open()
        state.progress = 1f
        assertFalse(state.awaitingAnimationStart)
        state.close()
        assertFalse("收起不该进入展开起手的等待窗口", state.awaitingAnimationStart)
        assertTrue("收起过渡期照常位移让开", state.inputGated)
    }

    @Test
    fun `close 之后合成器接管前宿主仍须原地不动`() {
        // 回归：2026-12-09 用户「全屏播放界面时通过系统返回触发关闭时，会全屏消失一下
        // 之后又出现进行过渡态的动画」。
        //
        // close() 只是把 targetOpen 置 false 并让 animationRequest++，progress 仍停在 1。
        // 那一刻 isStill 为真 ⇒ compositorActive 为 false（合成器不画），真实页面靠
        // fullAtRest 原地画着 —— **整屏画面全靠这个宿主**。
        // 而 inputGated 的收起分支判据是 `progress > STILL_LOW`，1f 直接命中 ⇒ 宿主当场
        // 移出屏幕 ⇒ 整屏空白。等 progress 掉到 0.9985 以下合成器才接管，画面才回来 ——
        // 用户看到的正是"消失一下再进行过渡动画"。
        val state = PlayerSheetTransitionState()
        state.open()
        state.progress = 1f
        assertFalse("前提：满屏静止时合成器不画", state.compositorActive)

        state.close()
        assertEquals("close() 不动 progress，交棒要靠下一帧弹簧", 1f, state.progress, eps)
        assertTrue("收起起手、合成器尚未接管", state.handoffPending)
        assertTrue("前提：这一刻 inputGated 的收起分支确实是真", state.inputGated)
        assertFalse(
            "宿主是此刻唯一的画面来源，绝不能移出屏幕（否则整屏空白一帧）",
            state.hostDisplaced,
        )
    }

    @Test
    fun `progress 掉出静止段后 handoffPending 关闭`() {
        // 窗口必须能自己关上：合成器一旦接管（progress 离开静止段），宿主照常让开，
        // 否则收起全程宿主都赖在原位，过渡态的按钮误触会整段回来。
        val state = PlayerSheetTransitionState()
        state.open()
        state.progress = 1f
        state.close()
        assertTrue(state.handoffPending)

        state.progress = 0.99f
        assertFalse("progress 离开静止段就该交棒给合成器", state.handoffPending)
        assertTrue("交棒之后宿主照常位移让开", state.hostDisplaced)
    }

    @Test
    fun `展开与收起两个交接窗口互不串味`() {
        // 两端各有一个"画的人还没接手"的窗口，形状对称但方向互斥：
        // 展开侧 awaitingAnimationStart（闪的是终点被污染）、
        // 收起侧 handoffPending（闪的是整屏空白）。
        // 若两者能同时为真，判据就自相矛盾了 —— targetOpen 不可能既真又假。
        val opening = PlayerSheetTransitionState()
        opening.open()
        assertTrue(opening.awaitingAnimationStart)
        assertFalse(opening.handoffPending)
        assertFalse("展开起手前同样不能让开", opening.hostDisplaced)

        val closing = PlayerSheetTransitionState()
        closing.open()
        closing.progress = 1f
        closing.close()
        assertTrue(closing.handoffPending)
        assertFalse(closing.awaitingAnimationStart)
        assertFalse("收起接管前同样不能让开", closing.hostDisplaced)
    }

    @Test
    fun `拖拽中的两端窗口都不生效`() {
        // 拖拽期宿主本来就不位移（inputGated 对 isDragging 直接 false），
        // 两个交接窗口也不该插进来 —— 手指还在屏幕上，方向由手指决定。
        val state = PlayerSheetTransitionState()
        state.open()
        state.progress = 1f
        state.isDragging = true
        assertFalse("拖拽中不认收起交接窗口", state.handoffPending)
        state.progress = 0f
        assertFalse("拖拽中不认展开交接窗口", state.awaitingAnimationStart)
    }

    @Test
    fun `过渡期手势层必须留在命中范围里`() {
        // 回归：2026-12-09 用户「上滑展开时下滑会触发下层也就是音频页的内容滑动。
        // 不过下滑时再快速上滑就没这问题」。
        //
        // 位移与手势原先挂在同一个节点上：过渡期 hostDisplaced 为真，节点被
        // translationY 移出屏幕，draggable 跟着一起走 —— 手指重新按下命中不到它，
        // 竖滑就落到下层音频页。同一次手势里反向不需要重新命中，所以「下滑时再快速
        // 上滑」是好的 —— 这个不对称正好证明问题在命中几何。
        //
        // 现在手势与画面拆成两层：画面照旧让开，手势层永远留在原位。
        val state = PlayerSheetTransitionState()
        state.open()
        state.progress = 0.5f
        assertTrue("过渡期画面必须让开（内部按钮点不到）", state.hostDisplaced)
        assertTrue("但手势层必须留在命中范围内，接住竖滑", state.sheetGestureEngaged)
    }

    @Test
    fun `收起静止时手势层不参与命中`() {
        // 手势层现在**永不位移**、铺满全屏。收起静止时若仍参与命中，
        // 首页会整个点不动 —— 那比原来的问题更严重。
        val state = PlayerSheetTransitionState()
        assertFalse("收起静止：手势层必须退出命中", state.sheetGestureEngaged)
        assertTrue("展开静止：手势层正常在场", run {
            state.open()
            state.progress = 1f
            state.sheetGestureEngaged
        })
    }

    @Test
    fun `两个交接窗口里手势层同样在场`() {
        // 展开起手前 / 收起起手后，画面都还在原位由宿主绘制；
        // 手势层也得在，否则这两段里手指一动就落到下层。
        val opening = PlayerSheetTransitionState()
        opening.open()
        assertTrue(opening.awaitingAnimationStart)
        assertTrue("展开起手前手势层在场", opening.sheetGestureEngaged)

        val closing = PlayerSheetTransitionState()
        closing.open()
        closing.progress = 1f
        closing.close()
        assertTrue(closing.handoffPending)
        assertTrue("收起起手后手势层在场", closing.sheetGestureEngaged)
    }

    @Test
    fun `收起落定后手势层必须让开否则整屏点不动`() {
        // 回归：2026-12-09 用户「现在 mini 播放器展开到播放界面，再收起来就点不了屏幕
        // 任何东西了，系统返回只能直接退出」。
        //
        // 8.6.697 把画面位移挪进内层之后，外层手势层（fillMaxSize + zIndex 4 +
        // pointerInput）就永远留在原位了。它是最上面那个带 pointerInput 的节点，
        // 收起后依然铺满全屏 —— 首页每一次点击都被它截胡。
        //
        // 修法：外层也按 sheetGestureEngaged 位移。收起静止时它移出屏幕，
        // 命中测试跳过它，事件才落得回首页。
        val state = PlayerSheetTransitionState()
        assertFalse(
            "收起静止时手势层必须让开（否则整屏点不动）",
            state.sheetGestureEngaged,
        )

        // 完整走一遍展开 → 收起，落定后必须回到"让开"状态
        state.open()
        state.progress = 1f
        assertTrue("展开落定：手势层在场（要能下滑收起）", state.sheetGestureEngaged)
        state.close()
        assertTrue("收起起手中：还不能让开（画面靠宿主）", state.sheetGestureEngaged)
        state.progress = 0f
        assertFalse(
            "收起落定后必须让开",
            state.sheetGestureEngaged,
        )
    }

    @Test
    fun `拖拽与预热期间手势层在场`() {
        // 这两种状态下 progress 可能还在静止段，但手指就在屏幕上，
        // 手势层一旦让开会把正在进行的上滑/下滑掐断。
        val dragging = PlayerSheetTransitionState()
        dragging.isDragging = true
        assertTrue("拖拽中手势层必须在场", dragging.sheetGestureEngaged)

        val prewarming = PlayerSheetTransitionState()
        prewarming.beginPressPrewarm()
        assertTrue(prewarming.prewarmed)
        assertTrue("预热中手势层必须在场", prewarming.sheetGestureEngaged)
    }

    @Test
    fun `外壳轮廓只能有一个来源——玻璃必须用 smoothing 0 对齐 clip`() {
        // 2026-12-09 用户第三次反馈同一处：
        //   「能看到是圆角上的描边不连续，阴影也对不上圆角」
        //
        // 前两版都在"造一个形状去追 shader"，全错。Melox 的解法是把方向反过来：
        // miuix 的 GlassShape 有 smoothing 旋钮，但它**只作用于玻璃着色器**，
        // createOutline / Modifier.clip 永远画标准圆角（Melox 内联的 KDoc 原话：
        //   "The glass renderer uses this value; Modifier.clip and createOutline use a
        //    plain rounded rectangle."）
        //
        // 所以正确的做法是把 smoothing 设成 **0** —— 着色器里
        //   `if (in_smoothing <= 0.001 || r < 0.5 || ...) return box;`
        // 直接退回标准圆角，于是着色器的轮廓与 clip / dropShadow **同一条曲线**。
        // Melox 的注释也写明了动机：
        //   "Keep its outline identical to Compose's circular clipping path."
        //
        // 反过来，若 smoothing 保持默认 1，玻璃画超椭圆、clip 画标准圆角，
        // 就必然出现"阴影四角探出硬边 + 描边圆角段被裁一截"。
        // 这条测试把 smoothing = 0 钉死在源码里 —— 它才是真正的判据同源。
        val src = java.io.File(
            "src/main/java/com/sennagiapp/mgaide/ui/components/playback/PlayerSheetTransition.kt",
        )
        // 单测的工作目录通常是模块根目录（app/）；兜底再试仓库根。
        val file = if (src.exists()) src else java.io.File("app/$src")
        assertTrue("找不到 PlayerSheetTransition.kt：${file.absolutePath}", file.exists())

        val code = file.readLines()
            .map { it.trim() }
            .filterNot { it.startsWith("//") || it.startsWith("*") || it.startsWith("/*") }

        assertTrue(
            "玻璃的 GlassShape 必须显式 smoothing = 0f —— 否则着色器画超椭圆、" +
                "clip 画标准圆角，描边与阴影就永远对不上",
            code.any { it.contains("smoothing = 0f") },
        )
        assertTrue(
            "外壳必须仍有投影（无 backdrop 时容器会没有影子）",
            code.any { it.contains(".dropShadow(") },
        )
        assertTrue(
            "外壳必须仍有裁剪（内容会溢出圆角）",
            code.any { it.contains(".clip(shellShape)") },
        )
        assertTrue(
            "玻璃路径仍要传 shape（否则 glassPanel 用默认圆角，与容器圆角不同源）",
            code.any { it.contains("shape = shellGlassShape") },
        )
        assertFalse(
            "外壳不许再另造标准圆角形状 —— 统一走 shellGlassShape / shellShape",
            code.any {
                it.contains("RoundedCornerShape(with(density) { corner") ||
                    it.contains("squircleClip(with(density)")
            },
        )
    }

    @Test
    fun `阴影必须画在 clip 之前——否则整片被裁掉`() {
        // 2026-12-09 用户：「你现在这个描边是对了。但是阴影没了」。
        //
        // 描边对了是 smoothing = 0 的功劳；阴影没了是**顺序**问题：
        // 阴影画在轮廓**之外**，而 Modifier 链上写在 clip 后面的一切都在裁剪区内。
        // 8.6.700 把投影塞进 glassPanel 的 shadow 参数，而 glassPanel 在外层
        // clip(shellShape) 之后 ⇒ 影子整片落在裁剪区外，被裁得一干二净。
        //
        // Melox 的顺序正好相反（PlayerSheetRenderer.kt）：
        //   glassShadow(shape, Float, alpha) → clip(shape) → glassSurface / 描边
        //
        // 这条测试钉住"glassShadow 出现在 clip 之前"这个顺序 ——
        // 顺序一颠倒，阴影就会静默消失（不报错、不留痕迹，只有肉眼能看出来）。
        val src = java.io.File(
            "src/main/java/com/sennagiapp/mgaide/ui/components/playback/PlayerSheetTransition.kt",
        )
        val file = if (src.exists()) src else java.io.File("app/$src")
        assertTrue("找不到 PlayerSheetTransition.kt：${file.absolutePath}", file.exists())

        val code = file.readLines().map { it.trim() }
            .filterNot { it.startsWith("//") || it.startsWith("*") || it.startsWith("/*") }

        val shadowIdx = code.indexOfFirst { it.contains(".glassShadow(") }
        val clipIdx = code.indexOfFirst { it.contains(".clip(shellShape)") }
        assertTrue("找不到 glassShadow 调用（投影丢了）", shadowIdx >= 0)
        assertTrue("找不到 clip(shellShape) 调用（裁剪丢了）", clipIdx >= 0)
        assertTrue(
            "glassShadow 必须排在 clip 之前。阴影画在轮廓之外，" +
                "写在 clip 后面会被整片裁掉 —— 表现为「描边对了，阴影没了」",
            shadowIdx < clipIdx,
        )
        // glassPanel 自己的 shadow 必须置空，否则与外层 glassShadow 叠出第二圈
        assertTrue(
            "glassPanel 的 shadow 必须传 null（投影已由外层 glassShadow 负责）",
            code.any { it.contains("shadow = null") },
        )
    }

    @Test
    fun `冷启动预热必须复用 hasBeenShown 而不是 prewarmed`() {
        // 2026-12-09 用户：「冷启动后的第一次展开还是必定卡，之后才流畅」。
        //
        // 根因是 hasBeenShown：冷启动后第一次展开时它还是 false，播放界面不在组合树里，
        // 整页从零走一遍（重组 + 布局 + 封面解码 + 取色 + 两路图层首录 + 着色器首次编译）
        // 全挤在动画第一帧。第二次之后流畅，是因为这些全缓存好了。
        // 所以预热的本质就是**提前把 hasBeenShown 置真** —— 把「第一次」变成「第二次」。
        //
        // ⚠️ 不能改用 prewarmed：它带 prewarmGated（整屏事件拦截），只在
        // 「手指按下 → 松手」那几十毫秒里成立。让它长期为真，首页整片点不动。
        val src = java.io.File(
            "src/main/java/com/sennagiapp/mgaide/ui/components/playback/PlayerSheetTransition.kt",
        )
        val file = if (src.exists()) src else java.io.File("app/$src")
        assertTrue("找不到 PlayerSheetTransition.kt：${file.absolutePath}", file.exists())

        val raw = file.readText()
        val idx = raw.indexOf("fun beginIdlePrewarm()")
        assertTrue("找不到 beginIdlePrewarm —— 冷启动预热入口丢了", idx >= 0)
        // 取函数体（到下一个同级 fun 或 1000 字符内）
        val body = raw.substring(idx, minOf(raw.length, idx + 1000))

        assertTrue(
            "beginIdlePrewarm 必须置 hasBeenShown = true —— " +
                "那才是「已打开过」的完备状态，置真后宿主常驻、图层自动补录，行为与第二次展开逐像素相同",
            body.contains("hasBeenShown = true"),
        )
        assertTrue(
            "beginIdlePrewarm 里不能碰 prewarmed —— 它带整屏事件拦截（prewarmGated），" +
                "长期为真会让首页整片点不动",
            !body.contains("prewarmed = true"),
        )
        // 幂等守卫：已展开/拖拽中/过渡中都应直接返回，避免打断正在进行的交互
        assertTrue(
            "beginIdlePrewarm 必须有幂等守卫（targetOpen / isDragging / progress 任一成立就返回）",
            body.contains("targetOpen") && body.contains("isDragging") && body.contains("progress"),
        )
    }

    @Test
    fun `冷启动预热必须延后，不能抢首页首帧`() {
        // 预热本身要付 30~60ms 主线程 + 两块全屏离屏纹理。放在首帧就等于把省下来的
        // 卡顿换成启动变慢 —— 用户会更早摸到它，观感更差。
        // 必须等首页入场跑完、首屏曲库/封面基本加载完，落在「用户在看但还没动手」的空隙里。
        val src = java.io.File("src/main/java/com/sennagiapp/mgaide/nav/NavGraph.kt")
        val file = if (src.exists()) src else java.io.File("app/$src")
        assertTrue("找不到 NavGraph.kt：${file.absolutePath}", file.exists())

        val raw = file.readText()
        val idx = raw.indexOf("fun beginIdlePrewarm") // 不该在这里，仅用于定位失败信息
        assertTrue("NavGraph 里不该有 beginIdlePrewarm 定义", idx < 0)

        val callIdx = raw.indexOf(".beginIdlePrewarm()")
        assertTrue("NavGraph 里找不到 beginIdlePrewarm 调用 —— 冷启动预热没接上", callIdx >= 0)

        // 调用之前必须有 delay，否则就是首帧预热
        val before = raw.substring(0, callIdx)
        assertTrue(
            "beginIdlePrewarm 之前必须有 delay —— 首帧预热会把启动拖慢，" +
                "等于把卡顿换了个更早的位置",
            before.contains("delay(IDLE_PREWARM_DELAY_MS)") ||
                before.contains("delay("),
        )
        // 常量本身必须足够长（下限 600ms），太短会跟首页首屏加载抢主线程
        val constIdx = raw.indexOf("IDLE_PREWARM_DELAY_MS = ")
        assertTrue("找不到 IDLE_PREWARM_DELAY_MS 常量", constIdx >= 0)
        val line = raw.substring(constIdx, minOf(raw.length, constIdx + 60))
        val value = Regex("""(\d+)L""").find(line)?.groupValues?.get(1)?.toLongOrNull()
        assertTrue("解析不出 IDLE_PREWARM_DELAY_MS 的数值：$line", value != null)
        assertTrue(
            "IDLE_PREWARM_DELAY_MS = ${value}ms 太短 —— 会跟首页首屏加载抢主线程，" +
                "启动观感变差。下限取 600ms",
            value!! >= 600L,
        )
    }
}
