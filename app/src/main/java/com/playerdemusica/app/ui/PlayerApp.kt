package com.playerdemusica.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.playerdemusica.app.data.Track
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

/** Altura reservada para o mini-player e a barra inferior. */
private val BarsHeight = 176.dp

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun PlayerApp(
    viewModel: LibraryViewModel,
    controller: Player?,
    audioPermission: String,
    hasAudioPermission: () -> Boolean,
    onPlay: (List<Track>, Int) -> Unit,
) {
    var granted by remember { mutableStateOf(hasAudioPermission()) }
    var section by rememberSaveable { mutableStateOf(Section.Songs) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    val library by viewModel.library.collectAsStateWithLifecycle()
    val syncing by viewModel.syncing.collectAsStateWithLifecycle()

    val nowPlaying = rememberNowPlaying(controller)
    val artwork by rememberArtwork(nowPlaying?.uri, sizePx = 900, embedded = nowPlaying?.artworkData)
    val accent = rememberAccent(artwork)
    val haze = rememberHazeState()

    val permissions = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        granted = hasAudioPermission()
        if (granted) viewModel.sync()
    }

    val bottomPadding = PaddingValues(
        bottom = BarsHeight +
            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
    )

    PlayerTheme {
        Surface(Modifier.fillMaxSize()) {
            SharedTransitionLayout(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize()) {
                    // Tudo o que o vidro desfoca fica nesta camada.
                    Box(
                        Modifier
                            .fillMaxSize()
                            .hazeSource(state = haze)
                            .aurora { accent.value }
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

                            else -> LibraryScreen(current, section, viewModel, onPlay, bottomPadding)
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
                        if (granted) NavigationBar(section, haze) { section = it }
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
                                accent = accent,
                                onClose = { expanded = false },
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
