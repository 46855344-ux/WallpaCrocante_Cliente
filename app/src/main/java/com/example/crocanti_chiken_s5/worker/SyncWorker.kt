package com.example.crocanti_chiken_s5.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.crocanti_chiken_s5.data.local.AppDatabase
import com.example.crocanti_chiken_s5.data.local.session.SessionManager
import com.example.crocanti_chiken_s5.data.remote.RetrofitClient
import com.example.crocanti_chiken_s5.data.repository.AuthRepository
import com.example.crocanti_chiken_s5.data.repository.SyncRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val database = AppDatabase.getDB(applicationContext)
            val sessionManager = SessionManager(applicationContext)
            val apiService = RetrofitClient.apiService
            val syncRepository = SyncRepository(
                apiService = apiService,
                operacionPendienteDao = database.operacionPendienteDao(),
                productoDao = database.productoDao(),
                pedidoDao = database.pedidoDao(),
                detallePedidoDao = database.detallePedidoDao(),
                syncMetadataDao = database.syncMetadataDao(),
                sessionManager = sessionManager,
                authRepository = AuthRepository(
                    database.usuarioDao(),
                    apiService,
                    sessionManager
                )
            )

            val result = syncRepository.sincronizarPendientes()
            if (result.isSuccess) {
                Result.success()
            } else {
                Result.retry()
            }
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
