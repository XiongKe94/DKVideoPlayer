package xyz.doikki.videoplayer.player

import android.content.Context
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import java.lang.ref.WeakReference

/**
 * 音频焦点改变监听
 */
class AudioFocusHelper internal constructor(videoView: BaseVideoView<*>) :
    AudioManager.OnAudioFocusChangeListener {

    private val mHandler = Handler(Looper.getMainLooper())

    private val mWeakVideoView: WeakReference<BaseVideoView<*>> = WeakReference(videoView)

    private val mAudioManager: AudioManager? =
        videoView.context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager?

    private var mStartRequested = false
    private var mPausedForLoss = false
    private var mCurrentFocus = 0

    override fun onAudioFocusChange(focusChange: Int) {
        if (mCurrentFocus == focusChange) {
            return
        }

        //由于onAudioFocusChange有可能在子线程调用，
        //故通过此方式切换到主线程去执行
        mHandler.post { handleAudioFocusChange(focusChange) }

        mCurrentFocus = focusChange
    }

    private fun handleAudioFocusChange(focusChange: Int) {
        val videoView = mWeakVideoView.get() ?: return
        when (focusChange) {
            AudioManager.AUDIOFOCUS_GAIN, //获得焦点
            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT -> { //暂时获得焦点
                if (mStartRequested || mPausedForLoss) {
                    videoView.start()
                    mStartRequested = false
                    mPausedForLoss = false
                }
                if (!videoView.isMute()) //恢复音量
                    videoView.setVolume(1.0f, 1.0f)
            }
            AudioManager.AUDIOFOCUS_LOSS, //焦点丢失
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> { //焦点暂时丢失
                if (videoView.isPlaying()) {
                    mPausedForLoss = true
                    videoView.pause()
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> { //此时需降低音量
                if (videoView.isPlaying() && !videoView.isMute()) {
                    videoView.setVolume(0.1f, 0.1f)
                }
            }
        }
    }

    /**
     * Requests to obtain the audio focus
     */
    internal fun requestFocus() {
        if (mCurrentFocus == AudioManager.AUDIOFOCUS_GAIN) {
            return
        }

        if (mAudioManager == null) {
            return
        }

        @Suppress("DEPRECATION")
        val status = mAudioManager.requestAudioFocus(this, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
        if (AudioManager.AUDIOFOCUS_REQUEST_GRANTED == status) {
            mCurrentFocus = AudioManager.AUDIOFOCUS_GAIN
            return
        }

        mStartRequested = true
    }

    /**
     * Requests the system to drop the audio focus
     */
    internal fun abandonFocus() {

        if (mAudioManager == null) {
            return
        }

        mStartRequested = false
        @Suppress("DEPRECATION")
        mAudioManager.abandonAudioFocus(this)
    }
}
