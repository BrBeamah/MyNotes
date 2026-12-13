package com.brbeamah.mynotes.data.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.brbeamah.mynotes.MyNotesApplication

class SyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? MyNotesApplication ?: return Result.failure()
        val ok = app.container.syncManager.syncNow()
        return if (ok) Result.success() else Result.retry()
    }
}
