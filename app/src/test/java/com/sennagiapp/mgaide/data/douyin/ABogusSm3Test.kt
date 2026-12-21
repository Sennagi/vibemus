package com.sennagiapp.mgaide.data.douyin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [ABogus] 内联 SM3 对照 GB/T 32905-2016 标准向量。
 *
 * 2026-12-14 手写移植时曾算错三处（W' 取法 / 压缩输出与 IV 是异或 / 32 位截断），
 * 没有这组向量根本发现不了 —— 签名错了服务端只会静默拒绝，不会告诉你为什么。
 */
class ABogusSm3Test {

    private fun hex(bytes: ByteArray) = bytes.joinToString("") { "%02x".format(it) }

    @Test
    fun sm3_abc_matchesStandardVector() {
        assertEquals("66c7f0f462eeedd9d1f2d46bdc10e4e24167c4875cf2f7a2297da02b8f4ba8e0", hex(ABogus.sm3("abc".toByteArray())))
    }

    @Test
    fun sm3_64ByteMessage_matchesStandardVector() {
        // 标准附录示例：64 字节 "abcd" 重复 16 次（恰好一个完整块，验证填充出第二块）
        val msg = "abcd".repeat(16).toByteArray()
        assertEquals("debe9ff92275b8a138604889c18e5a4d6fdb70e5387e5765293dcba39c0c5732", hex(ABogus.sm3(msg)))
    }

    @Test
    fun sign_returnsUrlSafeNonEmptyToken() {
        val token = ABogus.sign("device_platform=webapp&aid=6383&count=15")
        assertTrue(token.isNotBlank())
        // 自定义 Base64 输出只含 s4 字符表字符 + 填充 '='，URL 编码后 '/' 变 %2F，不应有裸空格
        assertTrue(token.none { it == ' ' })
    }
}
