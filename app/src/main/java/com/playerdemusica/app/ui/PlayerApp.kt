package com.playerdemusica.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.playerdemusica.app.data.Track

private val Night = Color(0xFF0B0E1F)

private val Colors = darkColorScheme(
    primary = Color(0xFF9D8CFF),
    secondary = Color(0xFFFFC46B),
    background = Night,
    surface = Night,
)

@Composable
fun PlayerApp(
    viewModel: LibraryViewModel,
    controller: Player?,
    audioPermission: String,
    hasAudioPermission: () -> Boolean,
    onPlay: (List<Track>, Int) -> Unit,
) {
    var granted by remember { mutableStateOf(hasAudioPermission()) }
    val library by viewModel.library.collectAsStateWithLifecycle()
    val syncing by viewModel.syncing.collectAsStateWithLifecycle()

    val permissions = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        granted = hasAudioPermission()
        if (granted) viewModel.sync()
    }

    MaterialTheme(colorScheme = Colors) {
        Surface(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .safeDrawingPadding(),
            ) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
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

                        else -> LibraryScreen(current, viewModel, onPlay)
                    }
                }
                if (controller != null) NowPlayingBar(controller)
            }
        }
    }
}
