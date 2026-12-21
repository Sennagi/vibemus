package com.sennagiapp.mgaide.data.bili

import android.content.Context
import android.content.SharedPreferences

/**
 * 哔哩哔哩登录态（Cookie）。
 *
 * 只保存 Web 端扫码登录拿到的那三样：SESSDATA / bili_jct（CSRF）/ DedeUserID。
 * 上报观看记录用前者，写操作校验用后者；两者都属于等价于密码的凭据，
 * 因此落盘一律过 [BiliVault]（Android Keystore 里的 AES-GCM 密钥），
 * 明文只在内存里存在。
 *
 * 注意：Keystore 密钥会随「清除锁屏 / 恢复出厂 / 换机」失效，此时 [BiliVault.open]
 * 解不出来 → [session] 返回 null，界面自然退回扫码页，不需要额外兜底分支。
 */
data class BiliSession(
    val sessData: String,
    val csrf: String,
    val mid: String,
    val uname: String,
    val avatar: String,
    /** Cookie 过期时间（毫秒）；<=0 表示服务端没给（按永久处理，实际 180 天左右） */
    val expiresAt: Long = 0L,
) {
    val isValid: Boolean
        get() = sessData.isNotBlank() &&
            csrf.isNotBlank() &&
            (expiresAt <= 0L || expiresAt > System.currentTimeMillis())
}

object BiliAuth {

    private const val PREFS = "bili_auth"
    private const val KEY_SESSDATA = "sessdata"
    private const val KEY_CSRF = "csrf"
    private const val KEY_MID = "mid"
    private const val KEY_UNAME = "uname"
    private const val KEY_AVATAR = "avatar"
    private const val KEY_EXPIRES = "expires_at"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** 本平台凭据在 Keystore 里的密钥别名（2026-12-14 抽到通用 [CredentialVault] 后仍沿用原名）。 */
    private const val VAULT_ALIAS = "mgaide_bili_auth_v1"

    fun session(context: Context): BiliSession? {
        val p = prefs(context)
        val sess = com.sennagiapp.mgaide.data.security.CredentialVault.open(VAULT_ALIAS, p.getString(KEY_SESSDATA, null))?.takeIf { it.isNotBlank() } ?: return null
        val csrf = com.sennagiapp.mgaide.data.security.CredentialVault.open(VAULT_ALIAS, p.getString(KEY_CSRF, null)).orEmpty()
        val session = BiliSession(
            sessData = sess,
            csrf = csrf,
            mid = p.getString(KEY_MID, null).orEmpty(),
            uname = p.getString(KEY_UNAME, null).orEmpty(),
            avatar = p.getString(KEY_AVATAR, null).orEmpty(),
            expiresAt = p.getLong(KEY_EXPIRES, 0L),
        )
        return session.takeIf { it.isValid }
    }

    fun isLoggedIn(context: Context): Boolean = session(context) != null

    fun save(context: Context, session: BiliSession) {
        val p = prefs(context)
        p.edit()
            .putString(KEY_SESSDATA, com.sennagiapp.mgaide.data.security.CredentialVault.seal(VAULT_ALIAS, session.sessData))
            .putString(KEY_CSRF, com.sennagiapp.mgaide.data.security.CredentialVault.seal(VAULT_ALIAS, session.csrf))
            .putString(KEY_MID, session.mid)
            .putString(KEY_UNAME, session.uname)
            .putString(KEY_AVATAR, session.avatar)
            .putLong(KEY_EXPIRES, session.expiresAt)
            .commit()
        com.sennagiapp.mgaide.data.auth.LoginExpiredRegistry.clear("bili")
    }

    /** 只刷新昵称/头像（扫码回调里服务端不给这些，要再查一次 nav 接口）。 */
    fun updateProfile(context: Context, mid: String, uname: String, avatar: String) {
        prefs(context).edit()
            .putString(KEY_MID, mid)
            .putString(KEY_UNAME, uname)
            .putString(KEY_AVATAR, avatar)
            .apply()
    }

    fun clear(context: Context) {
        prefs(context).edit().clear().commit()
    }

    /** 供设置页做「已登录 / 未登录」文案联动；返回注销函数。 */
    fun registerListener(context: Context, onChange: () -> Unit): () -> Unit {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> onChange() }
        prefs(context).registerOnSharedPreferenceChangeListener(listener)
        return { prefs(context).unregisterOnSharedPreferenceChangeListener(listener) }
    }
}

/**
 * 登录失效事件通知器（服务端作废 / Cookie 过期 / Keystore 解不出来时触发）。
 *
 * 2026-12-15 用户「之前那个弹窗式提醒就不要了」：不再弹窗，改为登记进
 * [com.sennagiapp.mgaide.data.auth.LoginExpiredRegistry]，由动态页列表顶部的失效平台卡片展示；
 * 与用户主动退出 [BiliAuth.clear] 分离，避免「手动退出」也被当成失效。
 */
object BiliLoginExpiredNotifier {
    fun notifyExpired() {
        com.sennagiapp.mgaide.data.auth.LoginExpiredRegistry.markExpired("bili")
    }
}
