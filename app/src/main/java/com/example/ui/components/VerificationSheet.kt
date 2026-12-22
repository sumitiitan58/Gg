package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.core.model.VerificationState

@Composable
fun VerificationProtocolDialog(
    state: VerificationState,
    onConfirmVerbal: () -> Unit,
    onSubmitPin: (String) -> Unit,
    onCancel: () -> Unit,
) {
    if (state is VerificationState.Idle) return

    Dialog(onDismissRequest = onCancel) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("verification_protocol_dialog"),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.tertiaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (state is VerificationState.Step1VerbalConfirm) {
                            Icons.Filled.Shield
                        } else {
                            Icons.Filled.Lock
                        },
                        contentDescription = stringResource(R.string.verify_title),
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(26.dp),
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.verify_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = if (state is VerificationState.Step1VerbalConfirm) {
                        stringResource(R.string.verify_step_1_label)
                    } else {
                        stringResource(R.string.verify_step_2_label)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.tertiary,
                )

                Spacer(modifier = Modifier.height(16.dp))

                AnimatedContent(targetState = state, label = "verify_step_transition") { current ->
                    when (current) {
                        is VerificationState.Step1VerbalConfirm -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            text = current.request.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = current.request.summary,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        current.request.amountInr?.let { amt ->
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = "Amount: ₹$amt",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.tertiary,
                                            )
                                        }
                                        current.request.upiId?.takeIf { it.isNotBlank() }?.let { upi ->
                                            Text(
                                                text = "UPI ID: $upi",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Text(
                                    text = "Please verify the recipient and amount before proceeding to PIN verification.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )

                                Spacer(modifier = Modifier.height(20.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = onCancel,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("verify_cancel_button"),
                                    ) {
                                        Text(stringResource(R.string.verify_cancel))
                                    }
                                    Button(
                                        onClick = onConfirmVerbal,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.tertiary,
                                            contentColor = MaterialTheme.colorScheme.onTertiary,
                                        ),
                                        modifier = Modifier
                                            .weight(1.25f)
                                            .height(48.dp)
                                            .testTag("verify_confirm_step1_button"),
                                    ) {
                                        Text(stringResource(R.string.verify_confirm_proceed))
                                    }
                                }
                            }
                        }

                        is VerificationState.Step2PinEntry -> {
                            var pinInput by remember(current.request.id, current.attemptsUsed) {
                                mutableStateOf("")
                            }
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                PinDotsRow(filledCount = pinInput.length)

                                if (!current.errorMessage.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = current.errorMessage,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.error,
                                        textAlign = TextAlign.Center,
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                NumericPinPad(
                                    onDigit = { digit ->
                                        if (pinInput.length < 4) {
                                            val updated = pinInput + digit
                                            pinInput = updated
                                            if (updated.length == 4) {
                                                onSubmitPin(updated)
                                            }
                                        }
                                    },
                                    onBackspace = {
                                        if (pinInput.isNotEmpty()) {
                                            pinInput = pinInput.dropLast(1)
                                        }
                                    },
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    TextButton(
                                        onClick = onCancel,
                                        modifier = Modifier.testTag("verify_pin_cancel_button"),
                                    ) {
                                        Text(stringResource(R.string.verify_cancel))
                                    }
                                    Button(
                                        onClick = { onSubmitPin(pinInput) },
                                        enabled = pinInput.length == 4,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("verify_pin_submit_button"),
                                    ) {
                                        Text(stringResource(R.string.verify_execute))
                                    }
                                }
                            }
                        }

                        VerificationState.Idle -> Unit
                    }
                }
            }
        }
    }
}

@Composable
fun PinSetupDialog(
    isUpdatingExisting: Boolean,
    onSavePin: (String) -> Boolean,
    onDismiss: () -> Unit,
) {
    var firstPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var confirming by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pin_setup_dialog"),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = if (confirming) Icons.Filled.CheckCircle else Icons.Filled.Security,
                    contentDescription = "Setup security PIN",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = when {
                        confirming -> "Confirm Your PIN"
                        isUpdatingExisting -> "Update Security PIN"
                        else -> "Create 4-Digit PIN"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Stored locally as a salted SHA-256 hash to gate protected actions.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(16.dp))

                PinDotsRow(filledCount = if (confirming) confirmPin.length else firstPin.length)

                errorText?.let { err ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                NumericPinPad(
                    onDigit = { digit ->
                        errorText = null
                        if (!confirming) {
                            if (firstPin.length < 4) {
                                firstPin += digit
                                if (firstPin.length == 4) {
                                    confirming = true
                                }
                            }
                        } else {
                            if (confirmPin.length < 4) {
                                confirmPin += digit
                                if (confirmPin.length == 4) {
                                    if (confirmPin == firstPin) {
                                        onSavePin(confirmPin)
                                    } else {
                                        errorText = "PINs didn't match. Please try again."
                                        firstPin = ""
                                        confirmPin = ""
                                        confirming = false
                                    }
                                }
                            }
                        }
                    },
                    onBackspace = {
                        errorText = null
                        if (!confirming) {
                            if (firstPin.isNotEmpty()) firstPin = firstPin.dropLast(1)
                        } else {
                            if (confirmPin.isNotEmpty()) confirmPin = confirmPin.dropLast(1)
                        }
                    },
                )

                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("pin_setup_cancel_button"),
                ) {
                    Text(stringResource(R.string.verify_cancel))
                }
            }
        }
    }
}

@Composable
private fun PinDotsRow(filledCount: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(4) { idx ->
            val filled = idx < filledCount
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(
                        if (filled) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                    .border(
                        width = 1.5.dp,
                        color = if (filled) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline,
                        shape = CircleShape,
                    ),
            )
        }
    }
}

@Composable
private fun NumericPinPad(
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("", "0", "<"),
    )
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                row.forEach { key ->
                    when (key) {
                        "" -> Spacer(modifier = Modifier.size(56.dp))
                        "<" -> Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onBackspace)
                                .testTag("pin_key_backspace"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Backspace,
                                contentDescription = "Delete digit",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        else -> Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable { onDigit(key) }
                                .testTag("pin_key_$key"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = key,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}
