package com.sennagiapp.mgaide.data.webdav

import com.sennagiapp.mgaide.data.local.AppJson
import javax.crypto.AEADBadTagException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class WebDavCodecTest {
    @Test
    fun readsLegacyEnvelopeWithoutCompressionFlag() {
        val json = """{"v":1,"alg":"A256GCM+PBKDF2-SHA256","iter":120000,"salt":"AAECAwQFBgcICQoLDA0ODw==","iv":"AAECAwQFBgcICQoL","ct":"F+W9ILtrKT8ETxIKccQ5rJjD0JHnQGgRydHez8A3"}"""
        val blob = AppJson.gson.fromJson(json, WebDavEncryptedBlob::class.java)
        assertEquals("""{"uid":"test"}""", WebDavCodec.decode(blob, "new-fixture", "legacy-fixture"))
        assertThrows(AEADBadTagException::class.java) { WebDavCodec.decode(blob, null, "incorrect") }
    }

    @Test
    fun roundTripsOnBothSidesOfCompressionThreshold() {
        for (size in listOf(65_535, 65_536)) {
            val text = "x".repeat(size)
            val json = WebDavCodec.encode(text, "test-seed")
            val blob = AppJson.gson.fromJson(json, WebDavEncryptedBlob::class.java)
            assertEquals(if (size < 65_536) 0 else 1, blob.z)
            assertEquals(text, WebDavCodec.decode(blob, "test-seed", null))
        }
    }
}
