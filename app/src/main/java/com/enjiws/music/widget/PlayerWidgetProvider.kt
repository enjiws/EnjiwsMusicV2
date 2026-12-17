package com.enjiws.music.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.widget.RemoteViews
import com.enjiws.music.MainActivity
import com.enjiws.music.R
import com.enjiws.music.playback.PlayerHub
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

/**
 * Widget home screen: cover, judul, artis, progress, prev/play/next.
 * Kontrol diteruskan ke [PlayerHub] (jalur yang sama dengan UI dan notifikasi media),
 * jadi tidak ada jalur pemutaran paralel. Update didorong dari PlayerHub.refresh
 * dan ticker progress PlaybackService saat lagu jalan.
 */
class PlayerWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        updateAll(context, force = true)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_TOGGLE -> {
                PlayerHub.connect(context)
                PlayerHub.togglePlayOrOpen(context)
                refreshSoon(context)
            }
            ACTION_NEXT -> {
                PlayerHub.connect(context)
                PlayerHub.next()
                refreshSoon(context)
            }
            ACTION_PREV -> {
                PlayerHub.connect(context)
                PlayerHub.previous()
                refreshSoon(context)
            }
        }
    }

    private fun refreshSoon(context: Context) {
        val app = context.applicationContext
        Handler(Looper.getMainLooper()).postDelayed({ updateAll(app, force = true) }, 450L)
    }

    companion object {
        const val ACTION_TOGGLE = "com.enjiws.music.widget.TOGGLE"
        const val ACTION_NEXT = "com.enjiws.music.widget.NEXT"
        const val ACTION_PREV = "com.enjiws.music.widget.PREV"

        private var lastUpdateAt = 0L
        private var cachedArtUrl = ""
        private var cachedArt: Bitmap? = null
        private val artAttempted = mutableSetOf<String>()

        /** Perbarui semua widget. Di-throttle 500 ms kecuali [force]. */
        fun updateAll(context: Context, force: Boolean = false) {
            val now = SystemClock.elapsedRealtime()
            if (!force && now - lastUpdateAt < 500L) return
            lastUpdateAt = now
            val app = context.applicationContext
            val manager = AppWidgetManager.getInstance(app)
            val ids = manager.getAppWidgetIds(ComponentName(app, PlayerWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val views = buildViews(app)
            ids.forEach { manager.updateAppWidget(it, views) }
            maybeLoadArt(app)
        }

        private fun buildViews(context: Context): RemoteViews {
            val state = PlayerHub.state.value
            val track = state.track
            val views = RemoteViews(context.packageName, R.layout.widget_player)

            val openApp = PendingIntent.getActivity(
                context, 10,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            views.setOnClickPendingIntent(R.id.widget_root, openApp)
            views.setOnClickPendingIntent(R.id.widget_prev, actionIntent(context, ACTION_PREV, 11))
            views.setOnClickPendingIntent(R.id.widget_play, actionIntent(context, ACTION_TOGGLE, 12))
            views.setOnClickPendingIntent(R.id.widget_next, actionIntent(context, ACTION_NEXT, 13))

            if (track == null) {
                views.setTextViewText(R.id.widget_title, "ENJIWS Music")
                views.setTextViewText(R.id.widget_artist, "Ketuk untuk membuka")
                views.setImageViewResource(R.id.widget_cover, R.mipmap.ic_launcher)
                views.setImageViewResource(R.id.widget_play, R.drawable.ic_widget_play)
                views.setProgressBar(R.id.widget_progress, 1000, 0, false)
                return views
            }

            views.setTextViewText(R.id.widget_title, track.title.ifBlank { "ENJIWS Music" })
            views.setTextViewText(R.id.widget_artist, track.artist)
            val art = if (cachedArtUrl == track.artworkUrl) cachedArt else null
            if (art != null) {
                views.setImageViewBitmap(R.id.widget_cover, art)
            } else {
                views.setImageViewResource(R.id.widget_cover, R.mipmap.ic_launcher)
            }
            views.setImageViewResource(
                R.id.widget_play,
                if (state.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
            )
            val duration = state.durationMs
            val progress = if (duration > 0L) {
                (PlayerHub.position() * 1000L / duration).toInt().coerceIn(0, 1000)
            } else 0
            views.setProgressBar(R.id.widget_progress, 1000, progress, false)
            return views
        }

        private fun actionIntent(context: Context, action: String, requestCode: Int): PendingIntent {
            val intent = Intent(context, PlayerWidgetProvider::class.java).setAction(action)
            return PendingIntent.getBroadcast(
                context, requestCode, intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        }

        /** Muat cover (maks. 256px) di thread latar, lalu refresh widget sekali. */
        private fun maybeLoadArt(context: Context) {
            val url = PlayerHub.state.value.track?.artworkUrl.orEmpty()
            if (url.isBlank() || url == cachedArtUrl || url in artAttempted) return
            artAttempted += url
            thread(name = "widget-art") {
                val bitmap = runCatching { loadBitmap(context, url) }.getOrNull()
                if (bitmap != null) {
                    cachedArtUrl = url
                    cachedArt = bitmap
                    Handler(Looper.getMainLooper()).post { updateAll(context, force = true) }
                }
            }
        }

        private fun loadBitmap(context: Context, url: String): Bitmap? {
            val bytes: ByteArray = when {
                url.startsWith("http://") || url.startsWith("https://") -> {
                    val conn = URL(url).openConnection() as HttpURLConnection
                    conn.connectTimeout = 8_000
                    conn.readTimeout = 8_000
                    conn.instanceFollowRedirects = true
                    try {
                        if (conn.responseCode !in 200..299) return null
                        conn.inputStream.use { it.readBytes() }
                    } finally {
                        conn.disconnect()
                    }
                }
                url.startsWith("content://") || url.startsWith("file://") ->
                    context.contentResolver.openInputStream(Uri.parse(url))?.use { it.readBytes() }
                        ?: return null
                else -> return null
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= 256 && bounds.outHeight / (sample * 2) >= 256) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
            return if (decoded.width > 256 || decoded.height > 256) {
                val scale = 256f / maxOf(decoded.width, decoded.height)
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).toInt().coerceAtLeast(1),
                    (decoded.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else decoded
        }
    }
}
