package com.monthlybudget.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

class BudgetReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val kind = intent.getStringExtra("kind") ?: "daily"
        val prefs = context.getSharedPreferences("monthly_budget_local", Context.MODE_PRIVATE)
        val enabled = if (kind == "daily") prefs.getBoolean("daily_reminder", true) else prefs.getBoolean("monthly_reminder", true)
        if (!enabled) return
        val title = if (kind == "daily") "Daily budget reminder" else "Monthly budget check-in"
        val message = if (kind == "daily") "இன்றைய income மற்றும் expense-ஐ Monthly Budget-ல் பதிவு செய்." else "இந்த மாத வரவு செலவு மற்றும் சேமிப்பை ஒருமுறை சரிபார்."
        val notification = NotificationCompat.Builder(context, "budget_reminders")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        try { NotificationManagerCompat.from(context).notify(if (kind == "daily") 5101 else 5102, notification) } catch (_: SecurityException) { }
    }
}
