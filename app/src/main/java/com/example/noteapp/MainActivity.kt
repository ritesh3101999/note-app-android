package com.example.noteapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.noteapp.data.repository.TxtNoteRepository
import com.example.noteapp.ui.NoteViewModel
import com.example.noteapp.ui.screens.NoteEditorScreen
import com.example.noteapp.ui.screens.NoteListScreen
import com.example.noteapp.ui.theme.NoteAppTheme
import java.io.File

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val notesDirectory = File(filesDir, "notes")
        val repository = TxtNoteRepository(notesDir = notesDirectory)

        setContent {
            NoteAppTheme {
                val viewModel: NoteViewModel = viewModel(
                    factory = NoteViewModel.Factory(repository)
                )
                val uiState by viewModel.uiState.collectAsState()
                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(uiState.statusMessage) {
                    val message = uiState.statusMessage ?: return@LaunchedEffect
                    snackbarHostState.showSnackbar(message)
                    viewModel.clearStatusMessage()
                }

                if (uiState.isEditorOpen) {
                    NoteEditorScreen(
                        note = uiState.editingNote,
                        onBack = viewModel::closeEditor,
                        onSave = viewModel::saveNote,
                        onDelete = viewModel::deleteNote
                    )
                } else {
                    NoteListScreen(
                        uiState = uiState,
                        snackbarHostState = snackbarHostState,
                        onSearchQueryChange = viewModel::onSearchQueryChange,
                        onToggleLayout = viewModel::toggleLayoutMode,
                        onCreateNote = viewModel::openNewNote,
                        onOpenNote = viewModel::openNote,
                        onDeleteNote = viewModel::deleteNote
                    )
                }
            }
        }
    }
}
