package com.kuldeep.aicallguardian.ml

import android.content.Context
import android.util.Log
import com.kuldeep.aicallguardian.audio.AudioRecorderEngine
import com.kuldeep.aicallguardian.audio.MfccExtractor
import com.kuldeep.aicallguardian.firebase.FirebaseLogger
import com.kuldeep.aicallguardian.model.AnalysisResult
import com.kuldeep.aicallguardian.model.RiskLevel
import com.kuldeep.aicallguardian.overlay.OverlayAlertWindow
import com.kuldeep.aicallguardian.tts.TtsHelper
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList

/**
 * AnalysisPipeline
 *
 * Orchestrates the full scam detection pipeline:
 *   AudioRecorderEngine → MfccExtractor + SpeechRecognitionHelper (parallel)
 *                       → GeminiAnalyzer → Alert (Overlay + TTS + Firebase)
 *
 * Duration: ~3 seconds of audio collected, then analysed.
 */
class AnalysisPipeline(private val context: Context) {

    companion object {
        private const val TAG = "AnalysisPipeline"
        private const val ANALYSIS_WINDOW_SECONDS = 3
        private const val CHUNKS_TO_COLLECT = (AudioRecorderEngine.SAMPLE_RATE * ANALYSIS_WINDOW_SECONDS) / 512
    }

    private val recorderEngine = AudioRecorderEngine()
    private val mfccExtractor = MfccExtractor()
    private val speechHelper = SpeechRecognitionHelper(context)
    private val geminiAnalyzer = GeminiAnalyzer()
    private val firebaseLogger = FirebaseLogger()
    private val ttsHelper = TtsHelper(context)
    private val overlayWindow = OverlayAlertWindow(context)

    private var pipelineJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    /**
     * Start real-time call analysis for the given phone number.
     * Collects ~3 seconds of audio, runs MFCC + STT in parallel,
     * then queries Gemini and triggers alerts if needed.
     */
    fun startAnalysis(phoneNumber: String) {
        pipelineJob?.cancel()
        mfccExtractor.reset()

        pipelineJob = scope.launch {
            Log.i(TAG, "Pipeline started for $phoneNumber")

            // ── Step 1: Collect audio chunks ──────────────────────────────
            val allPcm = mutableListOf<Short>()
            recorderEngine.audioChunks()
                .take(CHUNKS_TO_COLLECT)
                .collect { chunk ->
                    mfccExtractor.processChunk(chunk)
                    allPcm.addAll(chunk.toList())
                }

            val pcmArray = allPcm.toShortArray()
            Log.i(TAG, "Collected ${pcmArray.size} PCM samples (${pcmArray.size / 16000.0}s)")

            // ── Step 2: Parallel MFCC + STT ───────────────────────────────
            val mfccDeferred = async { mfccExtractor.extractFeatures() }
            val transcriptDeferred = async { speechHelper.transcribeAudio(pcmArray) }

            val mfccFeatures = mfccDeferred.await()
            val transcript = transcriptDeferred.await()
            Log.i(TAG, "MFCC: ${mfccFeatures.take(4)}, Transcript: $transcript")

            // ── Step 3: Gemini Analysis ────────────────────────────────────
            val result = geminiAnalyzer.analyse(phoneNumber, transcript, mfccFeatures)
            Log.i(TAG, "Risk: ${result.riskLevel} (${result.riskScore}%) — ${result.reason}")

            // ── Step 4: Alert on HIGH/MEDIUM risk ─────────────────────────
            if (result.riskLevel != RiskLevel.LOW) {
                withContext(Dispatchers.Main) {
                    overlayWindow.show(result)
                    ttsHelper.speakScamAlert(result)
                }
                firebaseLogger.logScam(result)
            }
        }
    }

    /** Stop recording and cancel in-flight analysis */
    fun stopAnalysis() {
        pipelineJob?.cancel()
        recorderEngine.stop()
        mfccExtractor.reset()
        Log.i(TAG, "Pipeline stopped")
    }

    fun dismissOverlay() {
        overlayWindow.dismiss()
    }

    fun cleanup() {
        scope.cancel()
        ttsHelper.shutdown()
        overlayWindow.dismiss()
    }
}
