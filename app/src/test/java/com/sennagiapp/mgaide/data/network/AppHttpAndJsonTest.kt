package com.sennagiapp.mgaide.data.network

import com.sennagiapp.mgaide.data.local.AppJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import java.util.concurrent.TimeUnit

class AppHttpAndJsonTest {

    @Test
    fun appHttp_newBuilder_shares_connectionPool_and_dispatcher_with_singleton() {
        val base = AppHttp.client
        val derived = AppHttp.newBuilder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .build()

        assertSame(base.connectionPool, derived.connectionPool)
        assertSame(base.dispatcher, derived.dispatcher)
        assertEquals(5_000, derived.connectTimeoutMillis)
    }

    @Test
    fun appJson_exposes_stable_singleton_instances() {
        assertSame(AppJson.gson, AppJson.gson)
        assertSame(AppJson.prettyGson, AppJson.prettyGson)
        assertEquals("""{"a":1}""", AppJson.gson.toJson(mapOf("a" to 1)))
        assertEquals("{\n  \"a\": 1\n}", AppJson.prettyGson.toJson(mapOf("a" to 1)))
    }
}
