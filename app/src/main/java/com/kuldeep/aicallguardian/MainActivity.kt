package com.kuldeep.aicallguardian

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import com.kuldeep.aicallguardian.model.AnalysisResult
import com.kuldeep.aicallguardian.service.CallMonitorService
import com.kuldeep.aicallguardian.ui.MainScreen
import com.kuldeep.aicallguardian.ui.theme.AICallGuardianTheme

class MainActivity : ComponentActivity() {

    // ── Permission launcher ──────────────────────────────────────────────────
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        // After granting permissions, check overlay separately
        val allGranted = results.values.all { it }
        if (allGranted) requestOverlayPermission()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            AICallGuardianTheme {
                MainScreen(
                    onStartProtection = { startProtection() },
                    onRequestPermissions = { requestAllPermissions() }
                )
            }
        }

        // Auto-start if permissions already granted
        if (hasRequiredPermissions()) {
            startProtection()
        }
    }

    // ── Permission helpers ───────────────────────────────────────────────────

    private fun requestAllPermissions() {
        val permissions = buildList {
            add(Manifest.permission.RECORD_AUDIO)
            add(Manifest.permission.READ_PHONE_STATE)
            add(Manifest.permission.READ_PHONE_NUMBERS)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()

        permissionLauncher.launch(permissions)
    }

    private fun requestOverlayPermission() {
        if (!Settings.canDrawOverlays(this)) {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
            )
        }
    }

    private fun hasRequiredPermissions(): Boolean {
        val required = listOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.READ_PHONE_STATE
        )
        return required.all {
            checkSelfPermission(it) == android.content.pm.PackageManager.PERMISSION_GRANTED
        } && Settings.canDrawOverlays(this)
    }

    // ── Start foreground service ─────────────────────────────────────────────

    private fun startProtection() {
        val intent = Intent(this, CallMonitorService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }
}
