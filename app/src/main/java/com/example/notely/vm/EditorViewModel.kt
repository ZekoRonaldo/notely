package com.example.notely.vm

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.notely.ai.AiAction
import com.example.notely.ai.AiError
import com.example.notely.ai.GeminiClient
import com.example.notely.data.repository.NotesRepository
import com.example.notely.data.settings.SettingsRepository
import com.example.notely.util.SecureKeyStore
import com.example.notely.domain.ChecklistItem
import com.example.notely.domain.Note
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

data class EditorUiState(
    val id: String = "",
    val title: String = "",
    val body: String = "",
    val checklist: List<ChecklistItem> = emptyList(),
    val labels: List<String> = emptyList(),
    /** The old palette ordinal, carried through so an older note keeps its value. */
    val color: Int = 0,
    /** The old style ordinal, carried through so an older note keeps its value. */
    val style: Int = 0,
    /** The card style this note resolved to, so the editor can wear the same paper. */
    val cardStyle: String? = null,
    /** The stored extra fields a few styles print, as JSON. */
    val styleMeta: String? = null,
    /** The note's formatting as stored JSON, or null when it is plain text. */
    val richSpans: String? = null,
    /** When the note was last saved, so a style that prints a date prints the right one. */
    val updatedAt: Long = 0L,
    val pinned: Boolean = false,
    val loaded: Boolean = false,
    val wordCount: Int = 0,
    val charCount: Int = 0,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false
)

/** Everything the AI sheet needs to render. */
sealed interface AiUi {
    data object Hidden : AiUi
    data object Actions : AiUi
    data class NeedsKey(val action: AiAction) : AiUi
    data class Consent(val action: AiAction, val language: String?) : AiUi
    data class Running(val action: AiAction, val original: String, val result: String) : AiUi
    data class Done(val action: AiAction, val original: String, val result: String) : AiUi
    data class Failed(val action: AiAction, val message: String, val needsKey: Boolean = false) : AiUi
}

@HiltViewModel
class EditorViewModel @Inject constructor(
    private val repository: NotesRepository,
    private val geminiClient: GeminiClient,
    private val secureKeyStore: SecureKeyStore,
    private val settingsRepository: SettingsRepository,
    private val syncScheduler: com.example.notely.sync.SyncScheduler,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val noteId: String = savedStateHandle.get<String>("noteId") ?: ""

    private val _state = MutableStateFlow(EditorUiState(id = noteId))
    val state: StateFlow<EditorUiState> = _state

    /** How the editor behaves, live: a switch in Settings takes effect without reopening the note. */
    val settings: StateFlow<com.example.notely.domain.AppSettings> = settingsRepository.settings
        .stateIn(
            viewModelScope,
            kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5_000),
            com.example.notely.domain.AppSettings()
        )

    private var autosaveJob: Job? = null
    private val undoStack = ArrayDeque<Triple<String, String, String?>>()
    private val redoStack = ArrayDeque<Triple<String, String, String?>>()

    init {
        viewModelScope.launch {
            repository.observeNote(noteId).collect { note ->
                if (note != null && !_state.value.loaded) {
                    _state.value = _state.value.copy(
                        title = note.title,
                        body = note.body,
                        checklist = note.checklist,
                        labels = note.labels,
                        color = note.color,
                        style = note.style,
                        cardStyle = note.cardStyle,
                        styleMeta = note.styleMeta,
                        updatedAt = note.updatedAt,
                        pinned = note.pinned,
                        loaded = true
                    ).withCounts()
                    persistedStyle = note.cardStyle
                    persistedMeta = note.styleMeta
                    persistedRich = note.richSpans
                }
            }
        }
    }

    /** How many times [query] appears in the note, for the find dialog's counter. */
    fun countMatches(query: String): Int = com.example.notely.domain.FindReplace.count(_state.value.body, query)

    /** Replaces every match as one undoable edit, with the formatting moved along with the text. */
    fun replaceAll(
        query: String,
        replacement: String,
        caseSensitive: Boolean = false,
        wholeWord: Boolean = false
    ): Int {
        val current = _state.value
        val found = com.example.notely.domain.FindReplace.matches(current.body, query, caseSensitive, wholeWord)
        val (nextBody, replaced) = com.example.notely.domain.FindReplace.replaceAll(
            current.body, query, replacement, caseSensitive, wholeWord
        )
        if (replaced == 0) return 0
        val rich = com.example.notely.domain.RichSpansJson.decode(current.richSpans, current.body.length)
        val shifted = com.example.notely.domain.FindReplace.shiftForReplacements(rich, found, replacement.length)
        setBodyWithFormatting(nextBody, com.example.notely.domain.RichSpansJson.encode(shifted, nextBody.length))
        return replaced
    }

    /** Replaces the first match at or after [fromIndex], as one undoable edit. */
    fun replaceFirst(
        query: String,
        replacement: String,
        fromIndex: Int = 0,
        caseSensitive: Boolean = false,
        wholeWord: Boolean = false
    ): Int {
        val current = _state.value
        val found = com.example.notely.domain.FindReplace.matches(current.body, query, caseSensitive, wholeWord)
            .firstOrNull { it.first >= fromIndex } ?: return 0
        val (nextBody, replaced) = com.example.notely.domain.FindReplace.replaceFirst(
            current.body, query, replacement, fromIndex, caseSensitive, wholeWord
        )
        if (replaced == 0) return 0
        val rich = com.example.notely.domain.RichSpansJson.decode(current.richSpans, current.body.length)
        val shifted = com.example.notely.domain.FindReplace.shiftForReplacements(rich, listOf(found), replacement.length)
        setBodyWithFormatting(nextBody, com.example.notely.domain.RichSpansJson.encode(shifted, nextBody.length))
        return replaced
    }

    fun setTitle(value: String) = edit(value, _state.value.body)

    fun setBody(value: String) = edit(_state.value.title, value)

    /**
     * A body edit together with the formatting that now belongs to it. Text and spans are saved as
     * one change and undone as one change, which is what the spec asks of undo.
     */
    fun setBodyWithFormatting(value: String, richJson: String?) {
        val current = _state.value
        if (current.body == value && current.richSpans == richJson) return
        undoStack.addLast(Triple(current.title, current.body, current.richSpans))
        if (undoStack.size > 100) undoStack.removeFirst()
        redoStack.clear()
        _state.value = current.copy(
            body = value,
            richSpans = richJson,
            canUndo = true,
            canRedo = false
        ).withCounts()
        scheduleAutosave()
    }

    /** Formatting only, for a command that changes no characters. */
    fun setRichSpansOnly(richJson: String?) {
        val current = _state.value
        if (current.richSpans == richJson) return
        undoStack.addLast(Triple(current.title, current.body, current.richSpans))
        if (undoStack.size > 100) undoStack.removeFirst()
        redoStack.clear()
        _state.value = current.copy(richSpans = richJson, canUndo = true, canRedo = false)
        scheduleAutosave()
    }

    private fun edit(title: String, body: String) {
        val current = _state.value
        if (current.title == title && current.body == body) return
        undoStack.addLast(Triple(current.title, current.body, current.richSpans))
        if (undoStack.size > 100) undoStack.removeFirst()
        redoStack.clear()
        _state.value = current.copy(title = title, body = body, canUndo = true, canRedo = false).withCounts()
        scheduleAutosave()
    }

    fun undo() {
        val previous = undoStack.removeLastOrNull() ?: return
        val current = _state.value
        redoStack.addLast(Triple(current.title, current.body, current.richSpans))
        _state.value = current.copy(
            title = previous.first,
            body = previous.second,
            richSpans = previous.third,
            canUndo = undoStack.isNotEmpty(),
            canRedo = true
        ).withCounts()
        scheduleAutosave()
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        val current = _state.value
        undoStack.addLast(Triple(current.title, current.body, current.richSpans))
        _state.value = current.copy(
            title = next.first,
            body = next.second,
            richSpans = next.third,
            canUndo = true,
            canRedo = redoStack.isNotEmpty()
        ).withCounts()
        scheduleAutosave()
    }

    fun addChecklistItem(text: String) {
        if (text.isBlank()) return
        _state.value = _state.value.copy(
            checklist = _state.value.checklist + ChecklistItem(
                id = java.util.UUID.randomUUID().toString(),
                text = text.trim()
            )
        )
        scheduleAutosave()
    }

    fun setChecklistText(id: String, text: String) {
        _state.value = _state.value.copy(
            checklist = _state.value.checklist.map { if (it.id == id) it.copy(text = text) else it }
        )
        scheduleAutosave()
    }

    fun toggleChecklistItem(id: String) {
        _state.value = _state.value.copy(
            checklist = _state.value.checklist.map { if (it.id == id) it.copy(checked = !it.checked) else it }
        )
        scheduleAutosave()
    }

    fun removeChecklistItem(id: String) {
        _state.value = _state.value.copy(checklist = _state.value.checklist.filterNot { it.id == id })
        scheduleAutosave()
    }

    fun addLabel(label: String) {
        val clean = label.trim().removePrefix("#")
        if (clean.isBlank()) return
        if (_state.value.labels.any { it.equals(clean, ignoreCase = true) }) return
        _state.value = _state.value.copy(labels = _state.value.labels + clean)
        scheduleAutosave()
    }

    fun removeLabel(label: String) {
        _state.value = _state.value.copy(labels = _state.value.labels.filterNot { it.equals(label, ignoreCase = true) })
        scheduleAutosave()
    }

    /** Writes the extra style fields, leaving the rest of the note alone. */
    fun setStyleMeta(json: String?) {
        _state.value = _state.value.copy(styleMeta = json)
        scheduleAutosave()
    }

    /** Sets the note's own style, or null to let the app choose. */
    fun setCardStyle(styleId: String?) {
        _state.value = _state.value.copy(cardStyle = styleId)
        scheduleAutosave()
    }

    fun togglePin() {
        _state.value = _state.value.copy(pinned = !_state.value.pinned)
        viewModelScope.launch { repository.setPinned(noteId, _state.value.pinned) }
    }

    fun trash(onDone: () -> Unit) = viewModelScope.launch {
        repository.trash(noteId)
        onDone()
    }

    /** Saves right away, for leaving the screen. */
    fun saveNow() {
        autosaveJob?.cancel()
        viewModelScope.launch { persist() }
    }


    // ---- AI -------------------------------------------------------------------

    private val _ai = MutableStateFlow<AiUi>(AiUi.Hidden)
    val ai: StateFlow<AiUi> = _ai

    private var aiJob: Job? = null
    private var lastAction: AiAction? = null
    private var lastLanguage: String? = null
    private var lastInstruction: String? = null

    fun openAi() {
        _ai.value = if (secureKeyStore.hasGeminiKey()) AiUi.Actions else AiUi.NeedsKey(AiAction.ENHANCE)
    }

    /**
     * A key pasted inside the AI sheet. It goes to the same encrypted store Settings writes to, and
     * the action he was trying carries on: no key is ever shown back to him.
     */
    fun saveGeminiKey(key: String) {
        val trimmed = key.trim()
        if (trimmed.isEmpty()) return
        secureKeyStore.setGeminiKey(trimmed)
        val pending = _ai.value
        if (pending is AiUi.NeedsKey) {
            chooseAction(pending.action)
        } else {
            _ai.value = AiUi.Actions
        }
    }

    fun closeAi() {
        aiJob?.cancel()
        _ai.value = AiUi.Hidden
    }

    fun chooseAction(action: AiAction, language: String? = null) {
        if (!secureKeyStore.hasGeminiKey()) {
            _ai.value = AiUi.NeedsKey(action)
            return
        }
        lastAction = action
        lastLanguage = language
        if (!secureKeyStore.hasAiConsent()) {
            _ai.value = AiUi.Consent(action, language)
        } else {
            runAction(action, language)
        }
    }

    fun acceptConsentAndRun() {
        val action = lastAction ?: return
        secureKeyStore.setAiConsent(true)
        runAction(action, lastLanguage, lastInstruction)
    }

    fun declineConsent() {
        _ai.value = AiUi.Hidden
    }

    fun retryAi() {
        val action = lastAction ?: return
        runAction(action, lastLanguage, lastInstruction)
    }

    /**
     * The other direction: a note written from an instruction, for an empty note or a new one. It
     * needs a key and something to go on, and it says which of the two is missing.
     */
    fun writeFromInstruction(instruction: String) {
        lastInstruction = instruction
        lastAction = AiAction.WRITE
        lastLanguage = null
        if (!secureKeyStore.hasGeminiKey()) {
            _ai.value = AiUi.NeedsKey(AiAction.WRITE)
            return
        }
        if (instruction.isBlank()) {
            _ai.value = AiUi.Failed(AiAction.WRITE, "Type what the note should say.")
            return
        }
        if (!secureKeyStore.hasAiConsent()) {
            _ai.value = AiUi.Consent(AiAction.WRITE, null)
        } else {
            runAction(AiAction.WRITE, null, instruction)
        }
    }

    fun dismissAi() {
        aiJob?.cancel()
        _ai.value = AiUi.Hidden
    }

    private fun runAction(action: AiAction, language: String?, instruction: String? = null) {
        val key = secureKeyStore.geminiKey()
        if (key == null) {
            _ai.value = AiUi.NeedsKey(action)
            return
        }
        val source = if (action == AiAction.WRITE) instruction.orEmpty() else selectionOrWholeText()
        if (source.isBlank()) {
            _ai.value = AiUi.Failed(
                action,
                if (action == AiAction.WRITE) "Type what the note should say." else "There is no text to work on yet."
            )
            return
        }
        aiJob?.cancel()
        _ai.value = AiUi.Running(action, source, "")
        aiJob = viewModelScope.launch {
            try {
                geminiClient.stream(
                    apiKey = key,
                    model = GeminiClient.MODEL,
                    action = action,
                    text = source,
                    language = language
                ).collect { delta ->
                    val current = _ai.value
                    if (current is AiUi.Running) {
                        _ai.value = current.copy(result = current.result + delta)
                    }
                }
                val finished = _ai.value
                if (finished is AiUi.Running) {
                    if (finished.result.isBlank()) {
                        _ai.value = AiUi.Failed(action, AiError.Empty().message ?: "Empty answer")
                    } else {
                        _ai.value = AiUi.Done(action, finished.original, finished.result.trim())
                    }
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: AiError) {
                _ai.value = AiUi.Failed(action, error.message ?: "Gemini request failed", error is AiError.NoKey || error is AiError.InvalidKey)
            } catch (t: Throwable) {
                _ai.value = AiUi.Failed(action, t.message ?: "Gemini request failed")
            }
        }
    }

    /** The text the action applies to: the selection if the user has one, otherwise the note. */
    private var selection: IntRange? = null

    fun setSelection(range: IntRange?) {
        selection = range
    }

    private fun selectionOrWholeText(): String {
        val s = _state.value
        val range = selection
        val text = if (s.body.isNotBlank()) s.body else s.title
        if (range != null && range.first >= 0 && range.last < text.length && range.first <= range.last) {
            return text.substring(range.first, range.last + 1)
        }
        return text
    }

    /** Replaces the selection (or the whole body) with the AI result, as one undoable edit. */
    fun applyAiReplace(result: String) {
        val s = _state.value
        val range = selection
        val body = s.body
        val rich = com.example.notely.domain.RichSpansJson.decode(s.richSpans, body.length)
        val replacesRange = range != null && range.first >= 0 && range.last < body.length && range.first <= range.last
        val newBody = if (replacesRange) {
            body.replaceRange(range!!.first, range.last + 1, result)
        } else {
            result
        }
        // New words carry none of the old formatting: a rewritten selection keeps the formatting of
        // the text around it, a rewritten note starts clean rather than with spans over other text.
        val nextRich = if (replacesRange) {
            rich.shifted(range!!.first, range.last - range.first + 1, result.length)
        } else {
            com.example.notely.domain.RichText()
        }
        _state.value = s.copy(
            body = newBody,
            richSpans = com.example.notely.domain.RichSpansJson.encode(nextRich, newBody.length)
        ).withCounts()
        scheduleAutosave()
        _ai.value = AiUi.Hidden
    }

    /** Inserts the result below the selection (or at the end of the note). */
    fun applyAiInsert(result: String) {
        val s = _state.value
        val range = selection
        val body = s.body
        val at = if (range != null && range.last < body.length) range.last + 1 else body.length
        val newBody = body.substring(0, at) + "\n" + result + body.substring(at)
        val rich = com.example.notely.domain.RichSpansJson.decode(s.richSpans, body.length)
            .shifted(at, 0, result.length + 1)
        _state.value = s.copy(
            body = newBody,
            richSpans = com.example.notely.domain.RichSpansJson.encode(rich, newBody.length)
        ).withCounts()
        scheduleAutosave()
        _ai.value = AiUi.Hidden
    }

    private fun scheduleAutosave() {
        autosaveJob?.cancel()
        autosaveJob = viewModelScope.launch {
            delay(500)
            persist()
        }
    }

    /** What the note's style fields were when it was loaded, so a save only writes a change. */
    private var persistedStyle: String? = null
    private var persistedMeta: String? = null
    private var persistedRich: String? = null

    private suspend fun persist() {
        val s = _state.value
        if (!s.loaded) return
        repository.save(
            id = noteId,
            title = s.title,
            body = s.body,
            checklist = s.checklist,
            color = s.color,
            style = s.style,
            labels = s.labels
        )
        if (s.cardStyle != persistedStyle) {
            repository.setCardStyle(noteId, s.cardStyle)
            persistedStyle = s.cardStyle
        }
        if (s.styleMeta != persistedMeta) {
            repository.setStyleMeta(noteId, s.styleMeta)
            persistedMeta = s.styleMeta
        }
        if (s.richSpans != persistedRich) {
            repository.setRichSpans(noteId, s.richSpans)
            persistedRich = s.richSpans
        }
        // Post-edit sync. The request is unique work, so a burst of typing leaves one job behind.
        syncScheduler.requestImmediate()
    }

    private fun EditorUiState.withCounts(): EditorUiState {
        val text = (title + " " + body).trim()
        val words = if (text.isEmpty()) 0 else text.split(Regex("\\s+")).count { it.isNotBlank() }
        return copy(wordCount = words, charCount = title.length + body.length, canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty())
    }
}
package com.example.notely.vm

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.notely.ai.AiAction
import com.example.notely.ai.AiError
import com.example.notely.ai.GeminiClient
import com.example.notely.data.repository.NotesRepository
import com.example.notely.data.settings.SettingsRepository
import com.example.notely.util.SecureKeyStore
import com.example.notely.domain.ChecklistItem
import com.example.notely.domain.Note
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

data class EditorUiState(
    val id: String = "",
    val title: String = "",
    val body: String = "",
    val checklist: List<ChecklistItem> = emptyList(),
    val labels: List<String> = emptyList(),
    /** The old palette ordinal, carried through so an older note keeps its value. */
    val color: Int = 0,
    /** The old style ordinal, carried through so an older note keeps its value. */
    val style: Int = 0,
    /** The card style this note resolved to, so the editor can wear the same paper. */
    val cardStyle: String? = null,
    /** The stored extra fields a few styles print, as JSON. */
    val styleMeta: String? = null,
    /** The note's formatting as stored JSON, or null when it is plain text. */
    val richSpans: String? = null,
    /** When the note was last saved, so a style that prints a date prints the right one. */
    val updatedAt: Long = 0L,
    val pinned: Boolean = false,
    val loaded: Boolean = false,
    val wordCount: Int = 0,
    val charCount: Int = 0,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false
)

/** Everything the AI sheet needs to render. */
sealed interface AiUi {
    data object Hidden : AiUi
    data object Actions : AiUi
    data class NeedsKey(val action: AiAction) : AiUi
    data class Consent(val action: AiAction, val language: String?) : AiUi
    data class Running(val action: AiAction, val original: String, val result: String) : AiUi
    data class Done(val action: AiAction, val original: String, val result: String) : AiUi
    data class Failed(val action: AiAction, val message: String, val needsKey: Boolean = false) : AiUi
}

@HiltViewModel
class EditorViewModel @Inject constructor(
    private val repository: NotesRepository,
    private val geminiClient: GeminiClient,
    private val secureKeyStore: SecureKeyStore,
    private val settingsRepository: SettingsRepository,
    private val syncScheduler: com.example.notely.sync.SyncScheduler,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val noteId: String = savedStateHandle.get<String>("noteId") ?: ""

    private val _state = MutableStateFlow(EditorUiState(id = noteId))
    val state: StateFlow<EditorUiState> = _state

    /** How the editor behaves, live: a switch in Settings takes effect without reopening the note. */
    val settings: StateFlow<com.example.notely.domain.AppSettings> = settingsRepository.settings
        .stateIn(
            viewModelScope,
            kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5_000),
            com.example.notely.domain.AppSettings()
        )

    private var autosaveJob: Job? = null
    private val undoStack = ArrayDeque<Triple<String, String, String?>>()
    private val redoStack = ArrayDeque<Triple<String, String, String?>>()

    init {
        viewModelScope.launch {
            repository.observeNote(noteId).collect { note ->
                if (note != null && !_state.value.loaded) {
                    _state.value = _state.value.copy(
                        title = note.title,
                        body = note.body,
                        checklist = note.checklist,
                        labels = note.labels,
                        color = note.color,
                        style = note.style,
                        cardStyle = note.cardStyle,
                        styleMeta = note.styleMeta,
                        updatedAt = note.updatedAt,
                        pinned = note.pinned,
                        loaded = true
                    ).withCounts()
                    persistedStyle = note.cardStyle
                    persistedMeta = note.styleMeta
                    persistedRich = note.richSpans
                }
            }
        }
    }

    /** How many times [query] appears in the note, for the find dialog's counter. */
    fun countMatches(query: String): Int = com.example.notely.domain.FindReplace.count(_state.value.body, query)

    /** Replaces every match as one undoable edit, with the formatting moved along with the text. */
    fun replaceAll(
        query: String,
        replacement: String,
        caseSensitive: Boolean = false,
        wholeWord: Boolean = false
    ): Int {
        val current = _state.value
        val found = com.example.notely.domain.FindReplace.matches(current.body, query, caseSensitive, wholeWord)
        val (nextBody, replaced) = com.example.notely.domain.FindReplace.replaceAll(
            current.body, query, replacement, caseSensitive, wholeWord
        )
        if (replaced == 0) return 0
        val rich = com.example.notely.domain.RichSpansJson.decode(current.richSpans, current.body.length)
        val shifted = com.example.notely.domain.FindReplace.shiftForReplacements(rich, found, replacement.length)
        setBodyWithFormatting(nextBody, com.example.notely.domain.RichSpansJson.encode(shifted, nextBody.length))
        return replaced
    }

    /** Replaces the first match at or after [fromIndex], as one undoable edit. */
    fun replaceFirst(
        query: String,
        replacement: String,
        fromIndex: Int = 0,
        caseSensitive: Boolean = false,
        wholeWord: Boolean = false
    ): Int {
        val current = _state.value
        val found = com.example.notely.domain.FindReplace.matches(current.body, query, caseSensitive, wholeWord)
            .firstOrNull { it.first >= fromIndex } ?: return 0
        val (nextBody, replaced) = com.example.notely.domain.FindReplace.replaceFirst(
            current.body, query, replacement, fromIndex, caseSensitive, wholeWord
        )
        if (replaced == 0) return 0
        val rich = com.example.notely.domain.RichSpansJson.decode(current.richSpans, current.body.length)
        val shifted = com.example.notely.domain.FindReplace.shiftForReplacements(rich, listOf(found), replacement.length)
        setBodyWithFormatting(nextBody, com.example.notely.domain.RichSpansJson.encode(shifted, nextBody.length))
        return replaced
    }

    fun setTitle(value: String) = edit(value, _state.value.body)

    fun setBody(value: String) = edit(_state.value.title, value)

    /**
     * A body edit together with the formatting that now belongs to it. Text and spans are saved as
     * one change and undone as one change, which is what the spec asks of undo.
     */
    fun setBodyWithFormatting(value: String, richJson: String?) {
        val current = _state.value
        if (current.body == value && current.richSpans == richJson) return
        undoStack.addLast(Triple(current.title, current.body, current.richSpans))
        if (undoStack.size > 100) undoStack.removeFirst()
        redoStack.clear()
        _state.value = current.copy(
            body = value,
            richSpans = richJson,
            canUndo = true,
            canRedo = false
        ).withCounts()
        scheduleAutosave()
    }

    /** Formatting only, for a command that changes no characters. */
    fun setRichSpansOnly(richJson: String?) {
        val current = _state.value
        if (current.richSpans == richJson) return
        undoStack.addLast(Triple(current.title, current.body, current.richSpans))
        if (undoStack.size > 100) undoStack.removeFirst()
        redoStack.clear()
        _state.value = current.copy(richSpans = richJson, canUndo = true, canRedo = false)
        scheduleAutosave()
    }

    private fun edit(title: String, body: String) {
        val current = _state.value
        if (current.title == title && current.body == body) return
        undoStack.addLast(Triple(current.title, current.body, current.richSpans))
        if (undoStack.size > 100) undoStack.removeFirst()
        redoStack.clear()
        _state.value = current.copy(title = title, body = body, canUndo = true, canRedo = false).withCounts()
        scheduleAutosave()
    }

    fun undo() {
        val previous = undoStack.removeLastOrNull() ?: return
        val current = _state.value
        redoStack.addLast(Triple(current.title, current.body, current.richSpans))
        _state.value = current.copy(
            title = previous.first,
            body = previous.second,
            richSpans = previous.third,
            canUndo = undoStack.isNotEmpty(),
            canRedo = true
        ).withCounts()
        scheduleAutosave()
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        val current = _state.value
        undoStack.addLast(Triple(current.title, current.body, current.richSpans))
        _state.value = current.copy(
            title = next.first,
            body = next.second,
            richSpans = next.third,
            canUndo = true,
            canRedo = redoStack.isNotEmpty()
        ).withCounts()
        scheduleAutosave()
    }

    fun addChecklistItem(text: String) {
        if (text.isBlank()) return
        _state.value = _state.value.copy(
            checklist = _state.value.checklist + ChecklistItem(
                id = java.util.UUID.randomUUID().toString(),
                text = text.trim()
            )
        )
        scheduleAutosave()
    }

    fun setChecklistText(id: String, text: String) {
        _state.value = _state.value.copy(
            checklist = _state.value.checklist.map { if (it.id == id) it.copy(text = text) else it }
        )
        scheduleAutosave()
    }

    fun toggleChecklistItem(id: String) {
        _state.value = _state.value.copy(
            checklist = _state.value.checklist.map { if (it.id == id) it.copy(checked = !it.checked) else it }
        )
        scheduleAutosave()
    }

    fun removeChecklistItem(id: String) {
        _state.value = _state.value.copy(checklist = _state.value.checklist.filterNot { it.id == id })
        scheduleAutosave()
    }

    fun addLabel(label: String) {
        val clean = label.trim().removePrefix("#")
        if (clean.isBlank()) return
        if (_state.value.labels.any { it.equals(clean, ignoreCase = true) }) return
        _state.value = _state.value.copy(labels = _state.value.labels + clean)
        scheduleAutosave()
    }

    fun removeLabel(label: String) {
        _state.value = _state.value.copy(labels = _state.value.labels.filterNot { it.equals(label, ignoreCase = true) })
        scheduleAutosave()
    }

    /** Writes the extra style fields, leaving the rest of the note alone. */
    fun setStyleMeta(json: String?) {
        _state.value = _state.value.copy(styleMeta = json)
        scheduleAutosave()
    }

    /** Sets the note's own style, or null to let the app choose. */
    fun setCardStyle(styleId: String?) {
        _state.value = _state.value.copy(cardStyle = styleId)
        scheduleAutosave()
    }

    fun togglePin() {
        _state.value = _state.value.copy(pinned = !_state.value.pinned)
        viewModelScope.launch { repository.setPinned(noteId, _state.value.pinned) }
    }

    fun trash(onDone: () -> Unit) = viewModelScope.launch {
        repository.trash(noteId)
        onDone()
    }

    /** Saves right away, for leaving the screen. */
    fun saveNow() {
        autosaveJob?.cancel()
        viewModelScope.launch { persist() }
    }


    // ---- AI -------------------------------------------------------------------

    private val _ai = MutableStateFlow<AiUi>(AiUi.Hidden)
    val ai: StateFlow<AiUi> = _ai

    private var aiJob: Job? = null
    private var lastAction: AiAction? = null
    private var lastLanguage: String? = null
    private var lastInstruction: String? = null

    fun openAi() {
        _ai.value = if (secureKeyStore.hasGeminiKey()) AiUi.Actions else AiUi.NeedsKey(AiAction.ENHANCE)
    }

    /**
     * A key pasted inside the AI sheet. It goes to the same encrypted store Settings writes to, and
     * the action he was trying carries on: no key is ever shown back to him.
     */
    fun saveGeminiKey(key: String) {
        val trimmed = key.trim()
        if (trimmed.isEmpty()) return
        secureKeyStore.setGeminiKey(trimmed)
        val pending = _ai.value
        if (pending is AiUi.NeedsKey) {
            chooseAction(pending.action)
        } else {
            _ai.value = AiUi.Actions
        }
    }

    fun closeAi() {
        aiJob?.cancel()
        _ai.value = AiUi.Hidden
    }

    fun chooseAction(action: AiAction, language: String? = null) {
        if (!secureKeyStore.hasGeminiKey()) {
            _ai.value = AiUi.NeedsKey(action)
            return
        }
        lastAction = action
        lastLanguage = language
        if (!secureKeyStore.hasAiConsent()) {
            _ai.value = AiUi.Consent(action, language)
        } else {
            runAction(action, language)
        }
    }

    fun acceptConsentAndRun() {
        val action = lastAction ?: return
        secureKeyStore.setAiConsent(true)
        runAction(action, lastLanguage, lastInstruction)
    }

    fun declineConsent() {
        _ai.value = AiUi.Hidden
    }

    fun retryAi() {
        val action = lastAction ?: return
        runAction(action, lastLanguage, lastInstruction)
    }

    /**
     * The other direction: a note written from an instruction, for an empty note or a new one. It
     * needs a key and something to go on, and it says which of the two is missing.
     */
    fun writeFromInstruction(instruction: String) {
        lastInstruction = instruction
        lastAction = AiAction.WRITE
        lastLanguage = null
        if (!secureKeyStore.hasGeminiKey()) {
            _ai.value = AiUi.NeedsKey(AiAction.WRITE)
            return
        }
        if (instruction.isBlank()) {
            _ai.value = AiUi.Failed(AiAction.WRITE, "Type what the note should say.")
            return
        }
        if (!secureKeyStore.hasAiConsent()) {
            _ai.value = AiUi.Consent(AiAction.WRITE, null)
        } else {
            runAction(AiAction.WRITE, null, instruction)
        }
    }

    fun dismissAi() {
        aiJob?.cancel()
        _ai.value = AiUi.Hidden
    }

    private fun runAction(action: AiAction, language: String?, instruction: String? = null) {
        val key = secureKeyStore.geminiKey()
        if (key == null) {
            _ai.value = AiUi.NeedsKey(action)
            return
        }
        val source = if (action == AiAction.WRITE) instruction.orEmpty() else selectionOrWholeText()
        if (source.isBlank()) {
            _ai.value = AiUi.Failed(
                action,
                if (action == AiAction.WRITE) "Type what the note should say." else "There is no text to work on yet."
            )
            return
        }
        aiJob?.cancel()
        _ai.value = AiUi.Running(action, source, "")
        aiJob = viewModelScope.launch {
            try {
                geminiClient.stream(
                    apiKey = key,
                    model = GeminiClient.MODEL,
                    action = action,
                    text = source,
                    language = language
                ).collect { delta ->
                    val current = _ai.value
                    if (current is AiUi.Running) {
                        _ai.value = current.copy(result = current.result + delta)
                    }
                }
                val finished = _ai.value
                if (finished is AiUi.Running) {
                    if (finished.result.isBlank()) {
                        _ai.value = AiUi.Failed(action, AiError.Empty().message ?: "Empty answer")
                    } else {
                        _ai.value = AiUi.Done(action, finished.original, finished.result.trim())
                    }
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: AiError) {
                _ai.value = AiUi.Failed(action, error.message ?: "Gemini request failed", error is AiError.NoKey || error is AiError.InvalidKey)
            } catch (t: Throwable) {
                _ai.value = AiUi.Failed(action, t.message ?: "Gemini request failed")
            }
        }
    }

    /** The text the action applies to: the selection if the user has one, otherwise the note. */
    private var selection: IntRange? = null

    fun setSelection(range: IntRange?) {
        selection = range
    }

    private fun selectionOrWholeText(): String {
        val s = _state.value
        val range = selection
        val text = if (s.body.isNotBlank()) s.body else s.title
        if (range != null && range.first >= 0 && range.last < text.length && range.first <= range.last) {
            return text.substring(range.first, range.last + 1)
        }
        return text
    }

    /** Replaces the selection (or the whole body) with the AI result, as one undoable edit. */
    fun applyAiReplace(result: String) {
        val s = _state.value
        val range = selection
        val body = s.body
        val rich = com.example.notely.domain.RichSpansJson.decode(s.richSpans, body.length)
        val replacesRange = range != null && range.first >= 0 && range.last < body.length && range.first <= range.last
        val newBody = if (replacesRange) {
            body.replaceRange(range!!.first, range.last + 1, result)
        } else {
            result
        }
        // New words carry none of the old formatting: a rewritten selection keeps the formatting of
        // the text around it, a rewritten note starts clean rather than with spans over other text.
        val nextRich = if (replacesRange) {
            rich.shifted(range!!.first, range.last - range.first + 1, result.length)
        } else {
            com.example.notely.domain.RichText()
        }
        _state.value = s.copy(
            body = newBody,
            richSpans = com.example.notely.domain.RichSpansJson.encode(nextRich, newBody.length)
        ).withCounts()
        scheduleAutosave()
        _ai.value = AiUi.Hidden
    }

    /** Inserts the result below the selection (or at the end of the note). */
    fun applyAiInsert(result: String) {
        val s = _state.value
        val range = selection
        val body = s.body
        val at = if (range != null && range.last < body.length) range.last + 1 else body.length
        val newBody = body.substring(0, at) + "\n" + result + body.substring(at)
        val rich = com.example.notely.domain.RichSpansJson.decode(s.richSpans, body.length)
            .shifted(at, 0, result.length + 1)
        _state.value = s.copy(
            body = newBody,
            richSpans = com.example.notely.domain.RichSpansJson.encode(rich, newBody.length)
        ).withCounts()
        scheduleAutosave()
        _ai.value = AiUi.Hidden
    }

    private fun scheduleAutosave() {
        autosaveJob?.cancel()
        autosaveJob = viewModelScope.launch {
            delay(500)
            persist()
        }
    }

    /** What the note's style fields were when it was loaded, so a save only writes a change. */
    private var persistedStyle: String? = null
    private var persistedMeta: String? = null
    private var persistedRich: String? = null

    private suspend fun persist() {
        val s = _state.value
        if (!s.loaded) return
        repository.save(
            id = noteId,
            title = s.title,
            body = s.body,
            checklist = s.checklist,
            color = s.color,
            style = s.style,
            labels = s.labels
        )
        if (s.cardStyle != persistedStyle) {
            repository.setCardStyle(noteId, s.cardStyle)
            persistedStyle = s.cardStyle
        }
        if (s.styleMeta != persistedMeta) {
            repository.setStyleMeta(noteId, s.styleMeta)
            persistedMeta = s.styleMeta
        }
        if (s.richSpans != persistedRich) {
            repository.setRichSpans(noteId, s.richSpans)
            persistedRich = s.richSpans
        }
        // Post-edit sync. The request is unique work, so a burst of typing leaves one job behind.
        syncScheduler.requestImmediate()
    }

    private fun EditorUiState.withCounts(): EditorUiState {
        val text = (title + " " + body).trim()
        val words = if (text.isEmpty()) 0 else text.split(Regex("\\s+")).count { it.isNotBlank() }
        return copy(wordCount = words, charCount = title.length + body.length, canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty())
    }
}
package com.example.notely.ai

/**
 * Every instruction the app sends to Gemini lives here, so the wording can be edited in one
 * place without touching UI or networking code.
 */
enum class AiAction(val label: String, val shortLabel: String) {
    ENHANCE("Enhance writing", "Enhance"),
    PROOFREAD("Proofread grammar and spelling", "Proofread"),
    PROFESSIONAL("Polish to a professional tone", "Professional"),
    CASUAL("Make it casual", "Casual"),
    SHORTEN("Shorten", "Shorten"),
    EXPAND("Expand", "Expand"),
    SUMMARIZE("Summarize", "Summarize"),
    FIX_FORMATTING("Fix formatting", "Formatting"),
    TRANSLATE("Translate", "Translate"),
    CONTINUE("Continue writing", "Continue"),
    GENERATE_TITLE("Generate a title", "Title"),
    EXTRACT_ACTIONS("Extract action items as a checklist", "Action items"),
    OFFICIAL_EMAIL("Rewrite as an official email", "Official email"),
    FRIENDLY("Make it friendly", "Friendly"),
    GRAMMAR_ONLY("Fix grammar only", "Grammar"),
    WRITE("Write a note from an instruction", "Write");

    /** True for every action that works on text already in the note. Writing does not. */
    val needsNoteText: Boolean get() = this != WRITE
}

object PromptTemplates {

    /** Languages offered by the translate action. */
    val languages: List<String> = listOf(
        "Arabic", "English", "French", "German", "Spanish", "Italian", "Turkish",
        "Hindi", "Portuguese", "Russian", "Japanese", "Korean", "Chinese (Simplified)"
    )

    private const val COMMON_RULES =
        "Return only the resulting text. Do not add explanations, quotes, markdown fences or commentary. " +
            "Keep the original language unless the instruction says to translate. " +
            "Preserve line breaks and any list structure you are given."

    fun systemPrompt(action: AiAction): String = when (action) {
        AiAction.OFFICIAL_EMAIL ->
            "You write official emails. Output the email itself: a greeting, the body in short clear " +
                "sentences, and a sign-off. No subject line unless the note gives one. $COMMON_RULES"
        AiAction.WRITE ->
            "You write notes inside a notes app. Output only the note itself, in the language the " +
                "instruction is written in, with no preamble. $COMMON_RULES"
        AiAction.EXTRACT_ACTIONS ->
            "You turn notes into a plain checklist. Output one item per line, each line starting with \"- [ ] \". " +
                "Do not add a heading, explanations or anything else."
        AiAction.GENERATE_TITLE ->
            "You write short note titles. Output a single line, at most 60 characters, no quotes, no full stop."
        else -> "You are a careful writing assistant inside a notes app. $COMMON_RULES"
    }

    fun instruction(action: AiAction, language: String? = null): String = when (action) {
        AiAction.ENHANCE -> "Rewrite this note so it reads better: clearer wording, same meaning, same length or shorter."
        AiAction.PROOFREAD -> "Correct spelling, grammar and punctuation. Change nothing else."
        AiAction.PROFESSIONAL -> "Rewrite this in a clear, professional tone suitable for work."
        AiAction.CASUAL -> "Rewrite this in a relaxed, conversational tone."
        AiAction.SHORTEN -> "Shorten this as much as possible while keeping every fact."
        AiAction.EXPAND -> "Expand this with relevant detail, keeping the same voice and structure."
        AiAction.SUMMARIZE -> "Summarize this into a few sentences that keep the key points."
        AiAction.FIX_FORMATTING -> "Fix the formatting: consistent bullets, spacing and capitalisation. Do not rewrite the wording."
        AiAction.TRANSLATE -> "Translate this into ${language ?: "English"}. Translate only, do not explain."
        AiAction.CONTINUE -> "Continue writing from where this text stops, in the same voice. Output only the continuation."
        AiAction.GENERATE_TITLE -> "Write a title for this note."
        AiAction.EXTRACT_ACTIONS -> "List the action items in this note as a checklist."
        AiAction.OFFICIAL_EMAIL ->
            "Rewrite this note as an official email to the person it is for. Keep every fact and every " +
                "request. Do not invent names, dates or promises that are not in the note."
        AiAction.FRIENDLY ->
            "Rewrite this so it sounds warm and friendly, the way you would write to someone you like, " +
                "without losing any detail."
        AiAction.GRAMMAR_ONLY ->
            "Correct grammar only. Do not reword, do not change the tone, and do not touch spelling or " +
                "punctuation that is already right."
        AiAction.WRITE ->
            "Write a note from this instruction. If it is short, write a short note; if it asks for " +
                "detail, give the detail. Do not ask questions back."
    }

    /** The exact user turn sent to the model: the instruction, then the text. */
    fun userPrompt(action: AiAction, text: String, language: String? = null): String =
        instruction(action, language) + "\n\n---\n" + text
}
package com.example.notely.vm

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.notely.ai.AiAction
import com.example.notely.ai.AiError
import com.example.notely.ai.GeminiClient
import com.example.notely.data.repository.NotesRepository
import com.example.notely.data.settings.SettingsRepository
import com.example.notely.util.SecureKeyStore
import com.example.notely.domain.ChecklistItem
import com.example.notely.domain.Note
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

data class EditorUiState(
    val id: String = "",
    val title: String = "",
    val body: String = "",
    val checklist: List<ChecklistItem> = emptyList(),
    val labels: List<String> = emptyList(),
    /** The old palette ordinal, carried through so an older note keeps its value. */
    val color: Int = 0,
    /** The old style ordinal, carried through so an older note keeps its value. */
    val style: Int = 0,
    /** The card style this note resolved to, so the editor can wear the same paper. */
    val cardStyle: String? = null,
    /** The stored extra fields a few styles print, as JSON. */
    val styleMeta: String? = null,
    /** The note's formatting as stored JSON, or null when it is plain text. */
    val richSpans: String? = null,
    /** When the note was last saved, so a style that prints a date prints the right one. */
    val updatedAt: Long = 0L,
    val pinned: Boolean = false,
    val loaded: Boolean = false,
    val wordCount: Int = 0,
    val charCount: Int = 0,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false
)

/** Everything the AI sheet needs to render. */
sealed interface AiUi {
    data object Hidden : AiUi
    data object Actions : AiUi
    data class NeedsKey(val action: AiAction) : AiUi
    data class Consent(val action: AiAction, val language: String?) : AiUi
    data class Running(val action: AiAction, val original: String, val result: String) : AiUi
    data class Done(val action: AiAction, val original: String, val result: String) : AiUi
    data class Failed(val action: AiAction, val message: String, val needsKey: Boolean = false) : AiUi
}

@HiltViewModel
class EditorViewModel @Inject constructor(
    private val repository: NotesRepository,
    private val geminiClient: GeminiClient,
    private val secureKeyStore: SecureKeyStore,
    private val settingsRepository: SettingsRepository,
    private val syncScheduler: com.example.notely.sync.SyncScheduler,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val noteId: String = savedStateHandle.get<String>("noteId") ?: ""

    private val _state = MutableStateFlow(EditorUiState(id = noteId))
    val state: StateFlow<EditorUiState> = _state

    /** How the editor behaves, live: a switch in Settings takes effect without reopening the note. */
    val settings: StateFlow<com.example.notely.domain.AppSettings> = settingsRepository.settings
        .stateIn(
            viewModelScope,
            kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5_000),
            com.example.notely.domain.AppSettings()
        )

    private var autosaveJob: Job? = null
    private val undoStack = ArrayDeque<Triple<String, String, String?>>()
    private val redoStack = ArrayDeque<Triple<String, String, String?>>()

    init {
        viewModelScope.launch {
            repository.observeNote(noteId).collect { note ->
                if (note != null && !_state.value.loaded) {
                    _state.value = _state.value.copy(
                        title = note.title,
                        body = note.body,
                        checklist = note.checklist,
                        labels = note.labels,
                        color = note.color,
                        style = note.style,
                        cardStyle = note.cardStyle,
                        styleMeta = note.styleMeta,
                        updatedAt = note.updatedAt,
                        pinned = note.pinned,
                        loaded = true
                    ).withCounts()
                    persistedStyle = note.cardStyle
                    persistedMeta = note.styleMeta
                    persistedRich = note.richSpans
                }
            }
        }
    }

    /** How many times [query] appears in the note, for the find dialog's counter. */
    fun countMatches(query: String): Int = com.example.notely.domain.FindReplace.count(_state.value.body, query)

    /** Replaces every match as one undoable edit, with the formatting moved along with the text. */
    fun replaceAll(query: String, replacement: String): Int {
        val current = _state.value
        val found = com.example.notely.domain.FindReplace.matches(current.body, query)
        val (nextBody, replaced) = com.example.notely.domain.FindReplace.replaceAll(current.body, query, replacement)
        if (replaced == 0) return 0
        val rich = com.example.notely.domain.RichSpansJson.decode(current.richSpans, current.body.length)
        val shifted = com.example.notely.domain.FindReplace.shiftForReplacements(rich, found, replacement.length)
        setBodyWithFormatting(nextBody, com.example.notely.domain.RichSpansJson.encode(shifted, nextBody.length))
        return replaced
    }

    /** Replaces the first match at or after [fromIndex], as one undoable edit. */
    fun replaceFirst(query: String, replacement: String, fromIndex: Int = 0): Int {
        val current = _state.value
        val found = com.example.notely.domain.FindReplace.matches(current.body, query)
            .firstOrNull { it.first >= fromIndex } ?: return 0
        val (nextBody, replaced) = com.example.notely.domain.FindReplace.replaceFirst(current.body, query, replacement, fromIndex)
        if (replaced == 0) return 0
        val rich = com.example.notely.domain.RichSpansJson.decode(current.richSpans, current.body.length)
        val shifted = com.example.notely.domain.FindReplace.shiftForReplacements(rich, listOf(found), replacement.length)
        setBodyWithFormatting(nextBody, com.example.notely.domain.RichSpansJson.encode(shifted, nextBody.length))
        return replaced
    }

    fun setTitle(value: String) = edit(value, _state.value.body)

    fun setBody(value: String) = edit(_state.value.title, value)

    /**
     * A body edit together with the formatting that now belongs to it. Text and spans are saved as
     * one change and undone as one change, which is what the spec asks of undo.
     */
    fun setBodyWithFormatting(value: String, richJson: String?) {
        val current = _state.value
        if (current.body == value && current.richSpans == richJson) return
        undoStack.addLast(Triple(current.title, current.body, current.richSpans))
        if (undoStack.size > 100) undoStack.removeFirst()
        redoStack.clear()
        _state.value = current.copy(
            body = value,
            richSpans = richJson,
            canUndo = true,
            canRedo = false
        ).withCounts()
        scheduleAutosave()
    }

    /** Formatting only, for a command that changes no characters. */
    fun setRichSpansOnly(richJson: String?) {
        val current = _state.value
        if (current.richSpans == richJson) return
        undoStack.addLast(Triple(current.title, current.body, current.richSpans))
        if (undoStack.size > 100) undoStack.removeFirst()
        redoStack.clear()
        _state.value = current.copy(richSpans = richJson, canUndo = true, canRedo = false)
        scheduleAutosave()
    }

    private fun edit(title: String, body: String) {
        val current = _state.value
        if (current.title == title && current.body == body) return
        undoStack.addLast(Triple(current.title, current.body, current.richSpans))
        if (undoStack.size > 100) undoStack.removeFirst()
        redoStack.clear()
        _state.value = current.copy(title = title, body = body, canUndo = true, canRedo = false).withCounts()
        scheduleAutosave()
    }

    fun undo() {
        val previous = undoStack.removeLastOrNull() ?: return
        val current = _state.value
        redoStack.addLast(Triple(current.title, current.body, current.richSpans))
        _state.value = current.copy(
            title = previous.first,
            body = previous.second,
            richSpans = previous.third,
            canUndo = undoStack.isNotEmpty(),
            canRedo = true
        ).withCounts()
        scheduleAutosave()
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        val current = _state.value
        undoStack.addLast(Triple(current.title, current.body, current.richSpans))
        _state.value = current.copy(
            title = next.first,
            body = next.second,
            richSpans = next.third,
            canUndo = true,
            canRedo = redoStack.isNotEmpty()
        ).withCounts()
        scheduleAutosave()
    }

    fun addChecklistItem(text: String) {
        if (text.isBlank()) return
        _state.value = _state.value.copy(
            checklist = _state.value.checklist + ChecklistItem(
                id = java.util.UUID.randomUUID().toString(),
                text = text.trim()
            )
        )
        scheduleAutosave()
    }

    fun setChecklistText(id: String, text: String) {
        _state.value = _state.value.copy(
            checklist = _state.value.checklist.map { if (it.id == id) it.copy(text = text) else it }
        )
        scheduleAutosave()
    }

    fun toggleChecklistItem(id: String) {
        _state.value = _state.value.copy(
            checklist = _state.value.checklist.map { if (it.id == id) it.copy(checked = !it.checked) else it }
        )
        scheduleAutosave()
    }

    fun removeChecklistItem(id: String) {
        _state.value = _state.value.copy(checklist = _state.value.checklist.filterNot { it.id == id })
        scheduleAutosave()
    }

    fun addLabel(label: String) {
        val clean = label.trim().removePrefix("#")
        if (clean.isBlank()) return
        if (_state.value.labels.any { it.equals(clean, ignoreCase = true) }) return
        _state.value = _state.value.copy(labels = _state.value.labels + clean)
        scheduleAutosave()
    }

    fun removeLabel(label: String) {
        _state.value = _state.value.copy(labels = _state.value.labels.filterNot { it.equals(label, ignoreCase = true) })
        scheduleAutosave()
    }

    /** Writes the extra style fields, leaving the rest of the note alone. */
    fun setStyleMeta(json: String?) {
        _state.value = _state.value.copy(styleMeta = json)
        scheduleAutosave()
    }

    /** Sets the note's own style, or null to let the app choose. */
    fun setCardStyle(styleId: String?) {
        _state.value = _state.value.copy(cardStyle = styleId)
        scheduleAutosave()
    }

    fun togglePin() {
        _state.value = _state.value.copy(pinned = !_state.value.pinned)
        viewModelScope.launch { repository.setPinned(noteId, _state.value.pinned) }
    }

    fun trash(onDone: () -> Unit) = viewModelScope.launch {
        repository.trash(noteId)
        onDone()
    }

    /** Saves right away, for leaving the screen. */
    fun saveNow() {
        autosaveJob?.cancel()
        viewModelScope.launch { persist() }
    }


    // ---- AI -------------------------------------------------------------------

    private val _ai = MutableStateFlow<AiUi>(AiUi.Hidden)
    val ai: StateFlow<AiUi> = _ai

    private var aiJob: Job? = null
    private var lastAction: AiAction? = null
    private var lastLanguage: String? = null

    fun openAi() {
        _ai.value = if (secureKeyStore.hasGeminiKey()) AiUi.Actions else AiUi.NeedsKey(AiAction.ENHANCE)
    }

    fun closeAi() {
        aiJob?.cancel()
        _ai.value = AiUi.Hidden
    }

    fun chooseAction(action: AiAction, language: String? = null) {
        if (!secureKeyStore.hasGeminiKey()) {
            _ai.value = AiUi.NeedsKey(action)
            return
        }
        lastAction = action
        lastLanguage = language
        if (!secureKeyStore.hasAiConsent()) {
            _ai.value = AiUi.Consent(action, language)
        } else {
            runAction(action, language)
        }
    }

    fun acceptConsentAndRun() {
        val action = lastAction ?: return
        secureKeyStore.setAiConsent(true)
        runAction(action, lastLanguage)
    }

    fun declineConsent() {
        _ai.value = AiUi.Hidden
    }

    fun retryAi() {
        val action = lastAction ?: return
        runAction(action, lastLanguage)
    }

    fun dismissAi() {
        aiJob?.cancel()
        _ai.value = AiUi.Hidden
    }

    private fun runAction(action: AiAction, language: String?) {
        val key = secureKeyStore.geminiKey()
        if (key == null) {
            _ai.value = AiUi.NeedsKey(action)
            return
        }
        val source = selectionOrWholeText()
        if (source.isBlank()) {
            _ai.value = AiUi.Failed(action, "There is no text to work on yet.")
            return
        }
        aiJob?.cancel()
        _ai.value = AiUi.Running(action, source, "")
        aiJob = viewModelScope.launch {
            try {
                val model = settingsRepository.settings.first().geminiModel
                geminiClient.stream(
                    apiKey = key,
                    model = model,
                    action = action,
                    text = source,
                    language = language
                ).collect { delta ->
                    val current = _ai.value
                    if (current is AiUi.Running) {
                        _ai.value = current.copy(result = current.result + delta)
                    }
                }
                val finished = _ai.value
                if (finished is AiUi.Running) {
                    if (finished.result.isBlank()) {
                        _ai.value = AiUi.Failed(action, AiError.Empty().message ?: "Empty answer")
                    } else {
                        _ai.value = AiUi.Done(action, finished.original, finished.result.trim())
                    }
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: AiError) {
                _ai.value = AiUi.Failed(action, error.message ?: "Gemini request failed", error is AiError.NoKey || error is AiError.InvalidKey)
            } catch (t: Throwable) {
                _ai.value = AiUi.Failed(action, t.message ?: "Gemini request failed")
            }
        }
    }

    /** The text the action applies to: the selection if the user has one, otherwise the note. */
    private var selection: IntRange? = null

    fun setSelection(range: IntRange?) {
        selection = range
    }

    private fun selectionOrWholeText(): String {
        val s = _state.value
        val range = selection
        val text = if (s.body.isNotBlank()) s.body else s.title
        if (range != null && range.first >= 0 && range.last < text.length && range.first <= range.last) {
            return text.substring(range.first, range.last + 1)
        }
        return text
    }

    /** Replaces the selection (or the whole body) with the AI result, as one undoable edit. */
    fun applyAiReplace(result: String) {
        val s = _state.value
        val range = selection
        val body = s.body
        val newBody = if (range != null && range.first >= 0 && range.last < body.length && range.first <= range.last) {
            body.replaceRange(range.first, range.last + 1, result)
        } else {
            result
        }
        _state.value = s.copy(body = newBody).withCounts()
        scheduleAutosave()
        _ai.value = AiUi.Hidden
    }

    /** Inserts the result below the selection (or at the end of the note). */
    fun applyAiInsert(result: String) {
        val s = _state.value
        val range = selection
        val body = s.body
        val at = if (range != null && range.last < body.length) range.last + 1 else body.length
        val newBody = body.substring(0, at) + "\n" + result + body.substring(at)
        _state.value = s.copy(body = newBody).withCounts()
        scheduleAutosave()
        _ai.value = AiUi.Hidden
    }

    private fun scheduleAutosave() {
        autosaveJob?.cancel()
        autosaveJob = viewModelScope.launch {
            delay(500)
            persist()
        }
    }

    /** What the note's style fields were when it was loaded, so a save only writes a change. */
    private var persistedStyle: String? = null
    private var persistedMeta: String? = null
    private var persistedRich: String? = null

    private suspend fun persist() {
        val s = _state.value
        if (!s.loaded) return
        repository.save(
            id = noteId,
            title = s.title,
            body = s.body,
            checklist = s.checklist,
            color = s.color,
            style = s.style,
            labels = s.labels
        )
        if (s.cardStyle != persistedStyle) {
            repository.setCardStyle(noteId, s.cardStyle)
            persistedStyle = s.cardStyle
        }
        if (s.styleMeta != persistedMeta) {
            repository.setStyleMeta(noteId, s.styleMeta)
            persistedMeta = s.styleMeta
        }
        if (s.richSpans != persistedRich) {
            repository.setRichSpans(noteId, s.richSpans)
            persistedRich = s.richSpans
        }
        // Post-edit sync. The request is unique work, so a burst of typing leaves one job behind.
        syncScheduler.requestImmediate()
    }

    private fun EditorUiState.withCounts(): EditorUiState {
        val text = (title + " " + body).trim()
        val words = if (text.isEmpty()) 0 else text.split(Regex("\\s+")).count { it.isNotBlank() }
        return copy(wordCount = words, charCount = title.length + body.length, canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty())
    }
}
