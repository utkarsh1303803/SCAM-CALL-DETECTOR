package com.kuldeep.aicallguardian.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.kuldeep.aicallguardian.model.AnalysisResult
import com.kuldeep.aicallguardian.model.RiskLevel

/**
 * OverlayAlertWindow
 *
 * Full-screen red Compose overlay using SYSTEM_ALERT_WINDOW.
 * Shows: 🚨 धोखाधड़ी कॉल!, risk %, reason, "काट दो!" + "स्पीकर ऑन" buttons.
 *
 * Lifecycle is managed manually since we're outside an Activity.
 */
class OverlayAlertWindow(private val context: Context) {

    companion object {
        private const val TAG = "OverlayAlertWindow"
    }

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var overlayView: ComposeView? = null
    private var lifecycleOwner: OverlayLifecycleOwner? = null

    fun show(result: AnalysisResult) {
        if (!Settings.canDrawOverlays(context)) {
            Log.w(TAG, "SYSTEM_ALERT_WINDOW permission not granted")
            return
        }
        if (overlayView != null) dismiss()

        val owner = OverlayLifecycleOwner().also { lifecycleOwner = it }
        owner.start()

        val view = ComposeView(context).also { overlayView = it }
        view.setViewTreeLifecycleOwner(owner)
        view.setViewTreeSavedStateRegistryOwner(owner)

        view.setContent {
            ScamAlertOverlay(
                result = result,
                onEndCall = {
                    tryEndCall()
                    dismiss()
                },
                onSpeakerOn = { audioManager.isSpeakerphoneOn = true },
                onDismiss = { dismiss() }
            )
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
        }

        try {
            windowManager.addView(view, params)
            Log.i(TAG, "Overlay shown for risk=${result.riskLevel}")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to show overlay: ${e.message}")
        }
    }

    fun dismiss() {
        overlayView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {}
            overlayView = null
        }
        lifecycleOwner?.stop()
        lifecycleOwner = null
    }

    private fun tryEndCall() {
        // Requires CALL_PHONE permission + TelecomManager on API31+
        try {
            val telecomManager = context.getSystemService(Context.TELECOM_SERVICE)
                    as? android.telecom.TelecomManager
            telecomManager?.endCall()
        } catch (e: Exception) {
            Log.w(TAG, "Could not end call: ${e.message}")
        }
    }

    // ── Compose UI ────────────────────────────────────────────────────────────

    @Composable
    private fun ScamAlertOverlay(
        result: AnalysisResult,
        onEndCall: () -> Unit,
        onSpeakerOn: () -> Unit,
        onDismiss: () -> Unit
    ) {
        val scamRed = Color(0xFFFF1744)
        val scamRedDark = Color(0xFFB71C1C)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(scamRedDark, scamRed, scamRedDark)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                // ── Header ──────────────────────────────────────────────
                Text(
                    text = "🚨 धोखाधड़ी कॉल!",
                    fontSize = 48.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                // ── Risk badge ──────────────────────────────────────────
                Surface(
                    color = Color.White.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "जोखिम: ${result.riskLevel.hindiLabel} (${result.riskScore}%)",
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                    )
                }

                // ── Reason ──────────────────────────────────────────────
                Text(
                    text = result.reason,
                    fontSize = 22.sp,
                    color = Color.White.copy(alpha = 0.92f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                // ── Phone number ────────────────────────────────────────
                if (result.phoneNumber.isNotBlank()) {
                    Text(
                        text = "📞 ${result.phoneNumber}",
                        fontSize = 18.sp,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // ── Primary action: End call ────────────────────────────
                Button(
                    onClick = onEndCall,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = scamRed
                    ),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp)
                ) {
                    Text(
                        text = "📵 काट दो!",
                        fontSize = 30.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                // ── Secondary: Speaker On ───────────────────────────────
                OutlinedButton(
                    onClick = onSpeakerOn,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    border = androidx.compose.foundation.BorderStroke(2.dp, Color.White),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                ) {
                    Text(
                        text = "🔊 स्पीकर ऑन",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // ── Dismiss ─────────────────────────────────────────────
                TextButton(onClick = onDismiss) {
                    Text(
                        text = "अनदेखा करें",
                        fontSize = 16.sp,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }

    // ── Minimal LifecycleOwner for ComposeView outside Activity ─────────────

    inner class OverlayLifecycleOwner :
        LifecycleOwner,
        SavedStateRegistryOwner {

        private val registry = LifecycleRegistry(this)
        private val savedStateController = SavedStateRegistryController.create(this)

        override val lifecycle: Lifecycle get() = registry
        override val savedStateRegistry: SavedStateRegistry
            get() = savedStateController.savedStateRegistry

        fun start() {
            savedStateController.performAttach()
            savedStateController.performRestore(null)
            registry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
            registry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }

        fun stop() {
            registry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            registry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
            registry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        }
    }
}
