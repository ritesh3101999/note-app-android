package com.example.noteapp

import com.example.noteapp.data.repository.TxtNoteRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class TxtNoteRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun createReadUpdateDelete_roundTripsTxtFiles() = runTest {
        val repo = TxtNoteRepository(tempFolder.root)

        // Create
        val created = repo.createNote("Project Plan", "Step 1\nStep 2")
        assertTrue(created.fileName.endsWith(".txt"))
        assertTrue(File(tempFolder.root, created.fileName).exists())

        // Read
        val loaded = repo.getNoteById(created.id)
        assertNotNull(loaded)
        assertEquals("Project Plan", loaded?.title)
        assertEquals("Step 1\nStep 2", loaded?.content)

        val all = repo.getAllNotes()
        assertEquals(1, all.size)

        // Update
        val updated = repo.updateNote(created.id, "Project Plan v2", "Updated body")
        assertNotNull(updated)
        assertEquals("Project Plan v2", repo.getNoteById(created.id)?.title)
        assertEquals("Updated body", repo.getNoteById(created.id)?.content)

        // Delete
        assertTrue(repo.deleteNote(created.id))
        assertFalse(File(tempFolder.root, created.fileName).exists())
        assertNull(repo.getNoteById(created.id))
    }

    @Test
    fun getAllNotes_readsPlainExternalTxtFile() = runTest {
        val externalFile = File(tempFolder.root, "quick_memo.txt")
        externalFile.writeText("Plain text note without header", Charsets.UTF_8)

        val repo = TxtNoteRepository(tempFolder.root)
        val notes = repo.getAllNotes()

        assertEquals(1, notes.size)
        assertEquals("quick_memo", notes.first().title)
        assertEquals("Plain text note without header", notes.first().content)
    }
}
