package com.sennagiapp.mgaide.data.radar

import org.junit.Assert.*
import org.junit.Test

class RadarBleIdentityTest {
    /** iOS 前台广播：128 位 Service UUID 在 Apple 私有 overflow 区，安卓只看到 Local Name */
    @Test fun iosLocalNameWithoutServiceUuidIsDiscovered() {
        assertEquals(RadarBleIdentity("12345", "测试", false),
            RadarBleIdentity.fromAdvertisement(null, "12345|测试|0|0"))
    }

    @Test fun androidServiceDataTakesPriority() {
        assertEquals(RadarBleIdentity("12345", "Android", true),
            RadarBleIdentity.fromAdvertisement("12345|Android|0|1".toByteArray(), "999|old|0|0"))
    }

    @Test fun unrelatedLocalNamesAreIgnored() {
        assertNull(RadarBleIdentity.fromAdvertisement(null, "iPhone"))
        assertNull(RadarBleIdentity.fromAdvertisement(null, "客厅的小米音箱"))
        // 没有分隔符的纯设备名 / 首段不是 uid 的一律不算
        assertNull(RadarBleIdentity.fromAdvertisement(null, "AirPods Pro"))
    }

    @Test fun emptyOrInvalidServiceDataCanFallBackToIosName() {
        val expected = RadarBleIdentity("12345", "iOS", false)
        for (data in listOf(byteArrayOf(), "broken".toByteArray())) {
            assertEquals(expected, RadarBleIdentity.fromAdvertisement(data, "12345|iOS|0|0"))
        }
    }

    @Test fun malformedIdentitiesAreIgnored() {
        for (payload in listOf("|name|0|0", "12345|name", "12345|name|", "12345|name|0|",
            "12345|name|x|0", "12345|name|0|x", "12345|name|0|0|extra")) {
            assertNull(payload, RadarBleIdentity.fromAdvertisement(null, payload))
        }
    }

    /** 中文昵称 12 字 ≈ 36 字节，被 31 字节上限截断：uid 在前必须认出来，昵称/管理员位残缺 */
    @Test fun truncatedChineseLocalNameStillIdentifiesPeer() {
        val payload = "12345|张三的手机昵称超长测试用例" // 远超广播包上限，尾部 "|0|1" 已被切掉
        val identity = RadarBleIdentity.fromAdvertisement(null, payload)
        assertNotNull(payload, identity)
        assertEquals("12345", identity!!.uid)
        assertTrue(identity.truncated)
        assertFalse(identity.isAdmin)
    }

    /** 短包不可能被截断：这类（"Alexa|Speaker" 之流）不能当同伴 */
    @Test fun shortTwoFieldNamesAreNotTreatedAsTruncated() {
        assertNull(RadarBleIdentity.fromAdvertisement(null, "Alexa|Speaker"))
        assertNull(RadarBleIdentity.fromAdvertisement(null, "12345|ab"))
    }

    @Test fun emptyNicknameAndLegacyThreeFieldFormatRemainSupported() {
        assertEquals(RadarBleIdentity("12345", "", false),
            RadarBleIdentity.fromAdvertisement("12345||0".toByteArray(), null))
    }

    /** 匿名 uid：A + 11 位十六进制（RadarPrefs.resolveRadarUid）也要能过 */
    @Test fun anonymousUidIsAccepted() {
        assertEquals(RadarBleIdentity("A1b2c3d4e5f", "匿名", false),
            RadarBleIdentity.fromAdvertisement(null, "A1b2c3d4e5f|匿名|0|0"))
    }
}
