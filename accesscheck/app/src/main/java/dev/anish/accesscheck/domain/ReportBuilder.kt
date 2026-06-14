package dev.anish.accesscheck.domain

import dev.anish.accesscheck.data.db.ItemStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Converts an [AuditSnapshot] to a deterministic Markdown report string.
 *
 * Format:
 *   # <name>
 *   **App under test:** <app>
 *   **Date:** <YYYY-MM-DD>
 *   (blank)
 *   ## <Section>
 *   - [x] / [ ] / [-] **<title>** (WCAG <ref>)\n  > <note if present>
 *   ...
 *   (blank)
 *   ## Summary
 *   | Status | Count |
 *   ...
 *   **Score:** X / Y answered (Z%)
 *   (blank)
 *   ## Attached Checks
 *   - [CONTRAST] <inputs> → <result>
 *   ...
 */
object ReportBuilder {

    private val DATE_FORMAT = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun toMarkdown(audit: AuditSnapshot): String {
        val sb = StringBuilder()

        // ── Header ────────────────────────────────────────────────────────────
        sb.appendLine("# ${audit.auditName}")
        sb.appendLine("**App under test:** ${audit.appUnderTest}")
        sb.appendLine("**Date:** ${DATE_FORMAT.format(Date(audit.createdAtMs))}")

        // ── Per-section checklist ──────────────────────────────────────────────
        for (section in audit.sections) {
            sb.appendLine()
            sb.appendLine("## ${section.name}")
            for (item in section.items) {
                val marker = when (item.status) {
                    ItemStatus.PASS    -> "x"
                    ItemStatus.FAIL    -> " "  // unchecked — failed
                    ItemStatus.NA      -> "-"
                    ItemStatus.PENDING -> " "
                }
                // Distinguish FAIL from PENDING with a label
                val statusSuffix = when (item.status) {
                    ItemStatus.FAIL    -> " ❌"
                    ItemStatus.PENDING -> " ⬜"
                    else               -> ""
                }
                sb.appendLine("- [$marker] **${item.title}** (WCAG ${item.wcagRef})$statusSuffix")
                if (item.note.isNotBlank()) {
                    sb.appendLine("  > ${item.note}")
                }
            }
        }

        // ── Summary ───────────────────────────────────────────────────────────
        val allItems = audit.sections.flatMap { it.items }
        val total = allItems.size
        val pass = allItems.count { it.status == ItemStatus.PASS }
        val fail = allItems.count { it.status == ItemStatus.FAIL }
        val na = allItems.count { it.status == ItemStatus.NA }
        val pending = allItems.count { it.status == ItemStatus.PENDING }
        val answered = pass + fail + na
        val pct = if (answered > 0) (pass * 100) / answered else 0

        sb.appendLine()
        sb.appendLine("## Summary")
        sb.appendLine()
        sb.appendLine("| Status  | Count |")
        sb.appendLine("|---------|-------|")
        sb.appendLine("| Pass    | $pass |")
        sb.appendLine("| Fail    | $fail |")
        sb.appendLine("| N/A     | $na |")
        sb.appendLine("| Pending | $pending |")
        sb.appendLine()
        sb.appendLine("**Score:** $pass / $answered answered ($pct%)")

        // ── Attached checks ───────────────────────────────────────────────────
        if (audit.savedChecks.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("## Attached Checks")
            for (check in audit.savedChecks) {
                sb.appendLine("- [${check.type}] ${check.inputsSummary} → ${check.resultSummary}")
            }
        }

        return sb.toString().trimEnd() + "\n"
    }
}
