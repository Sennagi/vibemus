package com.sennagiapp.mgaide.viewmodel.cards

import com.sennagiapp.mgaide.data.local.AppJson
import com.sennagiapp.mgaide.data.model.IdentityCard
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Snapshot the local identity shown to the peer at exchange time, before resolving location. */
internal fun newExchangeRecord(card: IdentityCard, timestamp: Long, myCard: IdentityCard?): IdentityCard = card.copy(
    exchangeDate = timestamp,
    exchangeCity = ExchangedCardHistory.PENDING_CITY,
    exchangeLatitude = null,
    exchangeLongitude = null,
    myCardJson = myCard?.let { AppJson.gson.toJson(it) },
)

internal class CardExchangeController(
    private val scope: CoroutineScope,
    private val history: ExchangedCardHistory,
    private val location: ExchangeLocationResolver,
    private val myCard: () -> IdentityCard?,
    private val onHistoryChanged: () -> Unit,
) {
    private val _detectedCard = MutableStateFlow<IdentityCard?>(null)
    val detectedCard = _detectedCard.asStateFlow()
    private val _showExchangeSuccess = MutableStateFlow(false)
    val showExchangeSuccess = _showExchangeSuccess.asStateFlow()
    private var successTimer: Job? = null

    fun onCardDetected(card: IdentityCard) {
        _detectedCard.compareAndSet(null, card)
    }

    fun dismissCardExchange() {
        _detectedCard.value = null
    }

    fun confirmCardExchange() {
        val card = _detectedCard.value ?: return
        if (_detectedCard.compareAndSet(card, null)) saveScannedCard(card)
    }

    fun saveScannedCard(card: IdentityCard) {
        scope.launch {
            val initial = newExchangeRecord(card, System.currentTimeMillis(), myCard())
            if (!history.save(initial)) return@launch

            successTimer?.cancel()
            _showExchangeSuccess.value = true
            successTimer = launch {
                delay(2000)
                _showExchangeSuccess.value = false
            }
            launch(Dispatchers.IO) {
                history.completeLocation(initial, location.resolve())
            }
        }
    }

    fun delete(card: IdentityCard) {
        scope.launch {
            history.delete(card)
            onHistoryChanged()
        }
    }

    fun saveEdits(card: IdentityCard) {
        scope.launch { history.save(card) }
    }
}
