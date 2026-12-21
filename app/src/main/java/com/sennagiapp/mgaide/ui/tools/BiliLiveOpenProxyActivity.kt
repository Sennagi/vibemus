package com.sennagiapp.mgaide.ui.tools

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import com.sennagiapp.mgaide.MainActivity
import com.sennagiapp.mgaide.utils.openBiliLiveRoom

class BiliLiveOpenProxyActivity : Activity() {
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(com.sennagiapp.mgaide.ui.i18n.AppLanguage.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val roomId = intent?.getLongExtra(ExtraRoomId, 0L) ?: 0L
        if (roomId <= 0L) {
            finish()
            return
        }

        val openAppIntent =
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
        startActivity(openAppIntent)

        Handler(Looper.getMainLooper()).postDelayed(
            {
                openBiliLiveRoom(context = this, roomId = roomId)
                finish()
            },
            180L
        )
    }

    companion object {
        const val ExtraRoomId = "room_id"
    }
}

