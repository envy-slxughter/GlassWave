package com.glasswave.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.RemoteViews
import com.glasswave.MainActivity
import com.glasswave.R
import com.glasswave.playback.PlaybackConnection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Resizable 4x2 home-screen widget: frosted glass panel with artwork, metadata and
 * transport controls that talk to the shared media session.
 */
class GlassWaveWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val views = buildViews(context, WidgetSnapshot())
        appWidgetIds.forEach { appWidgetManager.updateAppWidget(it, views) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action !in CONTROLS) return

        // Connect to the media session and forward the transport command.
        val pending = goAsync()
        PlaybackConnection.connect(context)
        CoroutineScope(Dispatchers.Main.immediate).launch {
            try {
                val controller = withTimeoutOrNull(4000L) {
                    PlaybackConnection.controller.filterNotNull().first()
                }
                when (action) {
                    ACTION_WIDGET_PREV -> controller?.seekToPreviousMediaItem()
                    ACTION_WIDGET_PLAY_PAUSE -> controller?.let {
                        if (it.isPlaying) it.pause() else it.play()
                    }
                    ACTION_WIDGET_NEXT -> controller?.seekToNextMediaItem()
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_WIDGET_PREV = "com.glasswave.widget.PREV"
        const val ACTION_WIDGET_PLAY_PAUSE = "com.glasswave.widget.PLAY_PAUSE"
        const val ACTION_WIDGET_NEXT = "com.glasswave.widget.NEXT"
        private val CONTROLS =
            setOf(ACTION_WIDGET_PREV, ACTION_WIDGET_PLAY_PAUSE, ACTION_WIDGET_NEXT)

        /** Pushes the current playback state into every placed widget. */
        fun updateAllWidgets(
            context: Context,
            title: String,
            artist: String,
            isPlaying: Boolean,
            artworkUri: Uri?
        ) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, GlassWaveWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return
            val views = buildViews(
                context,
                WidgetSnapshot(title, artist, isPlaying, artworkUri)
            )
            ids.forEach { manager.updateAppWidget(it, views) }
        }

        private fun buildViews(context: Context, snapshot: WidgetSnapshot): RemoteViews =
            RemoteViews(context.packageName, R.layout.widget_glasswave).apply {
                setTextViewText(R.id.widget_title, snapshot.title)
                setTextViewText(R.id.widget_subtitle, snapshot.artist)
                val art = decodeArtwork(context, snapshot.artworkUri)
                if (art != null) {
                    setImageViewBitmap(R.id.widget_art, art)
                } else {
                    setImageViewResource(R.id.widget_art, R.drawable.widget_note)
                }
                setImageViewResource(
                    R.id.widget_play,
                    if (snapshot.isPlaying) R.drawable.widget_pause else R.drawable.widget_play
                )
                setOnClickPendingIntent(R.id.widget_prev, broadcast(context, ACTION_WIDGET_PREV))
                setOnClickPendingIntent(R.id.widget_play, broadcast(context, ACTION_WIDGET_PLAY_PAUSE))
                setOnClickPendingIntent(R.id.widget_next, broadcast(context, ACTION_WIDGET_NEXT))
                val open = PendingIntent.getActivity(
                    context,
                    0,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                setOnClickPendingIntent(R.id.widget_art, open)
                setOnClickPendingIntent(R.id.widget_title, open)
            }

        private fun broadcast(context: Context, action: String): PendingIntent =
            PendingIntent.getBroadcast(
                context,
                action.hashCode(),
                Intent(context, GlassWaveWidgetProvider::class.java).setAction(action),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

        /** Small decoded artwork: widget bitmaps must stay well under the binder limit. */
        private fun decodeArtwork(context: Context, uri: Uri?): Bitmap? {
            if (uri == null) return null
            return runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val options = BitmapFactory.Options().apply { inSampleSize = 4 }
                    val decoded = BitmapFactory.decodeStream(stream, null, options) ?: return null
                    val longest = maxOf(decoded.width, decoded.height)
                    if (longest > 160) {
                        val scale = 160f / longest
                        Bitmap.createScaledBitmap(
                            decoded,
                            (decoded.width * scale).toInt().coerceAtLeast(1),
                            (decoded.height * scale).toInt().coerceAtLeast(1),
                            true
                        )
                    } else {
                        decoded
                    }
                }
            }.getOrNull()
        }
    }
}

/** Metadata shown by the widget. */
data class WidgetSnapshot(
    val title: String = "GlassWave",
    val artist: String = "Nothing playing",
    val isPlaying: Boolean = false,
    val artworkUri: Uri? = null
)
