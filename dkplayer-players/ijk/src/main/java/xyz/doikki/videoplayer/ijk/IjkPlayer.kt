package xyz.doikki.videoplayer.ijk

import android.content.ContentResolver
import android.content.Context
import android.content.res.AssetFileDescriptor
import android.os.Bundle
import android.view.Surface
import android.view.SurfaceHolder
import tv.danmaku.ijk.media.player.IMediaPlayer
import tv.danmaku.ijk.media.player.IjkMediaPlayer
import tv.danmaku.ijk.media.player.misc.ITrackInfo
import xyz.doikki.videoplayer.player.AbstractPlayer
import xyz.doikki.videoplayer.player.PlayerConfig
import xyz.doikki.videoplayer.util.toTryUri

/**
 * 基于 ijkplayer（tv.danmaku.ijk.media.player.IjkMediaPlayer）的播放器实现
 */
open class IjkPlayer @JvmOverloads constructor(
    context: Context,
    private val cacheConfig: IjkCacheConfig? = null
) : AbstractPlayer(),
    IMediaPlayer.OnErrorListener,
    IMediaPlayer.OnCompletionListener,
    IMediaPlayer.OnInfoListener,
    IMediaPlayer.OnBufferingUpdateListener,
    IMediaPlayer.OnPreparedListener,
    IMediaPlayer.OnVideoSizeChangedListener,
    IjkMediaPlayer.OnNativeInvokeListener {

    protected lateinit var mMediaPlayer: IjkMediaPlayer
    private var mBufferedPercent = 0
    private var mCacheDataSource: IjkCacheDataSource? = null
    private val mAppContext: Context = context.applicationContext ?: context

    override fun initPlayer() {
        // 构造时会加载 libijkffmpeg / libijksdl / libijkplayer
        mMediaPlayer = IjkMediaPlayer()
        // native 日志
        IjkMediaPlayer.native_setLogLevel(
            if (PlayerConfig.isLogEnabled) IjkMediaPlayer.IJK_LOG_INFO
            else IjkMediaPlayer.IJK_LOG_SILENT
        )
        setOptions()
        mMediaPlayer.setOnErrorListener(this)
        mMediaPlayer.setOnCompletionListener(this)
        mMediaPlayer.setOnInfoListener(this)
        mMediaPlayer.setOnBufferingUpdateListener(this)
        mMediaPlayer.setOnPreparedListener(this)
        mMediaPlayer.setOnVideoSizeChangedListener(this)
        mMediaPlayer.setOnNativeInvokeListener(this)
    }

    override fun setOptions() {
    }

    override fun setDataSource(path: String, headers: Map<String, String>?) {
        try {
            val uri = path.toTryUri()
            if (uri == null) {
                mPlayerEventListener?.onError()
                return
            }
            if (ContentResolver.SCHEME_ANDROID_RESOURCE == uri.scheme) {
                val provider = RawDataSourceProvider.create(mAppContext, uri)
                if (provider == null) {
                    mPlayerEventListener?.onError()
                    return
                }
                mMediaPlayer.setDataSource(provider)
            } else if (cacheConfig != null && IjkCacheDataSource.isCacheable(path)) {
                val source = IjkCacheDataSource(cache = IjkVideoCache.get(cacheConfig), url = path, headers = headers)
                mCacheDataSource = source
                mMediaPlayer.setDataSource(source)
            } else {
                var realHeaders = headers
                // 处理 UA 问题：ijk 需要通过 option 设置 User-Agent，并从 header 中移除防止重复
                val userAgent = headers?.get("User-Agent")
                if (!userAgent.isNullOrEmpty()) {
                    mMediaPlayer.setOption(IjkMediaPlayer.OPT_CATEGORY_FORMAT, "user_agent", userAgent)
                    realHeaders = headers - "User-Agent"
                }
                mMediaPlayer.setDataSource(mAppContext, uri, realHeaders)
            }
        } catch (e: Exception) {
            mPlayerEventListener?.onError()
        }
    }

    override fun setDataSource(fd: AssetFileDescriptor) {
        try {
            mMediaPlayer.setDataSource(RawDataSourceProvider(fd))
        } catch (e: Exception) {
            mPlayerEventListener?.onError()
        }
    }

    override fun pause() {
        try {
            mMediaPlayer.pause()
        } catch (e: IllegalStateException) {
            mPlayerEventListener?.onError()
        }
    }

    override fun start() {
        try {
            mMediaPlayer.start()
        } catch (e: IllegalStateException) {
            mPlayerEventListener?.onError()
        }
    }

    override fun stop() {
        try {
            mMediaPlayer.stop()
        } catch (e: IllegalStateException) {
            mPlayerEventListener?.onError()
        }
    }

    override fun prepareAsync() {
        try {
            mMediaPlayer.prepareAsync()
        } catch (e: IllegalStateException) {
            mPlayerEventListener?.onError()
        }
    }

    override fun reset() {
        mMediaPlayer.reset()
        mCacheDataSource = null
        mMediaPlayer.setOnVideoSizeChangedListener(this)
        setOptions()
    }

    override fun isPlaying(): Boolean = mMediaPlayer.isPlaying()

    override fun seekTo(time: Long) {
        try {
            mMediaPlayer.seekTo(time)
        } catch (e: IllegalStateException) {
            mPlayerEventListener?.onError()
        }
    }

    override fun release() {
        val player = mMediaPlayer
        player.setOnErrorListener(null)
        player.setOnCompletionListener(null)
        player.setOnInfoListener(null)
        player.setOnBufferingUpdateListener(null)
        player.setOnPreparedListener(null)
        player.setOnVideoSizeChangedListener(null)
        player.setOnNativeInvokeListener(null)
        // release 比较耗时，放到子线程
        Thread {
            try {
                player.release()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }.start()
    }

    override fun getCurrentPosition(): Long = mMediaPlayer.getCurrentPosition()

    override fun getDuration(): Long = mMediaPlayer.getDuration()

    // 走缓存数据源时 native 上报的缓冲进度不是下载进度，改用已缓存的比例
    override fun getBufferedPercentage(): Int = mCacheDataSource?.cachedPercent ?: mBufferedPercent

    override fun setSurface(surface: Surface?) {
        mMediaPlayer.setSurface(surface)
    }

    override fun setDisplay(holder: SurfaceHolder?) {
        mMediaPlayer.setDisplay(holder)
    }

    override fun setVolume(v1: Float, v2: Float) {
        mMediaPlayer.setVolume(v1, v2)
    }

    override fun setLooping(isLooping: Boolean) {
        mMediaPlayer.setLooping(isLooping)
    }

    override fun setSpeed(speed: Float) {
        mMediaPlayer.setSpeed(speed)
    }

    override fun getSpeed(): Float = mMediaPlayer.getSpeed(0f)

    override fun getTcpSpeed(): Long = mMediaPlayer.getTcpSpeed()

    override fun onError(mp: IMediaPlayer, what: Int, extra: Int): Boolean {
        mPlayerEventListener?.onError()
        return true
    }

    override fun onCompletion(mp: IMediaPlayer) {
        mPlayerEventListener?.onCompletion()
    }

    override fun onInfo(mp: IMediaPlayer, what: Int, extra: Int): Boolean {
        mPlayerEventListener?.onInfo(what, extra)
        return true
    }

    override fun onBufferingUpdate(mp: IMediaPlayer, percent: Int) {
        mBufferedPercent = percent
    }

    override fun onPrepared(mp: IMediaPlayer) {
        mPlayerEventListener?.onPrepared()
        // 修复播放纯音频时状态出错问题
        if (!isVideo()) {
            mPlayerEventListener?.onInfo(MEDIA_INFO_RENDERING_START, 0)
        }
    }

    private fun isVideo(): Boolean {
        val trackInfo = mMediaPlayer.getTrackInfo() ?: return false
        return trackInfo.any { it.getTrackType() == ITrackInfo.MEDIA_TRACK_TYPE_VIDEO }
    }

    override fun onVideoSizeChanged(mp: IMediaPlayer, width: Int, height: Int, sar_num: Int, sar_den: Int) {
        val videoWidth = mp.getVideoWidth()
        val videoHeight = mp.getVideoHeight()
        if (videoWidth != 0 && videoHeight != 0) {
            mPlayerEventListener?.onVideoSizeChanged(videoWidth, videoHeight)
        }
    }

    override fun onNativeInvoke(what: Int, args: Bundle?): Boolean = true
}
