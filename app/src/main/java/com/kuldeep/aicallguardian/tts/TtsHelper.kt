package com.kuldeep.aicallguardian.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import com.kuldeep.aicallguardian.model.AnalysisResult
import com.kuldeep.aicallguardian.model.RiskLevel
import java.util.Locale

/**
 * TtsHelper
 *
 * Hindi TTS for scam alerts.
 * Speaks: "🚨 धोखाधड़ी कॉल है! तुरंत काट दो!"
 */
class TtsHelper(context: Context) : TextToSpeech.OnInitListener {

    companion object {
        private const val TAG = "TtsHelper"
        private val HINDI_LOCALE = Locale("hi", "IN")
    }

    private var tts: TextToSpeech = TextToSpeech(context, this)
    private var isReady = false
    private val pendingQueue = mutableListOf<String>()

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts.setLanguage(HINDI_LOCALE)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                Log.w(TAG, "Hindi TTS not supported — trying default")
                tts.setLanguage(Locale.getDefault())
            }
            tts.setSpeechRate(0.85f)  // Slightly slower for elderly UX
            tts.setPitch(1.1f)
            isReady = true
            Log.i(TAG, "Hindi TTS ready")

            // Flush pending queue
            pendingQueue.forEach { speakNow(it) }
            pendingQueue.clear()
        } else {
            Log.e(TAG, "TTS init failed: $status")
        }
    }

    /**
     * Speak the scam alert for the given analysis result.
     */
    fun speakScamAlert(result: AnalysisResult) {
        val message = when (result.riskLevel) {
            RiskLevel.HIGH ->
                "सावधान! धोखाधड़ी कॉल है! तुरंत काट दो! ${result.reason}"
            RiskLevel.MEDIUM ->
                "ध्यान दें! यह कॉल संदिग्ध है। सावधान रहें।"
            RiskLevel.LOW ->
                "यह कॉल सुरक्षित लग रही है।"
        }
        speak(message)
    }

    fun speak(text: String) {
        if (isReady) {
            speakNow(text)
        } else {
            pendingQueue.add(text)
        }
    }

    private fun speakNow(text: String) {
        tts.speak(
            text,
            TextToSpeech.QUEUE_FLUSH,
            null,
            "scam_alert_${System.currentTimeMillis()}"
        )
    }

    fun shutdown() {
        tts.stop()
        tts.shutdown()
    }
}
