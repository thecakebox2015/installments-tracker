package com.abdulhamid.installments.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.abdulhamid.installments.data.Store
import com.abdulhamid.installments.notify.ReminderReceiver
import java.time.ZoneId

object Reminders {

    fun rescheduleAll(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val prefs = ctx.getSharedPreferences("reminders", Context.MODE_PRIVATE)
        val old = prefs.getStringSet("codes", emptySet()) ?: emptySet()
        val now = System.currentTimeMillis()
        val codes = mutableSetOf<String>()
        val globalLead = Store.leadDays(ctx)
        val dayOf = Store.dayOfOn(ctx)
        val hour = Store.hour(ctx)
        val minute = Store.minute(ctx)

        for (plan in Store.load(ctx)) {
            plan.installments.forEachIndexed { idx, inst ->
                if (!inst.isPaid) {
                    val lead = if (plan.leadDays > 0) plan.leadDays else globalLead
                    if (lead > 0) {
                        val at = inst.dueDate.minusDays(lead.toLong()).atTime(hour, minute)
                        val ms = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                        if (ms > now) {
                            val code = code(plan.id, idx, 0)
                            schedule(ctx, am, code, ms, plan.id, plan.name, inst.remaining, "lead", lead)
                            codes.add(code.toString())
                        }
                    }
                    if (dayOf) {
                        val at = inst.dueDate.atTime(hour, minute)
                        val ms = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                        if (ms > now) {
                            val code = code(plan.id, idx, 1)
                            schedule(ctx, am, code, ms, plan.id, plan.name, inst.remaining, "day", 0)
                            codes.add(code.toString())
                        }
                    }
                }
            }
        }

        for (c in old) {
            if (!codes.contains(c)) {
                val n = c.toIntOrNull()
                if (n != null) cancel(ctx, am, n)
            }
        }
        prefs.edit().putStringSet("codes", codes).apply()
    }

    private fun code(planId: String, idx: Int, type: Int): Int =
        Math.abs(("$planId:$idx:$type").hashCode())

    private fun build(ctx: Context, code: Int, planId: String, name: String, amount: Double, kind: String, lead: Int): PendingIntent {
        val i = Intent(ctx, ReminderReceiver::class.java).apply {
            putExtra("planId", planId)
            putExtra("name", name)
            putExtra("amount", amount)
            putExtra("kind", kind)
            putExtra("lead", lead)
        }
        var flags = PendingIntent.FLAG_UPDATE_CURRENT
        if (Build.VERSION.SDK_INT >= 23) flags = flags or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(ctx, code, i, flags)
    }

    private fun schedule(
        ctx: Context, am: AlarmManager, code: Int, at: Long,
        planId: String, name: String, amount: Double, kind: String, lead: Int
    ) {
        val pi = build(ctx, code, planId, name, amount, kind, lead)
        try {
            val exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
            if (exact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            }
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    private fun cancel(ctx: Context, am: AlarmManager, code: Int) {
        val i = Intent(ctx, ReminderReceiver::class.java)
        var flags = PendingIntent.FLAG_NO_CREATE
        if (Build.VERSION.SDK_INT >= 23) flags = flags or PendingIntent.FLAG_IMMUTABLE
        val pi = PendingIntent.getBroadcast(ctx, code, i, flags)
        if (pi != null) am.cancel(pi)
    }
}
