package dev.anish.accesscheck.domain

import dev.anish.accesscheck.data.db.ItemStatus

/**
 * Immutable projection of an audit and its items, used by [ReportBuilder].
 * Constructed by [dev.anish.accesscheck.data.repo.AuditRepository.buildSnapshot].
 */
data class AuditSnapshot(
    val auditId: Long,
    val auditName: String,
    val appUnderTest: String,
    val createdAtMs: Long,
    /** Items grouped by section name, in checklist order. */
    val sections: List<SnapshotSection>,
    /** Contrast / tap-target checks attached to this audit. */
    val savedChecks: List<SnapshotCheck>,
)

data class SnapshotSection(
    val name: String,
    val items: List<SnapshotItem>,
)

data class SnapshotItem(
    val checklistItemId: String,
    val title: String,
    val wcagRef: String,
    val status: ItemStatus,
    val note: String,
)

data class SnapshotCheck(
    val type: String,          // "CONTRAST" or "TAP_TARGET"
    val inputsSummary: String, // human-readable inputs
    val resultSummary: String,
)
