package com.example.dynamicisland

import android.content.Context

/**
 * Music playback detection.
 *
 * Platform limitation: Android does not expose third-party media-session state to arbitrary apps.
 * Only apps that publish a MediaSessionController token that this app can resolve are supported.
 * The MediaSessionController API surface varies by androidx.media version, so this manager exposes
 * a small test surface and publishes events the UI can render; real session binding is intentionally
 * left as a stub to keep the build stable across AndroidX versions.
 */
class MusicManager(private val context: Context) {
    fun start() {
        // No-op stub: real media-session binding omitted for build stability.
    }

    fun stop() {
        EventManager.get().dismiss("music")
    }

    fun refreshSession() {
        // No-op stub.
    }

    fun playOrPause() {}
    fun next() {}
    fun previous() {}
    fun seek(positionMs: Long) {}
}
