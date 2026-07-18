package com.kuldeep.aicallguardian.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.telephony.PhoneStateListener
import android.telephony.TelephonyManager
import android.util.Log
import com.kuldeep.aicallguardian.ml.AnalysisPipeline
import com.kuldeep.aicallguardian.notification.NotificationHelper

/**
 * CallMonitorService
 *
 * ForegroundService that monitors phone call state via PhoneStateListener (API31).
 *
 * State machine:
 *   RINGING  → prepareRecording()
 *   OFFHOOK  → startAudioRecord(phoneNumber) → launches AnalysisPipeline
 *   IDLE     → stopRecording()
 */
class CallMonitorService : Service() {

    companion object {
        private const val TAG = "CallMonitorService"

        fun start(context: Context) {
            val intent = Intent(context, CallMonitorService::class.java)
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, CallMonitorService::class.java))
        }
    }

    private lateinit var telephonyManager: TelephonyManager
    private lateinit var pipeline: AnalysisPipeline
    private var callStateListener: CallStateListener? = null
    private var lastPhoneNumber: String = ""

    override fun onCreate() {
        super.onCreate()
        pipeline = AnalysisPipeline(this)
        telephonyManager = getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        Log.i(TAG, "CallMonitorService created")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Start as foreground service immediately
        startForeground(
            NotificationHelper.MONITOR_NOTIF_ID,
            NotificationHelper.buildMonitorNotification(this)
        )

        // Register phone state listener
        callStateListener = CallStateListener()
        @Suppress("DEPRECATION")
        telephonyManager.listen(
            callStateListener,
            PhoneStateListener.LISTEN_CALL_STATE
        )

        Log.i(TAG, "Call monitoring started")
        return START_STICKY  // Restart if killed
    }

    override fun onDestroy() {
        super.onDestroy()
        @Suppress("DEPRECATION")
        telephonyManager.listen(callStateListener, PhoneStateListener.LISTEN_NONE)
        pipeline.cleanup()
        Log.i(TAG, "CallMonitorService destroyed")
    }

    override fun onBind(intent: Intent?): IBinder? = null

    // ── Phone State Listener ──────────────────────────────────────────────────

    private inner class CallStateListener : PhoneStateListener() {

        @Deprecated("Deprecated in API 31, use TelephonyCallback instead")
        override fun onCallStateChanged(state: Int, phoneNumber: String?) {
            val number = phoneNumber ?: lastPhoneNumber
            if (phoneNumber?.isNotBlank() == true) lastPhoneNumber = phoneNumber

            when (state) {
                TelephonyManager.CALL_STATE_RINGING -> {
                    Log.i(TAG, "RINGING ← $number")
                    prepareRecording(number)
                }
                TelephonyManager.CALL_STATE_OFFHOOK -> {
                    Log.i(TAG, "OFFHOOK ← $number")
                    startAudioRecord(number)
                }
                TelephonyManager.CALL_STATE_IDLE -> {
                    Log.i(TAG, "IDLE — stopping")
                    stopRecording()
                }
            }
        }
    }

    // ── Pipeline Control ──────────────────────────────────────────────────────

    private fun prepareRecording(phoneNumber: String) {
        // Pre-warm: nothing expensive here, just log and reset state
        Log.d(TAG, "Preparing for incoming call from $phoneNumber")
    }

    private fun startAudioRecord(phoneNumber: String) {
        Log.i(TAG, "Starting analysis pipeline for $phoneNumber")
        pipeline.startAnalysis(phoneNumber)
    }

    private fun stopRecording() {
        pipeline.stopAnalysis()
        pipeline.dismissOverlay()
    }
}
