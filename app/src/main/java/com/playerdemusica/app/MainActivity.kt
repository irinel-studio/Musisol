package com.playerdemusica.app

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.playerdemusica.app.data.Track
import com.playerdemusica.app.playback.PlaybackService
import com.playerdemusica.app.ui.LibraryViewModel
import com.playerdemusica.app.ui.PlayerApp
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val libraryViewModel: LibraryViewModel by viewModels()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller by mutableStateOf<MediaController?>(null)
    private var pendingUri: Uri? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) readViewIntent(intent)

        setContent {
            PlayerApp(
                viewModel = libraryViewModel,
                controller = controller,
                audioPermission = audioPermission(),
                hasAudioPermission = ::hasAudioPermission,
                onPlay = ::play,
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readViewIntent(intent)
        playPendingUri()
    }

    override fun onStart() {
        super.onStart()
        // Relê o aparelho ao voltar, para músicas novas aparecerem.
        if (hasAudioPermission()) libraryViewModel.sync()
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val future = MediaController.Builder(this, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                if (!future.isCancelled) {
                    controller = future.get()
                    playPendingUri()
                }
            },
            ContextCompat.getMainExecutor(this),
        )
    }

    override fun onStop() {
        controller = null
        controllerFuture?.let(MediaController::releaseFuture)
        controllerFuture = null
        super.onStop()
    }

    private fun readViewIntent(intent: Intent) {
        if (intent.action == Intent.ACTION_VIEW) pendingUri = intent.data
    }

    private fun playPendingUri() {
        val player = controller ?: return
        val uri = pendingUri ?: return
        pendingUri = null
        player.setMediaItem(mediaItem(uri, uri.toString(), MediaMetadata.EMPTY))
        player.prepare()
        player.play()
    }

    private fun play(tracks: List<Track>, index: Int) {
        val player = controller ?: return
        val items = tracks.map { track ->
            val metadata = MediaMetadata.Builder()
                .setTitle(track.title)
                .setArtist(track.artist)
                .setAlbumTitle(track.album)
                .build()
            mediaItem(track.uri, track.id.toString(), metadata)
        }
        player.setMediaItems(items, index, 0L)
        player.prepare()
        player.play()
    }

    private fun mediaItem(uri: Uri, id: String, metadata: MediaMetadata): MediaItem =
        MediaItem.Builder()
            .setMediaId(id)
            .setUri(uri)
            .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(uri).build())
            .setMediaMetadata(metadata)
            .build()

    private fun hasAudioPermission(): Boolean =
        checkSelfPermission(audioPermission()) == PackageManager.PERMISSION_GRANTED

    private fun audioPermission(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
}
