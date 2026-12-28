package com.obsidian.launcher.services

import android.content.ComponentName
import com.obsidian.launcher.notifications.ObsidianNotificationListenerService
import android.content.Context
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.view.KeyEvent
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class MediaState(
    val isActive: Boolean = false,
    val isPlaying: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val albumArt: Bitmap? = null,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L
)

class MediaSessionRepository(private val context: Context) {

    private val _mediaState = MutableStateFlow(MediaState())
    val mediaState: StateFlow<MediaState> = _mediaState.asStateFlow()

    private val sessionManager = context.getSystemService(MediaSessionManager::class.java)
    private val listenerComponent = ComponentName(context, ObsidianNotificationListenerService::class.java)

    private var activeController: MediaController? = null

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            publishCurrentState()
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            publishCurrentState()
        }
    }

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        attachController(controllers?.firstOrNull())
    }

    fun start() {
        runCatching {
            val controllers = sessionManager?.getActiveSessions(listenerComponent)
            attachController(controllers?.firstOrNull())
            sessionManager?.addOnActiveSessionsChangedListener(sessionsListener, listenerComponent)
        }
    }

    fun stop() {
        runCatching {
            activeController?.unregisterCallback(controllerCallback)
            sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener)
        }
        activeController = null
    }

    fun refresh() {
        runCatching {
            val controllers = sessionManager?.getActiveSessions(listenerComponent)
            attachController(controllers?.firstOrNull())
        }
    }

    fun togglePlayPause() {
        val controller = activeController
        if (controller == null) {
            val am = context.getSystemService(AudioManager::class.java)
            am?.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY))
            am?.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PLAY))
            refresh()
            return
        }
        val state = controller.playbackState?.state
        if (state == PlaybackState.STATE_PLAYING) {
            controller.transportControls.pause()
        } else {
            controller.transportControls.play()
        }
    }

    fun skipNext() {
        activeController?.transportControls?.skipToNext()
    }

    fun skipPrevious() {
        activeController?.transportControls?.skipToPrevious()
    }

    private fun attachController(controller: MediaController?) {
        if (activeController?.sessionToken == controller?.sessionToken) {
            publishCurrentState()
            return
        }
        activeController?.unregisterCallback(controllerCallback)
        activeController = controller
        controller?.registerCallback(controllerCallback)
        publishCurrentState()
    }

    private fun publishCurrentState() {
        val controller = activeController
        if (controller == null) {
            _mediaState.value = MediaState()
            return
        }
        val meta = controller.metadata
        val pb = controller.playbackState
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty()
        val art = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        val duration = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
        val position = pb?.position ?: 0L
        val isPlaying = pb?.state == PlaybackState.STATE_PLAYING

        _mediaState.value = MediaState(
            isActive = title.isNotEmpty() || pb != null,
            isPlaying = isPlaying,
            title = title.ifEmpty { "Unknown Track" },
            artist = artist.ifEmpty { "Unknown Artist" },
            albumArt = art,
            durationMs = duration,
            positionMs = position
        )
    }
}
