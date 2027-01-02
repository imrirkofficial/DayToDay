package com.robin.daytoday.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import com.robin.daytoday.DayToDayApp
import kotlinx.coroutines.launch

/**
 * Turns bank / mobile-banking transaction SMS alerts into ledger entries when
 * the user has explicitly enabled SMS auto entry (off by default). Nothing is
 * sent anywhere: parsing and storage happen entirely on the device.
 */
class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val app = context.applicationContext as? DayToDayApp ?: return
        val container = app.container
        if (!container.settings.smsAutoEntryEnabled.value) return

        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        val sender = parts.firstOrNull()?.originatingAddress.orEmpty()
        val body = parts.joinToString(separator = "") { it.messageBody.orEmpty() }
        if (body.isBlank()) return

        val pending = goAsync()
        container.scope.launch {
            try {
                if (container.repository.addSmsTransaction(sender, body)) {
                    Log.i("SmsReceiver", "SMS transaction added")
                }
            } catch (t: Throwable) {
                Log.e("SmsReceiver", "SMS parse failed", t)
            } finally {
                pending.finish()
            }
        }
    }
}
