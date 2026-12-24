package com.example.notely.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.notely.data.repository.NotesRepository
import com.example.notely.data.settings.SettingsRepository
import com.example.notely.domain.AppSettings
import com.example.notely.domain.Note
import com.example.notely.domain.NoteSort
import com.example.notely.domain.NoteTemplate
import com.example.notely.domain.NoteTemplates
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class NotesViewModel @Inject constructor(
    private val repository: NotesRepository,
    private val settingsRepository: SettingsRepository,
    private val syncManager: com.example.notely.sync.SyncManager
) : ViewModel() {

    private val query = MutableStateFlow("")

    /** The search box and the Labels screen both drive this, so the two can never disagree. */
    val queryText: StateFlow<String> = query.asStateFlow()

    val labels: StateFlow<List<Pair<String, Int>>> = repository.observeLabels()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    val notes: StateFlow<List<Note>> = combine(settings, query) { s, q -> s to q }
        .flatMapLatest { (s, q) ->
            if (q.isBlank()) repository.observeActive(s.sort) else repository.search(q)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val archived: StateFlow<List<Note>> = repository.observeArchived()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val trash: StateFlow<List<Note>> = repository.observeTrash()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setQuery(value: String) {
        query.value = value
    }
    /**
     * Runs when the notes screen comes up: a sync if the account is signed in, otherwise just a
     * refresh of what the UI shows. A signed-out or unconfigured build does nothing at all.
     */
    fun onForeground() = viewModelScope.launch {
        syncManager.refresh()
        val state = syncManager.state.value
        if (state.configured && state.signedIn) syncManager.syncNow()
    }

    fun setCardStyle(note: Note, styleId: String?) =
        viewModelScope.launch { repository.setCardStyle(note.id, styleId) }

    fun setStyleMode(mode: com.example.notely.domain.StyleMode) =
        viewModelScope.launch { settingsRepository.setStyleMode(mode) }

    fun setSingleStyle(style: com.example.notely.domain.NoteStyleId) =
        viewModelScope.launch { settingsRepository.setSingleStyle(style) }

    fun setLayout(layout: com.example.notely.domain.ListLayout) =
        viewModelScope.launch { settingsRepository.setLayout(layout) }

    fun setSort(sort: NoteSort) = viewModelScope.launch { settingsRepository.setSort(sort) }

    fun toggleLayout() = viewModelScope.launch {
        val next = if (settings.value.layout == com.example.notely.domain.ListLayout.TWO_COLUMN) {
            com.example.notely.domain.ListLayout.SINGLE
        } else {
            com.example.notely.domain.ListLayout.TWO_COLUMN
        }
        settingsRepository.setLayout(next)
    }

    fun togglePin(note: Note) = viewModelScope.launch { repository.setPinned(note.id, !note.pinned) }

    fun archive(note: Note) = viewModelScope.launch { repository.setArchived(note.id, true) }

    fun trash(note: Note) = viewModelScope.launch { repository.trash(note.id) }

    fun unarchive(note: Note) = viewModelScope.launch { repository.setArchived(note.id, false) }

    fun restore(note: Note) = viewModelScope.launch { repository.restore(note.id) }

    fun deleteForever(note: Note) = viewModelScope.launch { repository.deleteForever(note.id) }

    /** Clearing the trash is something he does on purpose, from the trash screen, after being asked. */
    fun emptyTrash(notes: List<Note>) = viewModelScope.launch {
        notes.forEach { repository.deleteForever(it.id) }
    }

    /** The 30-day purge, run whenever the trash is opened. */

    /** Creates a note from a template and hands its id back so the screen can open it. */
    fun create(template: NoteTemplate = NoteTemplate.BLANK, onCreated: (String) -> Unit) =
        viewModelScope.launch {
            val draft = NoteTemplates.build(template)
            val note = repository.create(
                title = draft.title,
                body = draft.body,
                checklist = draft.checklist
            )
            // A new note starts plain: paper and ink, with the style changeable from the editor.
            repository.setCardStyle(note.id, "plain")
            onCreated(note.id)
        }
}
