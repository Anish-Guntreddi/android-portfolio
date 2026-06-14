package dev.anish.focusgrid.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import dev.anish.focusgrid.data.db.RoutineEntity
import dev.anish.focusgrid.data.reminder.ReminderScheduler
import dev.anish.focusgrid.domain.RecurrenceRule
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class WorkManagerTest {

    private lateinit var context: Context
    private lateinit var scheduler: ReminderScheduler

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()

        val config = Configuration.Builder()
            .setMinimumLoggingLevel(android.util.Log.DEBUG)
            .build()

        WorkManagerTestInitHelper.initializeTestWorkManager(context, config)
        scheduler = ReminderScheduler(context)
    }

    @Test
    fun scheduleRoutineTwiceLeavesExactlyOnePendingWork() {
        val routine = RoutineEntity(
            id = 42L,
            title = "Test Routine",
            rule = RecurrenceRule.Daily(1).encode(),
            anchorDate = LocalDate.now().toEpochDay(),
            reminderHour = 9,
            createdAt = System.currentTimeMillis(),
        )

        // Schedule twice — REPLACE policy should leave exactly one entry
        scheduler.schedule(routine)
        scheduler.schedule(routine)

        val workInfos = WorkManager.getInstance(context)
            .getWorkInfosForUniqueWork(ReminderScheduler.uniqueName(routine.id))
            .get()

        val nonCancelled = workInfos.filter { it.state != WorkInfo.State.CANCELLED }
        assertEquals(1, nonCancelled.size)
    }

    @Test
    fun cancelRoutineRemovesWork() {
        val routine = RoutineEntity(
            id = 99L,
            title = "Cancel Me",
            rule = RecurrenceRule.Daily(1).encode(),
            anchorDate = LocalDate.now().toEpochDay(),
            reminderHour = 8,
            createdAt = System.currentTimeMillis(),
        )

        scheduler.schedule(routine)
        scheduler.cancel(routine.id)

        val workInfos = WorkManager.getInstance(context)
            .getWorkInfosForUniqueWork(ReminderScheduler.uniqueName(routine.id))
            .get()

        val nonCancelled = workInfos.filter { it.state != WorkInfo.State.CANCELLED }
        assertEquals(0, nonCancelled.size)
    }
}
