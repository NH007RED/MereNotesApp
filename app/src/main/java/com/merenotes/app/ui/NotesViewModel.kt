package com.merenotes.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.merenotes.app.data.local.MereNotesDatabase
import com.merenotes.app.data.local.NoteEntity
import com.merenotes.app.data.model.ChecklistItem
import com.merenotes.app.data.model.ChecklistSerializer
import com.merenotes.app.data.model.NoteCategory
import com.merenotes.app.data.model.NoteColor
import com.merenotes.app.data.model.TagSerializer
import com.merenotes.app.data.repository.NotesRepository
import com.merenotes.app.data.repository.PreferencesRepository
import com.merenotes.app.data.repository.ThemeMode
import com.merenotes.app.data.repository.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class NoteFilter(val label: String) {
    ALL("All"),
    PINNED("Pinned"),
    WORK("Work"),
    PERSONAL("Personal"),
    IDEAS("Ideas"),
    TASKS("Tasks"),
    JOURNAL("Journal"),
    ARCHIVE("Archive")
}

data class HomeUiState(
    val notes: List<NoteEntity> = emptyList(),
    val pinnedNotes: List<NoteEntity> = emptyList(),
    val otherNotes: List<NoteEntity> = emptyList(),
    val totalActiveCount: Int = 0,
    val totalPinnedCount: Int = 0,
    val totalArchivedCount: Int = 0,
    val searchQuery: String = "",
    val activeFilter: NoteFilter = NoteFilter.ALL,
    val preferences: UserPreferences = UserPreferences()
)

class NotesViewModel(application: Application) : AndroidViewModel(application) {

    private val database = MereNotesDatabase.getInstance(application)
    private val repository = NotesRepository(database.noteDao())
    private val prefsRepository = PreferencesRepository(application)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeFilter = MutableStateFlow(NoteFilter.ALL)
    val activeFilter: StateFlow<NoteFilter> = _activeFilter.asStateFlow()

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeAllNotes(),
        _searchQuery,
        _activeFilter,
        prefsRepository.preferencesFlow
    ) { allNotes, query, filter, prefs ->
        val activeNotes = allNotes.filter { !it.isArchived }
        val archivedNotes = allNotes.filter { it.isArchived }

        val byFilter = when (filter) {
            NoteFilter.ALL -> activeNotes
            NoteFilter.PINNED -> activeNotes.filter { it.isPinned }
            NoteFilter.ARCHIVE -> archivedNotes
            NoteFilter.WORK -> activeNotes.filter { it.category == NoteCategory.WORK.name }
            NoteFilter.PERSONAL -> activeNotes.filter { it.category == NoteCategory.PERSONAL.name }
            NoteFilter.IDEAS -> activeNotes.filter { it.category == NoteCategory.IDEAS.name }
            NoteFilter.TASKS -> activeNotes.filter { it.category == NoteCategory.TASKS.name }
            NoteFilter.JOURNAL -> activeNotes.filter { it.category == NoteCategory.JOURNAL.name }
        }

        val trimmedQuery = query.trim()
        val filtered = if (trimmedQuery.isEmpty()) {
            byFilter
        } else {
            byFilter.filter { note ->
                note.title.contains(trimmedQuery, ignoreCase = true) ||
                    note.content.contains(trimmedQuery, ignoreCase = true) ||
                    note.tagsCsv.contains(trimmedQuery, ignoreCase = true) ||
                    note.checklistJson.contains(trimmedQuery, ignoreCase = true)
            }
        }

        val pinned = if (filter == NoteFilter.ARCHIVE) emptyList() else filtered.filter { it.isPinned }
        val others = if (filter == NoteFilter.ARCHIVE) filtered else filtered.filter { !it.isPinned }

        HomeUiState(
            notes = filtered,
            pinnedNotes = pinned,
            otherNotes = others,
            totalActiveCount = activeNotes.size,
            totalPinnedCount = activeNotes.count { it.isPinned },
            totalArchivedCount = archivedNotes.size,
            searchQuery = query,
            activeFilter = filter,
            preferences = prefs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    init {
        viewModelScope.launch {
            repository.seedWelcomeNotesIfEmpty()
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onFilterChange(filter: NoteFilter) {
        _activeFilter.value = filter
    }

    fun toggleViewMode() {
        val current = uiState.value.preferences.isGridView
        viewModelScope.launch {
            prefsRepository.setGridView(!current)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            prefsRepository.setThemeMode(mode)
        }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setDynamicColor(enabled)
        }
    }

    fun togglePinned(note: NoteEntity) {
        viewModelScope.launch {
            repository.togglePinned(note.id, note.isPinned)
        }
    }

    fun toggleArchived(note: NoteEntity) {
        viewModelScope.launch {
            repository.toggleArchived(note.id, note.isArchived)
        }
    }

    fun updateNoteColor(noteId: Long, color: NoteColor) {
        viewModelScope.launch {
            repository.updateColor(noteId, color.key)
        }
    }

    fun duplicateNote(note: NoteEntity) {
        viewModelScope.launch {
            repository.duplicateNote(note)
        }
    }

    fun deleteNote(noteId: Long) {
        viewModelScope.launch {
            repository.deleteNoteById(noteId)
        }
    }

    suspend fun loadNote(noteId: Long): NoteEntity? = repository.getNoteById(noteId)

    fun saveNote(
        id: Long,
        title: String,
        content: String,
        checklist: List<ChecklistItem>,
        tags: List<String>,
        category: NoteCategory,
        color: NoteColor,
        isPinned: Boolean,
        isArchived: Boolean,
        createdAt: Long,
        onSaved: (Long) -> Unit = {}
    ) {
        val cleanTitle = title.trim()
        val cleanContent = content.trimEnd()
        val cleanChecklist = checklist.filter { it.text.isNotBlank() }

        // Do not persist completely empty new notes
        if (id == 0L && cleanTitle.isEmpty() && cleanContent.isEmpty() && cleanChecklist.isEmpty()) {
            onSaved(0L)
            return
        }

        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val entity = NoteEntity(
                id = id,
                title = cleanTitle,
                content = cleanContent,
                checklistJson = ChecklistSerializer.encode(cleanChecklist),
                tagsCsv = TagSerializer.encode(tags),
                category = category.name,
                colorKey = color.key,
                isPinned = isPinned,
                isArchived = isArchived,
                createdAt = if (id == 0L) now else createdAt,
                updatedAt = now
            )
            val savedId = repository.saveNote(entity)
            onSaved(savedId)
        }
    }
}
