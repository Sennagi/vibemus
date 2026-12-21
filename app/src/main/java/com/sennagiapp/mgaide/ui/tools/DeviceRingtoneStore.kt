package com.sennagiapp.mgaide.ui.tools

import android.content.Context
import java.io.File

internal object DeviceRingtoneStore {
    private const val PrefsName = "device_ringtone_prefs"
    private const val KeyEnabled = "ringtone_enabled"
    private const val KeyCharge = "ringtone_charge_enabled"
    private const val KeyUnplug = "ringtone_unplug_enabled"
    private const val KeyChargeSound = "ringtone_charge_sound"
    private const val KeyUnplugSound = "ringtone_unplug_sound"

    fun getEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE).getBoolean(KeyEnabled, true)
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE).edit().putBoolean(KeyEnabled, enabled).apply()
    }

    fun getChargeEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE).getBoolean(KeyCharge, false)
    }

    fun setChargeEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE).edit().putBoolean(KeyCharge, enabled).apply()
    }

    fun getUnplugEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE).getBoolean(KeyUnplug, false)
    }

    fun setUnplugEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE).edit().putBoolean(KeyUnplug, enabled).apply()
    }

    /**
     * 充电 / 断电提示音选择（2026-12-02）。
     *
     * 只有一种语义：**用户亲手挑中的素材 URL**。null / 空 = 还没选，此时不播放任何声音。
     * 原先「null = 内置 CDN 音效」那套兜底已经删掉 —— 用户口径「现在没有内置音效的说法」。
     */
    fun getChargeSound(context: Context): String? =
        context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE).getString(KeyChargeSound, null)

    fun setChargeSound(context: Context, value: String?) {
        context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE).edit()
            .putString(KeyChargeSound, value).apply()
    }

    /** 断电提示音选择：语义同 [getChargeSound]，null / 空 = 未选择。 */
    fun getUnplugSound(context: Context): String? =
        context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE).getString(KeyUnplugSound, null)

    fun setUnplugSound(context: Context, value: String?) {
        context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE).edit()
            .putString(KeyUnplugSound, value).apply()
    }

    fun ringtoneDir(context: Context): File {
        return File(context.filesDir, "device_ringtone").apply { mkdirs() }
    }
}

