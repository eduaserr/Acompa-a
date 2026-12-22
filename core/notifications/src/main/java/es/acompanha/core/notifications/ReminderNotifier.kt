package es.acompanha.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Recordatorios",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Avisos de actividades y recordatorios de Acompaña"
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }

    fun showOccurrenceDue(
        occurrenceId: String,
        title: String,
        body: String,
        contentIntent: PendingIntent,
        confirmIntent: PendingIntent,
        snoozeIntent: PendingIntent,
    ) {
        ensureChannel()
        val notificationId = occurrenceId.hashCode()
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .addAction(0, "Hecho", confirmIntent)
            .addAction(0, "Posponer 10 min", snoozeIntent)
            .build()

        if (NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    fun cancel(occurrenceId: String) {
        NotificationManagerCompat.from(context).cancel(occurrenceId.hashCode())
    }

    companion object {
        const val CHANNEL_ID = "acompanha_reminders"
        const val ACTION_CONFIRM = "es.acompanha.action.CONFIRM_OCCURRENCE"
        const val ACTION_SNOOZE = "es.acompanha.action.SNOOZE_OCCURRENCE"
        const val EXTRA_OCCURRENCE_ID = "occurrence_id"
        const val EXTRA_TITLE = "title"

        fun actionPendingIntent(
            context: Context,
            action: String,
            occurrenceId: String,
            title: String,
            requestCode: Int,
            receiverClass: Class<*>,
        ): PendingIntent {
            val intent = Intent(context, receiverClass).apply {
                this.action = action
                putExtra(EXTRA_OCCURRENCE_ID, occurrenceId)
                putExtra(EXTRA_TITLE, title)
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
}
