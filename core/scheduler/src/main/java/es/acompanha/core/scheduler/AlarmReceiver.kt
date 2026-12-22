package es.acompanha.core.scheduler

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import es.acompanha.core.notifications.ReminderNotifier
import es.acompanha.domain.usecase.MarkOccurrenceDueUseCase
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@AndroidEntryPoint
class AlarmReceiver : BroadcastReceiver() {

    @Inject lateinit var reminderNotifier: ReminderNotifier
    @Inject lateinit var markOccurrenceDue: MarkOccurrenceDueUseCase
    @Inject lateinit var reminderScheduler: ReminderScheduler

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_FIRE) return
        val occurrenceId = intent.getStringExtra(EXTRA_OCCURRENCE_ID) ?: return
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Recordatorio"

        val pendingResult = goAsync()
        scope.launch {
            try {
                if (!markOccurrenceDue(occurrenceId)) return@launch

                val launchIntent = context.packageManager
                    .getLaunchIntentForPackage(context.packageName)
                    ?.apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra(EXTRA_OCCURRENCE_ID, occurrenceId)
                    }

                val contentPi = PendingIntent.getActivity(
                    context,
                    occurrenceId.hashCode(),
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                val confirmPi = ReminderNotifier.actionPendingIntent(
                    context = context,
                    action = ReminderNotifier.ACTION_CONFIRM,
                    occurrenceId = occurrenceId,
                    title = title,
                    requestCode = occurrenceId.hashCode() + 1,
                    receiverClass = ReminderActionReceiver::class.java,
                )
                val snoozePi = ReminderNotifier.actionPendingIntent(
                    context = context,
                    action = ReminderNotifier.ACTION_SNOOZE,
                    occurrenceId = occurrenceId,
                    title = title,
                    requestCode = occurrenceId.hashCode() + 2,
                    receiverClass = ReminderActionReceiver::class.java,
                )

                reminderNotifier.showOccurrenceDue(
                    occurrenceId = occurrenceId,
                    title = title,
                    body = "Es el momento. Confirma cuando lo hayas hecho.",
                    contentIntent = contentPi,
                    confirmIntent = confirmPi,
                    snoozeIntent = snoozePi,
                )

                // Reprograma siguientes ocurrencias (recurrencias).
                reminderScheduler.refreshAll()
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_FIRE = "es.acompanha.action.FIRE_OCCURRENCE"
        const val EXTRA_OCCURRENCE_ID = "occurrence_id"
        const val EXTRA_TITLE = "title"
    }
}
