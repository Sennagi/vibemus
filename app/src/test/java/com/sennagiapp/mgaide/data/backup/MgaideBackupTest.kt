package com.sennagiapp.mgaide.data.backup

import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.data.model.PlaybackRecord
import com.sennagiapp.mgaide.data.radar.RadarChat
import com.sennagiapp.mgaide.data.radar.RadarCaptureRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class MgaideBackupTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun writeZip(name: String, entries: Map<String, String>): File {
        val file = tempFolder.newFile(name)
        ZipOutputStream(file.outputStream().buffered()).use { zip ->
            entries.forEach { (entryName, content) ->
                zip.putNextEntry(ZipEntry(entryName))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        }
        return file
    }

    @Test
    fun musicAndPreferencesRoundTripWithoutAViewModel() {
        val song = MusicItem(title = "演出", index = 8)
        val record = PlaybackRecord(item = song, timestamp = 1234L, msListened = 15000L)
        val snapshot = BackupMusicSnapshot(listOf(song), emptyList(), listOf(song), emptyList(), emptyList(),
            emptyList(), listOf(record), mapOf("2026-11-29" to 15000L))
        val prefs = mapOf("display" to mapOf("label" to "live"))
        val archive = MgaideBackup.write(tempFolder.root, snapshot, null, MgaideBackup.RadarBundle(), prefs)
        val target = object : BackupMergeTarget {
            override fun importFavoritesMerge(items: List<MusicItem>, fm: Boolean): Int {
                assertFalse(fm)
                assertEquals(snapshot.favorites, items)
                return items.size
            }
            override fun importLibraryIfEmpty(section: BackupLibrary, items: List<MusicItem>): Boolean {
                assertEquals(BackupLibrary.Quku, section)
                assertEquals(snapshot.quku, items)
                return true
            }
            override fun importPlaybackHistoryMerge(records: List<PlaybackRecord>): Int {
                assertEquals(snapshot.playback, records)
                return records.size
            }
            override fun importListeningHistoryMerge(map: Map<String, Long>): Int {
                assertEquals(snapshot.listening, map)
                return map.size
            }
            override fun importRadarMerge(chats: Map<String, List<RadarChat.ChatMessage>>, captures: List<RadarCaptureRecord>): Int =
                error("Empty radar section should be omitted")
        }
        val result = MgaideBackup.restore(archive.file, target, { error("Unexpected widget section") }) {
            assertEquals(prefs, it)
            1
        }
        assertTrue(result.ok)
        assertEquals(setOf("收藏", "曲库", "播放明细", "听歌时长", "偏好项"), result.detail.keys)
    }

    @Test
    fun looksLikePackage_returns_true_when_manifest_json_exists() {
        val pkg = writeZip(
            "valid.zip",
            mapOf(
                "favorites.json" to "[]",
                "manifest.json" to """{"formatVersion":1}""",
            ),
        )
        assertTrue(MgaideBackup.looksLikePackage(pkg))
    }

    @Test
    fun looksLikePackage_returns_false_without_manifest_or_for_invalid_files() {
        val otherZip = writeZip("other.zip", mapOf("readme.txt" to "hello"))
        assertFalse(MgaideBackup.looksLikePackage(otherZip))

        val plainText = tempFolder.newFile("not_a_zip.zip").apply { writeText("plain text") }
        assertFalse(MgaideBackup.looksLikePackage(plainText))

        val missing = File(tempFolder.root, "does_not_exist.zip")
        assertFalse(MgaideBackup.looksLikePackage(missing))
    }
}
