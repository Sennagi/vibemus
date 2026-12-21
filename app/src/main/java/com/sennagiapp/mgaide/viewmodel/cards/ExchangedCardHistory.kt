package com.sennagiapp.mgaide.viewmodel.cards

import android.content.Context
import com.sennagiapp.mgaide.data.model.IdentityCard
import com.sennagiapp.mgaide.data.repository.IdentityCardRepository
import com.sennagiapp.mgaide.viewmodel.MvExchangedCardDelete
import com.sennagiapp.mgaide.viewmodel.MvUiGeoInfo
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal class ExchangedCardHistory(context: Context) {
    private val repository = IdentityCardRepository(context)
    private val legacySnapshot = File(context.filesDir, "exchanged_cards.json")
    val deletes = CardDeletionLedger(context.filesDir)
    private val _records = MutableStateFlow<List<IdentityCard>>(emptyList())
    val records = _records.asStateFlow()

    fun start(scope: CoroutineScope) {
        scope.launch {
            repository.migrateFromJsonFile()
            repository.sanitizeStoredMessages()
            refresh()
        }
        scope.launch {
            repository.observeExchangedCards().collect { _records.value = it }
        }
    }

    suspend fun updatedAt(): Long = maxOf(repository.getLastUpdatedAt(), legacySnapshot.lastModified())

    suspend fun load(): List<IdentityCard> = repository.getExchangedCards()

    suspend fun refresh(): List<IdentityCard> = load().also { _records.value = it }

    suspend fun search(query: String): List<IdentityCard> = repository.searchCards(query)

    suspend fun save(card: IdentityCard): Boolean {
        repeat(3) { attempt ->
            if (repository.saveCard(card)) {
                refresh()
                return true
            }
            if (attempt < 2) delay(100)
        }
        return false
    }

    suspend fun completeLocation(card: IdentityCard, location: MvUiGeoInfo?) {
        val updated = repository.completePendingLocation(
            card.id, card.exchangeDate, PENDING_CITY,
            location?.address?.takeIf { it.isNotBlank() } ?: "未知地点",
            location?.latitude, location?.longitude, keepCoordinates = location == null,
        )
        if (updated) refresh()
    }

    suspend fun delete(card: IdentityCard) {
        repository.deleteCard(card.id, card.exchangeDate)
        val now = System.currentTimeMillis()
        deletes.merge(listOf(MvExchangedCardDelete(card.id, card.exchangeDate, now)), now)
        refresh()
    }

    suspend fun replaceFromSync(cards: List<IdentityCard>, updatedAt: Long = 0L): Boolean {
        if (!repository.saveAll(cards)) {
            refresh()
            return false
        }
        stampLegacySnapshot(updatedAt)
        _records.value = cards
        return true
    }

    fun stampLegacySnapshot(time: Long) {
        if (time > 0L && legacySnapshot.isFile) legacySnapshot.setLastModified(time)
    }

    fun hideOnLogout() {
        _records.value = emptyList()
    }

    suspend fun clearStoredCards() {
        repository.saveAll(emptyList())
    }

    suspend fun clearLegacyFiles() {
        legacySnapshot.delete()
        deletes.clear()
    }

    companion object {
        const val PENDING_CITY = "定位获取中"
    }
}
