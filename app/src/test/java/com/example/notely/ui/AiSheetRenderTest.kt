package com.example.notely.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.example.notely.ai.AiAction
import com.example.notely.domain.AppSettings
import com.example.notely.domain.ThemeMode
import com.example.notely.ui.screens.AiSheetContent
import com.example.notely.ui.theme.NotelyTheme
import com.example.notely.vm.AiUi
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The AI sheet as it is drawn, in each state that matters: the action list with the write box, the
 * side-by-side preview before anything is applied, and the honest message when there is no key.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AiSheetRenderTest {

    @get:Rule
    val compose = createComposeRule()

    private fun render(name: String, state: AiUi, assertText: String) {
        compose.setContent {
            NotelyTheme(settings = AppSettings(themeMode = ThemeMode.LIGHT)) {
                Surface(Modifier.fillMaxWidth()) {
                    androidx.compose.foundation.layout.Column(Modifier.padding(0.dp)) {
                        AiSheetContent(
                            state = state,
                            clipboard = {},
                            onChoose = { _, _ -> },
                            onWrite = {},
                            onSaveKey = {},
                            onAcceptConsent = {},
                            onDeclineConsent = {},
                            onReplace = {},
                            onInsert = {},
                            onRetry = {},
                            onClose = {},
                            onOpenSettings = {}
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.waitUntil(5_000) { compose.countWithText(assertText) > 0 }
        compose.saveScreenshot(name)
    }

    @Test
    fun theActionListWithTheWriteBox() = render(
        "ai-actions",
        AiUi.Actions,
        "Write a note"
    )

    @Test
    fun thePreviewBeforeAnythingIsApplied() = render(
        "ai-preview",
        AiUi.Done(
            action = AiAction.OFFICIAL_EMAIL,
            original = "call the roofer back about the leak above the window sometime this week",
            result = "Dear Sir,\n\nI am writing about the leak above the window and would be grateful " +
                "if you could call me back this week.\n\nKind regards,\nZeko"
        ),
        "Original"
    )

    @Test
    fun theMessageWhenThereIsNoKey() = render(
        "ai-no-key",
        AiUi.NeedsKey(AiAction.PROOFREAD),
        "A Gemini key is needed"
    )
}
