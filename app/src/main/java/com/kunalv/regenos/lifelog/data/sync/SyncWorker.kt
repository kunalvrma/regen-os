package com.kunalv.regenos.lifelog.data.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.kunalv.regenos.lifelog.data.local.AppDatabase

class SyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val database = AppDatabase.getDatabase(applicationContext)
        val checkpointStore = SyncCheckpointStore(applicationContext)
        val secureStore = SecureConfigStore(applicationContext)
        val syncEngine = SyncEngine(database.lifelogDao(), checkpointStore, secureStore)

        val success = syncEngine.performSync()
        
        return if (success) {
            Result.success()
        } else {
            Result.retry()
        }
    }
}
