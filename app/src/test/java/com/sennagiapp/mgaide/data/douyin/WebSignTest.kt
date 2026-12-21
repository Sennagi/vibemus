package com.sennagiapp.mgaide.data.douyin

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * [WebSign] 对拍 Python 参考实现（JoeanAmier/TikTokDownloader `websign.py`）。
 * 期望值由参考算法以固定输入 + 固定时间戳 1700000000 算出。
 */
class WebSignTest {

    @Test
    fun sign_matchesPythonReference() {
        val query = "device_platform=webapp&aid=6383&sec_user_id=MS4wLjAB&max_cursor=0&count=15" +
            "&msToken=abc%2Fdef%3D&uifid=uid-123_456.x&a_bogus=Dkdpgh2ZmsQB80%2FMfvV36XI1R45-WUAlEixNLwo"
        val expected = "device_platform=webapp&aid=6383&sec_user_id=MS4wLjAB&max_cursor=0&count=15" +
            "&msToken=abc%2Fdef%3D&uifid=uid-123_456.x&a_bogus=Dkdpgh2ZmsQB80%2FMfvV36XI1R45-WUAlEixNLwo" +
            "&timestamp=1700000000&x-secsdk-web-signature=01c57f8e29bdc5368645642edf7074be"
        assertEquals(expected, WebSign.sign(query, "uid-123_456.x", nowSeconds = 1700000000))
    }

    @Test
    fun sign_appendsUifidWhenMissing() {
        val out = WebSign.sign("aid=6383&count=15", "my-uifid", nowSeconds = 1)
        // 缺 uifid 时补到 timestamp 之前
        assert(out.contains("&uifid=my-uifid&timestamp=1&x-secsdk-web-signature="))
    }
}
