package com.sennagiapp.mgaide.viewmodel.cards

import com.google.gson.reflect.TypeToken
import com.sennagiapp.mgaide.data.local.AppJson
import com.sennagiapp.mgaide.data.model.IdentityCard
import com.sennagiapp.mgaide.viewmodel.MvExchangedCardDelete
import java.io.File
import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal fun mergeExchangedCardDeletes(
    local: List<MvExchangedCardDelete>,
    remote: List<MvExchangedCardDelete>
): List<MvExchangedCardDelete> {
    return (local + remote)
        .asSequence()
        .filter { it.id.isNotBlank() && it.deletedAt > 0L }
        .groupBy { if (it.exchangeDate > 0L) "${it.id}|${it.exchangeDate}" else it.id }
        .mapNotNull { (_, list) -> list.maxByOrNull { it.deletedAt } }
        .sortedByDescending { it.deletedAt }
        .toList()
}

internal fun applyExchangedCardDeletes(
    cards: List<IdentityCard>,
    deletes: List<MvExchangedCardDelete>
): List<IdentityCard> {
    if (cards.isEmpty() || deletes.isEmpty()) return cards
    val exactKeyDeletes = deletes
        .asSequence()
        .filter { it.exchangeDate > 0L }
        .map { "${it.id}|${it.exchangeDate}" }
        .toSet()

    val legacyDeletedAtById = deletes
        .asSequence()
        .filter { it.exchangeDate <= 0L }
        .groupBy { it.id }
        .mapNotNull { (id, list) -> list.maxByOrNull { it.deletedAt }?.let { id to it.deletedAt } }
        .toMap()

    return cards.filter { card ->
        val key = "${card.id}|${card.exchangeDate}"
        if (key in exactKeyDeletes) return@filter false
        val t = legacyDeletedAtById[card.id] ?: return@filter true
        card.exchangeDate > t
    }
}

/** Disk entries keep the most recent 800 tombstones. The caller can apply the whole incoming batch. */
internal class CardDeletionLedger(filesDir: File) {
    private val file = File(filesDir, "exchanged_cards_deleted.json")
    private val backup = File(filesDir, "${file.name}.bak")
    private val pending = File(filesDir, "${file.name}.tmp")
    private val listType = object : TypeToken<List<MvExchangedCardDelete>>() {}.type
    private val mutex = Mutex()

    fun updatedAt(): Long = file.lastModified()

    suspend fun read(): List<MvExchangedCardDelete> = withContext(Dispatchers.IO) {
        mutex.withLock { mergeExchangedCardDeletes(emptyList(), readEntries()) }
    }

    private fun readEntries(): List<MvExchangedCardDelete> {
        if (!file.isFile) return emptyList()
        return runCatching { AppJson.gson.fromJson<List<MvExchangedCardDelete>>(file.readText(), listType) }
            .getOrNull().orEmpty()
    }

    suspend fun merge(entries: List<MvExchangedCardDelete>, updatedAt: Long): List<MvExchangedCardDelete> =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val merged = mergeExchangedCardDeletes(readEntries(), entries)
                try {
                    pending.writeText(AppJson.gson.toJson(merged.take(800)))
                    if (file.isFile) Files.copy(file.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING)
                    try {
                        Files.move(pending.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
                    } catch (_: AtomicMoveNotSupportedException) {
                        Files.move(pending.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
                    }
                    if (updatedAt > 0L) {
                        file.setLastModified(updatedAt)
                        if (backup.exists()) backup.setLastModified(updatedAt)
                    }
                } catch (failure: IOException) {
                    android.util.Log.w("MGAideCard", "无法写入交换记录删除标记", failure)
                } finally {
                    pending.delete()
                }
                merged
            }
        }

    suspend fun clear() = withContext(Dispatchers.IO) {
        mutex.withLock {
            listOf(file, backup, pending).forEach { it.delete() }
        }
    }
}
