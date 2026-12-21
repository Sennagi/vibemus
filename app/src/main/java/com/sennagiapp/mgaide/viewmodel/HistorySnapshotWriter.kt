package com.sennagiapp.mgaide.viewmodel

import java.io.File

internal object HistorySnapshotWriter {
    fun write(filesDir: File, playbackJson: String, listeningJson: String) {
        writeAtomically(File(filesDir, "playback_history.json"), playbackJson)
        writeAtomically(File(filesDir, "listening_history.json"), listeningJson)
    }

    internal fun writeAtomically(file: File, content: String) {
        val tmp = File(file.parentFile, "${file.name}.tmp")
        val backup = File(file.parentFile, "${file.name}.bak")
        tmp.writeText(content)

        if (backup.exists()) backup.delete()
        if (file.exists() && !file.renameTo(backup)) file.delete()

        if (!tmp.renameTo(file)) {
            if (backup.exists()) {
                backup.renameTo(file)
            } else {
                file.writeText(content)
            }
        }
    }
}
