package com.fotoflip.app

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fotoflip.app.data.GalleryAccess
import com.fotoflip.app.data.GalleryPermissions
import com.fotoflip.app.ui.MainViewModel
import com.fotoflip.app.ui.UiEvent
import com.fotoflip.app.ui.components.SwipeDirection
import com.fotoflip.app.ui.screens.HomeScreen
import com.fotoflip.app.ui.screens.OrganizeScreen
import com.fotoflip.app.ui.screens.PermissionScreen
import com.fotoflip.app.ui.screens.SettingsScreen
import com.fotoflip.app.ui.screens.StatsScreen
import com.fotoflip.app.ui.screens.TrashScreen
import kotlinx.coroutines.launch

enum class Screen { HOME, ORGANIZE, TRASH, STATS, SETTINGS }

@Composable
fun FotoFlipApp(vm: MainViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val access by vm.access.collectAsStateWithLifecycle()

    var screen by rememberSaveable { mutableStateOf(Screen.HOME) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Pedido de permissão para ler as fotos.
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        vm.checkAccess()
    }
    val requestAccess: () -> Unit = { permissionLauncher.launch(GalleryPermissions.required()) }

    // Janela oficial do Android que autoriza enviar fotos para a lixeira (ou restaurá-las).
    val systemRequestLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        vm.onRequestResult(approved = result.resultCode == Activity.RESULT_OK)
    }

    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            when (event) {
                is UiEvent.LaunchRequest ->
                    systemRequestLauncher.launch(IntentSenderRequest.Builder(event.sender).build())
                is UiEvent.Message ->
                    scope.launch { snackbarHostState.showSnackbar(event.text) }
            }
        }
    }

    BackHandler(enabled = screen != Screen.HOME) { screen = Screen.HOME }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (screen != Screen.HOME) {
                FotoFlipBottomBar(
                    current = screen,
                    pendingCount = ui.pending.size,
                    onSelect = { screen = it },
                )
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            when (screen) {
                Screen.HOME -> HomeScreen(
                    hasAccess = access != GalleryAccess.NONE,
                    loading = ui.loading,
                    remaining = ui.remaining,
                    reviewed = ui.reviewed,
                    onStart = {
                        if (access == GalleryAccess.NONE) requestAccess()
                        screen = Screen.ORGANIZE
                    },
                )

                Screen.ORGANIZE -> if (access == GalleryAccess.NONE) {
                    PermissionScreen(onRequest = requestAccess)
                } else {
                    OrganizeScreen(
                        ui = ui,
                        access = access,
                        haptics = settings.haptics,
                        onSwiped = { photo, direction ->
                            vm.decide(photo, keep = direction == SwipeDirection.RIGHT)
                        },
                        onUndo = vm::undoLast,
                        onSendToTrash = vm::sendQueueToTrash,
                        onManageAccess = requestAccess,
                        onGoToTrash = { screen = Screen.TRASH },
                    )
                }

                Screen.TRASH -> if (access == GalleryAccess.NONE) {
                    PermissionScreen(onRequest = requestAccess)
                } else {
                    TrashScreen(
                        ui = ui,
                        onSendQueue = vm::sendQueueToTrash,
                        onReturnToDeck = vm::returnToDeck,
                        onRestore = vm::restoreFromTrash,
                    )
                }

                Screen.STATS -> if (access == GalleryAccess.NONE) {
                    PermissionScreen(onRequest = requestAccess)
                } else {
                    StatsScreen(ui = ui)
                }

                Screen.SETTINGS -> SettingsScreen(
                    settings = settings,
                    access = access,
                    onNewestFirst = vm::setNewestFirst,
                    onHaptics = vm::setHaptics,
                    onTheme = vm::setTheme,
                    onManageAccess = requestAccess,
                    onResetProgress = vm::resetProgress,
                )
            }
        }
    }
}

@Composable
private fun FotoFlipBottomBar(
    current: Screen,
    pendingCount: Int,
    onSelect: (Screen) -> Unit,
) {
    NavigationBar {
        NavigationBarItem(
            selected = current == Screen.ORGANIZE,
            onClick = { onSelect(Screen.ORGANIZE) },
            icon = { Icon(painterResource(R.drawable.ic_photo), contentDescription = null) },
            label = { Text("Organizar") },
        )
        NavigationBarItem(
            selected = current == Screen.TRASH,
            onClick = { onSelect(Screen.TRASH) },
            icon = {
                BadgedBox(
                    badge = {
                        if (pendingCount > 0) Badge { Text(pendingCount.toString()) }
                    },
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null)
                }
            },
            label = { Text("Lixeira") },
        )
        NavigationBarItem(
            selected = current == Screen.STATS,
            onClick = { onSelect(Screen.STATS) },
            icon = { Icon(painterResource(R.drawable.ic_stats), contentDescription = null) },
            label = { Text("Estatísticas") },
        )
        NavigationBarItem(
            selected = current == Screen.SETTINGS,
            onClick = { onSelect(Screen.SETTINGS) },
            icon = { Icon(Icons.Default.Settings, contentDescription = null) },
            label = { Text("Ajustes") },
        )
    }
}
