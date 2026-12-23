package xyz.doikki.videoplayer.compose

import android.content.Context
import android.media.AudioManager
import android.os.Handler
import android.os.Looper

/**
 * 音频焦点管理，逻辑与 dkplayer-java 的 AudioFocusHelper 一致，只是不依赖 VideoView。
 */
internal class AudioFocusController(
    context: Context,
    private val state: DKPlayerState
) : AudioManager.OnAudioFocusChangeListener {

    private val handler = Handler(Looper.getMainLooper())
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager?

    private var startRequested = false
    private var pausedForLoss = false
    private var currentFocus = 0

    override fun onAudioFocusChange(focusChange: Int) {
        if (currentFocus == focusChange) return
        // 回调可能在子线程
        handler.post { handleAudioFocusChange(focusChange) }
        currentFocus = focusChange
    }

    private fun handleAudioFocusChange(focusChange: Int) {
        when (focusChange) {
            AudioManager.AUDIOFOCUS_GAIN,
            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT -> {
                if (startRequested || pausedForLoss) {
                    state.start()
                    startRequested = false
                    pausedForLoss = false
                }
                state.setVolumeForAudioFocus(1f)
            }

            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                if (state.isPlaying) {
                    pausedForLoss = true
                    state.pause()
                }
            }

            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                if (state.isPlaying) state.setVolumeForAudioFocus(0.1f)
            }
        }
    }

    fun requestFocus() {
        if (currentFocus == AudioManager.AUDIOFOCUS_GAIN) return
        val manager = audioManager ?: return
        @Suppress("DEPRECATION")
        val status = manager.requestAudioFocus(this, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
        if (status == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
            currentFocus = AudioManager.AUDIOFOCUS_GAIN
            return
        }
        startRequested = true
    }

    fun abandonFocus() {
        val manager = audioManager ?: return
        startRequested = false
        pausedForLoss = false
        currentFocus = 0
        @Suppress("DEPRECATION")
        manager.abandonAudioFocus(this)
    }
}
