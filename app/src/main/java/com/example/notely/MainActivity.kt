package com.example.notely

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.notely.ui.screens.EditorScreen
import com.example.notely.ui.screens.NotesListScreen
import com.example.notely.ui.screens.SettingsScreen
import com.example.notely.ui.theme.NotelyTheme
import com.example.notely.vm.SettingsViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val shellViewModel: SettingsViewModel = hiltViewModel()
            val settings by shellViewModel.settings.collectAsStateWithLifecycle()

            NotelyTheme(settings = settings) {
                val navController = rememberNavController()
                val context = LocalContext.current

                // The Google consent screen, when Google asks for one before handing out a token.
                val consentLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.StartIntentSenderForResult()
                ) { result -> shellViewModel.completeConsent(result.data) }

                NavHost(navController = navController, startDestination = "notes") {
                    composable("notes") {
                        val notesViewModel: com.example.notely.vm.NotesViewModel = hiltViewModel()
                        LaunchedEffect(Unit) { notesViewModel.onForeground() }
                        NotesListScreen(
                            viewModel = notesViewModel,
                            onOpenNote = { id -> navController.navigate("editor/$id") },
                            onNewNote = { template ->
                                notesViewModel.create(template) { id -> navController.navigate("editor/$id") }
                            },
                            onOpenSettings = { navController.navigate("settings") },
                            onOpenLibrary = { navController.navigate("library") }
                        )
                    }
                    composable("editor/{noteId}") {
                        val editorViewModel: com.example.notely.vm.EditorViewModel = hiltViewModel()
                        EditorScreen(
                            viewModel = editorViewModel,
                            onBack = { navController.popBackStack() },
                            onOpenSettings = { navController.navigate("settings") }
                        )
                    }
                    composable("library") {
                        val notesViewModel: com.example.notely.vm.NotesViewModel = hiltViewModel()
                        com.example.notely.ui.screens.LibraryScreen(
                            viewModel = notesViewModel,
                            onBack = { navController.popBackStack() },
                            onOpenNote = { id -> navController.navigate("editor/$id") }
                        )
                    }
                    composable("settings") {
                        SettingsScreen(
                            viewModel = shellViewModel,
                            onBack = { navController.popBackStack() },
                            onSignIn = {
                                val activity = context as? android.app.Activity
                                if (activity != null) {
                                    shellViewModel.signIn(activity) { sender ->
                                        consentLauncher.launch(IntentSenderRequest.Builder(sender).build())
                                    }
                                }
                            },
                            onSyncNow = { shellViewModel.syncNow() },
                            onSignOut = { shellViewModel.signOut() }
                        )
                    }
                }
            }
        }
    }
}
