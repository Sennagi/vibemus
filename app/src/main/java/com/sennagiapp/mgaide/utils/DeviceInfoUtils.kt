package com.sennagiapp.mgaide.utils

import android.content.Context
import android.os.Build
import android.provider.Settings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 设备信息工具类
 * 用于反馈上传时自动收集程序版本、发布日期、手机型号、手机系统
 */
object DeviceInfoUtils {

    /**
     * 获取设备显示名称。
     * 优先读取用户在系统设置中设置的设备名（如"小米15"、"华为Mate80pro"），
     * 读取不到则回退到 [Build.MODEL]。
     */
    fun getDeviceName(context: Context): String {
        // 1. 优先使用系统设置中的设备名称（关于手机 → 设备名称）
        val systemName = getSystemDeviceName(context)
        if (!systemName.isNullOrBlank()) {
            return systemName
        }

        // 2. 回退到 Build.MODEL
        return Build.MODEL?.trim()?.ifBlank { "未知设备" } ?: "未知设备"
    }

    /**
     * 读取系统 Settings 中的设备名
     */
    private fun getSystemDeviceName(context: Context): String? {
        return try {
            // Android 标准键，大多数厂商（小米、华为、OPPO、vivo、三星等）都支持
            Settings.Global.getString(context.contentResolver, Settings.Global.DEVICE_NAME)
                ?.takeIf { it.isNotBlank() }
        } catch (e: Exception) {
            null
        }
    }

    /**
     * 获取应用版本号
     */
    fun getAppVersionName(context: Context): String {
        return try {
            val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            packageInfo.versionName ?: "未知"
        } catch (e: Exception) {
            "未知"
        }
    }

    /**
     * 获取应用发布日期（取应用最后更新时间）
     */
    fun getAppBuildDate(context: Context): String {
        return try {
            val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            SimpleDateFormat("yyyy.MM.dd", Locale.getDefault())
                .format(Date(packageInfo.lastUpdateTime))
        } catch (e: Exception) {
            "未知"
        }
    }

    /**
     * 获取手机系统版本
     */
    fun getOsVersion(): String {
        return "Android ${Build.VERSION.RELEASE}"
    }
}
