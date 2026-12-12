package com.example.dynamicisland

import android.content.Context
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import androidx.media.session.MediaSessionController
import androidx.media.session.MediaSessionController.ConnectionCallback
import androidx.media.session.MediaSessionController.MetadataChangedCallback
import androidx.media.session.MediaSessionController.PlaybackInfoChangedCallback
import androidx.media.session.MediaMetadata
import androidx.media.session.PlaybackInfo
import java.util.concurrent.Executors

/**
 * Detects active media sessions via AndroidX MediaSession and reflects playback state, title,
 * artist and artwork in the island. Controls (play/pause/next/prev/seek) forward to the active
 * session. Compatible music apps (YouTube Music, Spotify, etc.) expose sessions this way; apps
 * that do not publish a media session simply won't appear here.
 *
 * The [enabled] flag is gated by the user's feature switch.
 */
class MusicManager(private val context: Context) {
    private val executor = Executors.newSingleThreadExecutor()
    private val handler = Handler(Looper.getMainLooper())
    private var controller: MediaSessionController? = null
    private var currentToken: Any? = null
    var enabled: Boolean = true
        private set

    fun start(enabled: Boolean) {
        this.enabled = enabled
        if (!enabled) {
            releaseController()
            EventManager.get().dismiss("music")
            return
        }
        refreshSession()
    }

    fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
        if (!enabled) {
            releaseController()
            EventManager.get().dismiss("music")
        } else if (controller == null) {
            refreshSession()
        }
    }

    fun stop() {
        enabled = false
        releaseController()
        EventManager.get().dismiss("music")
    }

    /** Re-resolve the active media session. */
    fun refreshSession() {
        if (!enabled) return
        val tokens = MediaSessionController.getSessionTokens(context)
        if (tokens.isEmpty()) {
            releaseController()
            EventManager.get().dismiss("music")
            return
        }
        val token = tokens.first()
        if (currentToken == token && controller != null) return
        currentToken = token
        releaseController()
        controller = MediaSessionController(context, token, object : ConnectionCallback() {
            override fun onConnected(c: MediaSessionController) {
                if (!enabled) { releaseController(); return }
                publishFrom(c)
                c.registerCallback(object : PlaybackInfoChangedCallback() {
                    override fun onPlaybackInfoChanged(controller: MediaSessionController, info: PlaybackInfo) {
                        if (enabled) publishFrom(controller)
                    }
                }, executor)
                c.registerCallback(object : MetadataChangedCallback() {
                    override fun onMetadataChanged(controller: MediaSessionController, item: androidx.media.session.MediaItem?) {
                        if (enabled) publishFrom(controller)
                    }
                }, executor)
            }
            override fun onConnectionFailed(c: MediaSessionController) {
                releaseController()
                EventManager.get().dismiss("music")
            }
        }, executor)
    }

    fun playOrPause() {
        if (!enabled) return
        controller?.let { if (isPlaying(it)) it.pause() else it.play() }
    }

    fun next() = if (enabled) controller?.skipToNext() else null
    fun previous() = if (enabled) controller?.skipToPrevious() else null
    fun seek(positionMs: Long) = if (enabled) controller?.seekTo(positionMs) else null

    private fun isPlaying(c: MediaSessionController): Boolean {
        return try { c.playbackInfo.playbackState.state == 3 /* STATE_PLAYING */ } catch (_: Exception) { false }
    }

    private fun publishFrom(c: MediaSessionController) {
        if (!enabled) return
        handler.post {
            if (!enabled) return
            val info = c.playbackInfo
            val state = info.playbackState.state
            val playing = state == 3 /* STATE_PLAYING */
            val item = c.currentMediaItem
            val metadata = item?.mediaMetadata
            val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "Unknown track"
            val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: "Unknown artist"
            val art: Bitmap? = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            EventManager.get().publish(IslandEvent.music(title, artist, R.drawable.ic_music_note,
                mapOf(
                    "playing" to playing,
                    "position" to info.currentPosition,
                    "artBitmap" to art,
                ), autoDismiss = false))
        }
    }

    private fun releaseController() {
        try { controller?.release() } catch (_: Exception) {}
        controller = null
        currentToken = null
    }
}
