package com.robin.daytoday.util

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.robin.daytoday.DayToDayApp
import com.robin.daytoday.MainActivity
import com.robin.daytoday.R
import com.robin.daytoday.data.RecurringExpense
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.min

/**
 * Schedules one inexact (doze-safe) alarm per recurring template on its due day
 * at 09:00 local time. No exact-alarm permission is required.
 */
object ReminderScheduler {

    const val CHANNEL_ID = "recurring_reminders"
    private const val ACTION_REMIND = "com.robin.daytoday.action.RECURRING_REMINDER"
    private const val EXTRA_ID = "recurring_id"
    private const val REMIND_HOUR = 9

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.reminder_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = context.getString(R.string.reminder_channel_description)
                }
            )
        }
    }

    /** Re-schedules every template. Call on app start, boot and after edits. */
    fun scheduleAll(context: Context) {
        val app = context.applicationContext as? DayToDayApp ?: return
        app.container.scope.launch {
            app.container.repository.allRecurringOnce().forEach { schedule(context, it) }
        }
    }

    fun schedule(context: Context, item: RecurringExpense) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = pendingIntent(context, item.id)
        if (!item.enabled || !item.reminderEnabled) {
            manager.cancel(pending)
            pending.cancel()
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.cancel(2000 + (item.id % 100000).toInt())
            return
        }
        val triggerAt = nextTriggerMillis(item.dayOfMonth)
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
    }

    fun cancel(context: Context, id: Long) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = pendingIntent(context, id)
        manager.cancel(pending)
        pending.cancel()
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(2000 + (id % 100000).toInt())
    }

    fun nextTriggerMillis(
        dayOfMonth: Int,
        now: ZonedDateTime = ZonedDateTime.now()
    ): Long {
        val zone = ZoneId.systemDefault()
        val today = now.toLocalDate()
        var date = today.withDayOfMonth(min(dayOfMonth, today.lengthOfMonth()))
        var candidate = date.atTime(REMIND_HOUR, 0).atZone(zone)
        if (!candidate.isAfter(now)) {
            date = today.plusMonths(1)
            date = date.withDayOfMonth(min(dayOfMonth, date.lengthOfMonth()))
            candidate = date.atTime(REMIND_HOUR, 0).atZone(zone)
        }
        return candidate.toInstant().toEpochMilli()
    }

    private fun pendingIntent(context: Context, id: Long): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_REMIND
            putExtra(EXTRA_ID, id)
        }
        return PendingIntent.getBroadcast(
            context,
            (id % Int.MAX_VALUE).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    internal fun notifyDue(context: Context, item: RecurringExpense, categoryName: String?) {
        val app = context.applicationContext as DayToDayApp
        val s = AppStrings(app.container.settings.language.value)
        val symbol = app.container.settings.currencySymbol.value
        val amount = s.money(item.amountMinor, symbol)
        val label = item.note.ifBlank { categoryName ?: s.tr("Recurring") }
        val title = if (item.isIncome) s.tr("Recurring income due today")
        else s.tr("Recurring expense due today")
        val body = s.reminderBody(item.isIncome, label, amount)

        val open = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            1000 + (item.id % 100000).toInt(),
            open,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(2000 + (item.id % 100000).toInt(), notification)
    }
}

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra("recurring_id", 0L)
        if (id <= 0L) return
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? DayToDayApp ?: return@launch
                val repo = app.container.repository
                val item = repo.recurringById(id)
                if (item != null && item.enabled && item.reminderEnabled) {
                    // Schedule the next month first, then notify for today.
                    ReminderScheduler.schedule(context, item)
                    val categoryName = repo.categoriesOnce().firstOrNull { it.id == item.categoryId }?.name
                    ReminderScheduler.notifyDue(context, item, categoryName)
                }
            } finally {
                pending.finish()
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            ReminderScheduler.scheduleAll(context)
        }
    }
}
