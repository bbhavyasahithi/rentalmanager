package com.rental.app.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.rental.app.time.BusinessClock
import java.time.LocalDate

object RentReminderScheduler {
    private const val ACTION_REMINDER = "com.rental.app.action.RENT_REMINDER"

    fun sync(context: Context, records: List<ReminderBill>) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        records.forEach { bill ->
            val due = bill.dueDate
            if (bill.outstanding > 0.009) {
                schedule(context, manager, bill.id, "Rent due soon", "Rent payment of Rs ${"%.2f".format(bill.outstanding)} is due on $due.", due.minusDays(3), 100)
                schedule(context, manager, bill.id, "Rent overdue", "Rent payment of Rs ${"%.2f".format(bill.outstanding)} was due on $due.", due.plusDays(1), 200)
            } else {
                cancel(context, bill.id, 100); cancel(context, bill.id, 200)
            }
        }
    }

    private fun schedule(context: Context, manager: AlarmManager, id: String, title: String, message: String, date: LocalDate, kind: Int) {
        val triggerAt = BusinessClock.atNineAm(date).toEpochMilli()
        if (triggerAt <= System.currentTimeMillis()) {
            // Remove a previously scheduled future alarm if the bill date moved
            // into the past; otherwise an obsolete reminder could still fire.
            cancel(context, id, kind)
            return
        }
        val intent = Intent(context, RentReminderReceiver::class.java).apply {
            action = ACTION_REMINDER
            putExtra("record_id", id); putExtra("title", title); putExtra("message", message)
        }
        val pending = PendingIntent.getBroadcast(context, requestCode(id, kind), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
    }

    private fun cancel(context: Context, id: String, kind: Int) {
        val intent = Intent(context, RentReminderReceiver::class.java).apply { action = ACTION_REMINDER }
        PendingIntent.getBroadcast(context, requestCode(id, kind), intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)?.let {
            (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(it); it.cancel()
        }
    }

    private fun requestCode(id: String, kind: Int): Int = 31 * id.hashCode() + kind
}

data class ReminderBill(val id: String, val dueDate: LocalDate, val outstanding: Double)
