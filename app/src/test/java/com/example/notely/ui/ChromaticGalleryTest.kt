package com.example.notely.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
import com.example.notely.domain.AppSettings
import com.example.notely.domain.ListLayout
import com.example.notely.domain.ThemeMode
import com.example.notely.ui.screens.LabelsScreen
import com.example.notely.ui.screens.LibraryScreen
import com.example.notely.ui.styles.NoteCardData
import com.example.notely.ui.screens.NotesListScreen
import com.example.notely.ui.screens.SettingsScreen
import com.example.notely.ui.theme.NotelyTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders the Chromatic Studio screens the approval set is made of: the notes screen in both column
 * settings and both themes, the drawer, settings and labels. Everything is the shipped composable;
 * the notes are synthetic and the data is a real database.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ChromaticGalleryTest {

    @get:Rule
    val compose = createComposeRule()

    private lateinit var graph: TestGraph

    @Before
    fun setUp() {
        graph = TestGraph()
    }

    @After
    fun tearDown() {
        graph.close()
    }

    private fun seed() = runBlocking {
        graph.notes.create(
            title = "Untitled note",
            body = "Reading plan for the week: two chapters a night, notes in the margin.",
            labels = listOf("Habits")
        )
        graph.notes.create(
            title = "AI TRIAL",
            body = "0.26 is up, with the AI agent inside it. Install it whenever you're ready.",
            labels = listOf("Writing")
        )
        graph.notes.create(
            title = "Untitled note",
            body = "Fixed payments and the flat accounts, with the numbers written out the way the bank lists them.",
            labels = listOf("Reading")
        )
        graph.notes.create(
            title = "Untitled note",
            body = "ADIB LOANS and the transfer references, written out in full so nothing is lost.",
            labels = listOf("Reminders")
        )
        graph.notes.create(
            title = "STV",
            body = "Mac Address: 68:fc:ca:1a:ac:22\nDevice Key: 977240",
            labels = listOf("Code")
        )
        graph.notes.create(title = "Untitled", body = "http://aromatv.info:80 7587365966330", labels = emptyList())
        graph.notes.create(title = "Untitled", body = "Khalid loan, first one 23/7/2024", labels = emptyList())
        graph.notes.create(
            title = "Untitled note",
            body = "Groceries, the pharmacy run and the two calls to make before noon.",
            labels = emptyList()
        )
    }

    private fun home(name: String, dark: Boolean, layout: ListLayout) {
        seed()
        val vm = graph.notesViewModel()
        runBlocking { graph.settings.setLayout(layout) }
        compose.setContent {
            NotelyTheme(settings = AppSettings(themeMode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT, layout = layout)) {
                NotesListScreen(
                    viewModel = vm,
                    onOpenNote = {},
                    onNewNote = {},
                    onOpenSettings = {},
                    onOpenMenu = {},
                    archivedCount = 3,
                    trashCount = 1,
                    labelsCount = 6
                )
            }
        }
        compose.waitForIdle()
        Thread.sleep(800)
        compose.waitForIdle()
        compose.saveScreenshot(name)
    }

    @Test
    fun homeLightSingle() = home("chromatic-home-light-single", dark = false, layout = ListLayout.SINGLE)

    @Test
    fun homeLightTwo() = home("chromatic-home-light-two", dark = false, layout = ListLayout.TWO_COLUMN)

    @Test
    fun homeDarkSingle() = home("chromatic-home-dark-single", dark = true, layout = ListLayout.SINGLE)

    @Test
    fun homeDarkTwo() = home("chromatic-home-dark-two", dark = true, layout = ListLayout.TWO_COLUMN)

    @Test
    fun drawerLight() {
        compose.setContent {
            NotelyTheme(settings = AppSettings(themeMode = ThemeMode.LIGHT)) {
                NotelyDrawer(currentRoute = "notes", archivedCount = 3, trashCount = 1, labelsCount = 6, onGo = {})
            }
        }
        compose.waitForIdle()
        compose.saveScreenshot("chromatic-drawer-light")
    }

    @Test
    fun drawerDark() {
        compose.setContent {
            NotelyTheme(settings = AppSettings(themeMode = ThemeMode.DARK)) {
                NotelyDrawer(currentRoute = "notes", archivedCount = 3, trashCount = 1, labelsCount = 6, onGo = {})
            }
        }
        compose.waitForIdle()
        compose.saveScreenshot("chromatic-drawer-dark")
    }

    @Test
    fun settingsLight() {
        seed()
        compose.setContent {
            NotelyTheme(settings = AppSettings(themeMode = ThemeMode.LIGHT)) {
                SettingsScreen(viewModel = graph.settingsViewModel(), onBack = {})
            }
        }
        compose.waitForIdle()
        Thread.sleep(500)
        compose.waitForIdle()
        println("SETTINGS TREE >>> " + compose.onRoot().printToString(maxDepth = 6).take(1500))
        compose.saveScreenshot("chromatic-settings-light")
    }

    @Test
    fun settingsDark() {
        seed()
        compose.setContent {
            NotelyTheme(settings = AppSettings(themeMode = ThemeMode.DARK)) {
                SettingsScreen(viewModel = graph.settingsViewModel(), onBack = {})
            }
        }
        compose.waitForIdle()
        Thread.sleep(500)
        compose.waitForIdle()
        compose.saveScreenshot("chromatic-settings-dark")
    }

    @Test
    fun archiveLight() {
        seed()
        val vm = graph.notesViewModel()
        // Archive one note through the same repository call the screen uses.
        runBlocking {
            val note = graph.notes.create(title = "Archived one", body = "Kept out of the main list.", labels = listOf("Work"))
            graph.notes.setArchived(note.id, true)
        }
        compose.setContent {
            NotelyTheme(settings = AppSettings(themeMode = ThemeMode.LIGHT)) {
                LibraryScreen(viewModel = vm, onBack = {}, onOpenNote = {}, initialTab = 0)
            }
        }
        compose.waitForIdle()
        Thread.sleep(600)
        compose.waitForIdle()
        compose.saveScreenshot("chromatic-archive-light")
    }

    /** Every card face in one frame: the shipped card composable, laid out by the harness. */
    @Test
    fun everyFaceLight() = faces("chromatic-faces-light", dark = false)

    @Test
    fun everyFaceDark() = faces("chromatic-faces-dark", dark = true)

    private fun faces(name: String, dark: Boolean) {
        val base = 1_700_000_000_000L
        fun data(id: String, title: String, body: String, label: String?, style: String) = NoteCardData(
            id = id,
            title = title,
            body = body,
            category = label,
            tags = label?.let { listOf(it) } ?: emptyList(),
            updatedAt = base,
            pinned = false,
            locked = false,
            checklistDone = 0,
            checklistTotal = 0,
            hasAttachment = false,
            wordCount = body.split(" ").size,
            dayOfMonth = 24,
            position = 0,
            styleId = style
        )
        val cards = listOf(
            data(
                "a",
                "Untitled note",
                "Fixed payments and the flat accounts, with the numbers written out the way the bank lists them, plus the two calls to make before noon.",
                null,
                "plain"
            ),
            data("b", "Untitled note", "Reading plan for the week: two chapters a night.", "Reading", "book_review"),
            data("c", "AI TRIAL", "0.26 is up, with the AI agent inside it. Install it whenever you're ready.", "Writing", "editorial_magazine"),
            data("d", "Untitled note", "Reading plan for the week: two chapters a night, notes in the margin.", "Habits", "habit_streak"),
            data("e", "STV", "Mac Address: 68:fc:ca:1a:ac:22\nDevice Key: 977240", "Code", "terminal"),
            data("f", "Untitled note", "ADIB LOANS and the transfer references, written out in full.", "Reminders", "ticket")
        )
        compose.setContent {
            NotelyTheme(settings = AppSettings(themeMode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT)) {
                com.example.notely.ui.theme.ChromaticPage(com.example.notely.ui.theme.chromaticSkin(dark)) {
                    androidx.compose.foundation.layout.Row(
                        androidx.compose.ui.Modifier.padding(12.dp),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)
                    ) {
                        listOf(cards.subList(0, 3), cards.subList(3, 6)).forEach { column ->
                            androidx.compose.foundation.layout.Column(
                                androidx.compose.ui.Modifier.weight(1f),
                                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)
                            ) {
                                column.forEach {
                                    com.example.notely.ui.styles.chromatic.ChromaticNoteCard(
                                        data = it,
                                        skin = com.example.notely.ui.theme.chromaticSkin(dark),
                                        onOpen = {},
                                        onLongClick = {}
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.saveScreenshot(name)
    }

    /** The three notes he had on the phone, unlabelled and short, in both themes. */
    private fun hisNotes(name: String, dark: Boolean) {
        runBlocking {
            graph.notes.create(
                title = "Meeting, 24 Dec 2026",
                body = "Date: People: Agenda 1.2. Decisions - Actions - Owner, what, by when Notes"
            )
            graph.notes.create(title = "Efeji2ik3", body = "Diskwiwow")
            graph.notes.create(title = "Untitled", body = "")
        }
        val vm = graph.notesViewModel()
        runBlocking { graph.settings.setLayout(ListLayout.TWO_COLUMN) }
        compose.setContent {
            NotelyTheme(settings = AppSettings(themeMode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT, layout = ListLayout.TWO_COLUMN)) {
                NotesListScreen(
                    viewModel = vm,
                    onOpenNote = {},
                    onNewNote = {},
                    onOpenSettings = {},
                    onOpenMenu = {},
                    archivedCount = 0,
                    trashCount = 1,
                    labelsCount = 0
                )
            }
        }
        compose.waitForIdle()
        Thread.sleep(800)
        compose.waitForIdle()
        compose.saveScreenshot(name)
    }

    @Test
    fun hisThreeNotesLight() = hisNotes("chromatic-hisnotes-light", dark = false)

    @Test
    fun hisThreeNotesDark() = hisNotes("chromatic-hisnotes-dark", dark = true)

    /**
     * The proof frame: six notes in the real store, each carrying a different style by hand, drawn
     * by the notes list itself. Nothing is passed into a card; the list resolves every style.
     */
    private fun stylesThroughTheList(name: String, dark: Boolean) {
        val styles = listOf("plain", "frosted_glass", "editorial_magazine", "aurora_dark", "terminal", "ticket")
        runBlocking {
            styles.forEachIndexed { index, style ->
                val note = graph.notes.create(
                    title = "Style ${index + 1}: " + style.replace('_', ' '),
                    body = "A note written to show the face this style draws in the list, with enough text to fill it."
                )
                graph.notes.setCardStyle(note.id, style)
            }
        }
        val vm = graph.notesViewModel()
        runBlocking { graph.settings.setLayout(ListLayout.TWO_COLUMN) }
        compose.setContent {
            NotelyTheme(settings = AppSettings(themeMode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT, layout = ListLayout.TWO_COLUMN)) {
                NotesListScreen(
                    viewModel = vm,
                    onOpenNote = {},
                    onNewNote = {},
                    onOpenSettings = {},
                    onOpenMenu = {},
                    archivedCount = 0,
                    trashCount = 0,
                    labelsCount = 0
                )
            }
        }
        compose.waitForIdle()
        Thread.sleep(900)
        compose.waitForIdle()
        compose.saveScreenshot(name)
    }

    @Test
    fun stylesThroughTheListLight() = stylesThroughTheList("chromatic-styles-list-light", dark = false)

    @Test
    fun stylesThroughTheListDark() = stylesThroughTheList("chromatic-styles-list-dark", dark = true)

    @Test
    fun editorLight() = editor("chromatic-editor-light", dark = false)

    @Test
    fun editorDark() = editor("chromatic-editor-dark", dark = true)

    private fun editor(name: String, dark: Boolean) {
        val id = runBlocking {
            graph.notes.create(
                title = "Untitled note",
                body = "Reading plan for the week: two chapters a night, notes in the margin.",
                labels = listOf("Habits")
            ).id
        }
        compose.setContent {
            NotelyTheme(settings = AppSettings(themeMode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT)) {
                com.example.notely.ui.screens.EditorScreen(
                    viewModel = graph.editorViewModel(id),
                    onBack = {},
                    onOpenSettings = {}
                )
            }
        }
        compose.waitForIdle()
        Thread.sleep(900)
        compose.waitForIdle()
        compose.saveScreenshot(name)
    }

    /** The dark settings screen scrolled to the sync block, where the labels were black on black. */
    @Test
    fun settingsDarkScrolled() {
        seed()
        compose.setContent {
            NotelyTheme(settings = AppSettings(themeMode = ThemeMode.DARK)) {
                SettingsScreen(viewModel = graph.settingsViewModel(), onBack = {})
            }
        }
        compose.waitForIdle()
        Thread.sleep(500)
        compose.waitForIdle()
        compose.onNodeWithText("Sync details").performScrollTo()
        compose.waitForIdle()
        compose.saveScreenshot("chromatic-settings-dark-sync")
    }

    @Test
    fun labelsDark() = labels("chromatic-labels-dark", dark = true)

    @Test
    fun archiveDark() {
        seed()
        val vm = graph.notesViewModel()
        runBlocking {
            val note = graph.notes.create(title = "Archived one", body = "Kept out of the main list.", labels = listOf("Work"))
            graph.notes.setArchived(note.id, true)
        }
        compose.setContent {
            NotelyTheme(settings = AppSettings(themeMode = ThemeMode.DARK)) {
                LibraryScreen(viewModel = vm, onBack = {}, onOpenNote = {}, initialTab = 0)
            }
        }
        compose.waitForIdle()
        Thread.sleep(700)
        compose.waitForIdle()
        compose.saveScreenshot("chromatic-archive-dark")
    }

    private fun labels(name: String, dark: Boolean) {
        seed()
        val vm = graph.notesViewModel()
        compose.setContent {
            NotelyTheme(settings = AppSettings(themeMode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT)) {
                LabelsScreen(viewModel = vm, onBack = {}, onPickLabel = {})
            }
        }
        compose.waitForIdle()
        Thread.sleep(700)
        compose.waitForIdle()
        compose.saveScreenshot(name)
    }

    @Test
    fun labelsLight() {
        seed()
        val vm = graph.notesViewModel()
        compose.setContent {
            NotelyTheme(settings = AppSettings(themeMode = ThemeMode.LIGHT)) {
                LabelsScreen(viewModel = vm, onBack = {}, onPickLabel = {})
            }
        }
        compose.waitForIdle()
        Thread.sleep(600)
        compose.waitForIdle()
        compose.saveScreenshot("chromatic-labels-light")
    }
}
