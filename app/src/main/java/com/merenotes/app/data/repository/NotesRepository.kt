package com.merenotes.app.data.repository

import com.merenotes.app.data.local.NoteDao
import com.merenotes.app.data.local.NoteEntity
import com.merenotes.app.data.model.ChecklistItem
import com.merenotes.app.data.model.ChecklistSerializer
import com.merenotes.app.data.model.NoteCategory
import com.merenotes.app.data.model.NoteColor
import kotlinx.coroutines.flow.Flow

class NotesRepository(private val noteDao: NoteDao) {

    fun observeAllNotes(): Flow<List<NoteEntity>> = noteDao.observeAllNotes()

    suspend fun getNoteById(id: Long): NoteEntity? = noteDao.getNoteById(id)

    suspend fun saveNote(note: NoteEntity): Long {
        return if (note.id == 0L) {
            noteDao.insertNote(note)
        } else {
            noteDao.updateNote(note)
            note.id
        }
    }

    suspend fun deleteNoteById(id: Long) {
        noteDao.deleteNoteById(id)
    }

    suspend fun togglePinned(id: Long, currentlyPinned: Boolean) {
        noteDao.updatePinned(id, !currentlyPinned)
    }

    suspend fun toggleArchived(id: Long, currentlyArchived: Boolean) {
        noteDao.updateArchived(id, !currentlyArchived)
    }

    suspend fun updateColor(id: Long, colorKey: String) {
        noteDao.updateColor(id, colorKey)
    }

    suspend fun duplicateNote(note: NoteEntity): Long {
        val now = System.currentTimeMillis()
        val copy = note.copy(
            id = 0L,
            title = if (note.title.isBlank()) "Untitled Copy" else "${note.title} (Copy)",
            isPinned = false,
            createdAt = now,
            updatedAt = now
        )
        return noteDao.insertNote(copy)
    }

    suspend fun seedWelcomeNotesIfEmpty() {
        if (noteDao.getNoteCount() > 0) return
        val now = System.currentTimeMillis()
        val samples = listOf(
            NoteEntity(
                title = "Welcome to MereNotes",
                content = "Capture thoughts effortlessly. Tap any note to edit, long-press for quick actions, or switch between Masonry Grid and List view anytime.",
                tagsCsv = "welcome,tips",
                category = NoteCategory.PERSONAL.name,
                colorKey = NoteColor.AMBER.key,
                isPinned = true,
                createdAt = now - 3_600_000L,
                updatedAt = now - 300_000L
            ),
            NoteEntity(
                title = "Weekend Reset Checklist",
                content = "Keep things light and intentional this weekend.",
                checklistJson = ChecklistSerializer.encode(
                    listOf(
                        ChecklistItem(text = "Morning espresso & walk", isChecked = true),
                        ChecklistItem(text = "Clear desk & organize cables", isChecked = true),
                        ChecklistItem(text = "Read 30 pages before bed", isChecked = false),
                        ChecklistItem(text = "Plan Monday priorities", isChecked = false)
                    )
                ),
                tagsCsv = "routine,weekend",
                category = NoteCategory.TASKS.name,
                colorKey = NoteColor.SAGE.key,
                isPinned = true,
                createdAt = now - 7_200_000L,
                updatedAt = now - 1_800_000L
            ),
            NoteEntity(
                title = "Product Design Principles",
                content = "1. Clarity over clutter.\n2. Tactile, responsive motion.\n3. Typography that breathes.\n4. Respect dark mode & edge-to-edge screens.",
                tagsCsv = "design,ui",
                category = NoteCategory.WORK.name,
                colorKey = NoteColor.SKY.key,
                isPinned = false,
                createdAt = now - 86_400_000L,
                updatedAt = now - 14_400_000L
            ),
            NoteEntity(
                title = "App Idea: Quiet Focus Timer",
                content = "A minimal ambient timer with warm analog tones, zero notifications, and a gentle session journal at the end.",
                tagsCsv = "app,concept",
                category = NoteCategory.IDEAS.name,
                colorKey = NoteColor.LAVENDER.key,
                isPinned = false,
                createdAt = now - 172_800_000L,
                updatedAt = now - 43_200_000L
            )
        )
        noteDao.insertNotes(samples)
    }
}
