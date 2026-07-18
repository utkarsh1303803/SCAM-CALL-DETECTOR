package com.kuldeep.aicallguardian.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kuldeep.aicallguardian.ui.theme.*

/**
 * MainScreen
 *
 * Home screen for AI Call Guardian.
 * Shows: app status, protection toggle, permissions guide, recent activity.
 */
@Composable
fun MainScreen(
    onStartProtection: () -> Unit,
    onRequestPermissions: () -> Unit
) {
    val context = LocalContext.current
    var isProtectionActive by remember { mutableStateOf(false) }
    val hasOverlay = Settings.canDrawOverlays(context)

    // Pulsing animation for the shield
    val infiniteTransition = rememberInfiniteTransition(label = "shield_pulse")
    val shieldScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shield_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DarkBackground, DarkSurface, DarkBackground)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // ── App Title ─────────────────────────────────────────────────────
            Text(
                text = "🛡 AI Call Guardian",
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = PrimaryText
            )
            Text(
                text = "धोखाधड़ी कॉल से सुरक्षा",
                fontSize = 16.sp,
                color = DarkOnSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            // ── Shield / Status visual ────────────────────────────────────────
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(160.dp)
                    .scale(shieldScale)
                    .clip(CircleShape)
                    .background(
                        if (isProtectionActive)
                            Brush.radialGradient(listOf(SafeGreen.copy(alpha = 0.3f), Color.Transparent))
                        else
                            Brush.radialGradient(listOf(AccentPurple.copy(alpha = 0.2f), Color.Transparent))
                    )
            ) {
                Text(
                    text = if (isProtectionActive) "🛡️" else "⚠️",
                    fontSize = 80.sp
                )
            }

            // ── Status card ───────────────────────────────────────────────────
            StatusCard(isActive = isProtectionActive)

            // ── Start/Stop button ─────────────────────────────────────────────
            Button(
                onClick = {
                    if (!isProtectionActive) {
                        onRequestPermissions()
                        onStartProtection()
                    }
                    isProtectionActive = !isProtectionActive
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isProtectionActive) ScamRed else SafeGreen,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
            ) {
                Icon(
                    imageVector = if (isProtectionActive) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isProtectionActive) "सुरक्षा बंद करें" else "सुरक्षा शुरू करें",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // ── Permissions status ────────────────────────────────────────────
            PermissionsCard(hasOverlay = hasOverlay, onRequestPermissions = onRequestPermissions, context = context)

            // ── Feature list ──────────────────────────────────────────────────
            FeatureCard()

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun StatusCard(isActive: Boolean) {
    Surface(
        color = DarkSurface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(if (isActive) SafeGreen else WarnYellow)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = if (isActive) "सुरक्षा सक्रिय है" else "सुरक्षा निष्क्रिय",
                    color = if (isActive) SafeGreen else WarnYellow,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp
                )
                Text(
                    text = if (isActive) "सभी कॉल्स की जांच हो रही है" else "कृपया सुरक्षा शुरू करें",
                    color = DarkOnSurfaceVariant,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
private fun PermissionsCard(
    hasOverlay: Boolean,
    onRequestPermissions: () -> Unit,
    context: android.content.Context
) {
    Surface(
        color = DarkSurfaceVariant,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "आवश्यक अनुमतियाँ",
                color = PrimaryText,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
            Spacer(modifier = Modifier.height(12.dp))

            PermissionRow("🎤", "माइक्रोफ़ोन", "RECORD_AUDIO")
            PermissionRow("📞", "फ़ोन स्थिति", "READ_PHONE_STATE")
            PermissionRow("🔔", "सूचनाएं", "POST_NOTIFICATIONS")
            PermissionRow(
                emoji = "🪟",
                name = "ओवरले",
                status = if (hasOverlay) "प्रदान" else "आवश्यक",
                isGranted = hasOverlay
            )

            if (!hasOverlay) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("ओवरले अनुमति दें", color = AccentPurple)
                }
            }
        }
    }
}

@Composable
private fun PermissionRow(
    emoji: String,
    name: String,
    status: String,
    isGranted: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = emoji, fontSize = 18.sp)
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = name, color = DarkOnSurface, fontSize = 14.sp)
        }
        Text(
            text = if (isGranted) "✅ $status" else "❌ $status",
            color = if (isGranted) SafeGreen else WarnOrange,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun FeatureCard() {
    Surface(
        color = DarkSurface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "यह ऐप क्या करता है?",
                color = PrimaryText,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            val features = listOf(
                "🤖" to "AI से धोखाधड़ी पहचान",
                "🎙" to "आवाज़ की जांच (MFCC)",
                "🇮🇳" to "हिंदी में चेतावनी",
                "🔴" to "तुरंत लाल अलर्ट",
                "📊" to "Firebase में रिकॉर्ड",
                "📶" to "ऑफलाइन काम करता है"
            )
            features.forEach { (emoji, text) ->
                Row(
                    modifier = Modifier.padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = emoji, fontSize = 16.sp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(text = text, color = DarkOnSurfaceVariant, fontSize = 14.sp)
                }
            }
        }
    }
}
