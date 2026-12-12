package com.playerdemusica.app.ui

import android.Manifest
import android.app.Activity
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.playerdemusica.app.R
import com.playerdemusica.app.data.Effects

/** Altura reservada para o mini-player e a barra inferior. */
private val BarsHeight = 100.dp

private enum class Overlay { None, Search, Settings, Sound, Playlists }

@Composable
fun PlayerApp(
    viewModel: LibraryViewModel,
    playback: PlaybackController,
    audioPermission: String,
    hasAudioPermission: () -> Boolean,
) {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(hasAudioPermission()) }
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
    val view = LocalView.current
    SideEffect {
        // O couro e a noite são escuros: ícones claros nas barras do sistema.
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
    }

    PlayerTheme(dark = false) {
        CompositionLocalProvider(
            LocalPlayback provides playback,
            LocalLibrary provides viewModel,
            LocalMotion provides motion,
            LocalArtColors provides colors,
            LocalNowPlaying provides nowPlaying,
            LocalMotionReduced provides prefs.motionReduced,
        ) {
            Box(Modifier.fillMaxSize().background(Grimorio.Fundo)) {
                val current = library
                val screen = when {
                    !granted -> "permission"
                    current == null || (syncing && current.allFolders.isEmpty()) -> "loading"
                    overlay == Overlay.Search -> "search"
                    overlay == Overlay.Playlists -> "playlists"
                    else -> "biblioteca"
                }
                AnimatedContent(
                    targetState = screen,
                    transitionSpec = {
                        (fadeIn(tween(240, delayMillis = 60)) + scaleIn(tween(300), initialScale = 0.98f)) togetherWith
                            (fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.98f))
                    },
                    label = "screen",
                ) { target ->
                    val lib = library
                    when {
                        target == "permission" -> FolhaSolta {
                            Welcome {
                                val wanted = buildList {
                                    add(audioPermission)
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        add(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }
                                permissions.launch(wanted.toTypedArray())
                            }
                        }

                        target == "loading" || lib == null -> FolhaSolta { Loading() }

                        target == "search" -> {
                            BackHandler { overlay = Overlay.None }
                            FolhaSolta { SearchScreen(lib, PaddingValues(bottom = BarsHeight)) { overlay = Overlay.None } }
                        }

                        target == "playlists" -> {
                            BackHandler { overlay = Overlay.None }
                            FolhaSolta {
                                PlaylistsScreen(
                                    lib,
                                    PaddingValues(bottom = BarsHeight),
                                    onClose = { overlay = Overlay.None },
                                    onSearch = { overlay = Overlay.Search },
                                )
                            }
                        }

                        else -> BibliotecaPixel(
                            library = lib,
                            bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                                if (nowPlaying != null) AlturaFogueira else 0.dp,
                            // Coberta pelo player ou por outra tela, a biblioteca para de desenhar.
                            coberta = expanded || showQueue || overlay == Overlay.Settings || overlay == Overlay.Sound,
                            cenaViva = prefs.animations == 0,
                            onSearch = { overlay = Overlay.Search },
                            onSettings = { overlay = Overlay.Settings },
                            onManageLists = { overlay = Overlay.Playlists },
                        )
                    }
                }

                AnimatedVisibility(
                    visible = !expanded && nowPlaying != null,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    enter = fadeIn() + slideInVertically { it / 2 },
                    exit = fadeOut(),
                ) {
                    if (nowPlaying != null && controller != null) {
                        MiniPlayer(state = nowPlaying, player = controller, onExpand = { expanded = true })
                    }
                }

                AnimatedVisibility(
                    visible = expanded && nowPlaying != null,
                    enter = slideInVertically(Motion3.gentle()) { it },
                    exit = slideOutVertically(tween(260)) { it },
                ) {
                    if (nowPlaying != null && controller != null) {
                        NowPlayingScreen(
                            state = nowPlaying,
                            player = controller,
                            favorite = nowPlaying.trackId?.let { it in current?.favoriteIds.orEmpty() } == true,
                            onClose = { expanded = false },
                            onOpenQueue = { showQueue = true },
                            onOpenEqualizer = { overlay = Overlay.Sound },
                            swipeSong = prefs.swipeSong,
                            doubleTapFavorite = prefs.doubleTapFavorite,
                            keepAwake = prefs.keepAwake,
                        )
                    }
                }

                Sheet(visible = showQueue && controller != null) {
                    controller?.let { FolhaSolta { QueueScreen(it) { showQueue = false } } }
                }
                Sheet(visible = (overlay == Overlay.Settings || overlay == Overlay.Sound) && current != null) {
                    if (current != null) {
                        FolhaSolta {
                            SettingsScreen(current, startAtSound = overlay == Overlay.Sound) { overlay = Overlay.None }
                        }
                    }
                }
                if (granted) CapaDeCouro()
            }
        }
    }
}

/** Painel que sobe por cima de tudo, com entrada em mola e saída discreta. */
@Composable
private fun Sheet(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200)) + slideInVertically(Motion3.gentle()) { it / 6 },
        exit = fadeOut(tween(150)) + slideOutVertically(tween(180)) { it / 12 },
    ) {
        content()
    }
}

/** Primeira abertura: explica a permissão antes de pedir. */
@Composable
private fun Welcome(onAllow: () -> Unit) {
    val entering = rememberEntering()
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .enter(0, entering)
                .size(128.dp)
                .clip(CircleShape)
                .background(Grimorio.Rubrica),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.ic_note), contentDescription = null, tint = Color(0xFFF3E6C4), modifier = Modifier.size(56.dp))
        }
        Text(
            "Musisol",
            Modifier.padding(top = 32.dp).enter(1, entering),
            style = MaterialTheme.typography.displaySmall,
            textAlign = TextAlign.Center,
        )
        Text(
            "Sua música, num castelo que acompanha cada canção. Para começar, o app precisa ler os arquivos de áudio do aparelho. " +
                "Nada sai do seu celular.",
            Modifier.padding(top = 12.dp).enter(2, entering),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        PillButton(
            "Permitir acesso às músicas",
            R.drawable.ic_note,
            Modifier.padding(top = 32.dp).fillMaxWidth().enter(3, entering),
            onClick = onAllow,
        )
    }
}

@Composable
private fun Loading() {
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        PlayingBars(true, MaterialTheme.colorScheme.primary, Modifier.size(width = 30.dp, height = 28.dp))
        Text(
            "Procurando músicas…",
            Modifier.padding(top = 16.dp),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
