package dev.anish.knowflow.data.backup

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.io.File

/**
 * Periodic backup worker. Writes a zip to `filesDir/backups/` and prunes old
 * backups, keeping at most [MAX_BACKUPS] files.
 */
@HiltWorker
class BackupWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val exporter: ZipExporter,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val backupDir = File(applicationContext.filesDir, "backups")
            exporter.exportToDir(applicationContext, backupDir)
            pruneOldBackups(backupDir)
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    private fun pruneOldBackups(backupDir: File) {
        val files = backupDir.listFiles()
            ?.filter { it.name.startsWith("knowflow-export-") && it.name.endsWith(".zip") }
            ?.sortedByDescending { it.lastModified() }
            ?: return

        files.drop(MAX_BACKUPS).forEach { it.delete() }
    }

    companion object {
        private const val MAX_BACKUPS = 3
    }
}
