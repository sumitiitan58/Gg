package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ai.JarvisAiRepository
import com.example.core.intents.IntentBroker
import com.example.core.intents.IntentExecutionResult
import com.example.core.model.ChatSendState
import com.example.core.model.JarvisActionRequest
import com.example.core.model.MoodAnalysis
import com.example.core.model.RiskTier
import com.example.core.model.UserMood
import com.example.core.model.VerificationState
import com.example.core.model.VisionScanState
import com.example.core.voice.JarvisSpeechManager
import com.example.data.local.AssistantSettings
import com.example.data.local.ChatMessageEntity
import com.example.data.local.IntentAuditEntity
import com.example.data.local.JarvisDatabase
import com.example.data.local.JarvisLocalRepository
import com.example.data.local.JarvisPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class JarvisViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "JarvisViewModel"
        private const val MAX_PIN_ATTEMPTS = 3
        private const val LOCKOUT_DURATION_MS = 30_000L
    }

    private val database = JarvisDatabase.getInstance(application)
    private val localRepo = JarvisLocalRepository(
        chatDao = database.chatMessageDao(),
        auditDao = database.intentAuditDao(),
    )
    private val preferences = JarvisPreferences(application)
    private val aiRepo = JarvisAiRepository()
    val speechManager = JarvisSpeechManager(application)

    val settings: StateFlow<AssistantSettings> = preferences.settings

    val messages: StateFlow<List<ChatMessageEntity>> = localRepo.messages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<IntentAuditEntity>> = localRepo.auditLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentMood = MutableStateFlow(MoodAnalysis())
    val currentMood: StateFlow<MoodAnalysis> = _currentMood.asStateFlow()

    private val _chatSendState = MutableStateFlow<ChatSendState>(ChatSendState.Idle)
    val chatSendState: StateFlow<ChatSendState> = _chatSendState.asStateFlow()

    private val _visionState = MutableStateFlow<VisionScanState>(VisionScanState.Idle)
    val visionState: StateFlow<VisionScanState> = _visionState.asStateFlow()

    private val _verificationState = MutableStateFlow<VerificationState>(VerificationState.Idle)
    val verificationState: StateFlow<VerificationState> = _verificationState.asStateFlow()

    private val _pendingActionSuggestion = MutableStateFlow<JarvisActionRequest?>(null)
    val pendingActionSuggestion: StateFlow<JarvisActionRequest?> = _pendingActionSuggestion.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _showPinSetupDialog = MutableStateFlow(false)
    val showPinSetupDialog: StateFlow<Boolean> = _showPinSetupDialog.asStateFlow()

    private var lastFailedUserPrompt: String? = null
    private var queuedProtectedRequest: JarvisActionRequest? = null

    fun sendMessage(rawText: String) {
        val prompt = rawText.trim()
        if (prompt.isEmpty()) return
        if (_chatSendState.value is ChatSendState.Loading || _chatSendState.value is ChatSendState.Streaming) {
            return
        }

        lastFailedUserPrompt = prompt
        speechManager.stopSpeaking()

        val detectedAction = aiRepo.detectActionFromPrompt(prompt)
        _pendingActionSuggestion.value = detectedAction

        viewModelScope.launch {
            val activeMood = _currentMood.value
            val currentSettings = settings.value
            val historySnapshot = localRepo.getRecentChatHistory(14)

            localRepo.saveMessage(
                role = "user",
                text = prompt,
                moodTag = activeMood.mood.displayName,
            )

            _chatSendState.value = ChatSendState.Loading
            var streamedText = ""

            try {
                aiRepo.streamReply(
                    userMessage = prompt,
                    historyEntities = historySnapshot,
                    mood = activeMood,
                    injectMoodContext = currentSettings.injectMoodContext,
                ).collect { accumulated ->
                    streamedText = accumulated
                    _chatSendState.value = ChatSendState.Streaming(accumulated)
                }

                if (streamedText.isNotBlank()) {
                    localRepo.saveMessage(
                        role = "model",
                        text = streamedText,
                        moodTag = activeMood.mood.displayName,
                    )
                    _chatSendState.value = ChatSendState.Idle
                    if (currentSettings.autoSpeak) {
                        speechManager.speak(
                            text = streamedText,
                            rate = currentSettings.speechRate,
                            pitch = currentSettings.speechPitch,
                        )
                    }
                } else {
                    _chatSendState.value = ChatSendState.Error("Jarvis returned an empty reply.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out", e)
                _chatSendState.value = ChatSendState.Error("Response timed out. Please check your connection and retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat streaming failed", e)
                _chatSendState.value = ChatSendState.Error(
                    e.localizedMessage ?: "Couldn't reach Jarvis AI right now."
                )
            }
        }
    }

    fun retryLastMessage() {
        val last = lastFailedUserPrompt ?: return
        _chatSendState.value = ChatSendState.Idle
        sendMessage(last)
    }

    fun dismissChatError() {
        _chatSendState.value = ChatSendState.Idle
    }

    fun dismissActionSuggestion() {
        _pendingActionSuggestion.value = null
    }

    fun startVoiceCapture() {
        speechManager.startListening { transcript ->
            sendMessage(transcript)
        }
    }

    fun stopVoiceCapture() {
        speechManager.stopListening()
    }

    fun selectManualMood(mood: UserMood) {
        _currentMood.value = MoodAnalysis(
            mood = mood,
            confidence = 1.0f,
            expressionCue = "Selected manually",
            empatheticNote = mood.shortHint,
            source = "Manual",
            updatedAt = System.currentTimeMillis(),
        )
        _visionState.value = VisionScanState.Idle
    }

    fun analyzeCameraMood(bitmap: Bitmap) {
        if (_visionState.value is VisionScanState.Analyzing) return
        _visionState.value = VisionScanState.Analyzing
        viewModelScope.launch {
            try {
                val result = aiRepo.analyzeMoodFromBitmap(bitmap)
                _currentMood.value = result
                _visionState.value = VisionScanState.Idle
                _snackbarMessage.value = "Mood updated: ${result.mood.displayName}"
                if (settings.value.autoSpeak) {
                    speechManager.speak(
                        text = "I sense a ${result.mood.displayName.lowercase()} mood. ${result.empatheticNote}",
                        rate = settings.value.speechRate,
                        pitch = settings.value.speechPitch,
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Vision scan timed out", e)
                _visionState.value = VisionScanState.Error("Mood scan timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Vision mood analysis failed", e)
                _visionState.value = VisionScanState.Error(
                    e.localizedMessage ?: "Couldn't analyze camera frame."
                )
            }
        }
    }

    fun requestAction(request: JarvisActionRequest) {
        _pendingActionSuggestion.value = null
        if (request.riskTier == RiskTier.STANDARD) {
            dispatchAndLog(request)
        } else {
            if (!settings.value.isPinConfigured) {
                queuedProtectedRequest = request
                _showPinSetupDialog.value = true
                _snackbarMessage.value = "Create a 4-digit security PIN first."
                return
            }
            _verificationState.value = VerificationState.Step1VerbalConfirm(request)
            if (settings.value.autoSpeak) {
                val spokenAmount = request.amountInr?.let { " of $it rupees" }.orEmpty()
                speechManager.speak(
                    text = "Security check. You asked to run ${request.title}$spokenAmount. Please confirm to proceed to your PIN.",
                    rate = settings.value.speechRate,
                    pitch = settings.value.speechPitch,
                )
            }
        }
    }

    fun confirmVerbalStep() {
        val state = _verificationState.value
        if (state is VerificationState.Step1VerbalConfirm) {
            _verificationState.value = VerificationState.Step2PinEntry(state.request)
            if (settings.value.autoSpeak) {
                speechManager.speak(
                    text = "Thank you. Please enter your four digit security PIN to unlock this action.",
                    rate = settings.value.speechRate,
                    pitch = settings.value.speechPitch,
                )
            }
        }
    }

    fun submitVerificationPin(pin: String) {
        val state = _verificationState.value as? VerificationState.Step2PinEntry ?: return
        val now = System.currentTimeMillis()
        if (state.lockedUntilMs > now) {
            val remaining = ((state.lockedUntilMs - now) / 1000L).coerceAtLeast(1L)
            _verificationState.value = state.copy(
                errorMessage = "Locked for ${remaining}s after too many attempts."
            )
            return
        }

        if (preferences.verifySecurityPin(pin)) {
            _verificationState.value = VerificationState.Idle
            dispatchAndLog(state.request)
        } else {
            val attempts = state.attemptsUsed + 1
            if (attempts >= MAX_PIN_ATTEMPTS) {
                val lockUntil = now + LOCKOUT_DURATION_MS
                _verificationState.value = state.copy(
                    attemptsUsed = attempts,
                    lockedUntilMs = lockUntil,
                    errorMessage = "Too many wrong PIN attempts. Locked for 30s.",
                )
                viewModelScope.launch {
                    localRepo.logAudit(
                        actionType = state.request.type.name,
                        summary = "${state.request.title} blocked (PIN lockout)",
                        riskTier = state.request.riskTier.name,
                        status = "DENIED",
                    )
                }
            } else {
                _verificationState.value = state.copy(
                    attemptsUsed = attempts,
                    errorMessage = "Incorrect PIN (${MAX_PIN_ATTEMPTS - attempts} attempts left).",
                )
            }
        }
    }

    fun cancelVerification() {
        val req = when (val state = _verificationState.value) {
            is VerificationState.Step1VerbalConfirm -> state.request
            is VerificationState.Step2PinEntry -> state.request
            VerificationState.Idle -> null
        }
        _verificationState.value = VerificationState.Idle
        if (req != null) {
            viewModelScope.launch {
                localRepo.logAudit(
                    actionType = req.type.name,
                    summary = "${req.title} cancelled by user",
                    riskTier = req.riskTier.name,
                    status = "CANCELLED",
                )
            }
        }
        _snackbarMessage.value = "Protected action cancelled safely."
    }

    private fun dispatchAndLog(request: JarvisActionRequest) {
        val result = IntentBroker.execute(getApplication(), request)
        val (status, message) = when (result) {
            is IntentExecutionResult.Launched -> "EXECUTED" to result.message
            is IntentExecutionResult.Unavailable -> "UNAVAILABLE" to result.message
        }
        _snackbarMessage.value = message
        viewModelScope.launch {
            localRepo.logAudit(
                actionType = request.type.name,
                summary = "${request.title} — $message",
                riskTier = request.riskTier.name,
                status = status,
            )
        }
    }

    fun openPinSetupDialog() {
        _showPinSetupDialog.value = true
    }

    fun dismissPinSetupDialog() {
        _showPinSetupDialog.value = false
        queuedProtectedRequest = null
    }

    fun saveNewPin(pin: String): Boolean {
        val saved = preferences.saveSecurityPin(pin)
        if (saved) {
            _showPinSetupDialog.value = false
            _snackbarMessage.value = "Security PIN saved securely."
            val pending = queuedProtectedRequest
            queuedProtectedRequest = null
            if (pending != null) {
                requestAction(pending)
            }
        }
        return saved
    }

    fun removeSecurityPin() {
        preferences.clearSecurityPin()
        _snackbarMessage.value = "Security PIN cleared."
    }

    fun setAutoSpeak(enabled: Boolean) = preferences.setAutoSpeak(enabled)
    fun setInjectMoodContext(enabled: Boolean) = preferences.setInjectMoodContext(enabled)
    fun setSpeechRate(rate: Float) = preferences.setSpeechRate(rate)
    fun setSpeechPitch(pitch: Float) = preferences.setSpeechPitch(pitch)
    fun setDarkTheme(enabled: Boolean) = preferences.setDarkTheme(enabled)

    fun testVoice() {
        val s = settings.value
        speechManager.speak(
            text = "Hello! I'm Jarvis. Everything is configured and I'm ready to help you today.",
            rate = s.speechRate,
            pitch = s.speechPitch,
        )
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            localRepo.clearChatHistory()
            _snackbarMessage.value = "Chat history cleared."
        }
    }

    fun clearAuditLogs() {
        viewModelScope.launch {
            localRepo.clearAuditLogs()
            _snackbarMessage.value = "Audit log cleared."
        }
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    override fun onCleared() {
        super.onCleared()
        speechManager.release()
    }
}
