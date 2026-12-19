package com.example.notely.ui

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.notely.ui.screens.EditorScreen
import com.example.notely.ui.screens.LabelsScreen
import com.example.notely.ui.screens.LibraryScreen
import com.example.notely.ui.screens.NotesListScreen
import com.example.notely.ui.screens.SettingsScreen
import com.example.notely.ui.theme.NotelyTheme
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.notely.vm.EditorViewModel
import com.example.notely.vm.NotesViewModel
import com.example.notely.vm.SettingsViewModel
import kotlinx.coroutines.launch

/**
 * The whole app shell: the theme, the drawer and the routes. It takes its two view models from the
 * caller so the real navigation can be driven by a UI test, with the activity only supplying them.
 */
@Composable
fun NotelyApp(
    shellViewModel: SettingsViewModel,
    notesViewModel: NotesViewModel,
    editorViewModelFor: @Composable (String) -> EditorViewModel = { hiltViewModel() }
) {
    val settings by shellViewModel.settings.collectAsStateWithLifecycle()
    NotelyTheme(settings = settings) {

            val navController = rememberNavController()
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val drawerState = rememberDrawerState(DrawerValue.Closed)

            // One view model for the drawer counts and the top level screens, so a note archived
            // from the list is counted and listed by the same state the drawer shows.
            val archived by notesViewModel.archived.collectAsStateWithLifecycle()
            val trash by notesViewModel.trash.collectAsStateWithLifecycle()
            val labels by notesViewModel.labels.collectAsStateWithLifecycle()
            val backStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = backStackEntry?.destination?.route

            // The Google consent screen, when Google asks for one before handing out a token.
            val consentLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartIntentSenderForResult()
            ) { result -> shellViewModel.completeConsent(result.data) }

            fun go(route: String) {
                navController.navigate(route) {
                    launchSingleTop = true
                    popUpTo("notes")
                }
                scope.launch { drawerState.close() }
            }

            ModalNavigationDrawer(
                drawerState = drawerState,
                gesturesEnabled = drawerState.isOpen,
                drawerContent = {
                    ModalDrawerSheet {
                        Text(
                            text = "Notely",
                            modifier = Modifier.padding(start = 24.dp, top = 24.dp, bottom = 12.dp),
                            style = androidx.compose.material3.MaterialTheme.typography.headlineSmall
                        )
                        HorizontalDivider()
                        NavigationDrawerItem(
                            label = { Text("Notes") },
                            icon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                            selected = currentRoute == "notes",
                            onClick = { go("notes") },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                        NavigationDrawerItem(
                            label = { Text("Archive (" + archived.size + ")") },
                            icon = { Icon(Icons.Filled.Star, contentDescription = null) },
                            selected = currentRoute == "archive",
                            onClick = { go("archive") },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                        NavigationDrawerItem(
                            label = { Text("Trash (" + trash.size + ")") },
                            icon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                            selected = currentRoute == "trash",
                            onClick = { go("trash") },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                        NavigationDrawerItem(
                            label = { Text("Labels (" + labels.size + ")") },
                            icon = { Icon(Icons.Filled.List, contentDescription = null) },
                            selected = currentRoute == "labels",
                            onClick = { go("labels") },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                        HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        NavigationDrawerItem(
                            label = { Text("Settings") },
                            icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                            selected = currentRoute == "settings",
                            onClick = { go("settings") },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                    }
                }
            ) {
                NavHost(navController = navController, startDestination = "notes") {
                    composable("notes") {
                        LaunchedEffect(Unit) { notesViewModel.onForeground() }
                        NotesListScreen(
                            viewModel = notesViewModel,
                            onOpenNote = { id -> navController.navigate("editor/$id") },
                            onNewNote = { template ->
                                notesViewModel.create(template) { id -> navController.navigate("editor/$id") }
                            },
                            onOpenSettings = { navController.navigate("settings") },
                            onOpenMenu = { scope.launch { drawerState.open() } }
                        )
                    }
                    composable("editor/{noteId}") { entry ->
                        val noteId = entry.arguments?.getString("noteId").orEmpty()
                        EditorScreen(
                            viewModel = editorViewModelFor(noteId),
                            onBack = { navController.popBackStack() },
                            onOpenSettings = { navController.navigate("settings") }
                        )
                    }
                    composable("archive") {
                        LibraryScreen(
                            viewModel = notesViewModel,
                            onBack = { navController.popBackStack() },
                            onOpenNote = { id -> navController.navigate("editor/$id") },
                            initialTab = 0
                        )
                    }
                    composable("trash") {
                        LibraryScreen(
                            viewModel = notesViewModel,
                            onBack = { navController.popBackStack() },
                            onOpenNote = { id -> navController.navigate("editor/$id") },
                            initialTab = 1
                        )
                    }
                    composable("labels") {
                        LabelsScreen(
                            viewModel = notesViewModel,
                            onBack = { navController.popBackStack() },
                            onPickLabel = { label ->
                                notesViewModel.setQuery(label)
                                navController.navigate("notes") {
                                    launchSingleTop = true
                                    popUpTo("notes") { inclusive = true }
                                }
                            }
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
