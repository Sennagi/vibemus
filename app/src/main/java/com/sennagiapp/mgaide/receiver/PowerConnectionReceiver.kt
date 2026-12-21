package com.sennagiapp.mgaide.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sennagiapp.mgaide.service.DeviceRingtoneService
import com.sennagiapp.mgaide.ui.tools.DeviceRingtoneStore

class PowerConnectionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // ACTION_POWER_CONNECTED/DISCONNECTED 是 sticky 广播：动态注册时系统会立即
        // 补发一次最近状态。isInitialStickyBroadcast 即为该注册快照，并非真实的新事件，
        // 跳过可避免进程重启/后台冻结恢复后"一次性补播之前未触发的提示音"。
        if (isInitialStickyBroadcast) return

        val appContext = context.applicationContext
        if (!DeviceRingtoneStore.getEnabled(appContext)) return

        when (intent.action) {
            Intent.ACTION_POWER_CONNECTED -> {
                if (!DeviceRingtoneStore.getChargeEnabled(appContext)) return
                DeviceRingtoneService.startCharge(appContext)
            }
            Intent.ACTION_POWER_DISCONNECTED -> {
                if (!DeviceRingtoneStore.getUnplugEnabled(appContext)) return
                DeviceRingtoneService.startUnplug(appContext)
            }
        }
    }
}
