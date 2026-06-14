package dev.anish.focusgrid.data.reminder

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.anish.focusgrid.data.db.RoutineEntity
import dev.anish.focusgrid.domain.RecurrenceEngine
import dev.anish.focusgrid.domain.RecurrenceRule
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    /**
     * Schedules a OneTimeWorkRequest for the next occurrence of [routine] at its
     * [RoutineEntity.reminderHour]. Uses REPLACE policy so calling twice leaves
     * exactly one pending entry. No-ops when reminderHour is null.
     */
    fun schedule(routine: RoutineEntity) {
        val reminderHour = routine.reminderHour ?: return

        val rule = RecurrenceRule.decode(routine.rule)
        val anchor = LocalDate.ofEpochDay(routine.anchorDate)

        // Single clock read: deriving today and the hour from separate now()
        // calls can disagree across midnight and produce a past target time.
        val now = LocalDateTime.now()
        val today = now.toLocalDate()

        // Find the next occurrence on/after today; if today's reminder time has
        // already passed, look for an occurrence after today.
        val fromDate = if (now.hour >= reminderHour) today.plusDays(1) else today

        val occurrences = RecurrenceEngine.nextOccurrences(rule, anchor, fromDate, 1)
        val nextDate = occurrences.firstOrNull() ?: return

        val nextDateTime = LocalDateTime.of(nextDate, LocalTime.of(reminderHour, 0))
        val nextMillis = nextDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val delayMillis = (nextMillis - System.currentTimeMillis()).coerceAtLeast(0L)

        val data = Data.Builder()
            .putLong(ReminderWorker.KEY_ROUTINE_ID, routine.id)
            .build()

        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(data)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            uniqueName(routine.id),
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    /** Cancels the pending reminder for [routineId]. */
    fun cancel(routineId: Long) {
        WorkManager.getInstance(context).cancelUniqueWork(uniqueName(routineId))
    }

    companion object {
        fun uniqueName(routineId: Long) = "reminder-$routineId"
    }
}
