package dev.anish.accesscheck.data.seed

/**
 * A single curated checklist item.
 *
 * @param id               Stable unique ID, used as the checklistItemId in audit_items.
 * @param section          Display section name.
 * @param title            Short imperative title shown in the UI.
 * @param oneLineRationale Why this matters, written for developer audiences.
 * @param wcagRef          Primary WCAG 2.1 success criterion, e.g. "1.4.3".
 */
data class ChecklistItem(
    val id: String,
    val section: String,
    val title: String,
    val oneLineRationale: String,
    val wcagRef: String,
)

/**
 * Curated checklist covering Material Design a11y guidance and WCAG 2.1.
 * 4 sections × 5-7 items each, suitable for Android UI audits.
 */
object ChecklistSeed {

    val SECTION_CONTENT = "Content & Labels"
    val SECTION_VISUAL = "Visual"
    val SECTION_INTERACTION = "Interaction"
    val SECTION_SCREEN_READER = "Screen Reader"

    val items: List<ChecklistItem> = listOf(

        // ── Content & Labels ──────────────────────────────────────────────────

        ChecklistItem(
            id = "content_01",
            section = SECTION_CONTENT,
            title = "Meaningful contentDescription on interactive icons",
            oneLineRationale = "Screen readers announce the contentDescription; without it, icon buttons are announced as 'unlabelled button'.",
            wcagRef = "4.1.2",
        ),
        ChecklistItem(
            id = "content_02",
            section = SECTION_CONTENT,
            title = "Decorative images have null contentDescription",
            oneLineRationale = "Setting contentDescription=null skips the element in the accessibility tree so readers don't waste time on irrelevant decoration.",
            wcagRef = "1.1.1",
        ),
        ChecklistItem(
            id = "content_03",
            section = SECTION_CONTENT,
            title = "Section headings use semantics heading role",
            oneLineRationale = "Headings allow TalkBack users to navigate by heading, dramatically reducing exploration time in long screens.",
            wcagRef = "1.3.1",
        ),
        ChecklistItem(
            id = "content_04",
            section = SECTION_CONTENT,
            title = "Link / button text describes the destination or action",
            oneLineRationale = "'Learn more' repeated 6 times is indistinguishable when read out of context; use 'Learn more about contrast ratios'.",
            wcagRef = "2.4.6",
        ),
        ChecklistItem(
            id = "content_05",
            section = SECTION_CONTENT,
            title = "Form fields have visible, persistent labels",
            oneLineRationale = "Placeholder text vanishes on input and is not reliably announced by all assistive technologies.",
            wcagRef = "3.3.2",
        ),
        ChecklistItem(
            id = "content_06",
            section = SECTION_CONTENT,
            title = "Error messages identify the field and describe the fix",
            oneLineRationale = "Saying only 'Invalid input' forces users to guess what went wrong; the message should state the field name and corrective action.",
            wcagRef = "3.3.1, 3.3.3",
        ),

        // ── Visual ────────────────────────────────────────────────────────────

        ChecklistItem(
            id = "visual_01",
            section = SECTION_VISUAL,
            title = "Text and UI components meet WCAG AA contrast (4.5:1 / 3:1)",
            oneLineRationale = "Insufficient contrast makes text unreadable for low-vision users and in bright outdoor lighting.",
            wcagRef = "1.4.3, 1.4.11",
        ),
        ChecklistItem(
            id = "visual_02",
            section = SECTION_VISUAL,
            title = "UI remains functional at 200% text scale",
            oneLineRationale = "Android system font size can be set to 200%; text must not clip, overlap, or overflow its container.",
            wcagRef = "1.4.4",
        ),
        ChecklistItem(
            id = "visual_03",
            section = SECTION_VISUAL,
            title = "Color is not the sole indicator of meaning",
            oneLineRationale = "Users with colour-blindness (8% of males) cannot distinguish status communicated only by hue; add icons or text labels.",
            wcagRef = "1.4.1",
        ),
        ChecklistItem(
            id = "visual_04",
            section = SECTION_VISUAL,
            title = "Keyboard / d-pad focus indicator is clearly visible",
            oneLineRationale = "Users navigating by external keyboard or Android TV remote must see which element has focus at all times.",
            wcagRef = "2.4.7",
        ),
        ChecklistItem(
            id = "visual_05",
            section = SECTION_VISUAL,
            title = "Non-text content has a text alternative",
            oneLineRationale = "Images, charts, and icons that convey information must have equivalent text that can be processed by assistive technologies.",
            wcagRef = "1.1.1",
        ),

        // ── Interaction ───────────────────────────────────────────────────────

        ChecklistItem(
            id = "interaction_01",
            section = SECTION_INTERACTION,
            title = "Interactive targets are at least 48 × 48 dp",
            oneLineRationale = "Material Design and Google Play accessibility policy require 48 dp minimum touch targets (WCAG 2.5.5 AAA asks 44px).",
            wcagRef = "2.5.5 (AAA)",
        ),
        ChecklistItem(
            id = "interaction_02",
            section = SECTION_INTERACTION,
            title = "All functionality is reachable via keyboard or d-pad alone",
            oneLineRationale = "External keyboard users (including switch access) must be able to reach every interactive element without a pointer.",
            wcagRef = "2.1.1",
        ),
        ChecklistItem(
            id = "interaction_03",
            section = SECTION_INTERACTION,
            title = "Custom gestures have accessible alternatives",
            oneLineRationale = "Swipe-only actions must expose equivalent single-tap actions or custom accessibility actions for switch and keyboard users.",
            wcagRef = "2.5.1",
        ),
        ChecklistItem(
            id = "interaction_04",
            section = SECTION_INTERACTION,
            title = "Touch-and-hold actions have keyboard/tap alternatives",
            oneLineRationale = "Long-press shortcuts are inaccessible to many motor-impaired users; provide a menu or button with the same function.",
            wcagRef = "2.1.1",
        ),
        ChecklistItem(
            id = "interaction_05",
            section = SECTION_INTERACTION,
            title = "No content relies solely on motion or device sensors",
            oneLineRationale = "Shake-to-undo and tilt gestures are unusable for users with tremors or mounted devices; offer a static alternative.",
            wcagRef = "2.5.4",
        ),
        ChecklistItem(
            id = "interaction_06",
            section = SECTION_INTERACTION,
            title = "Authentication does not require cognitive tests that exclude users",
            oneLineRationale = "Image-based CAPTCHAs without audio alternatives block blind users; prefer SMS OTP or passkeys.",
            wcagRef = "3.3.8 (WCAG 2.2)",
        ),

        // ── Screen Reader ─────────────────────────────────────────────────────

        ChecklistItem(
            id = "sr_01",
            section = SECTION_SCREEN_READER,
            title = "TalkBack reading order matches visual/logical order",
            oneLineRationale = "When composables draw out of natural layout order, traversalIndex or traversalGroup must be set to impose the correct sequence.",
            wcagRef = "1.3.2",
        ),
        ChecklistItem(
            id = "sr_02",
            section = SECTION_SCREEN_READER,
            title = "Live regions announce dynamic content changes",
            oneLineRationale = "Status messages like 'Saved' or error counters must use LiveRegion so TalkBack speaks them without requiring focus.",
            wcagRef = "4.1.3",
        ),
        ChecklistItem(
            id = "sr_03",
            section = SECTION_SCREEN_READER,
            title = "Toggle / checkbox state is announced (checked / expanded)",
            oneLineRationale = "Custom toggles must expose their on/off state through the semantics API; default Compose switches do this automatically.",
            wcagRef = "4.1.2",
        ),
        ChecklistItem(
            id = "sr_04",
            section = SECTION_SCREEN_READER,
            title = "Custom views implement AccessibilityNodeInfoCompat correctly",
            oneLineRationale = "Canvas-drawn or fully custom views are invisible to the accessibility tree unless they explicitly populate AccessibilityNodeInfo.",
            wcagRef = "4.1.2",
        ),
        ChecklistItem(
            id = "sr_05",
            section = SECTION_SCREEN_READER,
            title = "Dialogs and bottom sheets trap focus when open",
            oneLineRationale = "TalkBack focus must stay inside a modal until dismissed; if it escapes, users can interact with obscured content behind it.",
            wcagRef = "2.4.3",
        ),
        ChecklistItem(
            id = "sr_06",
            section = SECTION_SCREEN_READER,
            title = "Image-based content has descriptive alt text",
            oneLineRationale = "Product images, screenshots, and graphs must have contentDescriptions that convey the same information as the visual.",
            wcagRef = "1.1.1",
        ),
        ChecklistItem(
            id = "sr_07",
            section = SECTION_SCREEN_READER,
            title = "Focus is moved to new content after navigation",
            oneLineRationale = "After a screen transition or dialog opens, programmatic focus should move to the first relevant element so TalkBack users are not left on a stale element.",
            wcagRef = "2.4.3",
        ),
    )

    /** All section names in display order. */
    val sections: List<String> = listOf(
        SECTION_CONTENT,
        SECTION_VISUAL,
        SECTION_INTERACTION,
        SECTION_SCREEN_READER,
    )

    /** Map from section name to its items, in checklist order. */
    val bySection: Map<String, List<ChecklistItem>> =
        sections.associateWith { section -> items.filter { it.section == section } }

    /** IDs for the "Quick pass" template — 8 high-impact items. */
    val quickPassIds: List<String> = listOf(
        "content_01", // contentDescriptions
        "content_04", // link text
        "visual_01",  // contrast AA
        "visual_03",  // color not sole indicator
        "interaction_01", // 48dp targets
        "interaction_02", // keyboard nav
        "sr_01",      // reading order
        "sr_02",      // live regions
    )

    /** IDs for the "Screen-reader focus" template. */
    val screenReaderFocusIds: List<String> = listOf(
        "sr_01",
        "sr_02",
        "sr_03",
        "sr_04",
        "sr_05",
        "sr_06",
        "sr_07",
        "content_01",
        "content_03",
    )
}
