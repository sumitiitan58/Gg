package com.example.core.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.MoodCalm
import com.example.ui.theme.MoodCurious
import com.example.ui.theme.MoodFocused
import com.example.ui.theme.MoodHappy
import com.example.ui.theme.MoodStressed
import com.example.ui.theme.MoodTired

enum class UserMood(
    val displayName: String,
    val shortHint: String,
    val accent: Color,
) {
    CALM("Calm", "Steady & balanced", MoodCalm),
    HAPPY("Happy", "Bright & energized", MoodHappy),
    FOCUSED("Focused", "Deep work mode", MoodFocused),
    TIRED("Tired", "Low energy, be gentle", MoodTired),
    STRESSED("Stressed", "Needs reassuring tone", MoodStressed),
    CURIOUS("Curious", "Exploring ideas", MoodCurious);

    companion object {
        fun fromName(raw: String): UserMood {
            return entries.firstOrNull {
                it.name.equals(raw.trim(), ignoreCase = true) ||
                    it.displayName.equals(raw.trim(), ignoreCase = true)
            } ?: CALM
        }
    }
}

data class MoodAnalysis(
    val mood: UserMood = UserMood.CALM,
    val confidence: Float = 0f,
    val expressionCue: String = "Manual context",
    val empatheticNote: String = "Ready to listen and adapt to how you feel.",
    val source: String = "Manual", // "CameraX + Gemini" or "Manual"
    val updatedAt: Long = System.currentTimeMillis(),
)

enum class RiskTier {
    STANDARD,
    PROTECTED,
}

enum class JarvisActionType {
    DIAL_NUMBER,
    COMPOSE_SMS,
    SET_ALARM,
    OPEN_APP,
    OPEN_WEB,
    PHONEPE_TRANSFER,
    UPI_PAYMENT,
}

data class JarvisActionRequest(
    val id: String,
    val type: JarvisActionType,
    val title: String,
    val summary: String,
    val riskTier: RiskTier,
    val targetPackage: String? = null,
    val phoneNumber: String? = null,
    val messageBody: String? = null,
    val alarmHour: Int? = null,
    val alarmMinute: Int? = null,
    val alarmLabel: String? = null,
    val payeeName: String? = null,
    val upiId: String? = null,
    val amountInr: String? = null,
    val url: String? = null,
)

sealed interface VerificationState {
    data object Idle : VerificationState
    data class Step1VerbalConfirm(val request: JarvisActionRequest) : VerificationState
    data class Step2PinEntry(
        val request: JarvisActionRequest,
        val errorMessage: String? = null,
        val attemptsUsed: Int = 0,
        val lockedUntilMs: Long = 0L,
    ) : VerificationState
}

sealed interface ChatSendState {
    data object Idle : ChatSendState
    data object Loading : ChatSendState
    data class Streaming(val text: String) : ChatSendState
    data class Error(val message: String) : ChatSendState
}

sealed interface VisionScanState {
    data object Idle : VisionScanState
    data object Analyzing : VisionScanState
    data class Error(val message: String) : VisionScanState
}
