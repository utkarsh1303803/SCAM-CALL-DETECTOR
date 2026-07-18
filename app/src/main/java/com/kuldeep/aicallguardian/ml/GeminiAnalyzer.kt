package com.kuldeep.aicallguardian.ml

import android.util.Log
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import com.kuldeep.aicallguardian.BuildConfig
import com.kuldeep.aicallguardian.model.AnalysisResult
import com.kuldeep.aicallguardian.model.RiskLevel

/**
 * GeminiAnalyzer
 *
 * Sends transcript + MFCC features to Gemini and parses:
 *   - Risk level: उच्च / मध्यम / निम्न
 *   - Risk score: 0-100
 *   - Reason: 1 concise Hindi sentence
 *   - Deepfake flag
 *
 * Prompt mirrors the exact template from the spec.
 */
class GeminiAnalyzer {

    companion object {
        private const val TAG = "GeminiAnalyzer"
        private const val MODEL_NAME = "gemini-1.5-flash-latest"  // Available on-device via API
    }

    private val model: GenerativeModel by lazy {
        GenerativeModel(
            modelName = MODEL_NAME,
            apiKey = BuildConfig.GEMINI_API_KEY
        )
    }

    /**
     * Analyse a call given its transcript and MFCC feature vector.
     * Returns an [AnalysisResult] with parsed Hindi risk assessment.
     */
    suspend fun analyse(
        phoneNumber: String,
        transcript: String,
        mfccFeatures: FloatArray
    ): AnalysisResult {
        if (BuildConfig.GEMINI_API_KEY.isBlank()) {
            Log.w(TAG, "No Gemini API key — using rule-based fallback")
            return ruleBasedFallback(phoneNumber, transcript, mfccFeatures)
        }

        return try {
            val prompt = buildPrompt(transcript, mfccFeatures)
            Log.d(TAG, "Sending to Gemini: ${prompt.take(200)}...")

            val response = model.generateContent(
                content { text(prompt) }
            )
            val responseText = response.text ?: ""
            Log.d(TAG, "Gemini response: $responseText")

            parseGeminiResponse(phoneNumber, transcript, mfccFeatures, responseText)
        } catch (e: Exception) {
            Log.e(TAG, "Gemini API error: ${e.message}")
            ruleBasedFallback(phoneNumber, transcript, mfccFeatures)
        }
    }

    // ── Prompt Builder ────────────────────────────────────────────────────────

    private fun buildPrompt(transcript: String, mfcc: FloatArray): String {
        val mfccStr = mfcc.take(13).joinToString(", ") { "%.3f".format(it) }
        return """
आप एक AI कॉल फ्रॉड डिटेक्टर हैं। नीचे दी गई जानकारी के आधार पर विश्लेषण करें:

Transcript: $transcript
MFCC Features (13 coefficients): [$mfccStr]

निम्नलिखित का विश्लेषण करें:
1. क्या यह Deepfake/AI-generated आवाज़ है?
2. क्या यह Scam कॉल है? (bank/loan/police/OTP fraud)
3. जोखिम स्तर क्या है?

STRICT JSON FORMAT में जवाब दें:
{
  "risk": "उच्च" या "मध्यम" या "निम्न",
  "score": 0-100,
  "deepfake": true/false,
  "reason": "एक वाक्य में हिंदी में कारण"
}

केवल JSON दें, कोई अतिरिक्त text नहीं।
        """.trimIndent()
    }

    // ── Response Parser ───────────────────────────────────────────────────────

    private fun parseGeminiResponse(
        phoneNumber: String,
        transcript: String,
        mfcc: FloatArray,
        response: String
    ): AnalysisResult {
        return try {
            // Extract JSON block
            val jsonRegex = Regex("""\{[^}]+\}""", RegexOption.DOT_MATCHES_ALL)
            val json = jsonRegex.find(response)?.value ?: response

            val riskStr = extractJsonString(json, "risk") ?: "निम्न"
            val score = extractJsonInt(json, "score") ?: 0
            val deepfake = extractJsonBool(json, "deepfake") ?: false
            val reason = extractJsonString(json, "reason") ?: "कोई संदेह नहीं"

            val level = when {
                riskStr.contains("उच्च") -> RiskLevel.HIGH
                riskStr.contains("मध्यम") -> RiskLevel.MEDIUM
                else -> RiskLevel.LOW
            }

            AnalysisResult(
                phoneNumber = phoneNumber,
                transcript = transcript,
                riskLevel = level,
                riskScore = score.coerceIn(0, 100),
                reason = reason,
                mfccFeatures = mfcc,
                isDeepfake = deepfake
            )
        } catch (e: Exception) {
            Log.e(TAG, "Parse error: ${e.message}")
            ruleBasedFallback(phoneNumber, transcript, mfcc)
        }
    }

    private fun extractJsonString(json: String, key: String): String? {
        val regex = Regex(""""$key"\s*:\s*"([^"]+)"""")
        return regex.find(json)?.groupValues?.get(1)
    }

    private fun extractJsonInt(json: String, key: String): Int? {
        val regex = Regex(""""$key"\s*:\s*(\d+)""")
        return regex.find(json)?.groupValues?.get(1)?.toIntOrNull()
    }

    private fun extractJsonBool(json: String, key: String): Boolean? {
        val regex = Regex(""""$key"\s*:\s*(true|false)""")
        return regex.find(json)?.groupValues?.get(1)?.toBooleanStrictOrNull()
    }

    // ── Rule-based Fallback (offline / no key) ────────────────────────────────

    private fun ruleBasedFallback(
        phoneNumber: String,
        transcript: String,
        mfcc: FloatArray
    ): AnalysisResult {
        val lowerTranscript = transcript.lowercase()
        val scamKeywords = listOf(
            "bank", "otp", "account", "password", "loan", "police",
            "बैंक", "ओटीपी", "खाता", "पासवर्ड", "पुलिस", "लोन", "डिटेल्स"
        )
        val hitCount = scamKeywords.count { lowerTranscript.contains(it) }

        val (risk, score, reason) = when {
            hitCount >= 2 -> Triple(RiskLevel.HIGH, 88, "संदिग्ध बैंक/OTP धोखाधड़ी की बात हो रही है।")
            hitCount == 1 -> Triple(RiskLevel.MEDIUM, 55, "संभावित धोखाधड़ी के संकेत मिले हैं।")
            else -> Triple(RiskLevel.LOW, 10, "कोई संदिग्ध गतिविधि नहीं मिली।")
        }

        return AnalysisResult(
            phoneNumber = phoneNumber,
            transcript = transcript,
            riskLevel = risk,
            riskScore = score,
            reason = reason,
            mfccFeatures = mfcc,
            isDeepfake = false
        )
    }
}
