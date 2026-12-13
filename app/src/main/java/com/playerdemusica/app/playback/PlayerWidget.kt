package com.playerdemusica.app.playback

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.view.KeyEvent
import android.widget.RemoteViews
import androidx.media3.session.MediaButtonReceiver
import com.playerdemusica.app.MainActivity
import com.playerdemusica.app.R

/** Widget da tela inicial: capa, nome e controles. */
class PlayerWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        manager.updateAppWidget(ids, views(context, null, null, null, playing = false))
    }

    companion object {
        fun update(context: Context, title: String?, artist: String?, artwork: Bitmap?, playing: Boolean) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, PlayerWidget::class.java)
            if (manager.getAppWidgetIds(component).isEmpty()) return
            manager.updateAppWidget(component, views(context, title, artist, artwork, playing))
        }

        private fun views(
            context: Context,
            title: String?,
            artist: String?,
            artwork: Bitmap?,
            playing: Boolean,
        ): RemoteViews = RemoteViews(context.packageName, R.layout.widget_player).apply {
            setTextViewText(R.id.widget_title, title ?: context.getString(R.string.app_name))
            setTextViewText(R.id.widget_artist, artist ?: "Toque para abrir")
            if (artwork != null) {
                setImageViewBitmap(R.id.widget_art, artwork)
            } else {
                setImageViewResource(R.id.widget_art, R.drawable.widget_note)
            }
            setImageViewResource(R.id.widget_play, if (playing) R.drawable.widget_pause else R.drawable.widget_play)
            setContentDescription(R.id.widget_play, if (playing) "Pausar" else "Tocar")

            val open = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            setOnClickPendingIntent(R.id.widget_root, open)
            setOnClickPendingIntent(R.id.widget_previous, mediaButton(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS))
            setOnClickPendingIntent(R.id.widget_play, mediaButton(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE))
            setOnClickPendingIntent(R.id.widget_next, mediaButton(context, KeyEvent.KEYCODE_MEDIA_NEXT))
        }

        private fun mediaButton(context: Context, keyCode: Int): PendingIntent {
            val intent = Intent(Intent.ACTION_MEDIA_BUTTON)
                .setClass(context, MediaButtonReceiver::class.java)
                .putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            return PendingIntent.getBroadcast(context, keyCode, intent, PendingIntent.FLAG_IMMUTABLE)
        }
    }
}
