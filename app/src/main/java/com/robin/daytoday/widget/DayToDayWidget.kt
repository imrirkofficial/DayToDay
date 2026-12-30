package com.robin.daytoday.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.robin.daytoday.DayToDayApp
import com.robin.daytoday.MainActivity
import com.robin.daytoday.R
import com.robin.daytoday.WidgetSnapshot
import com.robin.daytoday.util.AppLanguage
import com.robin.daytoday.util.AppStrings
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Home-screen widget: current month balance + quick add buttons. The app keeps
 * it updated through [DayToDayWidget.updateAll]; onUpdate re-reads the database
 * so the widget is also correct after a reboot or launcher restart.
 */
class DayToDayWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val cached = latest
        if (cached != null) {
            appWidgetIds.forEach { update(context, appWidgetManager, it, cached) }
        } else {
            refresh(context)
        }
    }

    companion object {
        @Volatile
        private var latest: WidgetSnapshot? = null

        fun updateAll(context: Context, snapshot: WidgetSnapshot) {
            latest = snapshot
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, DayToDayWidget::class.java))
            ids.forEach { id -> update(context, manager, id, snapshot) }
        }

        private fun refresh(context: Context) {
            val app = context.applicationContext as? DayToDayApp ?: return
            app.container.scope.launch {
                // One-shot collection of the first emission.
                var snapshot: WidgetSnapshot? = null
                app.container.repository.observeAllExpenses().firstOrNull()?.let { all ->
                    val now = LocalDate.now()
                    val start = now.withDayOfMonth(1).toEpochDay()
                    val end = now.withDayOfMonth(1).plusMonths(1).minusDays(1).toEpochDay()
                    val inMonth = all.filter { it.dateEpochDay in start..end }
                    snapshot = WidgetSnapshot(
                        incomeMinor = inMonth.filter { it.isIncome }.sumOf { it.amountMinor },
                        expenseMinor = inMonth.filter { !it.isIncome }.sumOf { it.amountMinor },
                        symbol = app.container.settings.currencySymbol.value,
                        language = app.container.settings.language.value
                    )
                }
                snapshot?.let { updateAll(context, it) }
            }
        }

        private fun update(
            context: Context,
            manager: AppWidgetManager,
            widgetId: Int,
            snapshot: WidgetSnapshot
        ) {
            val s = AppStrings(snapshot.language)
            val views = RemoteViews(context.packageName, R.layout.widget_daytoday)
            views.setTextViewText(R.id.widget_label, s.tr("Balance"))
            views.setTextViewText(R.id.widget_balance, s.moneySigned(snapshot.netMinor, snapshot.symbol))
            views.setTextViewText(R.id.widget_income, s.incomePlus(s.money(snapshot.incomeMinor, snapshot.symbol)))
            views.setTextViewText(R.id.widget_expense, s.expenseAmount(s.money(snapshot.expenseMinor, snapshot.symbol)))
            views.setTextViewText(R.id.widget_add_expense, "+ " + s.tr("Expense"))
            views.setTextViewText(R.id.widget_add_income, "+ " + s.tr("Income"))

            views.setOnClickPendingIntent(R.id.widget_balance, openIntent(context, 1, null))
            views.setOnClickPendingIntent(R.id.widget_title, openIntent(context, 2, null))
            views.setOnClickPendingIntent(R.id.widget_add_expense, openIntent(context, 3, "expense"))
            views.setOnClickPendingIntent(R.id.widget_add_income, openIntent(context, 4, "income"))
            manager.updateAppWidget(widgetId, views)
        }

        private fun openIntent(context: Context, requestCode: Int, quickAdd: String?): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                action = if (quickAdd != null) "com.robin.daytoday.QUICK_ADD" else Intent.ACTION_MAIN
                addCategory(Intent.CATEGORY_LAUNCHER)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                if (quickAdd != null) putExtra("quick_add", quickAdd)
            }
            return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
