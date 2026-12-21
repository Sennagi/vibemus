package com.sennagiapp.mgaide.data.auth

/**
 * 失效的绑定平台（2026-12-15 用户「动态页的列表顶部可以加一个横向的长方体卡片用来显示
 * 所有失效的绑定平台，然后之前那个弹窗式提醒就不要了」）。
 *
 * 三个平台各自在登录失效时（服务端作废 / Keystore 解不出来 / Cookie 过期）调
 * [LoginExpiredRegistry.markExpired] 登记，界面读 [expiredPlatforms] 展示；
 * 用户重新登录任意平台（各 Auth.save）时调 [LoginExpiredRegistry.clear] 移除。
 * 用 SnapshotStateMap 是为了 compose 能订阅到变化。
 */
object LoginExpiredRegistry {

    private val platforms = androidx.compose.runtime.mutableStateMapOf<String, Long>()

    fun markExpired(platform: String) {
        platforms[platform] = System.currentTimeMillis()
    }

    fun clear(platform: String) {
        platforms.remove(platform)
    }

    fun clearAll() {
        platforms.clear()
    }

    /** 所有当前失效的平台（顺序：B 站、网易云、抖音、毛怪俱乐部）。 */
    fun expiredPlatforms(): List<String> = platforms.keys.sortedBy { orderOf(it) }

    private fun orderOf(platform: String): Int = when (platform) {
        "bili" -> 0
        "netease" -> 1
        "douyin" -> 2
        "hanser" -> 3
        else -> 9
    }
}
