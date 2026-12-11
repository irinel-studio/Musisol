package com.playerdemusica.app.ui

import android.Manifest
import android.app.Activity
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.playerdemusica.app.R
import com.playerdemusica.app.data.Effects
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

/** Altura reservada para o mini-player e a barra inferior. */
private val BarsHeight = 176.dp

/** Mola sem oscilação para o mini-player abrir no player e voltar: capa e painel andam juntos. */
@OptIn(ExperimentalSharedTransitionApi::class)
private val PlayerBoundsTransform = BoundsTransform { _, _ ->
    spring<Rect>(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow)
}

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
            LocalArtColors provides colors,
            LocalNowPlaying provides nowPlaying,
            LocalHaze provides haze,
            LocalArtwork provides artwork,
        ) {
            Surface(Modifier.fillMaxSize(), color = background) {
                SharedTransitionLayout(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize()) {
                        // Tudo o que o vidro desfoca fica nesta camada.
                        Box(
                            Modifier
                                .fillMaxSize()
                                .hazeSource(state = haze)
                                .solarBackground(colors, dark, motion)
                                .statusBarsPadding(),
                        ) {
                            val current = library
                            val screen = when {
                                !granted -> "permission"
                                current == null || (syncing && current.allFolders.isEmpty()) -> "loading"
                                overlay == Overlay.Search -> "search"
                                else -> section.name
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
                                    target == "permission" -> Welcome {
                                        val wanted = buildList {
                                            add(audioPermission)
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                add(Manifest.permission.POST_NOTIFICATIONS)
                                            }
                                        }
                                        permissions.launch(wanted.toTypedArray())
                                    }

                                    target == "loading" || lib == null -> Loading()

                                    target == "search" ->
                                        SearchScreen(lib, bottomPadding) { overlay = Overlay.None }

                                    target == Section.Playlists.name ->
                                        PlaylistsScreen(lib, bottomPadding) { overlay = Overlay.Search }

                                    else -> LibraryScreen(
                                        library = lib,
                                        section = Section.valueOf(target),
                                        bottomPadding = bottomPadding,
                                        onSearch = { overlay = Overlay.Search },
                                        onSettings = { overlay = Overlay.Settings },
                                    )
                                }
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
                                enter = fadeIn() + slideInVertically { it / 2 },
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
                                            boundsTransform = PlayerBoundsTransform,
                                            resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                                        ),
                                        artworkModifier = Modifier.sharedElement(
                                            rememberSharedContentState("artwork"),
                                            this@AnimatedVisibility,
                                            boundsTransform = PlayerBoundsTransform,
                                        ),
                                    )
                                }
                            }
                            AnimatedVisibility(
                                visible = granted,
                                enter = fadeIn() + slideInVertically { it },
                                exit = fadeOut(),
                            ) {
                                NavigationBar(section, haze) {
                                    section = it
                                    if (overlay == Overlay.Search) overlay = Overlay.None
                                }
                            }
                        }

                        val current = library
                        Sheet(visible = overlay == Overlay.Settings && current != null) {
                            if (current != null) {
                                SettingsScreen(
                                    library = current,
                                    onBack = { overlay = Overlay.None },
                                    onOpenEqualizer = { overlay = Overlay.Equalizer },
                                )
                            }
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
                                        boundsTransform = PlayerBoundsTransform,
                                        resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                                    ),
                                    artworkModifier = Modifier.sharedElement(
                                        rememberSharedContentState("artwork"),
                                        this@AnimatedVisibility,
                                        boundsTransform = PlayerBoundsTransform,
                                    ),
                                )
                            }
                        }

                        Sheet(visible = showQueue && controller != null) {
                            controller?.let { PlayerTheme(dark = true) { ArtBackdrop { QueueScreen(it) { showQueue = false } } } }
                        }
                        Sheet(visible = overlay == Overlay.Equalizer) {
                            PlayerTheme(dark = true) { ArtBackdrop { EqualizerScreen { overlay = Overlay.None } } }
                        }
                    }
                }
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

@Composable
private fun NavigationBar(selected: Section, haze: HazeState, onSelect: (Section) -> Unit) {
    val accent = LocalArtColors.current.accent
    val barShape = RoundedCornerShape(Radii.bar)
    // Indicador interno: 32 - 6 de espaçamento = 26 (raios concêntricos).
    val indicatorShape = RoundedCornerShape(26.dp)
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(68.dp)
            .glass(haze, barShape)
            .padding(6.dp),
    ) {
        val itemWidth = maxWidth / Section.entries.size
        // Mola com leve oscilação: o indicador chega ao novo item sem animar no primeiro quadro.
        val offset by animateDpAsState(
            itemWidth * selected.ordinal,
            spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
            label = "tabIndicator",
        )
        Box(
            Modifier
                .offset(x = offset)
                .width(itemWidth)
                .fillMaxHeight()
                .clip(indicatorShape)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.06f)),
                    ),
                )
                .border(0.75.dp, Color.White.copy(alpha = 0.2f), indicatorShape),
        )
        Row(Modifier.fillMaxSize()) {
            Section.entries.forEach { section ->
                val isSelected = section == selected
                val scale by animateFloatAsState(if (isSelected) 1.1f else 1f, Motion3.bouncy(), label = "tabScale")
                val color = if (isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        // "this." evita que o parâmetro `selected` da função seja atribuído no lugar da propriedade do semântico.
                        .semantics { this.selected = isSelected }
                        .pressable({ onSelect(section) }, label = section.label, role = Role.Tab, pressedScale = 0.9f, haptic = true),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        painterResource(section.icon),
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            },
                    )
                    Text(
                        section.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** Primeira abertura: explica a permissão antes de pedir. */
@Composable
private fun Welcome(onAllow: () -> Unit) {
    val colors = LocalArtColors.current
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
                .shadow(48.dp, CircleShape, ambientColor = colors.accent, spotColor = colors.accent)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(colors.accent, colors.second)))
                .frost(CircleShape, strength = 0.6f),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.ic_note), contentDescription = null, tint = Color.White, modifier = Modifier.size(56.dp))
        }
        Text(
            "Musisol",
            Modifier.padding(top = 32.dp).enter(1, entering),
            style = MaterialTheme.typography.displaySmall,
            textAlign = TextAlign.Center,
        )
        Text(
            "Sua música, sob outra luz. Para começar, o app precisa ler os arquivos de áudio do aparelho. " +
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
        PlayingBars(true, LocalArtColors.current.accent, Modifier.size(width = 30.dp, height = 28.dp))
        Text(
            "Procurando músicas…",
            Modifier.padding(top = 16.dp),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
