package com.kunalv.regenos.lifelog.data.sync

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.checkpointDataStore: DataStore<Preferences> by preferencesDataStore(name = "sync_checkpoint")

class SyncCheckpointStore(private val context: Context) {

    val lastSyncTimestamp: Flow<Long> = context.checkpointDataStore.data.map { prefs ->
        prefs[LAST_SYNC_KEY] ?: 0L
    }

    suspend fun updateCheckpoint(timestamp: Long) {
        context.checkpointDataStore.edit { prefs ->
            prefs[LAST_SYNC_KEY] = timestamp
        }
    }

    companion object {
        private val LAST_SYNC_KEY = longPreferencesKey("last_sync_timestamp")
    }
}
