package com.example.reminder

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.BarberCatalog

class ReminderBroadcastReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val notificationType = intent.getStringExtra(EXTRA_NOTIFICATION_TYPE) ?: TYPE_REMINDER
        val appointmentId = intent.getLongExtra(EXTRA_APPOINTMENT_ID, 0L)
        val customerName = intent.getStringExtra(EXTRA_CUSTOMER_NAME).orEmpty()
        val serviceName = intent.getStringExtra(EXTRA_SERVICE_NAME).orEmpty()
        val staffName = intent.getStringExtra(EXTRA_STAFF_NAME).orEmpty()
        val timeSlot = intent.getStringExtra(EXTRA_TIME_SLOT).orEmpty()
        val minutesBefore = intent.getIntExtra(EXTRA_MINUTES_BEFORE, 60)

        ReminderScheduler.ensureNotificationChannel(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (notificationType == TYPE_REVIEW_FOLLOWUP) {
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_OPEN_REVIEW_FLOW, true)
                putExtra(EXTRA_REVIEW_STAFF_NAME, staffName)
                putExtra(EXTRA_REVIEW_SERVICE_NAME, serviceName)
            }
            val contentPendingIntent = PendingIntent.getActivity(
                context,
                appointmentId.toInt(),
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val googleIntent = Intent(Intent.ACTION_VIEW, Uri.parse(BarberCatalog.GOOGLE_REVIEW_URL))
            val googlePendingIntent = PendingIntent.getActivity(
                context,
                appointmentId.toInt() + 17,
                googleIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val title = "Raks Berber · Ziyaretiniz Nasıldı?"
            val body = buildString {
                if (customerName.isNotBlank()) append("$customerName, ")
                if (staffName.isNotBlank() && serviceName.isNotBlank()) {
                    append("$staffName ile $serviceName randevunuzun üzerinden 30 dk geçti. ")
                } else {
                    append("randevunuzun üzerinden 30 dk geçti. ")
                }
                append("Puan verip Google'da yorumunuzu paylaşabilirsiniz.")
            }

            val notification = NotificationCompat.Builder(context, ReminderScheduler.REVIEW_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(contentPendingIntent)
                .addAction(0, "Yorum Yap", contentPendingIntent)
                .addAction(0, "Google'a Git", googlePendingIntent)
                .build()

            manager.notify(appointmentId.toInt().let { if (it == 0) 2026 else it }, notification)
            return
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            appointmentId.toInt(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val leadText = when (minutesBefore) {
            30 -> "30 dakika sonra"
            120 -> "2 saat sonra"
            else -> "1 saat sonra"
        }

        val title = "Raks Berber · Randevun Yaklaşıyor"
        val body = buildString {
            if (customerName.isNotBlank()) append("$customerName, ")
            append("$leadText ($timeSlot) $serviceName randevun var. ")
            append("Berber: $staffName")
        }

        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        manager.notify(appointmentId.toInt().let { if (it == 0) 101 else it }, notification)
    }

    companion object {
        const val EXTRA_NOTIFICATION_TYPE = "extra_notification_type"
        const val TYPE_REMINDER = "reminder"
        const val TYPE_REVIEW_FOLLOWUP = "review_followup"
        const val EXTRA_OPEN_REVIEW_FLOW = "extra_open_review_flow"
        const val EXTRA_REVIEW_STAFF_NAME = "extra_review_staff_name"
        const val EXTRA_REVIEW_SERVICE_NAME = "extra_review_service_name"

        const val EXTRA_APPOINTMENT_ID = "extra_appointment_id"
        const val EXTRA_CUSTOMER_NAME = "extra_customer_name"
        const val EXTRA_SERVICE_NAME = "extra_service_name"
        const val EXTRA_STAFF_NAME = "extra_staff_name"
        const val EXTRA_TIME_SLOT = "extra_time_slot"
        const val EXTRA_PRICE_TL = "extra_price_tl"
        const val EXTRA_MINUTES_BEFORE = "extra_minutes_before"
    }
}
