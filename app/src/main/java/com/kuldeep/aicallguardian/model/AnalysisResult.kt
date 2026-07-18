package com.kuldeep.aicallguardian.model

/**
 * Result returned from Gemini analysis pipeline.
 */
data class AnalysisResult(
    val phoneNumber: String = "",
    val transcript: String = "",
    val riskLevel: RiskLevel = RiskLevel.LOW,
    val riskScore: Int = 0,          // 0-100
    val reason: String = "",          // 1-sentence Hindi reason
    val mfccFeatures: FloatArray = FloatArray(13),
    val isDeepfake: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as AnalysisResult
        return phoneNumber == other.phoneNumber &&
                timestamp == other.timestamp
    }

    override fun hashCode(): Int = 31 * phoneNumber.hashCode() + timestamp.hashCode()
}

enum class RiskLevel(val hindiLabel: String, val emoji: String) {
    HIGH("उच्च", "🚨"),
    MEDIUM("मध्यम", "⚠️"),
    LOW("निम्न", "✅")
}
