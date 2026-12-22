package es.acompanha.core.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import es.acompanha.core.notifications.ReminderNotifier
import es.acompanha.domain.usecase.ConfirmOccurrenceUseCase
import es.acompanha.domain.usecase.SnoozeOccurrenceUseCase
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@AndroidEntryPoint
class ReminderActionReceiver : BroadcastReceiver() {

    @Inject lateinit var confirmOccurrence: ConfirmOccurrenceUseCase
    @Inject lateinit var snoozeOccurrence: SnoozeOccurrenceUseCase
    @Inject lateinit var reminderNotifier: ReminderNotifier
    @Inject lateinit var reminderScheduler: ReminderScheduler

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val occurrenceId = intent.getStringExtra(ReminderNotifier.EXTRA_OCCURRENCE_ID) ?: return
        val pendingResult = goAsync()
        scope.launch {
            try {
                when (action) {
                    ReminderNotifier.ACTION_CONFIRM -> {
                        confirmOccurrence(occurrenceId, actorUserId = null)
                        reminderNotifier.cancel(occurrenceId)
                        reminderScheduler.cancel(occurrenceId)
                    }
                    ReminderNotifier.ACTION_SNOOZE -> {
                        snoozeOccurrence(occurrenceId, snoozeMinutes = 10, actorUserId = null)
                        reminderNotifier.cancel(occurrenceId)
                        reminderScheduler.schedulePendingFromNow()
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
