package com.example.noteapp.data.repository

import com.example.noteapp.data.model.Note
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * File-backed repository storing every note as an individual `.txt` file inside [notesDir].
 *
 * File format:
 * ```
 * Title: <Single-line title>
 * Updated: <Epoch milliseconds>
 * ---
 * <Plain-text content>
 * ```
 * Plain `.txt` files without this header are also readable and fall back to filename + mtime.
 */
class TxtNoteRepository(
    private val notesDir: File,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {

    init {
        if (!notesDir.exists()) {
            notesDir.mkdirs()
        }
    }

    /** Returns all `.txt` notes sorted with the most recently updated first. */
    suspend fun getAllNotes(): List<Note> = withContext(ioDispatcher) {
        if (!notesDir.exists()) return@withContext emptyList()
        notesDir.listFiles { file -> file.isFile && file.extension.equals("txt", ignoreCase = true) }
            .orEmpty()
            .mapNotNull { file -> runCatching { parseFile(file) }.getOrNull() }
            .sortedByDescending { it.updatedAt }
    }

    /** Reads a single note by [id], or returns null if it does not exist. */
    suspend fun getNoteById(id: String): Note? = withContext(ioDispatcher) {
        val file = resolveSafeFile(id) ?: return@withContext null
        if (!file.isFile) return@withContext null
        runCatching { parseFile(file) }.getOrNull()
    }

    /** Creates a new `.txt` file for the given [title] and [content] and returns the saved [Note]. */
    suspend fun createNote(title: String, content: String): Note = withContext(ioDispatcher) {
        val cleanTitle = normalizeTitle(title, content)
        val id = buildNoteId(cleanTitle)
        val file = resolveSafeFile(id)
            ?: throw IllegalStateException("Unable to resolve safe file path for note id: $id")
        val note = Note(
            id = id,
            title = cleanTitle,
            content = content,
            updatedAt = System.currentTimeMillis(),
            fileName = file.name
        )
        writeNoteAtomically(file, note)
        note
    }

    /** Updates an existing `.txt` note identified by [id], returning the updated [Note] or null. */
    suspend fun updateNote(id: String, title: String, content: String): Note? = withContext(ioDispatcher) {
        val file = resolveSafeFile(id) ?: return@withContext null
        if (!file.isFile) return@withContext null
        val updated = Note(
            id = id,
            title = normalizeTitle(title, content),
            content = content,
            updatedAt = System.currentTimeMillis(),
            fileName = file.name
        )
        writeNoteAtomically(file, updated)
        updated
    }

    /** Deletes the `.txt` file for [id]. Returns true if the file was removed. */
    suspend fun deleteNote(id: String): Boolean = withContext(ioDispatcher) {
        val file = resolveSafeFile(id) ?: return@withContext false
        file.isFile && file.delete()
    }

    private fun resolveSafeFile(id: String): File? {
        if (id.isBlank() || !SAFE_ID_REGEX.matches(id)) return null
        if (!notesDir.exists()) notesDir.mkdirs()
        val candidate = File(notesDir, "$id.txt")
        val dirCanonical = notesDir.canonicalPath
        val fileCanonical = candidate.canonicalPath
        if (!fileCanonical.startsWith("$dirCanonical${File.separator}")) return null
        return candidate
    }

    private fun writeNoteAtomically(target: File, note: Note) {
        if (!notesDir.exists()) notesDir.mkdirs()
        val serialized = serialize(note)
        val tempFile = File(notesDir, ".${note.id}.tmp")
        tempFile.writeText(serialized, Charsets.UTF_8)
        if (!tempFile.renameTo(target)) {
            target.writeText(serialized, Charsets.UTF_8)
            tempFile.delete()
        }
    }

    private fun serialize(note: Note): String {
        val singleLineTitle = note.title.replace("\r", " ").replace("\n", " ").trim()
        return buildString {
            append(TITLE_PREFIX).append(singleLineTitle).append('\n')
            append(UPDATED_PREFIX).append(note.updatedAt).append('\n')
            append(HEADER_SEPARATOR).append('\n')
            append(note.content)
        }
    }

    private fun parseFile(file: File): Note {
        val raw = file.readText(Charsets.UTF_8)
        val normalized = raw.replace("\r\n", "\n")
        val lines = normalized.split('\n')
        val id = file.nameWithoutExtension

        if (lines.size >= 3 &&
            lines[0].startsWith(TITLE_PREFIX) &&
            lines[1].startsWith(UPDATED_PREFIX) &&
            lines[2] == HEADER_SEPARATOR
        ) {
            val title = lines[0].removePrefix(TITLE_PREFIX).trim().ifBlank { "Untitled" }
            val updatedAt = lines[1].removePrefix(UPDATED_PREFIX).trim().toLongOrNull()
                ?: file.lastModified()
            val content = lines.drop(3).joinToString("\n")
            return Note(
                id = id,
                title = title,
                content = content,
                updatedAt = updatedAt,
                fileName = file.name
            )
        }

        // Support plain external .txt files without metadata headers.
        return Note(
            id = id,
            title = id.ifBlank { "Untitled" },
            content = normalized,
            updatedAt = file.lastModified(),
            fileName = file.name
        )
    }

    private fun normalizeTitle(title: String, content: String): String {
        val trimmed = title.replace("\r", " ").replace("\n", " ").trim()
        if (trimmed.isNotEmpty()) return trimmed
        val firstLine = content.lineSequence().firstOrNull { it.isNotBlank() }?.trim()
        return firstLine?.take(40)?.ifBlank { "Untitled Note" } ?: "Untitled Note"
    }

    private fun buildNoteId(title: String): String {
        val slug = title.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(24)
            .ifBlank { "note" }
        val suffix = UUID.randomUUID().toString().replace("-", "").take(8)
        return "${slug}_$suffix"
    }

    private companion object {
        const val TITLE_PREFIX = "Title: "
        const val UPDATED_PREFIX = "Updated: "
        const val HEADER_SEPARATOR = "---"
        val SAFE_ID_REGEX = Regex("^[a-zA-Z0-9_-]+$")
    }
}
