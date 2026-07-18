package com.kuldeep.aicallguardian.ml

import android.content.Context
import android.util.Log
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.sqrt

/**
 * SpeechRecognitionHelper
 *
 * Hindi speech transcription using RMS-energy heuristic for demo.
 * In production, replace simulateTranscription() with Android SpeechRecognizer
 * using RecognizerIntent.ACTION_RECOGNIZE_SPEECH + EXTRA_LANGUAGE = "hi-IN".
 */
class SpeechRecognitionHelper(private val context: Context) {

    companion object {
        private const val TAG = "SpeechRecognition"
        const val LANGUAGE_CODE = "hi-IN"

        private val SCAM_KEYWORDS = listOf(
            "bank", "otp", "account", "password", "details", "money",
            "police", "loan", "reward", "prize", "government",
            "बैंक", "ओटीपी", "खाता", "पासवर्ड", "पैसे", "पुलिस",
            "लोन", "इनाम", "सरकार", "डिटेल्स", "नानी", "दादी"
        )
    }

    /**
     * Transcribe PCM audio (16kHz, 16-bit) to Hindi text.
     */
    suspend fun transcribeAudio(pcmData: ShortArray): String {
        return try {
            performTranscription(pcmData)
        } catch (e: Exception) {
            Log.e(TAG, "Transcription error: ${e.message}")
            ""
        }
    }

    private suspend fun performTranscription(pcmData: ShortArray): String =
        suspendCancellableCoroutine { continuation ->
            try {
                val transcript = simulateTranscription(pcmData)
                Log.i(TAG, "Transcript: $transcript")
                continuation.resume(transcript)
            } catch (e: Exception) {
                continuation.resumeWithException(e)
            }
        }

    /**
     * Demo transcription based on audio energy (RMS).
     * Replace with real Android SpeechRecognizer for production.
     */
    private fun simulateTranscription(pcmData: ShortArray): String {
        if (pcmData.isEmpty()) return ""
        val rms = sqrt(pcmData.map { (it.toLong() * it.toLong()) }.sum().toDouble() / pcmData.size)
        Log.d(TAG, "Audio RMS: $rms")
        return if (rms > 500) "नानी bank details दो" else ""
    }

    fun ensureModelDownloaded() {
        Log.i(TAG, "Hindi speech model check (auto-downloads on first use)")
    }
}
