package com.fini.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.fini.domain.model.BudgetStatus
import com.fini.domain.model.LendRecord
import com.fini.domain.model.Transaction

object FiniNotificationManager {

    const val CHANNEL_PROCESSING    = "fini_processing"
    const val CHANNEL_CLARIFICATION = "fini_clarification"
    const val CHANNEL_BUDGET        = "fini_budget"
    const val CHANNEL_LEND          = "fini_lend"
    const val NOTIF_ID_CLARIFICATION = 1001
    const val NOTIF_ID_BUDGET        = 1002
    const val NOTIF_ID_LEND          = 1003
    const val NOTIF_ID_LARGE_IMPORT  = 1004

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)

        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_PROCESSING,
                "Background Processing",
                NotificationManager.IMPORTANCE_LOW,
            ).apply { description = "Silent background SMS processing notifications" }
        )
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_CLARIFICATION,
                "Transaction Review",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Alerts when transactions need your category confirmation"
                enableVibration(true)
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_BUDGET,
                "Budget Alerts",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Alerts when spending approaches or exceeds budget limits"
                enableVibration(false)
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_LEND,
                "Lend Reminders",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Alerts for lends that are past due"
                enableVibration(false)
            }
        )
    }

    fun notifyClarificationNeeded(context: Context, transactions: List<Transaction>) {
        if (transactions.isEmpty()) return

        val intent = Intent(context, ClarificationActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val body = if (transactions.size == 1) {
            val t = transactions.first()
            "₹${String.format("%.0f", t.amount)} from ${t.merchant} needs category"
        } else {
            "${transactions.size} transactions need your category confirmation"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_CLARIFICATION)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Review Transactions")
            .setContentText(body)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID_CLARIFICATION, notification)
    }

    fun notifyBudgetAlerts(context: Context, statuses: List<BudgetStatus>) {
        val overBudget = statuses.filter { it.budget.isOverBudget }
        val nearLimit  = statuses.filter { !it.budget.isOverBudget && it.budget.percentUsed > 0.8 }
        if (overBudget.isEmpty() && nearLimit.isEmpty()) return

        val lines = buildList {
            overBudget.forEach { s ->
                add("${s.category.icon} ${s.category.name}: OVER budget (${(s.budget.percentUsed * 100).toInt()}%)")
            }
            nearLimit.take(3).forEach { s ->
                add("${s.category.icon} ${s.category.name}: ${(s.budget.percentUsed * 100).toInt()}% used")
            }
        }
        val title = if (overBudget.isNotEmpty())
            "${overBudget.size} budget${if (overBudget.size > 1) "s" else ""} exceeded"
        else
            "${nearLimit.size} budget${if (nearLimit.size > 1) "s" else ""} near limit"

        val notification = NotificationCompat.Builder(context, CHANNEL_BUDGET)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(lines.firstOrNull() ?: "")
            .setStyle(NotificationCompat.InboxStyle().also { style ->
                lines.forEach { style.addLine(it) }
            })
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID_BUDGET, notification)
    }

    fun notifyLendDue(context: Context, records: List<LendRecord>) {
        if (records.isEmpty()) return

        val title = if (records.size == 1)
            "${records.first().friendName} owes you ₹${(records.first().amount - records.first().repaidAmount).toLong()}"
        else
            "${records.size} lends are past due"

        val lines = records.map { r ->
            "• ${r.friendName}: ₹${(r.amount - r.repaidAmount).toLong()}"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_LEND)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(lines.firstOrNull() ?: "")
            .setStyle(NotificationCompat.BigTextStyle().bigText(lines.joinToString("\n")))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID_LEND, notification)
    }

    fun notifyLargeImport(context: Context, smsCount: Int) {
        val notification = NotificationCompat.Builder(context, CHANNEL_PROCESSING)
            .setSmallIcon(android.R.drawable.ic_popup_sync)
            .setContentTitle("Large SMS import")
            .setContentText("Processed $smsCount messages — check History for new transactions")
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID_LARGE_IMPORT, notification)
    }
}
