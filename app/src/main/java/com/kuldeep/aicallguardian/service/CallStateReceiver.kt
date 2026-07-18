package com.kuldeep.aicallguardian.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.telephony.TelephonyManager
import android.util.Log

/**
 * CallStateReceiver
 *
 * Dual-purpose BroadcastReceiver:
 * 1. BOOT_COMPLETED → auto-start CallMonitorService
 * 2. PHONE_STATE_CHANGED → fallback call detection if service is not running
 */
class CallStateReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "CallStateReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            "android.intent.action.LOCKED_BOOT_COMPLETED" -> {
                Log.i(TAG, "Boot completed — starting CallMonitorService")
                val serviceIntent = Intent(context, CallMonitorService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(serviceIntent)
                } else {
                    context.startService(serviceIntent)
                }
            }

            TelephonyManager.ACTION_PHONE_STATE_CHANGED -> {
                // Fallback: if service was killed, restart it on call state change
                val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE)
                Log.d(TAG, "Phone state changed: $state")
                if (state == TelephonyManager.EXTRA_STATE_RINGING ||
                    state == TelephonyManager.EXTRA_STATE_OFFHOOK) {
                    val serviceIntent = Intent(context, CallMonitorService::class.java)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startForegroundService(serviceIntent)
                    } else {
                        context.startService(serviceIntent)
                    }
                }
            }
        }
    }
}
