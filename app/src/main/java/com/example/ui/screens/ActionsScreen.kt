package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.core.model.JarvisActionRequest
import com.example.core.model.JarvisActionType
import com.example.core.model.RiskTier
import com.example.data.local.IntentAuditEntity
import com.example.ui.theme.EmeraldSuccess
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Composable
fun ActionsScreen(
    isPinConfigured: Boolean,
    auditLogs: List<IntentAuditEntity>,
    onTriggerAction: (JarvisActionRequest) -> Unit,
    onSetupPin: () -> Unit,
) {
    var showPhonePeDialog by remember { mutableStateOf(false) }
    var showDialDialog by remember { mutableStateOf(false) }
    var showSmsDialog by remember { mutableStateOf(false) }
    var showAlarmDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.actions_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(R.string.actions_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (!isPinConfigured) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        ),
                        shape = RoundedCornerShape(18.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = stringResource(R.string.actions_pin_required_banner),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = onSetupPin,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.tertiary,
                                    contentColor = MaterialTheme.colorScheme.onTertiary,
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("actions_set_pin_button"),
                            ) {
                                Text(stringResource(R.string.actions_set_pin_now))
                            }
                        }
                    }
                }
            }

            // Tier 2 Protected Actions Section
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.actions_tier_protected),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }

            item {
                ActionCard(
                    title = "PhonePe / UPI Transfer",
                    subtitle = "Mandatory verbal confirmation + 4-digit PIN before opening payment app",
                    icon = Icons.Filled.AccountBalanceWallet,
                    accent = MaterialTheme.colorScheme.tertiary,
                    badge = "PIN",
                    testTag = "action_card_phonepe",
                    onClick = { showPhonePeDialog = true },
                )
            }

            item {
                ActionCard(
                    title = "Protected App: Google Pay",
                    subtitle = "Launch financial app behind Jarvis 2-step verification gate",
                    icon = Icons.Filled.Lock,
                    accent = MaterialTheme.colorScheme.tertiary,
                    badge = "PIN",
                    testTag = "action_card_gpay",
                    onClick = {
                        onTriggerAction(
                            JarvisActionRequest(
                                id = UUID.randomUUID().toString(),
                                type = JarvisActionType.OPEN_APP,
                                title = "Google Pay",
                                summary = "Open Google Pay after verifying identity with your Jarvis PIN.",
                                riskTier = RiskTier.PROTECTED,
                                targetPackage = "com.google.android.apps.nbu.paisa.user",
                            )
                        )
                    },
                )
            }

            // Tier 1 Standard System Intents
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.actions_tier_standard),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CompactActionTile(
                        title = "Dialer",
                        icon = Icons.Filled.Call,
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("action_tile_dialer"),
                        onClick = { showDialDialog = true },
                    )
                    CompactActionTile(
                        title = "SMS Draft",
                        icon = Icons.Filled.Message,
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("action_tile_sms"),
                        onClick = { showSmsDialog = true },
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CompactActionTile(
                        title = "Set Alarm",
                        icon = Icons.Filled.Alarm,
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("action_tile_alarm"),
                        onClick = { showAlarmDialog = true },
                    )
                    CompactActionTile(
                        title = "YouTube",
                        icon = Icons.Filled.Apps,
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("action_tile_youtube"),
                        onClick = {
                            onTriggerAction(
                                JarvisActionRequest(
                                    id = UUID.randomUUID().toString(),
                                    type = JarvisActionType.OPEN_APP,
                                    title = "YouTube",
                                    summary = "Launch YouTube app.",
                                    riskTier = RiskTier.STANDARD,
                                    targetPackage = "com.google.android.youtube",
                                )
                            )
                        },
                    )
                }
            }

            // Audit Log Section
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.actions_audit_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            if (auditLogs.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.actions_audit_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp),
                        )
                    }
                }
            } else {
                items(auditLogs, key = { it.id }) { entry ->
                    AuditLogRow(entry = entry)
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    if (showPhonePeDialog) {
        PhonePeActionDialog(
            onDismiss = { showPhonePeDialog = false },
            onProceed = { payee, upi, amount ->
                showPhonePeDialog = false
                onTriggerAction(
                    JarvisActionRequest(
                        id = UUID.randomUUID().toString(),
                        type = JarvisActionType.PHONEPE_TRANSFER,
                        title = "PhonePe Transfer",
                        summary = "Hand off transfer to ${payee.ifBlank { "recipient" }} via PhonePe.",
                        riskTier = RiskTier.PROTECTED,
                        targetPackage = "com.phonepe.app",
                        payeeName = payee.ifBlank { "Recipient" },
                        upiId = upi.trim(),
                        amountInr = amount.trim(),
                    )
                )
            },
        )
    }

    if (showDialDialog) {
        SimpleInputActionDialog(
            title = "Open Phone Dialer",
            label = "Phone number (optional)",
            placeholder = "+91 9876543210",
            keyboardType = KeyboardType.Phone,
            onDismiss = { showDialDialog = false },
            onConfirm = { number ->
                showDialDialog = false
                onTriggerAction(
                    JarvisActionRequest(
                        id = UUID.randomUUID().toString(),
                        type = JarvisActionType.DIAL_NUMBER,
                        title = if (number.isBlank()) "Open Dialer" else "Dial $number",
                        summary = "Launch dialer preview safely.",
                        riskTier = RiskTier.STANDARD,
                        phoneNumber = number,
                    )
                )
            },
        )
    }

    if (showSmsDialog) {
        SmsDraftDialog(
            onDismiss = { showSmsDialog = false },
            onConfirm = { number, body ->
                showSmsDialog = false
                onTriggerAction(
                    JarvisActionRequest(
                        id = UUID.randomUUID().toString(),
                        type = JarvisActionType.COMPOSE_SMS,
                        title = "Compose SMS",
                        summary = "Draft SMS ready for review.",
                        riskTier = RiskTier.STANDARD,
                        phoneNumber = number,
                        messageBody = body,
                    )
                )
            },
        )
    }

    if (showAlarmDialog) {
        AlarmActionDialog(
            onDismiss = { showAlarmDialog = false },
            onConfirm = { hour, min, label ->
                showAlarmDialog = false
                onTriggerAction(
                    JarvisActionRequest(
                        id = UUID.randomUUID().toString(),
                        type = JarvisActionType.SET_ALARM,
                        title = "Alarm %02d:%02d".format(hour, min),
                        summary = label.ifBlank { "Jarvis Reminder" },
                        riskTier = RiskTier.STANDARD,
                        alarmHour = hour,
                        alarmMinute = min,
                        alarmLabel = label.ifBlank { "Jarvis Reminder" },
                    )
                )
            },
        )
    }
}

@Composable
private fun ActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    badge: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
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
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = accent.copy(alpha = 0.2f),
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun CompactActionTile(
    title: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
            .height(84.dp)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun AuditLogRow(entry: IntentAuditEntity) {
    val formatter = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }
    val statusColor = when (entry.status) {
        "EXECUTED" -> EmeraldSuccess
        "DENIED" -> MaterialTheme.colorScheme.error
        "CANCELLED" -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (entry.status == "EXECUTED") Icons.Filled.CheckCircle else Icons.Filled.Warning,
                contentDescription = entry.status,
                tint = statusColor,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${entry.riskTier} · ${formatter.format(Date(entry.timestamp))}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = entry.status,
                style = MaterialTheme.typography.labelSmall,
                color = statusColor,
            )
        }
    }
}

@Composable
private fun PhonePeActionDialog(
    onDismiss: () -> Unit,
    onProceed: (payee: String, upi: String, amount: String) -> Unit,
) {
    var payee by remember { mutableStateOf("") }
    var upiId by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("250") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Prepare PhonePe Transfer",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "This triggers Jarvis's mandatory verbal confirmation and 4-digit PIN gate.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = payee,
                    onValueChange = { payee = it },
                    label = { Text("Recipient name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = upiId,
                    onValueChange = { upiId = it },
                    label = { Text("UPI ID (optional)") },
                    placeholder = { Text("name@ybl") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Amount (₹ INR)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) { Text("Cancel") }
                    Button(
                        onClick = { onProceed(payee, upiId, amount.ifBlank { "0" }) },
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                            .testTag("phonepe_dialog_proceed"),
                    ) { Text("Continue") }
                }
            }
        }
    }
}

@Composable
private fun SimpleInputActionDialog(
    title: String,
    label: String,
    placeholder: String,
    keyboardType: KeyboardType,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var value by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text(label) },
                    placeholder = { Text(placeholder) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = { onConfirm(value) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) { Text("Launch") }
                }
            }
        }
    }
}

@Composable
private fun SmsDraftDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    var number by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Draft SMS", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = number,
                    onValueChange = { number = it },
                    label = { Text("Recipient number") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Message draft") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = { onConfirm(number, body) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) { Text("Open SMS") }
                }
            }
        }
    }
}

@Composable
private fun AlarmActionDialog(
    onDismiss: () -> Unit,
    onConfirm: (Int, Int, String) -> Unit,
) {
    var hourText by remember { mutableStateOf("07") }
    var minText by remember { mutableStateOf("30") }
    var label by remember { mutableStateOf("Jarvis Reminder") }
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Set Device Alarm", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = hourText,
                        onValueChange = { hourText = it.filter(Char::isDigit).take(2) },
                        label = { Text("Hour (0–23)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = minText,
                        onValueChange = { minText = it.filter(Char::isDigit).take(2) },
                        label = { Text("Minute") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = {
                            val h = (hourText.toIntOrNull() ?: 7).coerceIn(0, 23)
                            val m = (minText.toIntOrNull() ?: 0).coerceIn(0, 59)
                            onConfirm(h, m, label)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) { Text("Set Alarm") }
                }
            }
        }
    }
}
