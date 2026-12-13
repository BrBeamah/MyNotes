package com.brbeamah.mynotes.data.sync

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.backupDataStore by preferencesDataStore(name = "backup_preferences")

data class BackupPreferencesState(
    val lastBackupTimeMillis: Long? = null,
    val lastBackupSummary: String? = null
)

class SyncPreferences(private val context: Context) {

    private object Keys {
        val LAST_BACKUP_TIME = longPreferencesKey("last_backup_time")
        val LAST_BACKUP_SUMMARY = stringPreferencesKey("last_backup_summary")
    }

    val backupStateFlow: Flow<BackupPreferencesState> = context.backupDataStore.data.map { prefs ->
        BackupPreferencesState(
            lastBackupTimeMillis = prefs[Keys.LAST_BACKUP_TIME],
            lastBackupSummary = prefs[Keys.LAST_BACKUP_SUMMARY]
        )
    }

    suspend fun recordBackupSuccess(timestampMillis: Long, summary: String) {
        context.backupDataStore.edit { prefs ->
            prefs[Keys.LAST_BACKUP_TIME] = timestampMillis
            prefs[Keys.LAST_BACKUP_SUMMARY] = summary
        }
    }
}
