package com.sennagiapp.mgaide.download

import com.sennagiapp.mgaide.data.model.MusicItem
import kotlinx.coroutines.flow.MutableStateFlow

data class DownloadTask(
    val id: String,
    val title: String,
    val type: String, // "music", "lyric", or "file"
    val musicItem: MusicItem? = null,
    val url: String? = null, // For generic file downloads
    val state: MutableStateFlow<DownloadTaskState>,
    val progress: MutableStateFlow<Float>,
    val speed: MutableStateFlow<Long>,
    val etaSeconds: MutableStateFlow<Int>
)

enum class DownloadTaskState {
    Queued,      // 等待中
    Downloading, // 下载中
    Success,     // 完成
    Failed,      // 失败
    Cancelled    // 取消
}
