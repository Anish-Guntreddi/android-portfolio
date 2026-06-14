package dev.anish.accesscheck.data.db

/** Pass/fail status of a single checklist item within an audit. */
enum class ItemStatus {
    /** Not yet evaluated. */
    PENDING,
    /** The criterion is met. */
    PASS,
    /** The criterion is not met. */
    FAIL,
    /** Not applicable to this app or screen. */
    NA,
}
