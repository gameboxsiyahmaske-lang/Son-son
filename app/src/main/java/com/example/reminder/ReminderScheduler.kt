package com.example.reminder

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.CalendarContract
import com.example.R
import com.example.data.model.BarberCatalog
import com.example.data.remote.AppointmentModel

object ReminderScheduler {
    const val CHANNEL_ID = "raks_appointment_reminders"
    const val REVIEW_CHANNEL_ID = "raks_review_prompts"
    private const val REVIEW_DELAY_MILLIS = 30 * 60_000L

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val reminderChannel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.reminder_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.reminder_channel_desc)
            }
            manager.createNotificationChannel(reminderChannel)

            val reviewChannel = NotificationChannel(
                REVIEW_CHANNEL_ID,
                context.getString(R.string.review_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.review_channel_desc)
            }
            manager.createNotificationChannel(reviewChannel)
        }
    }

    fun scheduleReminder(
        context: Context,
        appointment: AppointmentModel,
        minutesBefore: Int?
    ) {
        if (minutesBefore == null) {
            cancelReminder(context, appointment.id)
            return
        }
        ensureNotificationChannel(context)

        val triggerMillis = appointment.startEpochMillis - (minutesBefore * 60_000L)
        val now = System.currentTimeMillis()
        val effectiveTrigger = when {
            appointment.startEpochMillis <= now -> return
            triggerMillis <= now -> now + 5_000L
            else -> triggerMillis
        }

        val pendingIntent = buildPendingIntent(context, appointment, minutesBefore)
        scheduleAlarmAt(context, effectiveTrigger, pendingIntent)
    }

    fun schedulePostAppointmentReviewNotification(
        context: Context,
        appointment: AppointmentModel
    ) {
        if (appointment.id.isBlank()) return
        ensureNotificationChannel(context)

        val triggerMillis = appointment.startEpochMillis + REVIEW_DELAY_MILLIS
        val now = System.currentTimeMillis()
        if (triggerMillis <= now) return

        val pendingIntent = buildReviewPendingIntent(context, appointment)
        scheduleAlarmAt(context, triggerMillis, pendingIntent)
    }

    private fun scheduleAlarmAt(
        context: Context,
        triggerMillis: Long,
        pendingIntent: PendingIntent
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerMillis,
                pendingIntent
            )
        } else {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerMillis,
                    pendingIntent
                )
            } catch (_: SecurityException) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerMillis,
                    pendingIntent
                )
            }
        }
    }

    fun cancelReminder(context: Context, appointmentId: String) {
        val intent = Intent(context, ReminderBroadcastReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            appointmentId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(pendingIntent)
    }

    fun cancelPostAppointmentReviewNotification(context: Context, appointmentId: String) {
        val intent = Intent(context, ReminderBroadcastReceiver::class.java)
        val requestCode = "${appointmentId}_review_30m".hashCode()
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(pendingIntent)
    }

    fun buildCalendarInsertIntent(
        appointment: AppointmentModel,
        shopAddress: String = BarberCatalog.SHOP_ADDRESS
    ): Intent {
        val endMillis = appointment.startEpochMillis + appointment.durationMinutes * 60_000L
        val description = buildString {
            append("Müşteri: ${appointment.customerName}\n")
            append("Hizmet: ${appointment.serviceName}\n")
            if (appointment.hairStyle != "—" || appointment.beardStyle != "—") {
                val styles = listOf(appointment.hairStyle, appointment.beardStyle)
                    .filter { it != "—" }
                    .joinToString(" · ")
                append("Stil: $styles\n")
            }
            append("Personel: ${appointment.staffName}")
            if (!appointment.note.isNullOrBlank()) {
                append("\nNot: ${appointment.note}")
            }
        }
        return Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(
                CalendarContract.Events.TITLE,
                "${BarberCatalog.SHOP_NAME} · ${appointment.serviceName}"
            )
            putExtra(CalendarContract.Events.EVENT_LOCATION, shopAddress.ifBlank { BarberCatalog.SHOP_ADDRESS })
            putExtra(CalendarContract.Events.DESCRIPTION, description)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, appointment.startEpochMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
        }
    }

    private fun buildPendingIntent(
        context: Context,
        appointment: AppointmentModel,
        minutesBefore: Int
    ): PendingIntent {
        val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
            putExtra(
                ReminderBroadcastReceiver.EXTRA_NOTIFICATION_TYPE,
                ReminderBroadcastReceiver.TYPE_REMINDER
            )
            putExtra(
                ReminderBroadcastReceiver.EXTRA_APPOINTMENT_ID,
                appointment.id.hashCode().toLong()
            )
            putExtra(ReminderBroadcastReceiver.EXTRA_CUSTOMER_NAME, appointment.customerName)
            putExtra(ReminderBroadcastReceiver.EXTRA_SERVICE_NAME, appointment.serviceName)
            putExtra(ReminderBroadcastReceiver.EXTRA_STAFF_NAME, appointment.staffName)
            putExtra(ReminderBroadcastReceiver.EXTRA_TIME_SLOT, appointment.timeSlot)
            putExtra(ReminderBroadcastReceiver.EXTRA_PRICE_TL, appointment.priceTl.toInt())
            putExtra(ReminderBroadcastReceiver.EXTRA_MINUTES_BEFORE, minutesBefore)
        }
        return PendingIntent.getBroadcast(
            context,
            appointment.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildReviewPendingIntent(
        context: Context,
        appointment: AppointmentModel
    ): PendingIntent {
        val reviewKey = "${appointment.id}_review_30m"
        val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
            putExtra(
                ReminderBroadcastReceiver.EXTRA_NOTIFICATION_TYPE,
                ReminderBroadcastReceiver.TYPE_REVIEW_FOLLOWUP
            )
            putExtra(
                ReminderBroadcastReceiver.EXTRA_APPOINTMENT_ID,
                reviewKey.hashCode().toLong()
            )
            putExtra(ReminderBroadcastReceiver.EXTRA_CUSTOMER_NAME, appointment.customerName)
            putExtra(ReminderBroadcastReceiver.EXTRA_SERVICE_NAME, appointment.serviceName)
            putExtra(ReminderBroadcastReceiver.EXTRA_STAFF_NAME, appointment.staffName)
            putExtra(ReminderBroadcastReceiver.EXTRA_TIME_SLOT, appointment.timeSlot)
        }
        return PendingIntent.getBroadcast(
            context,
            reviewKey.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
