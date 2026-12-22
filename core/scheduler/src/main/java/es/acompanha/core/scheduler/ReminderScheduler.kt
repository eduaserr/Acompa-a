package es.acompanha.core.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import es.acompanha.core.notifications.ReminderNotifier
import es.acompanha.domain.model.Occurrence
import es.acompanha.domain.repository.OccurrenceRepository
import es.acompanha.domain.usecase.RescheduleAllActivitiesUseCase
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val occurrenceRepository: OccurrenceRepository,
    private val rescheduleAllActivities: RescheduleAllActivitiesUseCase,
    private val reminderNotifier: ReminderNotifier,
) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    /**
     * Regenera ocurrencias y programa alarmas para las pendientes futuras.
     * No garantiza ejecución si el dispositivo está apagado o el OEM restringe alarmas.
     */
    suspend fun refreshAll() {
        cancelScheduledFromNow()
        rescheduleAllActivities()
        schedulePendingFromNow()
    }

    suspend fun cancelForSource(sourceId: String) {
        occurrenceRepository.getOpenBySource(sourceId).forEach { occurrence ->
            cancel(occurrence.id)
            reminderNotifier.cancel(occurrence.id)
        }
    }

    suspend fun schedulePendingFromNow() {
        val now = System.currentTimeMillis()
        val pending = occurrenceRepository.getSchedulable(now)
        // Evitar duplicados: cancelar y reprogramar cada una.
        pending.forEach { schedule(it) }
        Log.i(TAG, "Programadas ${pending.size} alarmas pendientes")
    }

    private suspend fun cancelScheduledFromNow() {
        occurrenceRepository.getSchedulable(System.currentTimeMillis())
            .forEach { cancel(it.id) }
    }

    fun schedule(occurrence: Occurrence) {
        if (!occurrence.notificationEnabled) return
        val triggerAt = occurrence.snoozedUntilEpochMillis
            ?: occurrence.scheduledAtEpochMillis
        if (triggerAt <= System.currentTimeMillis()) return

        val pendingIntent = alarmPendingIntent(occurrence.id, occurrence.title)
        try {
            if (canScheduleExact()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent,
                )
            } else {
                // Fallback inexacto si el usuario no concedió alarmas exactas.
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent,
                )
                Log.w(TAG, "Sin permiso de alarma exacta; usando alarma inexacta para ${occurrence.id}")
            }
        } catch (security: SecurityException) {
            Log.e(TAG, "No se pudo programar alarma para ${occurrence.id}", security)
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                pendingIntent,
            )
        }
    }

    fun cancel(occurrenceId: String) {
        alarmManager.cancel(alarmPendingIntent(occurrenceId, title = ""))
    }

    fun canScheduleExact(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    private fun alarmPendingIntent(occurrenceId: String, title: String): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_FIRE
            putExtra(AlarmReceiver.EXTRA_OCCURRENCE_ID, occurrenceId)
            putExtra(AlarmReceiver.EXTRA_TITLE, title)
        }
        return PendingIntent.getBroadcast(
            context,
            occurrenceId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        private const val TAG = "ReminderScheduler"
    }
}
