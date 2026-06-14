package dev.anish.knowflow.data.backup

import android.content.Context
import dev.anish.knowflow.data.db.TagDao
import dev.anish.knowflow.data.repo.NoteRepository
import dev.anish.knowflow.domain.ExportedNote
import dev.anish.knowflow.domain.MarkdownExport
import kotlinx.coroutines.flow.first
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.inject.Inject

class ZipExporter @Inject constructor(
    private val repository: NoteRepository,
    private val tagDao: TagDao,
) {

    /**
     * Writes all notes to a zip file under [outputDir] named
     * `knowflow-export-<timestamp>.zip`.
     *
     * @return the written [File]
     */
    suspend fun exportToDir(context: Context, outputDir: File): File {
        outputDir.mkdirs()
        val timestamp = System.currentTimeMillis()
        val zipFile = File(outputDir, "knowflow-export-$timestamp.zip")

        val notesWithTags = repository.observeAllNotes().first()

        ZipOutputStream(zipFile.outputStream().buffered()).use { zos ->
            for (nwt in notesWithTags) {
                val note = nwt.note
                val tags = nwt.tags.map { it.name }
                val exported = ExportedNote(
                    title = note.title,
                    body = note.body,
                    tags = tags,
                    createdAt = note.createdAt,
                    updatedAt = note.updatedAt,
                    isFavorite = note.isFavorite,
                )
                val entryName = sanitizeFilename(note.title, note.id) + ".md"
                zos.putNextEntry(ZipEntry(entryName))
                zos.write(MarkdownExport.toMarkdown(exported).toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
        }

        return zipFile
    }

    companion object {
        /** Keep only alnum, dash, underscore, space; trim; fallback to "note". */
        fun sanitizeFilename(title: String, id: Long): String {
            val sanitized = title.replace(Regex("[^a-zA-Z0-9\\-_ ]"), "").trim()
            val base = sanitized.ifEmpty { "note" }
            return "$base-$id"
        }
    }
}
