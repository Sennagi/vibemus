package com.sennagiapp.mgaide.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.Toast

class TimerShutdownReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Log.d("TimerShutdownReceiver", "Alarm fired! action=${intent.action}")
        // Send a local broadcast to pause playback
        val pauseIntent = Intent("com.sennagiapp.mgaide.action.TIMER_PAUSE").apply {
            setPackage(context.packageName)
        }
        Log.d("TimerShutdownReceiver", "Sending TIMER_PAUSE broadcast")
        context.sendBroadcast(pauseIntent)

        // Show toast
        try {
            Toast.makeText(context, "定时到点，已暂停播放", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
        }
    }
}
