package com.brbeamah.mynotes.data.sync

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.syncDataStore by preferencesDataStore(name = "sync_preferences")

data class SyncSettings(
    val localOnlyMode: Boolean = true,
    val accountEmail: String? = null,
    val driveFolderId: String? = null,
    val driveFolderName: String = "App_MyNotes",
    val lastSyncTimeMillis: Long? = null,
    val lastSyncError: String? = null
)

class SyncPreferences(private val context: Context) {

    private object Keys {
        val LOCAL_ONLY_MODE = booleanPreferencesKey("local_only_mode")
        val ACCOUNT_EMAIL = stringPreferencesKey("account_email")
        val DRIVE_FOLDER_ID = stringPreferencesKey("drive_folder_id")
        val DRIVE_FOLDER_NAME = stringPreferencesKey("drive_folder_name")
        val LAST_SYNC_TIME = longPreferencesKey("last_sync_time")
        val LAST_SYNC_ERROR = stringPreferencesKey("last_sync_error")
    }

    val settingsFlow: Flow<SyncSettings> = context.syncDataStore.data.map { prefs ->
        SyncSettings(
            localOnlyMode = prefs[Keys.LOCAL_ONLY_MODE] ?: true,
            accountEmail = prefs[Keys.ACCOUNT_EMAIL],
            driveFolderId = prefs[Keys.DRIVE_FOLDER_ID],
            driveFolderName = prefs[Keys.DRIVE_FOLDER_NAME] ?: "App_MyNotes",
            lastSyncTimeMillis = prefs[Keys.LAST_SYNC_TIME],
            lastSyncError = prefs[Keys.LAST_SYNC_ERROR]
        )
    }

    suspend fun currentSettings(): SyncSettings = settingsFlow.first()

    suspend fun setLocalOnlyMode(localOnly: Boolean) {
        context.syncDataStore.edit { it[Keys.LOCAL_ONLY_MODE] = localOnly }
    }

    suspend fun setConnectedAccount(email: String?) {
        context.syncDataStore.edit { prefs ->
            if (email == null) {
                prefs.remove(Keys.ACCOUNT_EMAIL)
                prefs[Keys.LOCAL_ONLY_MODE] = true
            } else {
                prefs[Keys.ACCOUNT_EMAIL] = email
                prefs[Keys.LOCAL_ONLY_MODE] = false
            }
        }
    }

    suspend fun setDriveFolder(folderId: String?, folderName: String = "App_MyNotes") {
        context.syncDataStore.edit { prefs ->
            if (folderId.isNullOrBlank()) {
                prefs.remove(Keys.DRIVE_FOLDER_ID)
            } else {
                prefs[Keys.DRIVE_FOLDER_ID] = folderId.trim()
            }
            prefs[Keys.DRIVE_FOLDER_NAME] = folderName.trim().ifEmpty { "App_MyNotes" }
        }
    }

    suspend fun recordSyncSuccess(timestampMillis: Long) {
        context.syncDataStore.edit { prefs ->
            prefs[Keys.LAST_SYNC_TIME] = timestampMillis
            prefs.remove(Keys.LAST_SYNC_ERROR)
        }
    }

    suspend fun recordSyncError(message: String) {
        context.syncDataStore.edit { prefs ->
            prefs[Keys.LAST_SYNC_ERROR] = message
        }
    }
}
