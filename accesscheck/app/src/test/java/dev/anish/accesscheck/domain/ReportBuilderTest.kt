package dev.anish.accesscheck.domain

import dev.anish.accesscheck.data.db.ItemStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Exact-string and count tests for [ReportBuilder].
 */
class ReportBuilderTest {

    /** Fixed timestamp: 2023-11-14 */
    private val fixedMs = 1700000000000L
    private val fixedDate: String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(fixedMs))

    private val smallSnapshot = AuditSnapshot(
        auditId = 1L,
        auditName = "Test Audit",
        appUnderTest = "com.example.test",
        createdAtMs = fixedMs,
        sections = listOf(
            SnapshotSection(
                name = "Visual",
                items = listOf(
                    SnapshotItem(
                        checklistItemId = "visual_01",
                        title = "Contrast meets AA",
                        wcagRef = "1.4.3",
                        status = ItemStatus.PASS,
                        note = "",
                    ),
                    SnapshotItem(
                        checklistItemId = "visual_02",
                        title = "Text scales to 200%",
                        wcagRef = "1.4.4",
                        status = ItemStatus.FAIL,
                        note = "Overflow in header at 200%.",
                    ),
                    SnapshotItem(
                        checklistItemId = "visual_03",
                        title = "Color not sole indicator",
                        wcagRef = "1.4.1",
                        status = ItemStatus.NA,
                        note = "",
                    ),
                ),
            ),
        ),
        savedChecks = listOf(
            SnapshotCheck(
                type = "CONTRAST",
                inputsSummary = "#777777 on #FFFFFF",
                resultSummary = "4.48 – FAIL AA",
            ),
        ),
    )

    @Test
    fun `report starts with the audit name as H1`() {
        val md = ReportBuilder.toMarkdown(smallSnapshot)
        assertTrue(
            "Report should start with '# Test Audit'",
            md.startsWith("# Test Audit"),
        )
    }

    @Test
    fun `report contains app under test`() {
        val md = ReportBuilder.toMarkdown(smallSnapshot)
        assertTrue(md.contains("**App under test:** com.example.test"))
    }

    @Test
    fun `report contains formatted date`() {
        val md = ReportBuilder.toMarkdown(smallSnapshot)
        assertTrue(md.contains("**Date:** $fixedDate"))
    }

    @Test
    fun `pass item uses x marker`() {
        val md = ReportBuilder.toMarkdown(smallSnapshot)
        assertTrue(md.contains("- [x] **Contrast meets AA** (WCAG 1.4.3)"))
    }

    @Test
    fun `fail item has note quoted`() {
        val md = ReportBuilder.toMarkdown(smallSnapshot)
        assertTrue(md.contains("> Overflow in header at 200%."))
    }

    @Test
    fun `na item uses dash marker`() {
        val md = ReportBuilder.toMarkdown(smallSnapshot)
        assertTrue(md.contains("- [-] **Color not sole indicator** (WCAG 1.4.1)"))
    }

    @Test
    fun `summary counts are correct`() {
        val md = ReportBuilder.toMarkdown(smallSnapshot)
        // 1 PASS, 1 FAIL, 1 NA  → answered = 3, score = 1/3 = 33%
        assertTrue("Should contain Pass count", md.contains("| Pass    | 1 |"))
        assertTrue("Should contain Fail count", md.contains("| Fail    | 1 |"))
        assertTrue("Should contain NA count", md.contains("| N/A     | 1 |"))
        assertTrue("Should contain Pending count", md.contains("| Pending | 0 |"))
        assertTrue("Score line present", md.contains("**Score:** 1 / 3 answered (33%)"))
    }

    @Test
    fun `attached check appears in report`() {
        val md = ReportBuilder.toMarkdown(smallSnapshot)
        assertTrue(md.contains("[CONTRAST] #777777 on #FFFFFF → 4.48 – FAIL AA"))
    }

    @Test
    fun `no checks section omitted when empty`() {
        val noChecks = smallSnapshot.copy(savedChecks = emptyList())
        val md = ReportBuilder.toMarkdown(noChecks)
        assertTrue("No 'Attached Checks' section when empty", !md.contains("## Attached Checks"))
    }

    @Test
    fun `section header present`() {
        val md = ReportBuilder.toMarkdown(smallSnapshot)
        assertTrue(md.contains("## Visual"))
    }

    @Test
    fun `report ends with newline`() {
        val md = ReportBuilder.toMarkdown(smallSnapshot)
        assertTrue("Report should end with newline", md.endsWith("\n"))
    }

    @Test
    fun `all pending snapshot has 0 percent score`() {
        val pendingSnapshot = AuditSnapshot(
            auditId = 2L,
            auditName = "Pending",
            appUnderTest = "app",
            createdAtMs = fixedMs,
            sections = listOf(
                SnapshotSection(
                    "Interaction",
                    listOf(
                        SnapshotItem("i_01", "Target size", "2.5.5", ItemStatus.PENDING, ""),
                        SnapshotItem("i_02", "Keyboard nav", "2.1.1", ItemStatus.PENDING, ""),
                    ),
                ),
            ),
            savedChecks = emptyList(),
        )
        val md = ReportBuilder.toMarkdown(pendingSnapshot)
        assertTrue(md.contains("| Pending | 2 |"))
        // answered = 0 → score line: 0 / 0 answered (0%)
        assertTrue(md.contains("**Score:** 0 / 0 answered (0%)"))
    }
}
