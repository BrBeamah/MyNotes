package com.brbeamah.mynotes

import android.app.Application
import android.content.Context
import com.brbeamah.mynotes.data.local.AppDatabase
import com.brbeamah.mynotes.data.repository.MyNotesRepository
import com.brbeamah.mynotes.data.sync.BackupManager
import com.brbeamah.mynotes.data.sync.MediaStorageManager
import com.brbeamah.mynotes.data.sync.SyncPreferences
import com.brbeamah.mynotes.widget.UpcomingTasksWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: AppDatabase = AppDatabase.getInstance(context)
    val syncPreferences: SyncPreferences = SyncPreferences(context)
    val mediaStorage: MediaStorageManager = MediaStorageManager(context)

    val backupManager: BackupManager = BackupManager(
        context = context,
        dao = database.myNotesDao(),
        mediaStorage = mediaStorage,
        preferences = syncPreferences,
        onRestoreCompleted = {
            appScope.launch { UpcomingTasksWidgetUpdater.refresh(context) }
        }
    )

    val repository: MyNotesRepository = MyNotesRepository(
        dao = database.myNotesDao(),
        onLocalChange = {
            appScope.launch { UpcomingTasksWidgetUpdater.refresh(context) }
        }
    )
}

class MyNotesApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
