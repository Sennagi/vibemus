package com.sennagiapp.mgaide.service

import android.net.Uri
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import com.sennagiapp.mgaide.data.network.NeteaseRadioClient

/**
 * 网易云播客直链按需解析 DataSource：
 * ExoPlayer 打开 outer/url 时才用浏览器 UA 跟随重定向取真实 CDN 直链
 * （播放器默认 UA 直接请求 outer/url 会被风控返回 JSON，extractor 无法识别）。
 * 点播哪首解析哪首，队列构建零网络请求；其它 URI 原样透传。
 */
class NeteaseResolvingDataSource(
    private val upstream: DataSource
) : DataSource {

    private var resolvedUri: Uri? = null

    override fun open(dataSpec: DataSpec): Long {
        val uri = dataSpec.uri.toString()
        val opened = if (uri.contains("music.163.com/song/media/outer/url")) {
            val resolvedUrl = NeteaseRadioClient.resolveAudioUrl(uri)
            dataSpec.buildUpon().setUri(Uri.parse(resolvedUrl)).build()
        } else {
            dataSpec
        }
        resolvedUri = opened.uri
        return upstream.open(opened)
    }

    override fun getUri(): Uri? = resolvedUri ?: upstream.uri

    override fun addTransferListener(transferListener: androidx.media3.datasource.TransferListener) {
        upstream.addTransferListener(transferListener)
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
        upstream.read(buffer, offset, length)

    override fun close() {
        upstream.close()
    }
}
