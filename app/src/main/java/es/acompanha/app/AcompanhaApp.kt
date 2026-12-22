package es.acompanha.app

import android.app.Application
import android.util.Log
import dagger.hilt.android.HiltAndroidApp
import es.acompanha.core.scheduler.ReminderScheduler
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@HiltAndroidApp
class AcompanhaApp : Application() {

	@Inject lateinit var reminderScheduler: ReminderScheduler

	override fun onCreate() {
		super.onCreate()
		CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
			try {
				reminderScheduler.refreshAll()
			} catch (error: Exception) {
				Log.e(TAG, "No se pudieron restaurar los recordatorios al iniciar", error)
			}
		}
	}

	companion object {
		private const val TAG = "AcompanhaApp"
	}
}
