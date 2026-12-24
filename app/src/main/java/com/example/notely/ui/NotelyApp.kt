package com.example.notely.ui

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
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
import com.example.notely.ui.theme.LocalIsDarkTheme
import com.example.notely.ui.theme.NotelyTheme
import com.example.notely.ui.theme.Poppins
import com.example.notely.ui.theme.accentBrush
import com.example.notely.ui.theme.chromaticSkin
import com.example.notely.ui.screens.ChromaticDrawerItem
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
            val skin = chromaticSkin(LocalIsDarkTheme.current)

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

            // Edge to edge: the page gradient fills the window, and everything the user touches
            // sits inside the system bars. One inset here covers every screen, the sheets and the
            // editor, instead of each screen guessing.
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            listOf(skin.pageTop, skin.pageBottom)
                        )
                    )
            ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
            ModalNavigationDrawer(
                drawerState = drawerState,
                gesturesEnabled = drawerState.isOpen,
                drawerContent = {
                    NotelyDrawer(
                        currentRoute = currentRoute,
                        archivedCount = archived.size,
                        trashCount = trash.size,
                        labelsCount = labels.size,
                        onGo = { route -> go(route) }
                    )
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
                            onOpenMenu = { scope.launch { drawerState.open() } },
                            onOpenArchive = { go("archive") },
                            onOpenTrash = { go("trash") },
                            onOpenLabels = { go("labels") },
                            archivedCount = archived.size,
                            trashCount = trash.size,
                            labelsCount = labels.size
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
    }
}

/**
 * The drawer, on its own so it can be rendered and looked at without the whole app around it.
 * The destinations and their order are the app's; only the drawing is Chromatic Studio.
 */
@Composable
fun NotelyDrawer(
    currentRoute: String?,
    archivedCount: Int,
    trashCount: Int,
    labelsCount: Int,
    onGo: (String) -> Unit
) {
    val skin = chromaticSkin(LocalIsDarkTheme.current)
    ModalDrawerSheet(
        drawerContainerColor = androidx.compose.ui.graphics.Color.Transparent,
        drawerContentColor = skin.ink,
        modifier = Modifier.background(
            androidx.compose.ui.graphics.Brush.verticalGradient(listOf(skin.pageTop, skin.pageBottom))
        )
    ) {
        // The drawer wears the same mark and the same gradient as the header.
        Row(
            Modifier.padding(start = 22.dp, end = 22.dp, top = 26.dp, bottom = 18.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(42.dp)
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
                    .background(skin.accentBrush()),
                contentAlignment = androidx.compose.ui.Alignment.Center
            ) {
                androidx.compose.foundation.Canvas(Modifier.size(24.dp)) {
                    // A quill: the shaft, then the two vanes either side of it.
                    val w = size.width
                    val h = size.height
                    val shaft = androidx.compose.ui.graphics.Path().apply {
                        moveTo(w * 0.18f, h * 0.92f)
                        quadraticBezierTo(w * 0.5f, h * 0.55f, w * 0.86f, h * 0.10f)
                    }
                    drawPath(
                        shaft,
                        androidx.compose.ui.graphics.Color.White,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                            width = w * 0.07f,
                            cap = androidx.compose.ui.graphics.StrokeCap.Round
                        )
                    )
                    val vane = androidx.compose.ui.graphics.Path().apply {
                        moveTo(w * 0.30f, h * 0.80f)
                        quadraticBezierTo(w * 0.22f, h * 0.42f, w * 0.72f, h * 0.16f)
                        quadraticBezierTo(w * 0.62f, h * 0.58f, w * 0.30f, h * 0.80f)
                        close()
                    }
                    drawPath(vane, androidx.compose.ui.graphics.Color.White.copy(alpha = 0.92f))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    "Notely",
                    fontFamily = Poppins,
                    fontWeight = FontWeight.Bold,
                    fontSize = 21.sp,
                    color = skin.ink
                )
                Text(
                    "Capture • Organize • Remember",
                    fontFamily = Poppins,
                    fontSize = 10.sp,
                    color = skin.inkSoft
                )
            }
        }
        ChromaticDrawerItem(
            label = "Notes",
            icon = Icons.Filled.Edit,
            selected = currentRoute == "notes",
            onClick = { onGo("notes") }
        )
        ChromaticDrawerItem(
            label = "Archive (" + archivedCount + ")",
            icon = Icons.Filled.Star,
            selected = currentRoute == "archive",
            onClick = { onGo("archive") }
        )
        ChromaticDrawerItem(
            label = "Trash (" + trashCount + ")",
            icon = Icons.Filled.Delete,
            selected = currentRoute == "trash",
            onClick = { onGo("trash") }
        )
        ChromaticDrawerItem(
            label = "Labels (" + labelsCount + ")",
            icon = Icons.Filled.List,
            selected = currentRoute == "labels",
            onClick = { onGo("labels") }
        )
        Spacer(Modifier.padding(vertical = 8.dp))
        ChromaticDrawerItem(
            label = "Settings",
            icon = Icons.Filled.Settings,
            selected = currentRoute == "settings",
            onClick = { onGo("settings") }
        )
    }
}

