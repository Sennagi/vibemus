package com.sennagiapp.mgaide.data.share

import com.sennagiapp.mgaide.BuildConfig
import com.sennagiapp.mgaide.data.model.IdentityCard
import com.sennagiapp.mgaide.data.radar.RadarCaptureRecord
import com.sennagiapp.mgaide.data.radar.RadarChat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MgaBackupTest {

    private fun samplePayload(
        dataVersion: Int = 2,
        dataType: String = MgaBackup.DATA_TYPE_USER_SHARE,
        minAppVersion: String = "",
        uid: String = "UID12345",
    ) = MgaBackup.Payload(
        dataVersion = dataVersion,
        dataType = dataType,
        minAppVersion = minAppVersion,
        exportedAt = 1_700_000_000_000L,
        uid = uid,
        name = "毛怪测试",
        ownerUid = "UID99999",
        ownerName = "导出者",
        cards = listOf(
            IdentityCard(
                id = "card-1",
                name = "测试名片",
                avatar = "https://example.com/a.png",
                signature = "hello",
                exchangeDate = 1_700_000_000_000L,
                exchangeCity = "厦门",
            ),
        ),
        messages = listOf(
            RadarChat.ChatMessage(
                fromUid = "UID99999",
                fromName = "导出者",
                text = "你好呀",
                at = 1_700_000_000_123L,
                mine = true,
                channel = "lan",
            ),
        ),
        captures = listOf(
            RadarCaptureRecord(uid = "UID12345", capturedAt = 1_700_000_000_456L, city = "上海"),
        ),
        media = listOf(
            MgaBackup.MediaEntry(file = "abc.jpg", ext = "jpg", dataB64 = "AQID"),
        ),
    )

    @Test
    fun encode_and_decode_roundtrip_preserves_payload_and_fills_minAppVersion() {
        val encoded = MgaBackup.encode(samplePayload())
        val result = MgaBackup.decode(encoded)

        assertTrue("Expected Success but got $result", result is MgaBackup.DecodeResult.Success)
        val decoded = (result as MgaBackup.DecodeResult.Success).payload
        assertEquals("UID12345", decoded.uid)
        assertEquals("毛怪测试", decoded.name)
        assertEquals("UID99999", decoded.ownerUid)
        assertEquals(BuildConfig.VERSION_NAME, decoded.minAppVersion)
        assertEquals(1, decoded.cards.size)
        assertEquals("厦门", decoded.cards.first().exchangeCity)
        assertEquals(1, decoded.messages.size)
        assertEquals("你好呀", decoded.messages.first().text)
        assertEquals(1, decoded.captures.size)
        assertEquals(1, decoded.media.size)
    }

    @Test
    fun decode_rejects_short_or_wrong_magic_bytes_as_not_our_package() {
        assertEquals(MgaBackup.DecodeResult.NotOurPackage, MgaBackup.decode(ByteArray(0)))
        assertEquals(MgaBackup.DecodeResult.NotOurPackage, MgaBackup.decode("MGABACK".toByteArray()))
        val fake = ByteArray(128) { it.toByte() }
        assertEquals(MgaBackup.DecodeResult.NotOurPackage, MgaBackup.decode(fake))
    }

    @Test
    fun decode_detects_single_bit_tampering_via_gcm_tag() {
        val encoded = MgaBackup.encode(samplePayload())
        val tampered = encoded.copyOf()
        tampered[tampered.lastIndex] = (tampered[tampered.lastIndex].toInt() xor 0x01).toByte()

        assertEquals(MgaBackup.DecodeResult.Corrupted, MgaBackup.decode(tampered))
    }

    @Test
    fun decode_requests_newer_app_when_container_version_is_higher() {
        val encoded = MgaBackup.encode(samplePayload())
        val futureContainer = encoded.copyOf()
        // Bytes [7..10] hold container version in big-endian; bump to 99
        futureContainer[7] = 0
        futureContainer[8] = 0
        futureContainer[9] = 0
        futureContainer[10] = 99

        assertEquals(
            MgaBackup.DecodeResult.NeedsNewerApp(""),
            MgaBackup.decode(futureContainer),
        )
    }

    @Test
    fun decode_requests_newer_app_when_dataVersion_or_dataType_unsupported() {
        val newerData = MgaBackup.encode(samplePayload(dataVersion = 99, minAppVersion = "9.0.0"))
        assertEquals(
            MgaBackup.DecodeResult.NeedsNewerApp("9.0.0"),
            MgaBackup.decode(newerData),
        )

        val unknownType = MgaBackup.encode(samplePayload(dataType = "future_type", minAppVersion = "9.1.0"))
        assertEquals(
            MgaBackup.DecodeResult.NeedsNewerApp("9.1.0"),
            MgaBackup.decode(unknownType),
        )
    }

    @Test
    fun decode_rejects_blank_uid_or_non_positive_dataVersion_as_corrupted() {
        assertEquals(
            MgaBackup.DecodeResult.Corrupted,
            MgaBackup.decode(MgaBackup.encode(samplePayload(uid = "   "))),
        )
        assertEquals(
            MgaBackup.DecodeResult.Corrupted,
            MgaBackup.decode(MgaBackup.encode(samplePayload(dataVersion = 0))),
        )
    }
}
