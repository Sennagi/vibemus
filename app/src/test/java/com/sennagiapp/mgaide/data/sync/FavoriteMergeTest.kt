package com.sennagiapp.mgaide.data.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 收藏合并规则（[resolveFavoriteMerge]）与墓碑。
 *
 * 2026-12-01 用户反馈两件事：
 * 1. 「旧机 100 首收藏，新机 1 首（收藏时间还更新），同步完只剩 1 首」；
 * 2. 「卡面同步好像失效了」—— 另一条线，不在这里。
 *
 * 第 1 条的根因是三端各写一套 LWW，判据还不一致。收口到本文件的实现后，配这组测试锁死。
 * 墓碑（2026-12-02）解决的是反方向问题：**取消收藏传不出去**。
 */
class FavoriteMergeTest {

    private fun keys(prefix: String, count: Int): List<String> =
        (1..count).map { "$prefix$it" }

    private fun merge(
        local: List<String>,
        remote: List<String>,
        localAt: Long = 1_000L,
        remoteAt: Long = 1_000L,
        times: Map<String, Long> = emptyMap(),
        localTombs: Map<String, Long> = emptyMap(),
        remoteTombs: Map<String, Long> = emptyMap(),
        localAdded: Map<String, Long> = emptyMap(),
        remoteAdded: Map<String, Long> = emptyMap(),
        remoteForPush: List<String>? = null,
    ) = resolveFavoriteMerge(
        localKeys = local,
        remoteKeys = remote,
        localUpdatedAt = localAt,
        remoteUpdatedAt = remoteAt,
        favoriteTimes = times,
        localTombstones = localTombs,
        remoteTombstones = remoteTombs,
        localAddedAt = localAdded,
        remoteAddedAt = remoteAdded,
        remoteKeysForPush = remoteForPush ?: remote,
    )

    // ── 基础合并（无墓碑） ──────────────────────────────────────────────

    /**
     * 用户报的事故：新机 1 首、时间更新，不能把旧机 100 首顶掉。
     * 正确结果是并集 101 首 —— 旧机 100 首保住，新机那 1 首也不丢。
     */
    @Test
    fun `newerButTinyLocalKeepsRemoteCollection`() {
        val local = keys("new", 1)
        val remote = keys("old", 100)
        val d = merge(local, remote, localAt = 2_000L, remoteAt = 1_000L)

        assertEquals(101, d.keys.size)
        assertTrue(d.keys.containsAll(remote))
        assertTrue(d.keys.containsAll(local))
        assertTrue(d.needPush)
    }

    /**
     * 旧阈值的漏洞：本地 51 首对云端 100 首时 51×2 < 100 不成立，
     * 旧实现直接走 localIsNewer 整份替换，100 首被 51 首顶掉。
     */
    @Test
    fun `halfSizedLocalStillMergesInsteadOfOverwriting`() {
        val remote = keys("old", 100)
        val local = remote.take(51)
        val d = merge(local, remote, localAt = 2_000L, remoteAt = 1_000L)

        assertEquals(100, d.keys.size)
        assertEquals(remote.toSet(), d.keys.toSet())
        assertFalse(d.adoptedRemoteWholesale)
    }

    /** 远端较新但本地有云端没有的收藏 → 同样取并集，否则本地独有项被删掉。 */
    @Test
    fun `remoteNewerButLocalHasUniqueItemsStillMerges`() {
        val remote = keys("old", 100)
        val local = remote + keys("new", 3)
        val d = merge(local, remote, localAt = 1_000L, remoteAt = 2_000L)

        assertEquals(103, d.keys.size)
        assertTrue(d.keys.containsAll(local))
        assertTrue(d.needPush)
    }

    /** 本地被清空但远端有数据（重装/换机）→ 恢复远端，不能把空清单推上去。 */
    @Test
    fun `emptyLocalRestoresFromRemote`() {
        val remote = keys("old", 100)
        val d = merge(emptyList(), remote, localAt = 2_000L, remoteAt = 1_000L)

        assertEquals(remote, d.keys)
        assertTrue(d.adoptedRemoteWholesale)
    }

    @Test
    fun `identicalSidesNeedNoPush`() {
        val both = keys("k", 10)
        val d = merge(both, both, localAt = 1_000L, remoteAt = 2_000L)

        assertEquals(both, d.keys)
        assertFalse(d.needPush)
    }

    @Test
    fun `emptyRemoteKeepsLocalAndPushes`() {
        val local = keys("k", 5)
        val d = merge(local, emptyList(), localAt = 1_000L, remoteAt = 2_000L)

        assertEquals(local, d.keys)
        assertTrue(d.needPush)
    }

    // ── 墓碑 ──────────────────────────────────────────────────────────

    /**
     * 核心场景：本地删了一首、远端还有 —— 删除必须生效，不能被并集复活。
     * 这是「取消收藏传不出去」的直接回归测试。
     */
    @Test
    fun `localTombstoneRemovesKeyFromRemote`() {
        val local = listOf("a", "b")
        val remote = listOf("a", "b", "c")
        // c 在 500ms 被收藏，1000ms 被本地删除 → 删除晚于收藏，生效
        val d = merge(
            local, remote,
            localAt = 2_000L, remoteAt = 1_000L,
            times = mapOf("a" to 100L, "b" to 200L, "c" to 500L),
            localTombs = mapOf("c" to 1_000L),
        )

        assertFalse(d.keys.contains("c"))
        assertEquals(setOf("a", "b"), d.keys.toSet())
        // 远端还不知道 c 被删了 → 必须回推，否则下次远端又把它并回来
        assertTrue(d.needPush)
    }

    /** 墓碑被远端同步过来后，本地也要删掉 —— 别的设备删的，本机也要跟随。 */
    @Test
    fun `remoteTombstoneRemovesKeyFromLocal`() {
        val local = listOf("a", "b", "c")
        val remote = listOf("a", "b")
        val d = merge(
            local, remote,
            localAt = 1_000L, remoteAt = 2_000L,
            times = mapOf("a" to 100L, "b" to 200L, "c" to 500L),
            remoteTombs = mapOf("c" to 1_000L),
        )

        assertFalse(d.keys.contains("c"))
        assertEquals(setOf("a", "b"), d.keys.toSet())
    }

    /**
     * 墓碑失效：删了之后又加回来。
     * 添加时刻晚于删除时刻 → 墓碑作废，不能把重新收藏的歌删掉。
     */
    @Test
    fun `tombstoneIsIgnoredWhenKeyWasReAddedLater`() {
        val local = listOf("a", "b")
        val remote = listOf("a", "b")
        val d = merge(
            local, remote,
            times = mapOf("a" to 100L, "b" to 100L),   // 首次收藏时刻，故意保持很旧
            localTombs = mapOf("b" to 1_000L),          // 1000 删过
            localAdded = mapOf("b" to 5_000L),          // 5000 又加回来
        )

        assertTrue("删了又加回来的歌必须保留", d.keys.contains("b"))
        // 失效墓碑不进结果，避免它继续生效
        assertTrue(d.tombstones.none { it.key == "b" })
    }

    /**
     * 8.6.571 的真实事故回归：判据曾用 `favoriteTimes` 当「最后添加」的证据，
     * 而那个表存首次收藏时刻、合并时取 min。于是删过再收藏的歌，本地时间被对端那份
     * 旧时间拉回首次时刻，判据重新变成「删除晚于首次收藏」→ 生效 → 歌又被删掉。
     *
     * 这里显式构造「首次收藏很早、删除在中间、重新收藏最晚」，且两侧 favoriteTimes
     * 都只有首次时刻 —— 必须靠 addedAt 才能判对。
     */
    @Test
    fun `reAddedAfterDeleteSurvivesEvenWhenFavoriteTimesIsOld`() {
        val d = merge(
            listOf("a", "b"), listOf("a", "b"),
            times = mapOf("a" to 100L, "b" to 100L),    // 两侧合并后仍是首次时刻 100
            localTombs = mapOf("b" to 1_000L),           // 1000 删过
            localAdded = mapOf("b" to 9_000L),           // 9000 重新收藏
        )

        assertTrue("重新收藏的歌不能被墓碑杀掉（8.6.571 事故）", d.keys.contains("b"))
        assertTrue("失效墓碑必须从结果里移除", d.tombstones.none { it.key == "b" })
    }

    /** 对端还攥着旧墓碑时，本机的添加时刻要能把它压掉（否则两端乒乓删歌）。 */
    @Test
    fun `remoteStaleTombstoneIsOverriddenByLocalAddedAt`() {
        val d = merge(
            listOf("a", "b"), listOf("a", "b"),
            times = mapOf("a" to 100L, "b" to 100L),
            remoteTombs = mapOf("b" to 1_000L),          // 对端记着「1000 删过」
            localAdded = mapOf("b" to 9_000L),           // 本机 9000 又加回来了
        )

        assertTrue(d.keys.contains("b"))
        assertTrue(d.tombstones.none { it.key == "b" })
    }

    /**
     * 缺 addedAt 是**正常删除的常态** —— record() 记删除时只写 deleted，不写 added。
     * 所以只要没有「删后又加回来」的证据，删除就必须生效，不能当成脏数据丢掉。
     */
    @Test
    fun `tombstoneStillWorksWithoutAddedAt`() {
        val d = merge(
            listOf("a"), listOf("a"),
            times = mapOf("a" to 100L),
            localTombs = mapOf("c" to 1_000L),           // 正常删除：只有 deleted
        )

        assertTrue("正常删除的墓碑必须生效", d.tombstones.any { it.key == "c" })
    }

    /**
     * 8.6.575 回归：远端列表还带着该 key、墓碑也没有 addedAt —— 这是**正常删除的
     * 中间态**（本机删了，还没把新列表推上去），绝不能判成脏墓碑。
     * 8.6.574 曾误判，导致删掉的歌一直被同步回来。
     */
    @Test
    fun `tombstoneWithoutAddedAtStillAppliesEvenWhenRemoteListHasKey`() {
        val d = merge(
            listOf("a"), listOf("a", "b"),
            localAt = 500L, remoteAt = 9_000L,
            times = mapOf("a" to 100L, "b" to 100L),
            localTombs = mapOf("b" to 1_000L),
        )

        assertFalse("删除必须生效，不能因远端列表还有它就作废", d.keys.contains("b"))
    }

    /**
     * 真删除的墓碑不能误伤：删掉的 key 不在远端列表里。
     */
    @Test
    fun `legitimateRemoteTombstoneStillApplies`() {
        val d = merge(
            local = listOf("a", "b"),
            remote = listOf("a"),
            times = mapOf("a" to 100L, "b" to 100L),
            remoteTombs = mapOf("b" to 9_000L),
        )

        assertFalse("远端列表里已经没有 b，这是真删除", d.keys.contains("b"))
    }

    /** 删除晚于添加 → 生效（正常取消收藏）。 */
    @Test
    fun `deleteAfterAddStillTakesEffect`() {
        val d = merge(
            listOf("a"), listOf("a", "b"),
            times = mapOf("a" to 100L, "b" to 100L),
            localAdded = mapOf("b" to 500L),             // 500 加
            localTombs = mapOf("b" to 900L),             // 900 删
        )

        assertFalse(d.keys.contains("b"))
    }

    /** 结果里只保留「有墓碑」的 key 的添加时刻，避免同步包无谓膨胀。 */
    @Test
    fun `addedAtOnlyKeepsKeysWithTombstones`() {
        val d = merge(
            listOf("a"), listOf("a"),
            times = mapOf("a" to 100L),
            localAdded = mapOf("a" to 5_000L, "unrelated" to 6_000L),  // unrelated 没有墓碑
        )

        assertTrue("没有墓碑的 key 不该带添加时刻", d.addedAt.keys.none { it == "unrelated" })
    }

    /** 两侧都有同一首的墓碑 → 取更晚的删除时刻。 */
    @Test
    fun `tombstonesMergeByTakingLatestDeletion`() {
        val d = merge(
            listOf("a"), listOf("a"),
            times = mapOf("a" to 100L, "x" to 500L),   // x 在 500 收藏，两处删除都晚于它
            localTombs = mapOf("x" to 1_000L),
            remoteTombs = mapOf("x" to 3_000L),
        )
        assertEquals(3_000L, d.tombstones.first { it.key == "x" }.deletedAt)
    }

    /** 有本地墓碑时不能被「本地疑似丢失」的抢救分支覆盖 —— 那是主动删剩的，不是丢了。 */
    @Test
    fun `activeTombstonesBlockWholesaleRecovery`() {
        val remote = keys("old", 100)
        val local = remote.take(1)                       // 只剩 1 首，看着像丢了
        val d = merge(
            local, remote,
            localAt = 2_000L, remoteAt = 1_000L,
            times = remote.associateWith { 100L },
            localTombs = remote.drop(1).associateWith { 5_000L },  // 另外 99 首是主动删的
        )

        // 主动删除的 99 首不能被抢救回来
        assertEquals(1, d.keys.size)
        assertEquals(remote.take(1).toSet(), d.keys.toSet())
        assertFalse(d.adoptedRemoteWholesale)
    }

    /** 双方都没墓碑、清单一致 → 不需要推。 */
    @Test
    fun `noTombstonesNoPushWhenIdentical`() {
        val both = keys("k", 3)
        val d = merge(both, both)
        assertFalse(d.needPush)
        assertTrue(d.tombstones.isEmpty())
    }

    /**
     * 远端有墓碑却仍把该 key 列在收藏里（自相矛盾）→ 本机合并后必须回推，
     * 否则远端列表永远带着那首，删除等于没生效。实测 q:315 就卡在这里。
     */
    @Test
    fun `pushWhenRemoteStillListsDeletedKey`() {
        val d = merge(
            listOf("a"), listOf("a", "b"),
            times = mapOf("a" to 100L, "b" to 100L),
            localTombs = mapOf("b" to 9_000L),
            remoteTombs = mapOf("b" to 9_000L),
        )

        assertFalse(d.keys.contains("b"))
        assertTrue("远端列表还带着已删的 b，必须推一份干净的过去", d.needPush)
    }

    /**
     * 2026-12-02 实测的死循环：WebDAV 一台设备一个文件，本机只写得了自己那份。
     * 别的设备文件里还留着已删的 q:315，本机推一百次也改不掉它 ——
     * 若拿全设备并集当回推依据，`needPush` 永远为 true，于是每 13 秒空推一整包。
     */
    @Test
    fun `noPushLoopWhenDeletedKeyOnlyLingersInOtherDeviceFile`() {
        // remoteForPush = 本机写得着的文件（共享文件 + 本机设备文件）：已经干净了
        val d = merge(
            local = listOf("a"),
            remote = listOf("a", "b"),          // 全设备并集里还有 b（他机文件里留着）
            remoteForPush = listOf("a"),        // 本机能写的那几份已经不含 b
            times = mapOf("a" to 100L, "b" to 100L),
            localTombs = mapOf("b" to 9_000L),
            remoteTombs = mapOf("b" to 9_000L),
        )

        assertFalse("b 已被墓碑删掉，不能回到结果里", d.keys.contains("b"))
        assertFalse("他机文件里留着 b 不该让本机反复空推", d.needPush)
    }

    /** 但本机能写的文件里若还留着已删项，就必须推 —— 那是本机能修好的。 */
    @Test
    fun `stillPushWhenWritableFileListsDeletedKey`() {
        val d = merge(
            local = listOf("a"),
            remote = listOf("a", "b"),
            remoteForPush = listOf("a", "b"),
            times = mapOf("a" to 100L, "b" to 100L),
            localTombs = mapOf("b" to 9_000L),
            remoteTombs = mapOf("b" to 9_000L),
        )

        assertFalse(d.keys.contains("b"))
        assertTrue("本机写得着的文件里还带着 b，必须推一份干净的过去", d.needPush)
    }

    // ── 墓碑裁剪 ──────────────────────────────────────────────────────

    @Test
    fun `pruneDropsExpiredTombstones`() {
        val now = 100L * 24 * 60 * 60 * 1000
        val tombs = mapOf(
            "fresh" to now - 1_000L,
            "stale" to now - 91L * 24 * 60 * 60 * 1000,
        )
        val pruned = pruneFavoriteTombstones(tombs, now)
        assertTrue(pruned.containsKey("fresh"))
        assertFalse("超过 90 天的墓碑要丢掉，否则同步包无限增长", pruned.containsKey("stale"))
    }

    @Test
    fun `pruneIsNoOpWithoutNow`() {
        val tombs = mapOf("a" to 1_000L)
        assertEquals(tombs, pruneFavoriteTombstones(tombs, now = 0L))
    }

    // ── 多设备远端视图（WebDAV 一台设备一个文件） ──────────────────────

    /**
     * 核心回归：WebDAV 里 A、B 两台设备各写自己的文件，主拉取只看得到共享文件。
     * 不做多设备并集时，A 的收藏永远读不到 B 的 —— 用户看到的就是「两边互不影响」。
     */
}
