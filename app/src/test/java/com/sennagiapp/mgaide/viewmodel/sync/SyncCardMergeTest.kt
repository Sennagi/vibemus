package com.sennagiapp.mgaide.viewmodel.sync

import com.sennagiapp.mgaide.data.model.IdentityCard
import com.sennagiapp.mgaide.viewmodel.MvExchangedCardDelete
import com.sennagiapp.mgaide.viewmodel.cards.applyExchangedCardDeletes
import com.sennagiapp.mgaide.viewmodel.cards.mergeExchangedCardDeletes
import org.junit.Assert.assertEquals
import org.junit.Test

class SyncCardMergeTest {
    @Test fun exactAndLegacyDeletesSurviveMergeAndRetry() {
        fun card(time: Long) = IdentityCard(id = "peer", name = "A", avatar = "", signature = "", exchangeDate = time)
        val old = MvExchangedCardDelete(id = "peer", deletedAt = 20)
        val exact = MvExchangedCardDelete(id = "peer", exchangeDate = 30, deletedAt = 35)
        val latest = exact.copy(deletedAt = 40)
        val merged = mergeExchangedCardDeletes(listOf(old, exact), listOf(latest))
        assertEquals(listOf(latest, old), merged)
        assertEquals(merged, mergeExchangedCardDeletes(merged, listOf(old, latest)))
        assertEquals(listOf(card(25), card(50)), applyExchangedCardDeletes(
            listOf(card(10), card(25), card(30), card(50)), merged,
        ))
    }

    /**
     * 兑换的卡面跨设备（2026-12-02 用户实测：平板兑换了两张卡，手机一张都没有）。
     *
     * 根因是落地只读主拉取那**一个**文件，别的设备兑换的卡躺在自己的设备文件里读不到。
     * 修法是把各设备文件的卡片列表逐份 [mergeIdentityCards] 进来 —— 该函数按
     * `id|exchangeDate` 去重且本地优先，所以这条测试同时锁两件事：
     * 1) 三份设备文件的卡能并成完整一份；
     * 2) 重复并同一份不会翻倍（幂等），否则每轮同步都会把列表撑大。
     */
    @Test
    fun exchangedCardsFromEveryDeviceFileAreUnionedIdempotently() {
        fun card(id: String, date: Long) =
            IdentityCard(id = id, name = id, avatar = "", signature = "", exchangeDate = date)

        val local = listOf(card("self", 10))
        val phoneFile = listOf(card("phone-friend", 20))
        val tabletFile = listOf(card("tablet-friend-a", 30), card("tablet-friend-b", 40))

        // 模拟「逐份并进来」：本地作为起点，每份设备文件 merge 一次
        var merged = local
        for (part in listOf(phoneFile, tabletFile)) {
            merged = mergeIdentityCards(merged, part)
        }
        assertEquals(4, merged.size)
        assertEquals(
            setOf("self", "phone-friend", "tablet-friend-a", "tablet-friend-b"),
            merged.map { it.id }.toSet(),
        )

        // 再跑一轮（下一轮同步）：同一批设备文件重复并，结果不变
        var again = merged
        for (part in listOf(phoneFile, tabletFile)) {
            again = mergeIdentityCards(again, part)
        }
        assertEquals(4, again.size)
        assertEquals(merged, again)
    }
}
