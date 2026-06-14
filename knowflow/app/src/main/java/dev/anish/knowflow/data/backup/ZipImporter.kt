package dev.anish.knowflow.data.backup

import dev.anish.knowflow.data.repo.NoteRepository
import dev.anish.knowflow.domain.MarkdownExport
import java.io.InputStream
import java.util.zip.ZipInputStream
import javax.inject.Inject

class ZipImporter @Inject constructor(
    private val repository: NoteRepository,
) {

    /**
     * Reads a zip [InputStream], parses each `.md` entry via
     * [MarkdownExport.fromMarkdown], and inserts through the repository so that
     * links and tags are re-resolved. A corrupt or unparseable entry is skipped;
     * the remaining entries still import.
     *
     * @return the number of notes successfully imported
     */
    suspend fun importFromStream(inputStream: InputStream): Int {
        var count = 0
        ZipInputStream(inputStream.buffered()).use { zis ->
            while (true) {
                val entry = try {
                    zis.nextEntry
                } catch (_: Exception) {
                    break // central directory unreadable past this point
                } ?: break

                try {
                    if (!entry.isDirectory && entry.name.endsWith(".md", ignoreCase = true)) {
                        val text = zis.readBytes().toString(Charsets.UTF_8)
                        val exported = MarkdownExport.fromMarkdown(text)
                        if (exported != null) {
                            repository.importNote(exported)
                            count++
                        }
                    }
                } catch (_: Exception) {
                    // corrupt entry data — skip it, keep importing the rest
                }
                try {
                    zis.closeEntry()
                } catch (_: Exception) {
                    // stream unrecoverable; the next nextEntry call will end the loop
                }
            }
        }
        return count
    }
}
