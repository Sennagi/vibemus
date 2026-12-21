package com.sennagiapp.mgaide.ui.onboarding

import com.sennagiapp.mgaide.ui.settings.SettingsLegalTexts

/**
 * 引导页「使用须知」正文。
 *
 * 2026-12-12：原来这里与 [SettingsLegalTexts] 各存了一份**逐字相同**的四语全文，
 * 两份一改就容易分叉（引导页说的和设置页看到的不一致）。现在统一从
 * [SettingsLegalTexts] 取，引导页只保留「首次启动要看这两篇」这个语义。
 */
internal object OnboardingTexts {

    fun usageNotice(appName: String): List<String> = SettingsLegalTexts.terms(appName)

    fun privacy(appName: String): List<String> = SettingsLegalTexts.privacy(appName)
}
