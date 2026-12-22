package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.ai.configureAppCheck
import com.example.ui.JarvisViewModel
import com.example.ui.components.PinSetupDialog
import com.example.ui.components.VerificationProtocolDialog
import com.example.ui.screens.ActionsScreen
import com.example.ui.screens.CoreScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VisionScreen
import com.example.ui.theme.JarvisTheme

private enum class JarvisDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    CORE("core", R.string.nav_core, Icons.Filled.GraphicEq, Icons.Outlined.GraphicEq),
    VISION("vision", R.string.nav_vision, Icons.Filled.Visibility, Icons.Outlined.Visibility),
    ACTIONS("actions", R.string.nav_actions, Icons.Filled.Bolt, Icons.Outlined.Bolt),
    SETTINGS("settings", R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Initialize Firebase App Check with launch intent before any UI or ViewModel creation.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val viewModel: JarvisViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            JarvisTheme(darkTheme = settings.darkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    JarvisAppShell(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
private fun JarvisAppShell(viewModel: JarvisViewModel) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: JarvisDestination.CORE.route

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val currentMood by viewModel.currentMood.collectAsStateWithLifecycle()
    val sendState by viewModel.chatSendState.collectAsStateWithLifecycle()
    val visionState by viewModel.visionState.collectAsStateWithLifecycle()
    val verificationState by viewModel.verificationState.collectAsStateWithLifecycle()
    val pendingSuggestion by viewModel.pendingActionSuggestion.collectAsStateWithLifecycle()
    val showPinSetup by viewModel.showPinSetupDialog.collectAsStateWithLifecycle()
    val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val isListening by viewModel.speechManager.isListening.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.speechManager.isSpeaking.collectAsStateWithLifecycle()
    val rmsLevel by viewModel.speechManager.rmsLevel.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.speechManager.partialTranscript.collectAsStateWithLifecycle()
    val voiceError by viewModel.speechManager.voiceError.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMsg) {
        snackbarMsg?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    val navigateTo: (JarvisDestination) -> Unit = { dest ->
        if (currentRoute != dest.route) {
            navController.navigate(dest.route) {
                popUpTo(JarvisDestination.CORE.route) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        JarvisDestination.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag("nav_${dest.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding(),
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        JarvisDestination.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag("nav_rail_${dest.route}"),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = JarvisDestination.CORE.route,
                    ) {
                        composable(JarvisDestination.CORE.route) {
                            CoreScreen(
                                messages = messages,
                                mood = currentMood,
                                sendState = sendState,
                                isListening = isListening,
                                isSpeaking = isSpeaking,
                                rmsLevel = rmsLevel,
                                partialTranscript = partialTranscript,
                                voiceError = voiceError,
                                isPinConfigured = settings.isPinConfigured,
                                pendingAction = pendingSuggestion,
                                onSendMessage = viewModel::sendMessage,
                                onStartVoice = viewModel::startVoiceCapture,
                                onStopVoice = viewModel::stopVoiceCapture,
                                onStopSpeaking = viewModel.speechManager::stopSpeaking,
                                onClearVoiceError = viewModel.speechManager::clearVoiceError,
                                onRetryLast = viewModel::retryLastMessage,
                                onDismissError = viewModel::dismissChatError,
                                onOpenVision = { navigateTo(JarvisDestination.VISION) },
                                onExecuteSuggestion = viewModel::requestAction,
                                onDismissSuggestion = viewModel::dismissActionSuggestion,
                            )
                        }
                        composable(JarvisDestination.VISION.route) {
                            VisionScreen(
                                currentMood = currentMood,
                                visionState = visionState,
                                onAnalyzeBitmap = viewModel::analyzeCameraMood,
                                onSelectManualMood = viewModel::selectManualMood,
                            )
                        }
                        composable(JarvisDestination.ACTIONS.route) {
                            ActionsScreen(
                                isPinConfigured = settings.isPinConfigured,
                                auditLogs = auditLogs,
                                onTriggerAction = viewModel::requestAction,
                                onSetupPin = viewModel::openPinSetupDialog,
                            )
                        }
                        composable(JarvisDestination.SETTINGS.route) {
                            SettingsScreen(
                                settings = settings,
                                onAutoSpeakChanged = viewModel::setAutoSpeak,
                                onInjectMoodChanged = viewModel::setInjectMoodContext,
                                onSpeechRateChanged = viewModel::setSpeechRate,
                                onSpeechPitchChanged = viewModel::setSpeechPitch,
                                onDarkThemeChanged = viewModel::setDarkTheme,
                                onTestVoice = viewModel::testVoice,
                                onManagePin = viewModel::openPinSetupDialog,
                                onRemovePin = viewModel::removeSecurityPin,
                                onClearChat = viewModel::clearChatHistory,
                                onClearAudit = viewModel::clearAuditLogs,
                            )
                        }
                    }
                }
            }
        }
    }

    VerificationProtocolDialog(
        state = verificationState,
        onConfirmVerbal = viewModel::confirmVerbalStep,
        onSubmitPin = viewModel::submitVerificationPin,
        onCancel = viewModel::cancelVerification,
    )

    if (showPinSetup) {
        PinSetupDialog(
            isUpdatingExisting = settings.isPinConfigured,
            onSavePin = viewModel::saveNewPin,
            onDismiss = viewModel::dismissPinSetupDialog,
        )
    }
}
