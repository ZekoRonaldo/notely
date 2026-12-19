package com.example.notely.ui

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.notely.ai.GeminiClient
import com.example.notely.data.local.NotelyDatabase
import com.example.notely.data.repository.NotesRepository
import com.example.notely.data.settings.SettingsRepository
import com.example.notely.sync.ChangePage
import com.example.notely.sync.DataStoreSyncStateStore
import com.example.notely.sync.RemoteFile
import com.example.notely.sync.RemoteNote
import com.example.notely.sync.RemoteStore
import com.example.notely.sync.SyncConfig
import com.example.notely.sync.SyncEngine
import com.example.notely.sync.SyncManager
import com.example.notely.sync.SyncScheduler
import com.example.notely.sync.SyncStateStore
import com.example.notely.sync.SystemTimeSource
import com.example.notely.sync.TimeSource
import com.example.notely.sync.auth.GoogleAuthManager
import com.example.notely.util.SecureKeyStore
import com.example.notely.vm.EditorViewModel
import com.example.notely.vm.NotesViewModel
import com.example.notely.vm.SettingsViewModel
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient

/**
 * The real screens, the real view models and a real database, wired by hand. Only Drive and the Google
 * sign-in are faked, because neither exists on this machine. Everything a UI test touches is the
 * production code path: Room, the repositories, the view models and the composables.
 */
class TestGraph {

    val context: Context = ApplicationProvider.getApplicationContext()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val dataStoreFile = File(context.cacheDir, "test-settings-${System.nanoTime()}.preferences_pb")

    val dataStore: DataStore<Preferences> = PreferenceDataStoreFactory.create(scope = scope) { dataStoreFile }

    val json: Json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    val database: NotelyDatabase = Room.inMemoryDatabaseBuilder(context, NotelyDatabase::class.java)
        .allowMainThreadQueries()
        .build()

    val notes: NotesRepository = NotesRepository(database.noteDao(), json)
    val settings: SettingsRepository = SettingsRepository(dataStore)
    val secureKeyStore = SecureKeyStore(context)
    val remote = FakeDrive()
    val syncState: SyncStateStore = DataStoreSyncStateStore(dataStore)
    val config = object : SyncConfig() {
        override val webClientId: String = ""
        override val driveScope: String = "https://www.googleapis.com/auth/drive.appdata"
    }
    val clock: TimeSource = SystemTimeSource()
    val engine = SyncEngine(notes, remote, syncState, config, clock)
    val scheduler = SyncScheduler(context, config)
    val auth = GoogleAuthManager(context, secureKeyStore, config, clock)
    val syncManager = SyncManager(engine, syncState, auth, config, scheduler)
    val gemini = GeminiClient(OkHttpClient(), json)

    fun notesViewModel() = NotesViewModel(notes, settings, syncManager)

    fun editorViewModel(noteId: String) = EditorViewModel(
        repository = notes,
        geminiClient = gemini,
        secureKeyStore = secureKeyStore,
        settingsRepository = settings,
        syncScheduler = scheduler,
        savedStateHandle = SavedStateHandle(mapOf("noteId" to noteId))
    )

    fun settingsViewModel() = SettingsViewModel(settings, secureKeyStore, syncManager, auth)

    fun close() {
        database.close()
        dataStoreFile.delete()
    }

    /** A Drive that keeps everything in memory; the UI tests never reach the network. */
    class FakeDrive : RemoteStore {
        val files = LinkedHashMap<String, RemoteNote>()

        override suspend fun listAll(): List<RemoteFile> =
            files.map { (id, note) -> RemoteFile(id, 1_000, note) }

        override suspend fun download(fileId: String): RemoteFile? =
            files[fileId]?.let { RemoteFile(fileId, 1_000, it) }

        override suspend fun create(note: RemoteNote): RemoteFile {
            val id = "file-${files.size + 1}"
            files[id] = note
            return RemoteFile(id, 1_000, note)
        }

        override suspend fun update(fileId: String, note: RemoteNote): RemoteFile {
            files[fileId] = note
            return RemoteFile(fileId, 1_000, note)
        }

        override suspend fun delete(fileId: String) {
            files.remove(fileId)
        }

        override suspend fun startPageToken(): String = "token-0"

        override suspend fun changes(pageToken: String): ChangePage =
            ChangePage(emptyList(), emptyList(), null, "token-1")
    }
}
