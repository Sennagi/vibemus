package com.sennagiapp.mgaide.data.local

import android.util.AtomicFile
import androidx.annotation.Keep
import com.sennagiapp.mgaide.data.model.MusicItem
import java.io.File

@Keep
internal data class LibraryContentSnapshot(
    val savedAt: Long = 0L,
    val quku: List<MusicItem>? = null,
    val live: List<MusicItem>? = null,
    val slice: List<MusicItem>? = null,
    val material: List<MusicItem>? = null,
)

/** Compatible with the original filesDir/content_snapshot.json. Serialize reads and replacements. */
internal class LibrarySnapshotStore(filesDir: File) {
    private val file = AtomicFile(File(filesDir, "content_snapshot.json"))

    @Synchronized
    fun read(): LibraryContentSnapshot? = runCatching {
        file.openRead().bufferedReader(Charsets.UTF_8).use {
            AppJson.gson.fromJson(it, LibraryContentSnapshot::class.java)
        }
    }.getOrNull()

    @Synchronized
    fun write(latest: () -> LibraryContentSnapshot) {
        val snapshot = latest()
        if (snapshot.quku.isNullOrEmpty() && snapshot.live.isNullOrEmpty() &&
            snapshot.slice.isNullOrEmpty() && snapshot.material.isNullOrEmpty()) return
        val output = file.startWrite()
        try {
            val writer = output.bufferedWriter(Charsets.UTF_8)
            AppJson.gson.toJson(snapshot, writer)
            writer.flush()
            file.finishWrite(output)
        } catch (failure: Throwable) {
            file.failWrite(output)
            throw failure
        }
    }
}
