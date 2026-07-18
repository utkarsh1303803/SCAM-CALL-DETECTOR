package com.kuldeep.aicallguardian

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.kuldeep.aicallguardian.notification.NotificationHelper

class AICallGuardianApp : Application() {

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
    }
}
