package com.example.notely.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.notely.ui.redesign.DeckDetail
import com.example.notely.ui.redesign.DeckNotes
import com.example.notely.ui.redesign.DeckSettings
import com.example.notely.ui.redesign.Direction
import com.example.notely.ui.redesign.EditorialDetail
import com.example.notely.ui.redesign.EditorialNotes
import com.example.notely.ui.redesign.EditorialSettings
import com.example.notely.ui.redesign.TilesDetail
import com.example.notely.ui.redesign.TilesNotes
import com.example.notely.ui.redesign.TilesSettings
import com.example.notely.ui.redesign.previewNotes
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The three redesign directions, rendered from the composables themselves: the notes list, the
 * settings screen and a note, for each. Nothing here is wired into the app; these exist so a
 * direction can be chosen from real screens before any of it is built.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RedesignGalleryTest {

    @get:Rule
    val compose = createComposeRule()

    private fun render(name: String, direction: Direction, content: @Composable () -> Unit) {
        compose.setContent {
            Box(Modifier.fillMaxSize()) {
                content()
                Box(Modifier.align(Alignment.BottomStart).padding(10.dp)) {
                    Text(
                        "${direction.label} · $name",
                        color = Color(0xFF9A9A9A),
                        fontSize = 10.sp,
                        modifier = Modifier.background(Color(0x22000000)).padding(4.dp)
                    )
                }
            }
        }
        compose.waitForIdle()
        compose.saveScreenshot("redesign-${direction.name.lowercase()}-$name")
    }

    @Test fun deckNotes() = render("notes", Direction.DECK) { DeckNotes() }
    @Test fun deckSettings() = render("settings", Direction.DECK) { DeckSettings() }
    @Test fun deckNote() = render("note", Direction.DECK) { DeckDetail(previewNotes.first()) }

    @Test fun tilesNotes() = render("notes", Direction.TILES) { TilesNotes() }
    @Test fun tilesSettings() = render("settings", Direction.TILES) { TilesSettings() }
    @Test fun tilesNote() = render("note", Direction.TILES) { TilesDetail(previewNotes.first()) }

    @Test fun editorialNotes() = render("notes", Direction.EDITORIAL) { EditorialNotes() }
    @Test fun editorialSettings() = render("settings", Direction.EDITORIAL) { EditorialSettings() }
    @Test fun editorialNote() = render("note", Direction.EDITORIAL) { EditorialDetail(previewNotes.first()) }
}
