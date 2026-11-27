# NoteApp (Android · Kotlin · Jetpack Compose · `.txt` Storage)

A clean, Material 3 Android note-taking app that stores each note as an individual `.txt` file in the app's private `filesDir/notes/` directory and supports full CRUD operations.

## Recommended Stack
- **Language**: Kotlin
- **UI**: Jetpack Compose + Material 3
- **Architecture**: MVVM (`NoteViewModel`) + Repository (`TxtNoteRepository`)
- **Storage**: Plain `.txt` files (`File(filesDir, "notes/<id>.txt")`) — no database or external storage permissions required.

## `.txt` File Format
Each note is written atomically as `<slug>_<id>.txt`:

```text
Title: Meeting Notes
Updated: 1732718717000
---
Discuss Q4 milestones and release checklist.
```

Plain `.txt` files without metadata headers are also supported when reading.

## Directory Structure
- `app/src/main/java/com/example/noteapp/data/model/Note.kt` — Note data model
- `app/src/main/java/com/example/noteapp/data/repository/TxtNoteRepository.kt` — `.txt` CRUD file repository
- `app/src/main/java/com/example/noteapp/ui/NoteViewModel.kt` — Reactive UI state & CRUD actions
- `app/src/main/java/com/example/noteapp/ui/screens/NoteListScreen.kt` — Searchable list/grid view + delete confirmation
- `app/src/main/java/com/example/noteapp/ui/screens/NoteEditorScreen.kt` — Create/edit screen with word/char counts
- `app/src/main/java/com/example/noteapp/ui/components/NoteCard.kt` — Material 3 card with `.txt` badge
- `app/src/main/java/com/example/noteapp/ui/theme/` — Material 3 colors, typography, and theme
- `app/src/test/java/com/example/noteapp/TxtNoteRepositoryTest.kt` — Unit tests for `.txt` CRUD operations

## Opening & Running
1. Open `/home/ritesh-coder/Documents/NoteApp` in **Android Studio** (Ladybug or newer).
2. Let Android Studio sync Gradle (it will download the Android Gradle Plugin and dependencies and generate a Gradle wrapper if needed).
3. Run on an Android emulator or device (`minSdk 24`, `targetSdk 35`).
