package com.playerdemusica.app.ui

import android.graphics.Bitmap
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.playerdemusica.app.R
import dev.chrisbanes.haze.HazeState

@Composable
fun MiniPlayer(
    state: NowPlaying,
    player: Player,
    artwork: Bitmap?,
    accent: Color,
    haze: HazeState,
    onExpand: () -> Unit,
    modifier: Modifier,
    artworkModifier: Modifier,
) {
    val motion = LocalMotion.current
    Row(
        modifier
            .fillMaxWidth()
            .glass(haze, RoundedCornerShape(26.dp))
            .then(if (motion.intensity > 0f) Modifier.soundWave(motion, accent.copy(alpha = 0.35f), 1.5f) else Modifier)
            .clickable(onClickLabel = "Abrir player", onClick = onExpand)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(artwork, RoundedCornerShape(18.dp), artworkModifier.size(48.dp))
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(state.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                state.artist,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = player::togglePlayback) {
            Icon(
                painterResource(if (state.playing) R.drawable.ic_pause else R.drawable.ic_play),
                contentDescription = if (state.playing) "Pausar" else "Tocar",
            )
        }
        IconButton(onClick = { player.seekToNext() }) {
            Icon(painterResource(R.drawable.ic_next), contentDescription = "Próxima")
        }
    }
}
