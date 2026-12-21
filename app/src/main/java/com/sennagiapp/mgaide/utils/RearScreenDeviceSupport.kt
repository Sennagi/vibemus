package com.sennagiapp.mgaide.utils

import android.os.Build

/**
 * 背屏（妙享背屏）机型定向判断 —— 仅小米 17 Pro / 17 Pro Max / 18 Pro / 18 Pro Max
 * 这四款机型显示「设置-音频 → 背屏样式」入口（2026-12-15 用户要求）。
 *
 * 小米在 `ro.product.marketname`（小米机型标准属性，HyperOS 专属）里写营销名，
 * 例如真机实测：`Xiaomi 18 Pro`（`Build.MODEL` 是 M610BB、`Build.DEVICE` 是 hongkong）。
 * 但海外/定制 ROM 上该属性可能为空，所以用**型号码 + 代号**兜底：
 *
 * | 机型             | MODEL 型号码（国行/全球）                                     | 设备代号           |
 * |------------------|----------------------------------------------------------------|--------------------|
 * | 小米 17 Pro       | 25098PN5AC                                                   | （pudding）        |
 * | 小米 17 Pro Max   | 2509FPN0BC                                                   | （popsicle）       |
 * | 小米 18 Pro       | M610BB / 2609BPN61G / 2609BPN61I / M962FA                     | hongkong           |
 * | 小米 18 Pro Max   | M154FF / 2611FPNFAG / 2611FPNFAI / 2611FPNFAR / M311AD         | madrid             |
 *
 * 判断顺序：先看 `ro.product.marketname` 是否命中四款营销名（最准），
 * 再看 `Build.MODEL` 是否命中型号码，最后看 `Build.DEVICE` 是否命中代号。
 * 三者任一命中即认为有背屏 —— 既覆盖国行/国际版，也不会误伤同代号其它设备。
 */
object RearScreenDeviceSupport {

    /** 支持背屏的四款机型（`ro.product.marketname` 口径）。 */
    private val marketNamePrefixes = listOf(
        "Xiaomi 17 Pro",
        "Xiaomi 17 Pro Max",
        "Xiaomi 18 Pro",
        "Xiaomi 18 Pro Max",
    )

    /**
     * 型号码（`Build.MODEL` / `ro.product.model`）命中集。
     * 前缀匹配：如 `25098PN5AC` 各区域后缀可能不同，用前 8 位稳定部分兜底。
     */
    private val modelCodePrefixes = listOf(
        "25098PN5",   // 17 Pro
        "2509FPN0",   // 17 Pro Max
        "M610BB",     // 18 Pro 国行
        "2609BPN6",   // 18 Pro 全球/印度
        "M962FA",     // 18 Pro 全球
        "M154FF",     // 18 Pro Max 国行
        "2611FPNF",   // 18 Pro Max 全球
        "M311AD",     // 18 Pro Max 全球
    )

    /** 设备代号（`Build.DEVICE` / `ro.product.device`）命中集。 */
    private val deviceCodenames = setOf(
        "pudding",    // 17 Pro（Mi Code 代号，谨慎保留）
        "popsicle",   // 17 Pro Max（Mi Code 代号，谨慎保留）
        "hongkong",   // 18 Pro
        "madrid",     // 18 Pro Max
    )

    /**
     * 当前设备是否支持背屏（小米 17/18 Pro 系列）。
     *
     * 注意：`ro.product.marketname` 是小米私有属性，只能通过反射/SystemProperties 读；
     * 用 `Class.forName("android.os.SystemProperties")` 拿 `get` —— 拿不到就跳过（不影响判断）。
     */
    fun isSupported(): Boolean {
        val marketName = readSystemProperty("ro.product.marketname")
        if (!marketName.isNullOrBlank() && marketNamePrefixes.any { marketName.startsWith(it) }) {
            return true
        }

        val model = Build.MODEL?.trim().orEmpty()
        if (model.isNotEmpty() && modelCodePrefixes.any { model.startsWith(it) }) {
            return true
        }

        val device = Build.DEVICE?.trim()?.lowercase().orEmpty()
        if (device.isNotEmpty() && device in deviceCodenames) {
            return true
        }

        return false
    }

    /**
     * 读取系统属性（`SystemProperties.get`，Android 隐藏 API，反射访问）。
     * 失败/无权限时返回 null，由调用方跳过该判定分支。
     */
    private fun readSystemProperty(key: String): String? {
        return try {
            val cls = Class.forName("android.os.SystemProperties")
            val get = cls.getMethod("get", String::class.java)
            (get.invoke(null, key) as? String)?.takeIf { it.isNotEmpty() }
        } catch (_: Throwable) {
            null
        }
    }
}
