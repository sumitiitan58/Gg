package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.local.AssistantSettings

@Composable
fun SettingsScreen(
    settings: AssistantSettings,
    onAutoSpeakChanged: (Boolean) -> Unit,
    onInjectMoodChanged: (Boolean) -> Unit,
    onSpeechRateChanged: (Float) -> Unit,
    onSpeechPitchChanged: (Float) -> Unit,
    onDarkThemeChanged: (Boolean) -> Unit,
    onTestVoice: () -> Unit,
    onManagePin: () -> Unit,
    onRemovePin: () -> Unit,
    onClearChat: () -> Unit,
    onClearAudit: () -> Unit,
) {
    var showBlueprint by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )

            // Voice & Audio Card
            SectionHeader(stringResource(R.string.settings_voice_section))
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ToggleRow(
                        title = stringResource(R.string.settings_auto_speak),
                        subtitle = stringResource(R.string.settings_auto_speak_desc),
                        checked = settings.autoSpeak,
                        onCheckedChange = onAutoSpeakChanged,
                        testTag = "settings_auto_speak_switch",
                    )
                    ToggleRow(
                        title = stringResource(R.string.settings_mood_context),
                        subtitle = stringResource(R.string.settings_mood_context_desc),
                        checked = settings.injectMoodContext,
                        onCheckedChange = onInjectMoodChanged,
                        testTag = "settings_mood_context_switch",
                    )
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.settings_speech_rate),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "%.2fx".format(settings.speechRate),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Slider(
                            value = settings.speechRate,
                            onValueChange = onSpeechRateChanged,
                            valueRange = 0.6f..1.6f,
                        )
                    }
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.settings_speech_pitch),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "%.2f".format(settings.speechPitch),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Slider(
                            value = settings.speechPitch,
                            onValueChange = onSpeechPitchChanged,
                            valueRange = 0.7f..1.4f,
                        )
                    }
                    OutlinedButton(
                        onClick = onTestVoice,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_test_voice_button"),
                    ) {
                        Icon(Icons.Filled.RecordVoiceOver, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.settings_test_voice))
                    }
                }
            }

            // Security & Theme Card
            SectionHeader(stringResource(R.string.settings_security_section))
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = if (settings.isPinConfigured) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.tertiary
                            },
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_manage_pin),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (settings.isPinConfigured) {
                                    "Armed · Salted SHA-256 hash stored locally"
                                } else {
                                    "Not configured yet"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Button(
                            onClick = onManagePin,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("settings_manage_pin_button"),
                        ) {
                            Text(if (settings.isPinConfigured) "Change" else "Set PIN")
                        }
                    }

                    if (settings.isPinConfigured) {
                        TextButton(
                            onClick = onRemovePin,
                            modifier = Modifier.testTag("settings_remove_pin_button"),
                        ) {
                            Text("Clear saved PIN", color = MaterialTheme.colorScheme.error)
                        }
                    }

                    ToggleRow(
                        title = stringResource(R.string.settings_theme_dark),
                        subtitle = "Obsidian-cyan luminous palette",
                        checked = settings.darkTheme,
                        onCheckedChange = onDarkThemeChanged,
                        testTag = "settings_dark_theme_switch",
                    )
                }
            }

            // Local Memory & Blueprint Card
            SectionHeader(stringResource(R.string.settings_data_section))
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onClearChat,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_clear_chat_button"),
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.settings_clear_chat))
                        }
                        OutlinedButton(
                            onClick = onClearAudit,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_clear_audit_button"),
                        ) {
                            Text(stringResource(R.string.settings_clear_audit))
                        }
                    }
                }
            }

            // Technical Blueprint Sheet Entry
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                        RoundedCornerShape(20.dp),
                    )
                    .clickable { showBlueprint = true }
                    .testTag("settings_blueprint_card"),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Architecture,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_blueprint),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.settings_blueprint_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = "View",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showBlueprint) {
        ArchitectureBlueprintDialog(onDismiss = { showBlueprint = false })
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp),
    )
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun ArchitectureBlueprintDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("blueprint_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Jarvis Architecture Blueprint",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                BlueprintBlock(
                    title = "1. Package Structure",
                    body = "core/ai/ — AppCheckHelper + JarvisAiRepository (Firebase AI Logic + failover)\n" +
                        "core/voice/ — JarvisSpeechManager (offline-preferring STT + TTS)\n" +
                        "core/intents/ — IntentBroker (Tier 1 implicit + Tier 2 UPI/PhonePe)\n" +
                        "data/local/ — Room chat_messages & intent_audit_logs + salted PIN prefs\n" +
                        "ui/screens/ — CoreScreen, VisionScreen (CameraX), ActionsScreen, SettingsScreen",
                )
                BlueprintBlock(
                    title = "2. Vision & Mood Layer",
                    body = "Uses CameraX Preview + on-demand ImageCapture (no broad storage permissions). " +
                        "Frames are scaled in-memory to ≤640px and analyzed via structured JSON schema to extract mood, confidence, expression cue, and empathetic note.",
                )
                BlueprintBlock(
                    title = "3. AI Engine & Offline Strategy",
                    body = "Chat history and intent audit logs persist offline in Room SQLite. " +
                        "Conversational and vision inference use Gemini via Firebase AI Logic with App Check attestation (gemini-4-hydrogen primary + gemini-3.5-flash-lite failover). " +
                        "SpeechRecognizer sets EXTRA_PREFER_OFFLINE for on-device dictation when available.",
                )
                BlueprintBlock(
                    title = "4. Security Protocol (Tier 2 Intents)",
                    body = "Financial or sensitive intents (e.g. PhonePe / UPI transfers, banking apps) require: " +
                        "(1) Explicit verbal summary confirmation, " +
                        "(2) 4-digit PIN verified against an iteratively hashed salted SHA-256 digest (3-attempt lockout), and " +
                        "(3) Local Room audit logging (never stores the PIN).",
                )
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Text("Close")
                }
            }
        }
    }
}

@Composable
private fun BlueprintBlock(title: String, body: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
