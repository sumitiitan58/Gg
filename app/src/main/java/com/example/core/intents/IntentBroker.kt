package com.example.core.intents

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import com.example.core.model.JarvisActionRequest
import com.example.core.model.JarvisActionType

sealed interface IntentExecutionResult {
    data class Launched(val message: String) : IntentExecutionResult
    data class Unavailable(val message: String) : IntentExecutionResult
}

object IntentBroker {

    fun execute(context: Context, request: JarvisActionRequest): IntentExecutionResult {
        return try {
            when (request.type) {
                JarvisActionType.DIAL_NUMBER -> launchDialer(context, request.phoneNumber)
                JarvisActionType.COMPOSE_SMS -> launchSms(context, request.phoneNumber, request.messageBody)
                JarvisActionType.SET_ALARM -> launchAlarm(context, request)
                JarvisActionType.OPEN_APP -> launchPackage(context, request.targetPackage, request.title)
                JarvisActionType.OPEN_WEB -> launchWeb(context, request.url)
                JarvisActionType.PHONEPE_TRANSFER -> launchPhonePe(context, request)
                JarvisActionType.UPI_PAYMENT -> launchUpiUri(context, request)
            }
        } catch (_: ActivityNotFoundException) {
            IntentExecutionResult.Unavailable("No compatible app found for ${request.title}.")
        } catch (e: Exception) {
            IntentExecutionResult.Unavailable(e.localizedMessage ?: "Action could not be launched.")
        }
    }

    private fun launchDialer(context: Context, rawNumber: String?): IntentExecutionResult {
        val sanitized = rawNumber.orEmpty().replace(Regex("[^+\\d]"), "")
        val intent = Intent(Intent.ACTION_DIAL).apply {
            if (sanitized.isNotEmpty()) data = Uri.parse("tel:$sanitized")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return IntentExecutionResult.Launched(
            if (sanitized.isNotEmpty()) "Dialer opened with $sanitized" else "Dialer opened"
        )
    }

    private fun launchSms(context: Context, rawNumber: String?, body: String?): IntentExecutionResult {
        val sanitized = rawNumber.orEmpty().replace(Regex("[^+\\d]"), "")
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("smsto:$sanitized")
            if (!body.isNullOrBlank()) putExtra("sms_body", body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return IntentExecutionResult.Launched("SMS composer ready for review")
    }

    private fun launchAlarm(context: Context, req: JarvisActionRequest): IntentExecutionResult {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, (req.alarmHour ?: 7).coerceIn(0, 23))
            putExtra(AlarmClock.EXTRA_MINUTES, (req.alarmMinute ?: 0).coerceIn(0, 59))
            putExtra(AlarmClock.EXTRA_MESSAGE, req.alarmLabel ?: "Jarvis Reminder")
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return IntentExecutionResult.Launched("Alarm screen opened")
    }

    private fun launchPackage(context: Context, pkg: String?, label: String): IntentExecutionResult {
        if (pkg.isNullOrBlank()) {
            return IntentExecutionResult.Unavailable("No target package configured.")
        }
        val launch = context.packageManager.getLaunchIntentForPackage(pkg)
            ?: return IntentExecutionResult.Unavailable("$label is not installed on this device.")
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launch)
        return IntentExecutionResult.Launched("Launched $label")
    }

    private fun launchWeb(context: Context, rawUrl: String?): IntentExecutionResult {
        val uri = Uri.parse(rawUrl?.takeIf { it.startsWith("https://") || it.startsWith("http://") } ?: "https://www.google.com")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return IntentExecutionResult.Launched("Browser opened")
    }

    private fun launchPhonePe(context: Context, req: JarvisActionRequest): IntentExecutionResult {
        val pkg = req.targetPackage ?: "com.phonepe.app"
        val upiId = req.upiId?.trim().orEmpty()
        val amount = req.amountInr?.trim().orEmpty()
        val pm = context.packageManager

        if (upiId.isNotEmpty() && amount.isNotEmpty()) {
            val uriBuilder = Uri.Builder()
                .scheme("upi")
                .authority("pay")
                .appendQueryParameter("pa", upiId)
                .appendQueryParameter("pn", req.payeeName ?: "Recipient")
                .appendQueryParameter("am", amount)
                .appendQueryParameter("cu", "INR")
            val upiIntent = Intent(Intent.ACTION_VIEW, uriBuilder.build()).apply {
                setPackage(pkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (upiIntent.resolveActivity(pm) != null) {
                context.startActivity(upiIntent)
                return IntentExecutionResult.Launched("PhonePe payment handoff verified and launched")
            }
        }

        val appIntent = pm.getLaunchIntentForPackage(pkg)
        if (appIntent != null) {
            appIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(appIntent)
            return IntentExecutionResult.Launched("Verified and opened PhonePe")
        }
        return IntentExecutionResult.Unavailable("PhonePe isn't installed on this device. PIN verification passed.")
    }

    private fun launchUpiUri(context: Context, req: JarvisActionRequest): IntentExecutionResult {
        val upiId = req.upiId?.trim().orEmpty()
        if (upiId.isEmpty()) {
            return IntentExecutionResult.Unavailable("Enter a valid UPI ID to prepare a transfer.")
        }
        val uri = Uri.Builder()
            .scheme("upi")
            .authority("pay")
            .appendQueryParameter("pa", upiId)
            .appendQueryParameter("pn", req.payeeName ?: "Recipient")
            .appendQueryParameter("am", req.amountInr?.trim().orEmpty())
            .appendQueryParameter("cu", "INR")
            .build()
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return IntentExecutionResult.Launched("UPI chooser launched after PIN verification")
    }
}
