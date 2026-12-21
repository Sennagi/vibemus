package com.sennagiapp.mgaide.data.douyin

import android.content.Context
import android.content.SharedPreferences

/**
 * 抖音登录态（Cookie）。
 *
 * 2026-12-14 用户「抖音接入用方案1」：抖音的作品列表接口匿名直连已被封死
 * （`a_bogus` 签名与 Cookie 绑定校验），只能由用户自备浏览器 Cookie，配合隐藏
 * WebView 在页面上下文里发请求（见 [DouyinDynamicSource]）。
 *
 * Cookie 等价于密码，落盘走通用 [com.sennagiapp.mgaide.data.security.CredentialVault]
 * （Android Keystore AES-GCM），明文只在内存里存在。
 */
object DouyinAuth {

    private const val PREFS = "douyin_auth"
    private const val KEY_COOKIE = "cookie"

    /** Keystore 密钥别名；与 B 站（`mgaide_bili_auth_v1`）隔离。 */
    private const val VAULT_ALIAS = "mgaide_douyin_auth_v1"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** 读取已保存的 Cookie；未设置 / 解密失败返回 null。 */
    fun cookie(context: Context): String? =
        com.sennagiapp.mgaide.data.security.CredentialVault
            .open(VAULT_ALIAS, prefs(context).getString(KEY_COOKIE, null))
            ?.takeIf { it.isNotBlank() }

    fun isConfigured(context: Context): Boolean = cookie(context) != null

    /** 盘上还有没有凭据密文（Keystore 解不出来时也仍为 true，用来区分「没登录」和「登录失效」）。 */
    fun hasStoredCredential(context: Context): Boolean =
        prefs(context).contains(KEY_COOKIE) && prefs(context).getString(KEY_COOKIE, null)?.isNotBlank() == true

    fun save(context: Context, cookie: String) {
        val sealed = com.sennagiapp.mgaide.data.security.CredentialVault.seal(VAULT_ALIAS, cookie.trim())
        prefs(context).edit().putString(KEY_COOKIE, sealed).commit()
        com.sennagiapp.mgaide.data.auth.LoginExpiredRegistry.clear("douyin")
    }

    fun clear(context: Context) {
        prefs(context).edit().clear().commit()
    }
}

/**
 * 抖音登录失效事件通知器（Cookie 被服务端作废 / 缺 uifid / Keystore 解不出来时触发）。
 *
 * 2026-12-15 用户「之前那个弹窗式提醒就不要了」：不再弹窗，改为登记进
 * [com.sennagiapp.mgaide.data.auth.LoginExpiredRegistry]，由动态页列表顶部的失效平台卡片展示；
 * 与用户主动退出 [DouyinAuth.clear] 分离，避免手动退出也弹提醒。
 */
object DouyinLoginExpiredNotifier {
    fun notifyExpired() {
        com.sennagiapp.mgaide.data.auth.LoginExpiredRegistry.markExpired("douyin")
    }
}
