package dev.anish.focusgrid.data.repo

import java.time.LocalDate

sealed interface AgendaItem {

    data class Task(
        val id: Long,
        val title: String,
        val notes: String?,
        val dueDate: LocalDate?,
        val isDone: Boolean,
    ) : AgendaItem

    data class Routine(
        val id: Long,
        val title: String,
        val rule: String,
        val isCompleted: Boolean,
    ) : AgendaItem
}
