package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R

class MoneyFlowWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        when (intent.action) {
            ACTION_TOGGLE_PRIVACY -> {
                val current = prefs.getBoolean(KEY_HIDE_AMOUNTS, false)
                prefs.edit().putBoolean(KEY_HIDE_AMOUNTS, !current).apply()
                refreshAllWidgets(context)
            }
            ACTION_CYCLE_MODE -> {
                val currentMode = prefs.getInt(KEY_DISPLAY_MODE, 0)
                val nextMode = (currentMode + 1) % 5
                prefs.edit().putInt(KEY_DISPLAY_MODE, nextMode).apply()
                refreshAllWidgets(context)
            }
        }
    }

    companion object {
        private const val PREFS_NAME = "moneyflow_widget_prefs"
        private const val KEY_HIDE_AMOUNTS = "hide_amounts"
        private const val KEY_DISPLAY_MODE = "display_mode"
        private const val KEY_TOTAL_BALANCE = "total_balance"
        private const val KEY_MONTHLY_SPENDING = "monthly_spending"
        private const val KEY_MONTHLY_INCOME = "monthly_income"
        private const val KEY_BUDGET_PROGRESS = "budget_progress"
        private const val KEY_UPCOMING_BILLS = "upcoming_bills"

        const val ACTION_TOGGLE_PRIVACY = "com.example.widget.ACTION_TOGGLE_PRIVACY"
        const val ACTION_CYCLE_MODE = "com.example.widget.ACTION_CYCLE_MODE"

        fun syncWidgetSnapshot(
            context: Context,
            totalBalanceFormatted: String,
            monthlySpendingFormatted: String,
            monthlyIncomeFormatted: String,
            budgetProgressSummary: String,
            upcomingBillsSummary: String,
            hideBalancePref: Boolean
        ) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putString(KEY_TOTAL_BALANCE, totalBalanceFormatted)
                .putString(KEY_MONTHLY_SPENDING, monthlySpendingFormatted)
                .putString(KEY_MONTHLY_INCOME, monthlyIncomeFormatted)
                .putString(KEY_BUDGET_PROGRESS, budgetProgressSummary)
                .putString(KEY_UPCOMING_BILLS, upcomingBillsSummary)
                .putBoolean(KEY_HIDE_AMOUNTS, hideBalancePref)
                .apply()
            refreshAllWidgets(context)
        }

        fun refreshAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, MoneyFlowWidgetProvider::class.java))
            for (id in ids) {
                updateAppWidget(context, manager, id)
            }
        }

        private fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val hideAmounts = prefs.getBoolean(KEY_HIDE_AMOUNTS, false)
            val mode = prefs.getInt(KEY_DISPLAY_MODE, 0)

            val (title, rawValue, subtitle) = when (mode) {
                0 -> Triple(
                    "Total Balance",
                    prefs.getString(KEY_TOTAL_BALANCE, "$ 0.00") ?: "$ 0.00",
                    "Tap Switch View for spending, income, budgets & bills"
                )
                1 -> Triple(
                    "Monthly Spending",
                    prefs.getString(KEY_MONTHLY_SPENDING, "$ 0.00") ?: "$ 0.00",
                    "Current month verified expenses"
                )
                2 -> Triple(
                    "Monthly Income",
                    prefs.getString(KEY_MONTHLY_INCOME, "$ 0.00") ?: "$ 0.00",
                    "Current month verified income"
                )
                3 -> Triple(
                    "Budget Progress",
                    prefs.getString(KEY_BUDGET_PROGRESS, "No active budgets") ?: "No active budgets",
                    "Active budget utilization"
                )
                else -> Triple(
                    "Upcoming Bills",
                    prefs.getString(KEY_UPCOMING_BILLS, "No upcoming bills") ?: "No upcoming bills",
                    "Scheduled bill reminders"
                )
            }

            val displayedValue = if (hideAmounts) "••••••" else rawValue
            val views = RemoteViews(context.packageName, R.layout.widget_moneyflow)
            views.setTextViewText(R.id.widget_title, title)
            views.setTextViewText(R.id.widget_primary_value, displayedValue)
            views.setTextViewText(R.id.widget_subtitle, subtitle)
            views.setTextViewText(R.id.widget_privacy_btn, if (hideAmounts) "Show" else "Hide")

            val openIntent = Intent(context, MainActivity::class.java)
            val openPending = PendingIntent.getActivity(
                context,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPending)

            val privacyIntent = Intent(context, MoneyFlowWidgetProvider::class.java).apply {
                action = ACTION_TOGGLE_PRIVACY
            }
            val privacyPending = PendingIntent.getBroadcast(
                context,
                1,
                privacyIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_privacy_btn, privacyPending)

            val modeIntent = Intent(context, MoneyFlowWidgetProvider::class.java).apply {
                action = ACTION_CYCLE_MODE
            }
            val modePending = PendingIntent.getBroadcast(
                context,
                2,
                modeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_mode_btn, modePending)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
