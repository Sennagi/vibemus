package com.sennagiapp.mgaide.utils

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ShortcutManager
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.core.content.ContextCompat
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.sennagiapp.mgaide.MainActivity
import com.sennagiapp.mgaide.R

/**
 * 「小镇助手」桌面快捷方式。
 *
 * 入口 Intent 带 [EXTRA_ENTRY]，MainActivity 据此让导航栈直接落到小镇助手快捷页
 *（顶栏照常显示，只去掉顶部滑动 tab，改用首页底栏）。
 *
 * 添加走两条路：系统固定快捷方式 API 优先；桌面不支持时（MIUI/HyperOS 等常见）
 * 退回旧的 INSTALL_SHORTCUT 广播——后者才需要 Manifest 里的
 * com.android.launcher.permission.INSTALL_SHORTCUT。
 */
object TownAssistantShortcut {

    const val SHORTCUT_ID = "town_assistant"

    /** 静态快捷方式（res/xml/shortcuts.xml）的 ID，停用/启用时要连同它一起处理 */
    const val STATIC_SHORTCUT_ID = "town_assistant_static"

    const val EXTRA_ENTRY = "mgaide_entry"
    const val ENTRY_TOWN_ASSISTANT = "town_assistant"

    /** 静态快捷方式（res/xml/shortcuts.xml）走 action 而非 extra */
    const val ACTION_OPEN_TOWN_ASSISTANT = "com.sennagiapp.mgaide.action.OPEN_TOWN_ASSISTANT"

    private const val LABEL = "小镇助手"
    private const val LEGACY_ACTION_INSTALL_SHORTCUT = "com.android.launcher.action.INSTALL_SHORTCUT"

    private const val PREFS_NAME = "town_assistant_shortcut"
    private const val KEY_ICON_VERSION = "icon_version"

    /** 图标资源版本：换图标时 +1，用来让桌面上已存在的快捷方式重新拉一次图标。 */
    private const val SHORTCUT_ICON_VERSION = 2

    enum class Result {
        /** 已拉起系统「添加到桌面」确认弹窗 */
        SYSTEM_DIALOG,
        /** 系统不支持固定快捷方式，已发送旧版安装广播 */
        LEGACY_SENT,
        /** 两条路都发不出去 */
        FAILED,
    }

    fun messageFor(result: Result): String = when (result) {
        Result.SYSTEM_DIALOG -> "请在系统弹窗中确认添加"
        Result.LEGACY_SENT -> "已发送到桌面；若未出现，可长按应用图标把「小镇助手」拖到桌面"
        Result.FAILED -> "此桌面不支持应用内添加；可长按应用图标把「小镇助手」拖到桌面"
    }

    private fun buildShortcut(context: Context): ShortcutInfoCompat =
        ShortcutInfoCompat.Builder(context, SHORTCUT_ID)
            .setShortLabel(LABEL)
            .setLongLabel(LABEL)
            .setIcon(IconCompat.createWithResource(context, R.drawable.town_mascot_shortcut))
            .setIntent(buildLaunchIntent(context))
            .build()

    fun requestPin(context: Context): Result {
        refreshPinnedIconIfNeeded(context)
        val pinned = if (ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
            runCatching {
                ShortcutManagerCompat.requestPinShortcut(context, buildShortcut(context), null)
            }.getOrDefault(false)
        } else {
            false
        }
        if (pinned) return Result.SYSTEM_DIALOG
        return if (sendLegacyInstall(context)) Result.LEGACY_SENT else Result.FAILED
    }

    /**
     * 2026-12-16 用户「未绑定毛怪小镇的账户…shortcuts 也是」：
     * 未绑定账号停用「小镇助手」快捷方式（静态入口从长按列表移除、已固定到桌面的副本停用），
     * 绑定后重新启用。系统只允许 API 25+ 操作快捷方式。
     */
    fun setEnabled(context: Context, enabled: Boolean) {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.N_MR1) return
        runCatching {
            val manager = context.getSystemService(ShortcutManager::class.java) ?: return@runCatching
            val ids = listOf(SHORTCUT_ID, STATIC_SHORTCUT_ID)
            if (enabled) {
                manager.enableShortcuts(ids)
            } else {
                manager.disableShortcuts(ids, "当前账号未绑定毛怪小镇")
            }
        }
    }

    /**
     * 桌面上的快捷方式存的是图标快照：应用更新换了图标，桌面不会自己跟着变，
     * 必须由应用用 updateShortcuts 重新推一次（只刷新已存在的条目，不会凭空多出一个）。
     *
     * 旧版广播（INSTALL_SHORTCUT）创建的快捷方式不在系统动态快捷方式里，刷不到，
     * 只能删掉重新添加。
     */
    fun refreshPinnedIconIfNeeded(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getInt(KEY_ICON_VERSION, 0) >= SHORTCUT_ICON_VERSION) return
        runCatching {
            val manager = context.getSystemService(ShortcutManager::class.java) ?: return@runCatching
            val exists = manager.dynamicShortcuts.any { it.id == SHORTCUT_ID } ||
                manager.pinnedShortcuts.any { it.id == SHORTCUT_ID }
            if (!exists) return@runCatching
            if (ShortcutManagerCompat.updateShortcuts(context, listOf(buildShortcut(context)))) {
                prefs.edit().putInt(KEY_ICON_VERSION, SHORTCUT_ICON_VERSION).apply()
            }
        }
    }

    private fun buildLaunchIntent(context: Context): Intent =
        Intent(context, MainActivity::class.java).apply {
            // 桌面创建快捷方式时普遍要求启动 Intent 带 action（旧版广播尤其严格）
            action = Intent.ACTION_VIEW
            putExtra(EXTRA_ENTRY, ENTRY_TOWN_ASSISTANT)
            // 已有任务时复用主任务并回调 onNewIntent，避免叠出第二个任务
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        }

    private fun sendLegacyInstall(context: Context): Boolean {
        val install = Intent(LEGACY_ACTION_INSTALL_SHORTCUT).apply {
            putExtra(Intent.EXTRA_SHORTCUT_INTENT, buildLaunchIntent(context))
            putExtra(Intent.EXTRA_SHORTCUT_NAME, LABEL)
            putExtra(
                Intent.EXTRA_SHORTCUT_ICON_RESOURCE,
                Intent.ShortcutIconResource.fromContext(context, R.drawable.town_mascot_shortcut)
            )
            shortcutIconBitmap(context)?.let { putExtra(Intent.EXTRA_SHORTCUT_ICON, it) }
            // 已存在时不重复创建（部分桌面由自己判断，这里是标准约定）
            putExtra("duplicate", false)
        }
        return runCatching {
            // 定向到默认桌面：定向广播不受 Android 8+ 的隐式广播限制影响
            val homePackage = defaultLauncherPackage(context)
            if (homePackage != null) {
                context.sendBroadcast(Intent(install).setPackage(homePackage))
            } else {
                context.sendBroadcast(install)
            }
            true
        }.getOrDefault(false)
    }

    private fun defaultLauncherPackage(context: Context): String? = runCatching {
        context.packageManager.resolveActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
            PackageManager.MATCH_DEFAULT_ONLY
        )?.activityInfo?.packageName
    }.getOrNull()

    private fun shortcutIconBitmap(context: Context): Bitmap? = runCatching {
        val drawable = ContextCompat.getDrawable(context, R.drawable.town_mascot_shortcut) ?: return null
        val size = 192
        Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).also { bitmap ->
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, size, size)
            drawable.draw(canvas)
        }
    }.getOrNull()
}

fun Intent.isTownAssistantShortcut(): Boolean =
    getStringExtra(TownAssistantShortcut.EXTRA_ENTRY) == TownAssistantShortcut.ENTRY_TOWN_ASSISTANT ||
        action == TownAssistantShortcut.ACTION_OPEN_TOWN_ASSISTANT
