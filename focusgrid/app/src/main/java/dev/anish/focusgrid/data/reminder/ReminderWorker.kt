package dev.anish.focusgrid.data.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dev.anish.focusgrid.data.repo.PlannerRepository

@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted private val appContext: Context,
    @Assisted params: WorkerParameters,
    private val repository: PlannerRepository,
    private val scheduler: ReminderScheduler,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val routineId = inputData.getLong(KEY_ROUTINE_ID, -1L)
        if (routineId == -1L) return Result.failure()

        val routine = repository.getRoutineById(routineId) ?: return Result.success()

        ensureChannel()

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("Routine: ${routine.title}")
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(appContext)
                .notify(routineId.toInt(), notification)
        } catch (e: SecurityException) {
            // POST_NOTIFICATIONS not granted yet — skip silently
        }

        // Self-chain from FRESH state: the user may have changed or disabled the
        // reminder while this worker ran, and REPLACE would resurrect the stale
        // schedule. A decode/schedule failure must not crash the worker either.
        try {
            val fresh = repository.getRoutineById(routineId)
            if (fresh?.reminderHour != null) {
                scheduler.schedule(fresh)
            }
        } catch (e: Exception) {
            Log.w("ReminderWorker", "Could not schedule next reminder for routine $routineId", e)
        }

        return Result.success()
    }

    private fun ensureChannel() {
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE)
            as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Routines",
                NotificationManager.IMPORTANCE_DEFAULT,
            )
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "routines"
        const val KEY_ROUTINE_ID = "routine_id"
    }
}
