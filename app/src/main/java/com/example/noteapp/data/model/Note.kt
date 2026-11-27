package com.example.noteapp.data.model

/**
 * Represents a single note persisted as a `.txt` file on disk.
 *
 * @property id Unique identifier matching the `<id>.txt` filename stem.
 * @property title Display title of the note.
 * @property content Plain-text body of the note.
 * @property updatedAt Last modified timestamp in epoch milliseconds.
 * @property fileName Concrete `.txt` filename on disk (e.g. `note_abc123.txt`).
 */
data class Note(
    val id: String,
    val title: String,
    val content: String,
    val updatedAt: Long,
    val fileName: String = "$id.txt"
)
