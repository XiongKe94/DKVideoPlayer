package xyz.doikki.videoplayer.player

import android.content.Context
import android.content.res.AssetFileDescriptor
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.view.Surface
import android.view.SurfaceHolder
import xyz.doikki.videoplayer.util.toTryUri

/**
 * 封装系统的MediaPlayer，不推荐，系统的MediaPlayer兼容性较差，建议使用IjkPlayer或者ExoPlayer
 */
open class AndroidMediaPlayer(context: Context) : AbstractPlayer(), MediaPlayer.OnErrorListener,
    MediaPlayer.OnCompletionListener, MediaPlayer.OnInfoListener,
    MediaPlayer.OnBufferingUpdateListener, MediaPlayer.OnPreparedListener,
    MediaPlayer.OnVideoSizeChangedListener {

    @JvmField
    protected var mMediaPlayer: MediaPlayer? = null
    private var mBufferedPercent = 0
    @JvmField
    protected var mAppContext: Context = context.applicationContext
    private var mIsPreparing = false

    override fun initPlayer() {
        val mediaPlayer = MediaPlayer()
        mMediaPlayer = mediaPlayer
        setOptions()
        @Suppress("DEPRECATION")
        mediaPlayer.setAudioStreamType(AudioManager.STREAM_MUSIC)
        mediaPlayer.setOnErrorListener(this)
        mediaPlayer.setOnCompletionListener(this)
        mediaPlayer.setOnInfoListener(this)
        mediaPlayer.setOnBufferingUpdateListener(this)
        mediaPlayer.setOnPreparedListener(this)
        mediaPlayer.setOnVideoSizeChangedListener(this)
    }

    override fun setDataSource(path: String, headers: Map<String, String>?) {
        try {
            val uri = path.toTryUri()
            if (uri == null) {
                mPlayerEventListener?.onError()
                return
            }
            mMediaPlayer!!.setDataSource(mAppContext, uri, headers)
        } catch (e: Exception) {
            mPlayerEventListener?.onError()
        }
    }

    override fun setDataSource(fd: AssetFileDescriptor) {
        try {
            mMediaPlayer!!.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
        } catch (e: Exception) {
            mPlayerEventListener?.onError()
        }
    }

    override fun start() {
        try {
            mMediaPlayer!!.start()
        } catch (e: IllegalStateException) {
            mPlayerEventListener?.onError()
        }
    }

    override fun pause() {
        try {
            mMediaPlayer!!.pause()
        } catch (e: IllegalStateException) {
            mPlayerEventListener?.onError()
        }
    }

    override fun stop() {
        try {
            mMediaPlayer!!.stop()
        } catch (e: IllegalStateException) {
            mPlayerEventListener?.onError()
        }
    }

    override fun prepareAsync() {
        try {
            mIsPreparing = true
            mMediaPlayer!!.prepareAsync()
        } catch (e: IllegalStateException) {
            mPlayerEventListener?.onError()
        }
    }

    override fun reset() {
        stop()
        val mediaPlayer = mMediaPlayer!!
        mediaPlayer.reset()
        mediaPlayer.setSurface(null)
        mediaPlayer.setDisplay(null)
        mediaPlayer.setVolume(1f, 1f)
    }

    override fun isPlaying(): Boolean {
        return mMediaPlayer!!.isPlaying
    }

    override fun seekTo(time: Long) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                //使用这个api seekTo定位更加准确 支持android 8.0以上的设备 https://developer.android.com/reference/android/media/MediaPlayer#SEEK_CLOSEST
                mMediaPlayer!!.seekTo(time, MediaPlayer.SEEK_CLOSEST)
            } else {
                mMediaPlayer!!.seekTo(time.toInt())
            }
        } catch (e: IllegalStateException) {
            mPlayerEventListener?.onError()
        }
    }

    override fun release() {
        val mediaPlayer = mMediaPlayer!!
        mediaPlayer.setOnErrorListener(null)
        mediaPlayer.setOnCompletionListener(null)
        mediaPlayer.setOnInfoListener(null)
        mediaPlayer.setOnBufferingUpdateListener(null)
        mediaPlayer.setOnPreparedListener(null)
        mediaPlayer.setOnVideoSizeChangedListener(null)
        stop()
        mMediaPlayer = null
        object : Thread() {
            override fun run() {
                try {
                    mediaPlayer.release()
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }.start()
    }

    override fun getCurrentPosition(): Long {
        return mMediaPlayer!!.currentPosition.toLong()
    }

    override fun getDuration(): Long {
        return mMediaPlayer!!.duration.toLong()
    }

    override fun getBufferedPercentage(): Int {
        return mBufferedPercent
    }

    override fun setSurface(surface: Surface?) {
        try {
            mMediaPlayer!!.setSurface(surface)
        } catch (e: Exception) {
            mPlayerEventListener?.onError()
        }
    }

    override fun setDisplay(holder: SurfaceHolder?) {
        try {
            mMediaPlayer!!.setDisplay(holder)
        } catch (e: Exception) {
            mPlayerEventListener?.onError()
        }
    }

    override fun setVolume(v1: Float, v2: Float) {
        mMediaPlayer!!.setVolume(v1, v2)
    }

    override fun setLooping(isLooping: Boolean) {
        mMediaPlayer!!.isLooping = isLooping
    }

    override fun setOptions() {
    }

    override fun setSpeed(speed: Float) {
        // only support above Android M
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                val mediaPlayer = mMediaPlayer!!
                mediaPlayer.playbackParams = mediaPlayer.playbackParams.setSpeed(speed)
            } catch (e: Exception) {
                mPlayerEventListener?.onError()
            }
        }
    }

    override fun getSpeed(): Float {
        // only support above Android M
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            return try {
                var speed = mMediaPlayer!!.playbackParams.speed
                if (speed == 0f) speed = 1f
                speed
            } catch (e: Exception) {
                1f
            }
        }
        return 1f
    }

    override fun getTcpSpeed(): Long {
        // no support
        return 0
    }

    override fun onError(mp: MediaPlayer, what: Int, extra: Int): Boolean {
        mPlayerEventListener?.onError()
        return true
    }

    override fun onCompletion(mp: MediaPlayer) {
        mPlayerEventListener?.onCompletion()
    }

    override fun onInfo(mp: MediaPlayer, what: Int, extra: Int): Boolean {
        //解决MEDIA_INFO_VIDEO_RENDERING_START多次回调问题
        if (what == MEDIA_INFO_RENDERING_START) {
            if (mIsPreparing) {
                mPlayerEventListener?.onInfo(what, extra)
                mIsPreparing = false
            }
        } else {
            mPlayerEventListener?.onInfo(what, extra)
        }
        return true
    }

    override fun onBufferingUpdate(mp: MediaPlayer, percent: Int) {
        mBufferedPercent = percent
    }

    override fun onPrepared(mp: MediaPlayer) {
        mPlayerEventListener?.onPrepared()
        start()
        // 修复播放纯音频时状态出错问题
        if (!isVideo()) {
            mPlayerEventListener?.onInfo(MEDIA_INFO_RENDERING_START, 0)
        }
    }

    private fun isVideo(): Boolean {
        try {
            val trackInfo = mMediaPlayer!!.trackInfo
            for (info in trackInfo) {
                if (info.trackType == MediaPlayer.TrackInfo.MEDIA_TRACK_TYPE_VIDEO) {
                    return true
                }
            }
        } catch (e: Exception) {
            return false
        }
        return false
    }

    override fun onVideoSizeChanged(mp: MediaPlayer, width: Int, height: Int) {
        val videoWidth = mp.videoWidth
        val videoHeight = mp.videoHeight
        if (videoWidth != 0 && videoHeight != 0) {
            mPlayerEventListener?.onVideoSizeChanged(videoWidth, videoHeight)
        }
    }
}
