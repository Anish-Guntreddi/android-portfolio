package dev.anish.accesscheck.data.repo

import androidx.room.withTransaction
import dev.anish.accesscheck.data.db.AccessCheckDatabase
import dev.anish.accesscheck.data.db.AuditEntity
import dev.anish.accesscheck.data.db.AuditItemEntity
import dev.anish.accesscheck.data.db.AuditWithItems
import dev.anish.accesscheck.data.db.ItemStatus
import dev.anish.accesscheck.data.db.SavedCheckEntity
import dev.anish.accesscheck.data.db.TemplateEntity
import dev.anish.accesscheck.data.seed.ChecklistSeed
import dev.anish.accesscheck.domain.AuditSnapshot
import dev.anish.accesscheck.domain.SnapshotCheck
import dev.anish.accesscheck.domain.SnapshotItem
import dev.anish.accesscheck.domain.SnapshotSection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuditRepository @Inject constructor(
    private val db: AccessCheckDatabase,
) {

    private val auditDao = db.auditDao()
    private val auditItemDao = db.auditItemDao()
    private val templateDao = db.templateDao()
    private val savedCheckDao = db.savedCheckDao()

    // ── Observation (UI subscribes to these) ──────────────────────────────────

    /** All audits, newest first. */
    fun observeAudits(): Flow<List<AuditEntity>> = auditDao.observeAll()

    fun observeAuditsWithItems(): Flow<List<AuditWithItems>> = auditDao.observeAllWithItems()

    /**
     * Audit + items as a live Flow. Emits a fresh [AuditWithItems] whenever
     * either the audit header or any of its items changes.
     *
     * Progress = answered / total can be derived from [AuditWithItems.items].
     */
    fun observeAuditWithItems(auditId: Long): Flow<AuditWithItems?> {
        val auditFlow = auditDao.observeById(auditId)
        val itemsFlow = auditItemDao.observeItemsForAudit(auditId)
        return auditFlow.combine(itemsFlow) { audit, items ->
            audit?.let { AuditWithItems(it, items) }
        }
    }

    /** Saved checks attached to an audit. */
    fun observeSavedChecks(auditId: Long): Flow<List<SavedCheckEntity>> =
        savedCheckDao.observeForAudit(auditId)

    /** All templates, alphabetically. */
    fun observeTemplates(): Flow<List<TemplateEntity>> = templateDao.observeAll()

    // ── Suspend writes ────────────────────────────────────────────────────────

    /**
     * Creates a new audit and instantiates [AuditItemEntity] rows as PENDING
     * for every item id in the chosen template.
     *
     * @param name          display name for the audit
     * @param appUnderTest  name or package of the app being audited
     * @param templateId    template to base the audit on; all template item IDs
     *                      are inserted as PENDING items
     * @return the id of the newly created audit
     */
    suspend fun createAuditFromTemplate(
        name: String,
        appUnderTest: String,
        templateId: Long,
    ): Long = db.withTransaction {
        val template = templateDao.getById(templateId)
            ?: error("Template $templateId not found")

        val auditId = auditDao.insert(
            AuditEntity(
                name = name,
                appUnderTest = appUnderTest,
                createdAt = System.currentTimeMillis(),
                templateId = templateId,
            )
        )

        val itemIds = template.itemIds
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val pendingItems = itemIds.map { itemId ->
            AuditItemEntity(
                auditId = auditId,
                checklistItemId = itemId,
                status = ItemStatus.PENDING,
                note = "",
            )
        }
        auditItemDao.insertAll(pendingItems)

        auditId
    }

    /**
     * Sets the pass/fail/NA status and optional note for a single checklist
     * item within an audit.
     */
    suspend fun setItemStatus(
        auditId: Long,
        checklistItemId: String,
        status: ItemStatus,
        note: String = "",
    ) {
        auditItemDao.updateStatus(auditId, checklistItemId, status, note)
    }

    /**
     * Attaches a contrast or tap-target check result to an audit.
     *
     * @param auditId       the audit to attach this check to
     * @param type          "CONTRAST" or "TAP_TARGET"
     * @param inputsSummary human-readable input description, e.g. "#777777 on #FFFFFF"
     * @param resultSummary human-readable result, e.g. "4.48 – FAIL AA"
     * @return the id of the new [SavedCheckEntity]
     */
    suspend fun attachSavedCheck(
        auditId: Long,
        type: String,
        inputsSummary: String,
        resultSummary: String,
    ): Long = savedCheckDao.insert(
        SavedCheckEntity(
            auditId = auditId,
            type = type,
            inputsJson = inputsSummary,
            resultSummary = resultSummary,
        )
    )

    /**
     * Builds an [AuditSnapshot] suitable for passing to [dev.anish.accesscheck.domain.ReportBuilder].
     * Reads a consistent point-in-time snapshot (no transaction needed — snapshot is for export).
     */
    suspend fun buildSnapshot(auditId: Long): AuditSnapshot {
        val audit = auditDao.getById(auditId)
            ?: error("Audit $auditId not found")
        val items = auditItemDao.getItemsForAudit(auditId)
        val checks = savedCheckDao.getForAudit(auditId)

        // Build a lookup map from checklistItemId → ChecklistItem
        val seedLookup = ChecklistSeed.items.associateBy { it.id }

        val sections = ChecklistSeed.sections.mapNotNull { sectionName ->
            val sectionItems = items
                .filter { item ->
                    seedLookup[item.checklistItemId]?.section == sectionName
                }
                .sortedBy { item ->
                    // Preserve order from ChecklistSeed
                    ChecklistSeed.items.indexOfFirst { it.id == item.checklistItemId }
                }
                .map { item ->
                    val seed = seedLookup[item.checklistItemId]
                    SnapshotItem(
                        checklistItemId = item.checklistItemId,
                        title = seed?.title ?: item.checklistItemId,
                        wcagRef = seed?.wcagRef ?: "—",
                        status = item.status,
                        note = item.note,
                    )
                }
            if (sectionItems.isEmpty()) null
            else SnapshotSection(sectionName, sectionItems)
        }

        val snapshotChecks = checks.map { check ->
            SnapshotCheck(
                type = check.type,
                inputsSummary = check.inputsJson,
                resultSummary = check.resultSummary,
            )
        }

        return AuditSnapshot(
            auditId = audit.id,
            auditName = audit.name,
            appUnderTest = audit.appUnderTest,
            createdAtMs = audit.createdAt,
            sections = sections,
            savedChecks = snapshotChecks,
        )
    }

    /**
     * Seeds the database with 3 templates and 1 example audit on first launch.
     * Safe to call multiple times — only runs when templates table is empty.
     *
     * Templates seeded:
     *   1. "Full audit"          — all 24 checklist items
     *   2. "Quick pass"          — 8 high-impact items
     *   3. "Screen-reader focus" — 9 screen-reader + labelling items
     *
     * Example audit:
     *   "Sample: Settings screen" based on Quick pass template.
     *   5 items answered, including 1 FAIL with note.
     */
    suspend fun seedIfEmpty() {
        if (templateDao.count() > 0) return

        db.withTransaction {
            // ── Templates ─────────────────────────────────────────────────────

            val allIds = ChecklistSeed.items.joinToString(",") { it.id }
            val quickIds = ChecklistSeed.quickPassIds.joinToString(",")
            val srIds = ChecklistSeed.screenReaderFocusIds.joinToString(",")

            val fullId = templateDao.insert(
                TemplateEntity(
                    name = "Full audit",
                    description = "All 24 WCAG/Material checklist items across Content & Labels, Visual, Interaction, and Screen Reader sections.",
                    itemIds = allIds,
                )
            )
            val quickId = templateDao.insert(
                TemplateEntity(
                    name = "Quick pass",
                    description = "8 high-impact items covering the most common accessibility failures: labels, contrast, targets, keyboard nav, and reading order.",
                    itemIds = quickIds,
                )
            )
            templateDao.insert(
                TemplateEntity(
                    name = "Screen-reader focus",
                    description = "9 items targeting TalkBack and screen-reader correctness: reading order, live regions, state announcements, and focus management.",
                    itemIds = srIds,
                )
            )

            // ── Example audit ─────────────────────────────────────────────────

            val now = System.currentTimeMillis()
            val sampleAuditId = auditDao.insert(
                AuditEntity(
                    name = "Sample: Settings screen",
                    appUnderTest = "com.example.sampleapp",
                    createdAt = now,
                    templateId = quickId,
                )
            )

            // Insert all Quick pass items as PENDING first
            val quickItemIds = ChecklistSeed.quickPassIds
            auditItemDao.insertAll(
                quickItemIds.map { id ->
                    AuditItemEntity(
                        auditId = sampleAuditId,
                        checklistItemId = id,
                        status = ItemStatus.PENDING,
                        note = "",
                    )
                }
            )

            // Answer 5 of the 8 items
            auditItemDao.updateStatus(sampleAuditId, "content_01", ItemStatus.PASS, "")
            auditItemDao.updateStatus(sampleAuditId, "visual_01", ItemStatus.FAIL,
                "Toggle switch background: 3.1:1 — fails AA. Needs a darker track colour.")
            auditItemDao.updateStatus(sampleAuditId, "visual_03", ItemStatus.PASS, "")
            auditItemDao.updateStatus(sampleAuditId, "interaction_01", ItemStatus.PASS, "")
            auditItemDao.updateStatus(sampleAuditId, "sr_01", ItemStatus.PASS, "")
            // content_04, interaction_02, sr_02 remain PENDING
        }
    }
}
