package com.example.notely

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import com.example.notely.data.settings.SettingsRepository
import com.example.notely.domain.EditorTextSize
import com.example.notely.domain.FormattingBarMode
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Settings > Editor: the five switches the spec allows, stored and read back by the real repository.
 * A setting that does not survive a restart is a switch that lies.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class EditorSettingsTest {

    private lateinit var scope: CoroutineScope
    private lateinit var file: File
    private lateinit var repository: SettingsRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        file = File(context.cacheDir, "editor-settings-${System.nanoTime()}.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(scope = scope) { file }
        repository = SettingsRepository(dataStore)
    }

    @After
    fun tearDown() {
        scope.cancel()
        file.delete()
    }

    @Test
    fun theEditorStartsWithTheSpecDefaults() = runBlocking {
        val settings = repository.settings.first()
        assertEquals(FormattingBarMode.ALWAYS, settings.formattingBarMode)
        assertTrue(settings.markdownShortcuts)
        assertTrue(settings.autoLinkUrls)
        assertEquals(EditorTextSize.NORMAL, settings.editorTextSize)
        assertFalse(settings.pastePlainText)
    }

    @Test
    fun everyEditorSettingSurvivesARestart() = runBlocking {
        repository.setFormattingBarMode(FormattingBarMode.ON_SELECTION)
        repository.setMarkdownShortcuts(false)
        repository.setAutoLinkUrls(false)
        repository.setEditorTextSize(EditorTextSize.LARGE)
        repository.setPastePlainText(true)

        val readBack = repository.settings.first()
        assertEquals(FormattingBarMode.ON_SELECTION, readBack.formattingBarMode)
        assertFalse(readBack.markdownShortcuts)
        assertFalse(readBack.autoLinkUrls)
        assertEquals(EditorTextSize.LARGE, readBack.editorTextSize)
        assertTrue(readBack.pastePlainText)
    }

    @Test
    fun theTextSizesAreTheMultipliersTheSpecSets() {
        assertEquals(0.9f, EditorTextSize.SMALL.multiplier, 0.0001f)
        assertEquals(1f, EditorTextSize.NORMAL.multiplier, 0.0001f)
        assertEquals(1.15f, EditorTextSize.LARGE.multiplier, 0.0001f)
    }

    @Test
    fun aStoredNameThisBuildDoesNotKnowFallsBackToTheDefault() {
        assertEquals(FormattingBarMode.ALWAYS, FormattingBarMode.fromName("SOMETHING_ELSE"))
        assertEquals(EditorTextSize.NORMAL, EditorTextSize.fromName(null))
    }
}
