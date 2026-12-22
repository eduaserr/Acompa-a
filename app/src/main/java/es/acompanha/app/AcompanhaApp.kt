package es.acompanha.app

import android.app.Application
import android.util.Log
import dagger.hilt.android.HiltAndroidApp
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import androidx.work.WorkManager
import es.acompanha.core.sync.SyncWorker
import es.acompanha.core.scheduler.ReminderScheduler
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@HiltAndroidApp
class AcompanhaApp : Application(), Configuration.Provider {

	@Inject lateinit var workerFactory: HiltWorkerFactory

	@Inject lateinit var reminderScheduler: ReminderScheduler

	override fun onCreate() {
		super.onCreate()
		SyncWorker.enqueue(this)
		CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
			try {
				reminderScheduler.refreshAll()
			} catch (error: Exception) {
				Log.e(TAG, "No se pudieron restaurar los recordatorios al iniciar", error)
			}
		}
	}

	override val workManagerConfiguration: Configuration
		get() = Configuration.Builder()
			.setWorkerFactory(workerFactory)
			.build()

	companion object {
		private const val TAG = "AcompanhaApp"
	}
}
