package com.sennagiapp.mgaide.download

import android.app.Application
import android.content.ContentUris
import android.os.Environment
import android.provider.MediaStore
import com.sennagiapp.mgaide.data.model.MusicItem
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

internal class DownloadedMusicFiles(
    private val app: Application,
    private val scope: CoroutineScope,
) {
    private var downloadedFilesJob: Job? = null
    private var downloadedFilesLoadedOnce = false
    private val _downloadedFiles = MutableStateFlow<List<MusicItem>>(emptyList())
    val downloadedFiles: StateFlow<List<MusicItem>> = _downloadedFiles.asStateFlow()

    fun loadDownloadedFiles() {
        downloadedFilesJob?.cancel()
        downloadedFilesJob = scope.launch(Dispatchers.IO) {
            try {
                val context = app
                val resolver = context.contentResolver
                val items = ArrayList<MusicItem>()

                val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                val projection = arrayOf(
                    MediaStore.Downloads._ID,
                    MediaStore.Downloads.DISPLAY_NAME,
                    MediaStore.Downloads.DATE_ADDED
                )

                val selection = "${MediaStore.Downloads.RELATIVE_PATH} LIKE ?"
                val selectionArgs = arrayOf("${Environment.DIRECTORY_DOWNLOADS}/MG Aide/%")

                resolver.query(
                    collection,
                    projection,
                    selection,
                    selectionArgs,
                    "${MediaStore.Downloads.DATE_ADDED} DESC"
                )?.use { cursor ->
                    val idIndex = cursor.getColumnIndexOrThrow(MediaStore.Downloads._ID)
                    val displayNameIndex = cursor.getColumnIndexOrThrow(MediaStore.Downloads.DISPLAY_NAME)

                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idIndex)
                        val displayName = cursor.getString(displayNameIndex)

                        // 检查是否是音频文件
                        val audioExtensions = listOf(".mp3", ".flac", ".wav", ".aac", ".m4a", ".ogg", ".wma")
                        val extension = audioExtensions.firstOrNull { ext ->
                            displayName.endsWith(ext, ignoreCase = true)
                        } ?: continue

                        val base = displayName.removeSuffix(extension).removeSuffix(extension.uppercase())
                        val parts = base.split(" - ")
                        // 新格式：歌名 - 歌手
                        val title = if (parts.size > 1) {
                            parts.dropLast(1).joinToString(" - ").replace("_", " ")
                        } else {
                            base.replace("_", " ")
                        }
                        val artist = if (parts.size > 1) parts.last().replace("_", " ") else "Unknown"

                        val uri = ContentUris.withAppendedId(collection, id)

                        items.add(
                            MusicItem(
                                title = title,
                                artist = artist,
                                url = uri.toString(),
                                tips = displayName
                            )
                        )
                    }
                }

                if (items.isEmpty()) {
                    val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "MG Aide")
                    if (dir.exists() && dir.isDirectory) {
                        val audioExtensions = listOf(".mp3", ".flac", ".wav", ".aac", ".m4a", ".ogg", ".wma")
                        val files = dir.listFiles { file ->
                            file.isFile && audioExtensions.any { ext ->
                                file.name.endsWith(ext, ignoreCase = true)
                            }
                        }
                        val sortedFiles = files?.sortedByDescending { it.lastModified() } ?: emptyList()

                        items.addAll(
                            sortedFiles.map { file ->
                                val name = file.name
                                // 移除所有可能的后缀
                                val nameWithoutExt = audioExtensions.fold(name) { acc, ext ->
                                    if (acc.endsWith(ext, ignoreCase = true)) {
                                        acc.substring(0, acc.length - ext.length)
                                    } else {
                                        acc
                                    }
                                }

                                val parts = nameWithoutExt.split(" - ")
                                // 新格式：歌名 - 歌手
                                val title = if (parts.size > 1) {
                                    parts.dropLast(1).joinToString(" - ").replace("_", " ")
                                } else {
                                    nameWithoutExt.replace("_", " ")
                                }
                                val artist = if (parts.size > 1) parts.last().replace("_", " ") else "Unknown"

                                MusicItem(
                                    title = title,
                                    artist = artist,
                                    url = file.absolutePath,
                                    tips = file.name
                                )
                            }
                        )
                    }
                }

                _downloadedFiles.value = items
                downloadedFilesLoadedOnce = true
            } catch (e: Exception) {
                e.printStackTrace()
                downloadedFilesLoadedOnce = true
            }
        }
    }

    fun ensureDownloadedFilesLoaded(force: Boolean = false) {
        if (!force && downloadedFilesLoadedOnce) return
        if (downloadedFilesJob?.isActive == true) return
        loadDownloadedFiles()
    }
}
