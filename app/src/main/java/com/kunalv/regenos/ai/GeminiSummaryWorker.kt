package com.kunalv.regenos.ai

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.kunalv.regenos.lifelog.data.local.AppDatabase
import com.kunalv.regenos.lifelog.data.repository.LifelogRepository

class GeminiSummaryWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val dayId = inputData.getString(KEY_DAY_ID) ?: return Result.failure()
        
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = LifelogRepository(database.lifelogDao())
        
        val entries = repository.getEntriesForDay(dayId) // Need a non-flow query
        if (entries.isEmpty()) return Result.success()
        
        val prompt = buildPrompt(entries)
        
        val parser = GeminiParser(applicationContext)
        val (summary, mirror) = parser.generateSummary(prompt)
        
        if (summary != null) {
            repository.updateDaySummary(dayId, summary, mirror)
            return Result.success()
        }
        
        return Result.retry()
    }
    
    private fun buildPrompt(entries: List<com.kunalv.regenos.lifelog.data.local.LifelogEntry>): String {
        val sb = StringBuilder()
        sb.append("Here is my day's log:\n")
        entries.forEach { entry ->
            sb.append("- ${entry.entryType}: ${entry.content}\n")
        }
        sb.append("\nPlease provide a statistical breakdown and a tough-love reflection on my productivity.")
        return sb.toString()
    }

    companion object {
        const val KEY_DAY_ID = "day_id"
    }
}
