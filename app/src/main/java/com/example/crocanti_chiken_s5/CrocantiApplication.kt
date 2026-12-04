package com.example.crocanti_chiken_s5

import android.app.Application
import androidx.work.*
import com.example.crocanti_chiken_s5.di.AppContainer
import com.example.crocanti_chiken_s5.di.AppDataContainer
import com.example.crocanti_chiken_s5.data.remote.TokenStore
import com.example.crocanti_chiken_s5.worker.SyncWorker
import java.util.concurrent.TimeUnit

class CrocantiApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppDataContainer(this)
        TokenStore.actualizar(container.sessionManager.obtenerToken())
        setupPeriodicSync()
    }

    private fun setupPeriodicSync() {
        try {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val periodicSyncRequest = PeriodicWorkRequestBuilder<SyncWorker>(
                15, TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "CrocantiSyncWork",
                ExistingPeriodicWorkPolicy.KEEP,
                periodicSyncRequest
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
