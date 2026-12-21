package com.sennagiapp.mgaide.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class HistorySnapshotWriterTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun writeAtomically_replacesContentAndKeepsPreviousVersionAsBackup() {
        val file = temporaryFolder.newFile("history.json")
        file.writeText("old")

        HistorySnapshotWriter.writeAtomically(file, "new")

        assertEquals("new", file.readText())
        assertEquals("old", temporaryFolder.root.resolve("history.json.bak").readText())
    }
}
