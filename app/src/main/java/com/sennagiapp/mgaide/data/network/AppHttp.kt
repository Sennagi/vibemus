package com.sennagiapp.mgaide.data.network

import okhttp3.OkHttpClient

/**
 * 全项目共享的 [OkHttpClient] 单一出处。
 *
 * OkHttp 官方建议整个进程只维护一个底层连接池与 Dispatcher 线程池：
 * - 普通请求直接使用 [client]；
 * - 需要自定义超时、CookieJar、重定向策略或拦截器时调用 [newBuilder]，
 *   派生出的客户端会自动复用同一个连接池与线程池，不额外开线程、不丢失 HTTP/2 与 TLS 会话复用。
 */
internal object AppHttp {

    val client: OkHttpClient by lazy { OkHttpClient() }

    fun newBuilder(): OkHttpClient.Builder = client.newBuilder()
}
