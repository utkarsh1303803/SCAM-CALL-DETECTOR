package com.kuldeep.aicallguardian.firebase

import android.util.Log
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.kuldeep.aicallguardian.model.AnalysisResult
import java.util.UUID

/**
 * FirebaseLogger
 *
 * Logs scam call events to Firestore:
 *   users/{userId}/scams/{docId}
 *
 * Fields match spec exactly:
 *   timestamp, caller, risk, transcript, reason
 */
class FirebaseLogger {

    companion object {
        private const val TAG = "FirebaseLogger"
        private const val COLLECTION_USERS = "users"
        private const val COLLECTION_SCAMS = "scams"

        // Use a stable device-scoped user ID (no auth required for hackathon)
        private val userId: String = "device_${UUID.randomUUID().toString().take(8)}"
    }

    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    /**
     * Log a scam call detection event to Firestore.
     * Non-blocking — fire-and-forget.
     */
    fun logScam(result: AnalysisResult) {
        val data = hashMapOf(
            "timestamp" to FieldValue.serverTimestamp(),
            "caller" to result.phoneNumber,
            "risk" to result.riskLevel.hindiLabel,
            "riskScore" to result.riskScore,
            "transcript" to result.transcript,
            "reason" to result.reason,
            "isDeepfake" to result.isDeepfake,
            "mfcc" to result.mfccFeatures.take(13).joinToString(",") { "%.3f".format(it) }
        )

        db.collection(COLLECTION_USERS)
            .document(userId)
            .collection(COLLECTION_SCAMS)
            .add(data)
            .addOnSuccessListener { doc ->
                Log.i(TAG, "Scam logged: ${doc.id} — risk=${result.riskLevel}")
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Firebase log failed: ${e.message}")
            }
    }
}
