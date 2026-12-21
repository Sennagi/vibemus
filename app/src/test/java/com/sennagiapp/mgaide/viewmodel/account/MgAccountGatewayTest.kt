package com.sennagiapp.mgaide.viewmodel.account

import com.sennagiapp.mgaide.data.model.MgUserProfile
import com.sennagiapp.mgaide.data.network.AppHttp
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class MgAccountGatewayTest {
    private fun offlineGateway(reply: (Request) -> String): MgAccountGateway {
        val client = AppHttp.newBuilder().addInterceptor { chain ->
            val request = chain.request()
            Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(reply(request).toResponseBody("application/json".toMediaType()))
                .build()
        }.build()
        return MgAccountGateway(client, client)
    }

    @Test fun successfulLoginUsesTheReturnedAccountProfile() {
        val calls = mutableListOf<String>()
        val gateway = offlineGateway { request ->
            calls += request.method + " " + request.url.encodedPath
            when (request.url.encodedPath) {
                "/auth/login" -> """{"code":0,"uid":700}"""
                "/user/info" -> """{"code":0,"data":{"uid":713,"nickname":"Local","avatar":"/test.jpg"}}"""
                else -> error("Unexpected request")
            }
        }

        val profile = gateway.authenticate("fixture", "fixture")
        assertEquals(MgUserProfile("713", "Local", "https://2550505.com/test.jpg"), profile)
        assertEquals(listOf("POST /auth/login", "GET /user/info"), calls)
    }

    @Test fun rejectedLoginStopsBeforeRequestingTheProfile() {
        val gateway = offlineGateway { request ->
            assertEquals("/auth/login", request.url.encodedPath)
            """{"code":1,"msg":"fixture rejected"}"""
        }

        val failure = assertThrows(IllegalStateException::class.java) { gateway.authenticate("fixture", "fixture") }
        assertEquals("fixture rejected（code=1）", failure.message)
    }
}
