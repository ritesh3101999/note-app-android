package com.example.noteapp.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.noteapp.data.model.Note
import com.example.noteapp.data.repository.TxtNoteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NoteUiState(
    val notes: List<Note> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = true,
    val isEditorOpen: Boolean = false,
    val editingNote: Note? = null,
    val isGridLayout: Boolean = false,
    val statusMessage: String? = null
) {
    val filteredNotes: List<Note>
        get() {
            val q = searchQuery.trim()
            if (q.isEmpty()) return notes
            return notes.filter { note ->
                note.title.contains(q, ignoreCase = true) ||
                    note.content.contains(q, ignoreCase = true) ||
                    note.fileName.contains(q, ignoreCase = true)
            }
        }
}

class NoteViewModel(
    private val repository: TxtNoteRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(NoteUiState())
    val uiState: StateFlow<NoteUiState> = _uiState.asStateFlow()

    init {
        loadNotes()
    }

    fun loadNotes() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val loaded = repository.getAllNotes()
            _uiState.update { it.copy(notes = loaded, isLoading = false) }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun toggleLayoutMode() {
        _uiState.update { it.copy(isGridLayout = !it.isGridLayout) }
    }

    fun openNewNote() {
        _uiState.update { it.copy(isEditorOpen = true, editingNote = null) }
    }

    fun openNote(note: Note) {
        _uiState.update { it.copy(isEditorOpen = true, editingNote = note) }
    }

    fun closeEditor() {
        _uiState.update { it.copy(isEditorOpen = false, editingNote = null) }
    }

    fun saveNote(existingId: String?, title: String, content: String) {
        if (title.isBlank() && content.isBlank()) {
            _uiState.update { it.copy(statusMessage = "Cannot save an empty note") }
            return
        }
        viewModelScope.launch {
            val saved = if (existingId == null) {
                repository.createNote(title = title, content = content)
            } else {
                repository.updateNote(id = existingId, title = title, content = content)
                    ?: repository.createNote(title = title, content = content)
            }
            val updatedList = repository.getAllNotes()
            val verb = if (existingId == null) "Created" else "Updated"
            _uiState.update {
                it.copy(
                    notes = updatedList,
                    isEditorOpen = false,
                    editingNote = null,
                    statusMessage = "$verb ${saved.fileName}"
                )
            }
        }
    }

    fun deleteNote(note: Note) {
        viewModelScope.launch {
            val deleted = repository.deleteNote(note.id)
            val updatedList = repository.getAllNotes()
            _uiState.update {
                it.copy(
                    notes = updatedList,
                    isEditorOpen = false,
                    editingNote = null,
                    statusMessage = if (deleted) {
                        "Deleted ${note.fileName}"
                    } else {
                        "Could not delete ${note.fileName}"
                    }
                )
            }
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    class Factory(private val repository: TxtNoteRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(NoteViewModel::class.java)) {
                return NoteViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
