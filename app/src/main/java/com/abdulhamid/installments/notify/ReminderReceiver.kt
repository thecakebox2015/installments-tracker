package com.abdulhamid.installments.notify

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.abdulhamid.installments.R
import com.abdulhamid.installments.ui.PlanDetailActivity
import com.abdulhamid.installments.util.Fmt
import com.abdulhamid.installments.util.Reminders
import java.time.LocalDate

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val name = intent.getStringExtra("name") ?: return
        val amount = intent.getDoubleExtra("amount", 0.0)
        val kind = intent.getStringExtra("kind") ?: "day"
        val lead = intent.getIntExtra("lead", 0)
        val planId = intent.getStringExtra("planId") ?: ""

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(
                NotificationChannel("reminders", "تذكير الأقساط", NotificationManager.IMPORTANCE_HIGH)
            )
        }

        val open = Intent(context, PlanDetailActivity::class.java).apply {
            putExtra("planId", planId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        var piFlags = PendingIntent.FLAG_UPDATE_CURRENT
        if (Build.VERSION.SDK_INT >= 23) piFlags = piFlags or PendingIntent.FLAG_IMMUTABLE
        val content = PendingIntent.getActivity(context, Math.abs(planId.hashCode()), open, piFlags)

        val title: String
        val body: String
        if (kind == "lead") {
            title = "فاضل " + Fmt.ar(lead) + " أيام على قسط " + name
            body = Fmt.amount(amount) + " يوم " + Fmt.date(LocalDate.now().plusDays(lead.toLong())) + ". لسه قدامك وقت تجهّزه."
        } else {
            title = "قسط " + name + " مستحق النهاردة"
            body = "المطلوب " + Fmt.amount(amount) + " النهاردة. افتح وعلّمه مدفوع."
        }

        val n = NotificationCompat.Builder(context, "reminders")
            .setSmallIcon(R.drawable.ic_lock)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(content)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(Math.abs(planId.hashCode()) + lead, n)
        } catch (e: SecurityException) {
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Reminders.rescheduleAll(context)
    }
}
