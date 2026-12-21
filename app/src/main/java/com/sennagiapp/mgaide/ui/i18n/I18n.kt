package com.sennagiapp.mgaide.ui.i18n

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import java.util.Locale
import com.sennagiapp.mgaide.data.local.PrefsFiles

/**
 * 应用界面语言。SNP 选项已在列表中露出但暂未实现。
 * ZH_HK 即粤语（繁体书面）；FOLLOW 由系统地区解析成具体语言后再生效。
 */
enum class AppLang(val persisted: String, val tag: String?) {
    FOLLOW("follow", null),
    ZH_CN("zh_cn", "zh-CN"),
    JA("ja", "ja"),
    EN("en", "en"),
    ZH_HK("zh_hk", "zh-HK"),
    SNP("snp", null);

    companion object {
        fun fromPersisted(v: String?): AppLang = entries.firstOrNull { it.persisted == v } ?: FOLLOW
    }
}

/**
 * 一条界面文案的多语言写法。zh 必填；其余缺省时回落简体中文。
 * 全 App 文案从硬编码中文迁到 tr(...) 属分批推进，未迁移的页面暂只显示中文。
 */
data class L10n(
    val zh: String,
    val ja: String? = null,
    val en: String? = null,
    val hk: String? = null,
) {
    /** 按语言取文案，缺哪门语言回落简体中文。 */
    fun pick(lang: AppLang): String = when (lang) {
        AppLang.JA -> ja ?: zh
        AppLang.EN -> en ?: zh
        AppLang.ZH_HK -> hk ?: zh
        else -> zh
    }
}

fun tr(text: L10n): String = text.pick(AppLanguage.resolved)

fun tr(zh: String, ja: String? = null, en: String? = null, hk: String? = null): String =
    tr(L10n(zh, ja, en, hk))

/** 语言选择与运行时 locale 的唯一管理入口：Activity 全部经 [wrap] 包装基座。 */
object AppLanguage {

    private const val KEY = "app_language"

    /** 当前生效语言（FOLLOW 已解析成具体语言），在 Activity attach 时确定。 */
    @Volatile
    var resolved: AppLang = AppLang.ZH_CN
        private set

    fun selected(context: Context): AppLang =
        AppLang.fromPersisted(prefs(context).getString(KEY, null))

    /**
     * attachBaseContext 里包一层选中语言的配置上下文。
     * FOLLOW 不包（沿用系统 locale），只解析出生效语言供 tr() 取文案。
     */
    fun wrap(context: Context): Context {
        val lang = selected(context)
        resolved = if (lang == AppLang.FOLLOW) followOf(context) else lang
        val tag = resolved.tag ?: return context
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        return context.createConfigurationContext(config)
    }

    /** 换语言：持久化 → 重建 Activity，全部页面按新语言重组。 */
    fun apply(context: Context, lang: AppLang) {
        prefs(context).edit().putString(KEY, lang.persisted).apply()
        // ⚠️ 这里**不要**再预赋 `resolved`（2026-12-08 用户「语言页切换语言时，文字可以1帧变，
        // 但是我发现还带点列表抖动问题，请优化」）。
        //
        // 原来这里是「先改 resolved → 再 recreate()」。resolved 一改，当前这棵组合树立刻
        // 按新语言重算一次（文字确实 1 帧就变了），可紧接着 recreate() 又把整棵树推倒重建。
        // 于是同一个列表经历两次重组：第一次在**旧的滚动状态**下换了全部文案（行高随字数变），
        // LazyColumn 的 offset 被夹紧一次；第二次重建才真正恢复。中间那一夹就是用户看到的抖动。
        //
        // 现在只写盘 + 重建，`resolved` 交给重建时的 [wrap] 统一设置 ——
        // 整个切换只有一次重组，滚动位置由 rememberSaveable 一次性恢复，不会再抖。
        context.findActivity()?.recreate()
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)

    /** FOLLOW 的解析：读 ApplicationContext（未被本包装污染）的设备地区。 */
    private fun followOf(context: Context): AppLang {
        val locale = context.applicationContext.resources.configuration.locales.get(0)
        return resolveFromLocale(locale)
    }

    fun resolveFromLocale(locale: Locale): AppLang = when {
        locale.language.equals("ja", ignoreCase = true) -> AppLang.JA
        locale.language.equals("en", ignoreCase = true) -> AppLang.EN
        locale.language.equals("zh", ignoreCase = true) &&
            locale.country.uppercase(Locale.ROOT) in setOf("HK", "MO", "TW") -> AppLang.ZH_HK
        else -> AppLang.ZH_CN
    }
}

private tailrec fun Context.findActivity(): android.app.Activity? {
    if (this is android.app.Activity) return this
    val base = (this as? ContextWrapper)?.baseContext ?: return null
    return base.findActivity()
}
