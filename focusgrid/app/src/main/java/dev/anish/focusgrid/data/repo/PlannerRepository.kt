package dev.anish.focusgrid.data.repo

import androidx.room.withTransaction
import dev.anish.focusgrid.data.db.FocusGridDatabase
import dev.anish.focusgrid.data.db.FocusSessionEntity
import dev.anish.focusgrid.data.db.RoutineCompletionEntity
import dev.anish.focusgrid.data.db.RoutineEntity
import dev.anish.focusgrid.data.db.TaskEntity
import dev.anish.focusgrid.domain.RecurrenceEngine
import dev.anish.focusgrid.domain.RecurrenceRule
import dev.anish.focusgrid.domain.SessionSpan
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PlannerRepository @Inject constructor(
    private val db: FocusGridDatabase,
) {

    private val taskDao = db.taskDao()
    private val routineDao = db.routineDao()
    private val completionDao = db.routineCompletionDao()
    private val sessionDao = db.focusSessionDao()

    // ── Agenda ────────────────────────────────────────────────────────────────

    /**
     * Returns a Flow of [AgendaItem]s for [date]: all tasks due on that date plus
     * all routines whose recurrence rule fires on that date, each annotated with
     * their completion state.
     */
    fun agenda(date: LocalDate): Flow<List<AgendaItem>> {
        val epochDay = date.toEpochDay()
        val tasksFlow = taskDao.observeByDueDate(epochDay)
        val routinesFlow = routineDao.observeAll()
        val completionsFlow = completionDao.observeInRange(epochDay, epochDay)

        return combine(tasksFlow, routinesFlow, completionsFlow) { tasks, routines, completions ->
            val completedIds = completions.map { it.routineId }.toSet()

            val taskItems = tasks.map { task ->
                AgendaItem.Task(
                    id = task.id,
                    title = task.title,
                    notes = task.notes,
                    dueDate = date,
                    isDone = task.isDone,
                )
            }

            val routineItems = routines
                .filter { routine ->
                    val rule = RecurrenceRule.decode(routine.rule)
                    val anchor = LocalDate.ofEpochDay(routine.anchorDate)
                    RecurrenceEngine.occursOn(rule, anchor, date)
                }
                .map { routine ->
                    AgendaItem.Routine(
                        id = routine.id,
                        title = routine.title,
                        rule = routine.rule,
                        isCompleted = routine.id in completedIds,
                    )
                }

            taskItems + routineItems
        }
    }

    // ── Tasks ─────────────────────────────────────────────────────────────────

    fun observeAllTasks(): Flow<List<TaskEntity>> = taskDao.observeAll()

    suspend fun insertTask(task: TaskEntity): Long = taskDao.insert(task)

    suspend fun updateTask(task: TaskEntity) = taskDao.update(task)

    suspend fun deleteTask(id: Long) = taskDao.deleteById(id)

    suspend fun toggleTaskDone(id: Long) = taskDao.toggleDone(id)

    // ── Routines ──────────────────────────────────────────────────────────────

    fun observeAllRoutines(): Flow<List<RoutineEntity>> = routineDao.observeAll()

    suspend fun insertRoutine(routine: RoutineEntity): Long = routineDao.insert(routine)

    suspend fun updateRoutine(routine: RoutineEntity) = routineDao.update(routine)

    suspend fun deleteRoutine(id: Long) = routineDao.deleteById(id)

    suspend fun getRoutineById(id: Long): RoutineEntity? = routineDao.getById(id)

    // ── Routine completions ───────────────────────────────────────────────────

    suspend fun setRoutineCompleted(routineId: Long, date: LocalDate, done: Boolean) {
        val epochDay = date.toEpochDay()
        if (done) {
            completionDao.insert(RoutineCompletionEntity(routineId = routineId, date = epochDay))
        } else {
            completionDao.delete(routineId, epochDay)
        }
    }

    fun observeCompletionsInRange(start: LocalDate, end: LocalDate): Flow<List<RoutineCompletionEntity>> =
        completionDao.observeInRange(start.toEpochDay(), end.toEpochDay())

    // ── Focus sessions ────────────────────────────────────────────────────────

    suspend fun saveFocusSession(session: FocusSessionEntity): Long = sessionDao.insert(session)

    fun observeAllSessions(): Flow<List<FocusSessionEntity>> = sessionDao.observeAll()

    fun observeSessionsInRange(startMillis: Long, endMillis: Long): Flow<List<FocusSessionEntity>> =
        sessionDao.observeInRange(startMillis, endMillis)

    /**
     * Returns SessionSpan list for the last [lastNDays] days ending at [today].
     * Sessions are bucketed by the device's local calendar day, not UTC — a
     * 23:30 session must count toward the local date it started on.
     */
    fun observeSessionSpans(lastNDays: Int, today: LocalDate): Flow<List<SessionSpan>> {
        val zone = ZoneId.systemDefault()
        val startMillis = today.minusDays((lastNDays - 1).toLong())
            .atStartOfDay(zone).toInstant().toEpochMilli()
        val endMillis = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
        return sessionDao.observeInRange(startMillis, endMillis).map { sessions ->
            sessions.map { session ->
                val date = Instant.ofEpochMilli(session.startedAt).atZone(zone).toLocalDate()
                SessionSpan(date, session.durationMinutes)
            }
        }
    }

    // ── Seed ──────────────────────────────────────────────────────────────────

    /**
     * Seeds the database with starter data on first launch.
     * Safe to call multiple times — only runs when routines table is empty.
     * Seeds: 3 routines, 2 tasks (one due today, one tomorrow), 3 focus sessions.
     */
    suspend fun seedIfEmpty() {
        if (routineDao.count() > 0) return

        val now = System.currentTimeMillis()
        val today = LocalDate.now()

        db.withTransaction {
            // 3 seed routines
            routineDao.insert(
                RoutineEntity(
                    title = "Stretch",
                    rule = RecurrenceRule.Daily(1).encode(),
                    anchorDate = today.toEpochDay(),
                    reminderHour = null,
                    createdAt = now,
                )
            )
            routineDao.insert(
                RoutineEntity(
                    title = "Gym",
                    rule = RecurrenceRule.Weekly(
                        setOf(
                            java.time.DayOfWeek.MONDAY,
                            java.time.DayOfWeek.WEDNESDAY,
                            java.time.DayOfWeek.FRIDAY,
                        )
                    ).encode(),
                    anchorDate = today.toEpochDay(),
                    reminderHour = null,
                    createdAt = now,
                )
            )
            routineDao.insert(
                RoutineEntity(
                    title = "Pay rent",
                    rule = RecurrenceRule.Monthly(1).encode(),
                    anchorDate = today.withDayOfMonth(1).toEpochDay(),
                    reminderHour = null,
                    createdAt = now,
                )
            )

            // 2 seed tasks
            taskDao.insert(
                TaskEntity(
                    title = "Review today's plan",
                    dueDate = today.toEpochDay(),
                    createdAt = now,
                )
            )
            taskDao.insert(
                TaskEntity(
                    title = "Prepare for tomorrow",
                    dueDate = today.plusDays(1).toEpochDay(),
                    createdAt = now,
                )
            )

            // 3 seed focus sessions across last 3 days
            for (i in 2 downTo 0) {
                val sessionDate = today.minusDays(i.toLong())
                val startedAt = sessionDate.toEpochDay() * 86_400_000L + 9 * 3_600_000L
                sessionDao.insert(
                    FocusSessionEntity(
                        label = "Morning focus",
                        startedAt = startedAt,
                        durationMinutes = 25,
                    )
                )
            }
        }
    }
}
