package com.rental.app.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.rental.app.time.BusinessClock
import java.time.LocalDate

internal fun shouldScheduleRentReminder(outstanding: Double): Boolean =
    outstanding.isFinite() && outstanding > 0.009

object RentReminderScheduler {
    private const val ACTION_REMINDER = "com.rental.app.action.RENT_REMINDER"
    private const val PREFS = "rent_reminder_schedule"
    private const val BILL_PREFIX = "bill."

    fun sync(context: Context, records: List<ReminderBill>) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        records.forEach { bill ->
            if (shouldScheduleRentReminder(bill.outstanding)) {
                // Keep enough information to reconstruct alarms after Android clears
                // them during a device reboot.
                prefs.edit()
                    .putString(dateKey(bill.id), bill.dueDate.toString())
                    .putString(amountKey(bill.id), bill.outstanding.toString())
                    .apply()
                scheduleBill(context, manager, bill)
            } else {
                prefs.edit().remove(dateKey(bill.id)).remove(amountKey(bill.id)).apply()
                cancel(context, bill.id, 100)
                cancel(context, bill.id, 200)
            }
        }
    }

    fun restoreAfterReboot(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val cleanup = prefs.edit()
        val bills = prefs.all.keys
            .filter { it.startsWith(BILL_PREFIX) && it.endsWith(".date") }
            .mapNotNull { key ->
                val id = key.removePrefix(BILL_PREFIX).removeSuffix(".date")
                val date = prefs.getString(key, null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                val amount = prefs.getString(amountKey(id), null)?.toDoubleOrNull()
                if (date != null && amount != null && amount.isFinite() && amount > 0.009) {
                    ReminderBill(id, date, amount)
                } else {
                    cleanup.remove(key).remove(amountKey(id))
                    null
                }
            }
        cleanup.apply()
        bills.forEach { scheduleBill(context, manager, it) }
    }

    private fun scheduleBill(context: Context, manager: AlarmManager, bill: ReminderBill) {
        val due = bill.dueDate
        schedule(context, manager, bill.id, "Rent due soon", "Rent payment of Rs ${"%.2f".format(bill.outstanding)} is due on $due.", due.minusDays(3), 100)
        schedule(context, manager, bill.id, "Rent overdue", "Rent payment of Rs ${"%.2f".format(bill.outstanding)} was due on $due.", due.plusDays(1), 200)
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
            putExtra("record_id", id)
            putExtra("title", title)
            putExtra("message", message)
            data = reminderUri(id, kind)
        }
        val pending = PendingIntent.getBroadcast(context, kind, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
    }

    private fun cancel(context: Context, id: String, kind: Int) {
        val intent = Intent(context, RentReminderReceiver::class.java).apply {
            action = ACTION_REMINDER
            data = reminderUri(id, kind)
        }
        PendingIntent.getBroadcast(context, kind, intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)?.let {
            (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(it)
            it.cancel()
        }
    }

    private fun dateKey(id: String) = "$BILL_PREFIX$id.date"
    private fun amountKey(id: String) = "$BILL_PREFIX$id.amount"
    private fun reminderUri(id: String, kind: Int): Uri =
        Uri.Builder().scheme("rentalmanager").authority("rent-reminder").appendPath(id).appendPath(kind.toString()).build()
}

data class ReminderBill(val id: String, val dueDate: LocalDate, val outstanding: Double)
