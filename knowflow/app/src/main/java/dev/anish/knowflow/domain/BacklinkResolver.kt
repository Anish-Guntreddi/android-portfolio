package dev.anish.knowflow.domain

/** Lightweight projection of a note for link resolution. */
data class NoteRef(
    val id: Long,
    val title: String,
    val outgoingLinkTitles: List<String>,
)

/**
 * Resolves which notes link to a target note. Matching is case-insensitive on
 * the target's title; the target itself is never its own backlink.
 */
object BacklinkResolver {

    fun resolve(allNotes: List<NoteRef>, target: NoteRef): List<NoteRef> {
        val wanted = target.title.trim().lowercase()
        if (wanted.isEmpty()) return emptyList()
        return allNotes.filter { note ->
            note.id != target.id &&
                note.outgoingLinkTitles.any { it.trim().lowercase() == wanted }
        }
    }
}
