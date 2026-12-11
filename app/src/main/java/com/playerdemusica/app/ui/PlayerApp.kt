package com.playerdemusica.app.ui

import android.Manifest
import android.app.Activity
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.playerdemusica.app.data.Effects
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

/** Altura reservada para o mini-player e a barra inferior. */
private val BarsHeight = 176.dp

private enum class Overlay { None, Search, Settings, Equalizer }

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun PlayerApp(
    viewModel: LibraryViewModel,
    playback: PlaybackController,
    audioPermission: String,
    hasAudioPermission: () -> Boolean,
) {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(hasAudioPermission()) }
    var section by rememberSaveable { mutableStateOf(Section.Songs) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    var showQueue by rememberSaveable { mutableStateOf(false) }
    var overlay by rememberSaveable { mutableStateOf(Overlay.None) }
    val library by viewModel.library.collectAsStateWithLifecycle()
    val syncing by viewModel.syncing.collectAsStateWithLifecycle()
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()

    val controller = playback.player
    val nowPlaying = rememberNowPlaying(controller)
    val artwork by rememberArtwork(nowPlaying?.art, sizePx = 900)
    val colors = rememberArtColors(artwork)
    val haze = rememberHazeState()

    // Animações e leitura do som só com o app na frente e tocando.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val lifecycleState by lifecycle.currentStateFlow.collectAsStateWithLifecycle()
    val visible = lifecycleState.isAtLeast(Lifecycle.State.RESUMED)
    val running = visible && nowPlaying?.playing == true
    val motion = rememberMotion(
        running = running,
        audio = running && prefs.effects != Effects.Off,
        delayMs = prefs.visualizerDelayMs,
        intensity = when (prefs.effects) {
            Effects.Off -> 0f
            Effects.Subtle -> 1f
            Effects.Intense -> 1.8f
        },
    )

    val permissions = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        granted = hasAudioPermission()
        if (granted) viewModel.sync()
    }
    val writer = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result -> viewModel.onWritePermission(result.resultCode == Activity.RESULT_OK) }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }
    LaunchedEffect(viewModel) {
        viewModel.writeRequests.collect { writer.launch(IntentSenderRequest.Builder(it).build()) }
    }

    val bottomPadding = PaddingValues(
        bottom = BarsHeight +
            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
    )
    val dark = isDark(prefs.theme)
    val view = LocalView.current
    SideEffect {
        // Ícones da barra de status legíveis no tema escolhido, não só no do sistema.
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }

    PlayerTheme(dark) {
        val background = MaterialTheme.colorScheme.background
        CompositionLocalProvider(
            LocalPlayback provides playback,
            LocalLibrary provides viewModel,
            LocalMotion provides motion,
        ) {
            Surface(Modifier.fillMaxSize()) {
                SharedTransitionLayout(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize()) {
                        // Tudo o que o vidro desfoca fica nesta camada.
                        Box(
                            Modifier
                                .fillMaxSize()
                                .hazeSource(state = haze)
                                .fluidBackground(colors, background, motion)
                                .statusBarsPadding(),
                            contentAlignment = Alignment.Center,
                        ) {
                            val current = library
                            when {
                                !granted -> Button(
                                    onClick = {
                                        val wanted = buildList {
                                            add(audioPermission)
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                add(Manifest.permission.POST_NOTIFICATIONS)
                                            }
                                        }
                                        permissions.launch(wanted.toTypedArray())
                                    },
                                ) { Text("Permitir acesso às músicas") }

                                current == null || (syncing && current.allFolders.isEmpty()) ->
                                    Text("Procurando músicas…")

                                overlay == Overlay.Search ->
                                    SearchScreen(current, bottomPadding) { overlay = Overlay.None }

                                section == Section.Playlists ->
                                    PlaylistsScreen(current, bottomPadding) { overlay = Overlay.Search }

                                else -> LibraryScreen(
                                    library = current,
                                    section = section,
                                    bottomPadding = bottomPadding,
                                    onSearch = { overlay = Overlay.Search },
                                    onSettings = { overlay = Overlay.Settings },
                                )
                            }
                        }

                        Column(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AnimatedVisibility(
                                visible = !expanded && nowPlaying != null,
                                enter = fadeIn(),
                                exit = fadeOut(),
                            ) {
                                if (nowPlaying != null && controller != null) {
                                    MiniPlayer(
                                        state = nowPlaying,
                                        player = controller,
                                        artwork = artwork,
                                        accent = colors.accent,
                                        haze = haze,
                                        onExpand = { expanded = true },
                                        modifier = Modifier.sharedBounds(
                                            rememberSharedContentState("player"),
                                            this@AnimatedVisibility,
                                        ),
                                        artworkModifier = Modifier.sharedElement(
                                            rememberSharedContentState("artwork"),
                                            this@AnimatedVisibility,
                                        ),
                                    )
                                }
                            }
                            if (granted) {
                                NavigationBar(section, haze) {
                                    section = it
                                    if (overlay == Overlay.Search) overlay = Overlay.None
                                }
                            }
                        }

                        val current = library
                        if (overlay == Overlay.Settings && current != null) {
                            SettingsScreen(
                                library = current,
                                onBack = { overlay = Overlay.None },
                                onOpenEqualizer = { overlay = Overlay.Equalizer },
                            )
                        }

                        AnimatedVisibility(
                            visible = expanded && nowPlaying != null,
                            enter = fadeIn(),
                            exit = fadeOut(),
                        ) {
                            if (nowPlaying != null && controller != null) {
                                NowPlayingScreen(
                                    state = nowPlaying,
                                    player = controller,
                                    artwork = artwork,
                                    colors = colors,
                                    background = background,
                                    favorite = nowPlaying.trackId?.let { it in current?.favoriteIds.orEmpty() } == true,
                                    onClose = { expanded = false },
                                    onOpenQueue = { showQueue = true },
                                    onOpenEqualizer = { overlay = Overlay.Equalizer },
                                    modifier = Modifier.sharedBounds(
                                        rememberSharedContentState("player"),
                                        this@AnimatedVisibility,
                                    ),
                                    artworkModifier = Modifier.sharedElement(
                                        rememberSharedContentState("artwork"),
                                        this@AnimatedVisibility,
                                    ),
                                )
                            }
                        }

                        if (showQueue && controller != null) {
                            QueueScreen(controller) { showQueue = false }
                        }
                        if (overlay == Overlay.Equalizer) {
                            EqualizerScreen { overlay = Overlay.None }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NavigationBar(selected: Section, haze: HazeState, onSelect: (Section) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .glass(haze, RoundedCornerShape(30.dp))
            .padding(vertical = 8.dp),
    ) {
        Section.entries.forEach { section ->
            val color = if (section == selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
            Column(
                Modifier
                    .weight(1f)
                    .selectable(
                        selected = section == selected,
                        role = Role.Tab,
                        onClick = { onSelect(section) },
                    )
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(painterResource(section.icon), contentDescription = null, tint = color)
                Text(section.label, style = MaterialTheme.typography.labelSmall, color = color)
            }
        }
    }
}
