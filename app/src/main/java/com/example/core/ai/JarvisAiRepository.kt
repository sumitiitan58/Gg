package com.example.core.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.core.model.JarvisActionRequest
import com.example.core.model.JarvisActionType
import com.example.core.model.MoodAnalysis
import com.example.core.model.RiskTier
import com.example.core.model.UserMood
import com.example.data.local.ChatMessageEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

class JarvisAiRepository {

    companion object {
        private const val TAG = "JarvisAiRepo"
        private const val PRIMARY_MODEL = "gemini-4-hydrogen"
        private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
        private const val PRIMARY_LIMIT_MS = 25_000L
        private const val FALLBACK_LIMIT_MS = 35_000L

        private val RETRYABLE_CODES = Regex("\\b(429|503|504)\\b")
        private val FATAL_CODES = Regex("\\b(400|401|403)\\b")
        private val RETRYABLE_KEYWORDS = listOf(
            "unavailable", "overloaded", "quota", "rate limit", "deadline", "resource_exhausted",
        )

        private const val ASSISTANT_PERSONA =
            "You are Jarvis, a gentle, caring, concise Android personal assistant. " +
                "Reply naturally in plain spoken sentences (2 to 4 short sentences) so Text-to-Speech sounds crisp. " +
                "Avoid markdown symbols, bullet walls, or excessive emojis. " +
                "Match the user's language (English, Hindi, or Hinglish). " +
                "When a mood hint is provided, subtly adjust your warmth and pacing without quoting the hint verbatim. " +
                "For calls, messages, alarms, or payments like PhonePe, tell the user you can hand the request to the Intent Broker and remind them that payments always need verbal confirmation plus their 4-digit PIN. Never claim a payment or call already happened."

        private const val VISION_PERSONA =
            "Analyze the provided camera frame solely to infer a momentary mood cue for an empathetic assistant. " +
                "Do not identify individuals or comment on demographics or appearance. " +
                "If no clear face is present, choose Calm with confidence 0.25 and note unclear framing."
    }

    private fun buildChatModel(modelId: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelId,
            generationConfig = generationConfig {
                temperature = 0.7f
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = content { text(ASSISTANT_PERSONA) },
        )

    private val primaryChat by lazy { buildChatModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val backupChat by lazy { buildChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private val visionSchema = Schema.obj(
        properties = mapOf(
            "mood" to Schema.enumeration(
                values = UserMood.entries.map { it.displayName },
                description = "Detected mood label",
            ),
            "confidence" to Schema.double(description = "Value from 0.0 to 1.0"),
            "expressionCue" to Schema.string(description = "Short cue under 6 words"),
            "empatheticNote" to Schema.string(description = "One caring sentence under 18 words"),
        ),
    )

    private fun buildVisionModel(modelId: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelId,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = visionSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = content { text(VISION_PERSONA) },
        )

    private val primaryVision by lazy { buildVisionModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val backupVision by lazy { buildVisionModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private fun canRetryOnFallback(error: Exception): Boolean {
        if (error is RequestTimeoutException || error is QuotaExceededException) return true
        if (error is ServerException) {
            val text = error.message.orEmpty().lowercase()
            if (text.contains("app check") || FATAL_CODES.containsMatchIn(text)) return false
            return RETRYABLE_CODES.containsMatchIn(text) ||
                RETRYABLE_KEYWORDS.any { text.contains(it) }
        }
        return false
    }

    private suspend fun <T> executeWithFailover(
        primary: GenerativeModel,
        backup: GenerativeModel,
        call: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_LIMIT_MS) { call(primary) }
        } catch (timeout: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model exceeded ${PRIMARY_LIMIT_MS}ms; switching to backup", timeout)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (err: Exception) {
            if (!canRetryOnFallback(err)) throw err
            Log.w(TAG, "Primary model hit transient error; switching to backup", err)
        }
        return withTimeout(FALLBACK_LIMIT_MS) { call(backup) }
    }

    fun streamReply(
        userMessage: String,
        historyEntities: List<ChatMessageEntity>,
        mood: MoodAnalysis,
        injectMoodContext: Boolean,
    ): Flow<String> = flow {
        val turns: List<Content> = historyEntities.map { row ->
            content(if (row.role == "user") "user" else "model") { text(row.text) }
        }
        val prompt = if (injectMoodContext) {
            "(Active mood: ${mood.mood.displayName}, cue: ${mood.expressionCue})\n$userMessage"
        } else {
            userMessage
        }
        val builder = StringBuilder()
        executeWithFailover(primaryChat, backupChat) { model ->
            builder.clear()
            val session = model.startChat(history = turns)
            session.sendMessageStream(prompt).collect { part ->
                val chunk = part.text
                if (!chunk.isNullOrEmpty()) {
                    builder.append(chunk)
                    emit(builder.toString())
                }
            }
        }
        if (builder.isBlank()) {
            throw IllegalStateException("Empty reply received. Please try again.")
        }
    }

    suspend fun analyzeMoodFromBitmap(frame: Bitmap): MoodAnalysis {
        val resized = downscale(frame, 640)
        val input = content {
            image(resized)
            text("Estimate the momentary emotional mood cue visible here.")
        }
        val rawJson = executeWithFailover(primaryVision, backupVision) { model ->
            val out = StringBuilder()
            model.generateContentStream(input).collect { part ->
                out.append(part.text.orEmpty())
            }
            out.toString()
        }
        if (rawJson.isBlank()) {
            throw IllegalStateException("Vision analysis returned empty data.")
        }
        val obj = JSONObject(rawJson)
        return MoodAnalysis(
            mood = UserMood.fromName(obj.optString("mood", "Calm")),
            confidence = obj.optDouble("confidence", 0.5).toFloat().coerceIn(0f, 1f),
            expressionCue = obj.optString("expressionCue", "Neutral gaze").take(64),
            empatheticNote = obj.optString("empatheticNote", "I'm right here with you.").take(180),
            source = "CameraX + Gemini",
            updatedAt = System.currentTimeMillis(),
        )
    }

    fun detectActionFromPrompt(input: String): JarvisActionRequest? {
        val normalized = input.lowercase()
        val amountRegex = Regex("(?:₹|rs\\.?|inr)\\s*(\\d+(?:\\.\\d{1,2})?)|(\\d+(?:\\.\\d{1,2})?)\\s*(?:rs|rupees)")
        val phoneRegex = Regex("(\\+?\\d[\\d\\s\\-]{6,14}\\d)")

        return when {
            normalized.contains("phonepe") || normalized.contains("upi") || normalized.contains("transfer") || normalized.contains("send money") -> {
                val m = amountRegex.find(normalized)
                val amt = m?.groups?.get(1)?.value ?: m?.groups?.get(2)?.value ?: "500"
                JarvisActionRequest(
                    id = UUID.randomUUID().toString(),
                    type = JarvisActionType.PHONEPE_TRANSFER,
                    title = "PhonePe Transfer",
                    summary = "Prepare ₹$amt transfer in PhonePe. Confirm verbally and enter your PIN to unlock.",
                    riskTier = RiskTier.PROTECTED,
                    targetPackage = "com.phonepe.app",
                    payeeName = "Select contact inside PhonePe",
                    amountInr = amt,
                )
            }
            normalized.contains("call ") || normalized.contains("dial ") -> {
                val num = phoneRegex.find(input)?.value?.replace(Regex("[^+\\d]"), "").orEmpty()
                JarvisActionRequest(
                    id = UUID.randomUUID().toString(),
                    type = JarvisActionType.DIAL_NUMBER,
                    title = if (num.isNotEmpty()) "Dial $num" else "Open Dialer",
                    summary = "Open the phone dialer so you can verify and place the call.",
                    riskTier = RiskTier.STANDARD,
                    phoneNumber = num,
                )
            }
            normalized.contains("sms ") || normalized.contains("text ") -> {
                val num = phoneRegex.find(input)?.value?.replace(Regex("[^+\\d]"), "").orEmpty()
                JarvisActionRequest(
                    id = UUID.randomUUID().toString(),
                    type = JarvisActionType.COMPOSE_SMS,
                    title = "Draft SMS",
                    summary = "Launch your messaging app with a draft ready for review.",
                    riskTier = RiskTier.STANDARD,
                    phoneNumber = num,
                    messageBody = "",
                )
            }
            normalized.contains("alarm") || normalized.contains("wake me") -> {
                val match = Regex("(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?").find(normalized)
                var hr = match?.groups?.get(1)?.value?.toIntOrNull() ?: 7
                val min = match?.groups?.get(2)?.value?.toIntOrNull() ?: 0
                val meridiem = match?.groups?.get(3)?.value
                if (meridiem == "pm" && hr in 1..11) hr += 12
                if (meridiem == "am" && hr == 12) hr = 0
                hr = hr.coerceIn(0, 23)
                JarvisActionRequest(
                    id = UUID.randomUUID().toString(),
                    type = JarvisActionType.SET_ALARM,
                    title = "Set Alarm %02d:%02d".format(hr, min),
                    summary = "Schedule an alarm at %02d:%02d labeled 'Jarvis Reminder'.".format(hr, min),
                    riskTier = RiskTier.STANDARD,
                    alarmHour = hr,
                    alarmMinute = min,
                    alarmLabel = "Jarvis Reminder",
                )
            }
            else -> null
        }
    }

    private fun downscale(source: Bitmap, maxDim: Int): Bitmap {
        val largest = maxOf(source.width, source.height)
        if (largest <= maxDim) return source
        val factor = maxDim.toFloat() / largest.toFloat()
        return Bitmap.createScaledBitmap(
            source,
            (source.width * factor).toInt().coerceAtLeast(1),
            (source.height * factor).toInt().coerceAtLeast(1),
            true,
        )
    }
}
