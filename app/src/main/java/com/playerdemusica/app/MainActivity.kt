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
import androidx.core.content.ContextCompat
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.playerdemusica.app.playback.PlaybackService
import com.playerdemusica.app.playback.uriMediaItem
import com.playerdemusica.app.ui.LibraryViewModel
import com.playerdemusica.app.ui.PlaybackController
import com.playerdemusica.app.ui.PlayerApp
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val libraryViewModel: LibraryViewModel by viewModels()
    private val playback = PlaybackController()
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var pendingUri: Uri? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) readViewIntent(intent)

        setContent {
            PlayerApp(
                viewModel = libraryViewModel,
                playback = playback,
                audioPermission = audioPermission(),
                hasAudioPermission = ::hasAudioPermission,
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
        val future = MediaController.Builder(this, token)
            .setListener(
                object : MediaController.Listener {
                    override fun onExtrasChanged(controller: MediaController, extras: Bundle) {
                        playback.extras = extras
                    }
                },
            )
            .buildAsync()
        controllerFuture = future
        future.addListener(
            {
                if (!future.isCancelled) {
                    val controller = future.get()
                    playback.player = controller
                    playback.extras = controller.sessionExtras
                    playPendingUri()
                }
            },
            ContextCompat.getMainExecutor(this),
        )
    }

    override fun onStop() {
        playback.player = null
        controllerFuture?.let(MediaController::releaseFuture)
        controllerFuture = null
        super.onStop()
    }

    private fun readViewIntent(intent: Intent) {
        if (intent.action == Intent.ACTION_VIEW) pendingUri = intent.data
    }

    private fun playPendingUri() {
        val player = playback.player ?: return
        val uri = pendingUri ?: return
        pendingUri = null
        player.setMediaItem(uriMediaItem(uri))
        player.prepare()
        player.play()
    }

    private fun hasAudioPermission(): Boolean =
        checkSelfPermission(audioPermission()) == PackageManager.PERMISSION_GRANTED

    private fun audioPermission(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
}
