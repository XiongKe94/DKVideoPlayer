@file:Suppress("DEPRECATION")

package xyz.doikki.videoplayer.exo

import android.content.Context
import android.content.res.AssetFileDescriptor
import android.view.Surface
import android.view.SurfaceHolder
import com.google.android.exoplayer2.DefaultLoadControl
import com.google.android.exoplayer2.DefaultRenderersFactory
import com.google.android.exoplayer2.ExoPlayer
import com.google.android.exoplayer2.LoadControl
import com.google.android.exoplayer2.PlaybackException
import com.google.android.exoplayer2.PlaybackParameters
import com.google.android.exoplayer2.Player
import com.google.android.exoplayer2.RenderersFactory
import com.google.android.exoplayer2.analytics.DefaultAnalyticsCollector
import com.google.android.exoplayer2.source.DefaultMediaSourceFactory
import com.google.android.exoplayer2.source.MediaSource
import com.google.android.exoplayer2.trackselection.DefaultTrackSelector
import com.google.android.exoplayer2.trackselection.MappingTrackSelector
import com.google.android.exoplayer2.trackselection.TrackSelector
import com.google.android.exoplayer2.upstream.DefaultBandwidthMeter
import com.google.android.exoplayer2.util.Clock
import com.google.android.exoplayer2.util.EventLogger
import com.google.android.exoplayer2.video.VideoSize
import xyz.doikki.videoplayer.player.AbstractPlayer
import xyz.doikki.videoplayer.player.VideoViewManager


open class ExoMediaPlayer @JvmOverloads constructor(
    context: Context,
    private val mCacheConfig: CacheConfig? = null
) : AbstractPlayer(), Player.Listener {

    @JvmField
    protected var mAppContext: Context = context.applicationContext

    @JvmField
    protected var mInternalPlayer: ExoPlayer? = null

    @JvmField
    protected var mMediaSource: MediaSource? = null

    @JvmField
    protected var mMediaSourceHelper: ExoMediaSourceHelper = ExoMediaSourceHelper.getInstance(context)

    private var mSpeedPlaybackParameters: PlaybackParameters? = null

    private var mIsPreparing = false

    private var mLoadControl: LoadControl? = null
    private var mRenderersFactory: RenderersFactory? = null
    private var mTrackSelector: TrackSelector? = null

    override fun initPlayer() {
        val renderersFactory = mRenderersFactory ?: DefaultRenderersFactory(mAppContext).also { mRenderersFactory = it }
        val trackSelector = mTrackSelector ?: DefaultTrackSelector(mAppContext).also { mTrackSelector = it }
        val loadControl = mLoadControl ?: DefaultLoadControl().also { mLoadControl = it }
        val player = ExoPlayer.Builder(
            mAppContext,
            renderersFactory,
            DefaultMediaSourceFactory(mAppContext),
            trackSelector,
            loadControl,
            DefaultBandwidthMeter.getSingletonInstance(mAppContext),
            DefaultAnalyticsCollector(Clock.DEFAULT)
        ).build()
        mInternalPlayer = player
        setOptions()

        //播放器日志
        if (VideoViewManager.getConfig().mIsEnableLog && trackSelector is MappingTrackSelector) {
            player.addAnalyticsListener(EventLogger(trackSelector, "ExoPlayer"))
        }

        player.addListener(this)
    }

    open fun setTrackSelector(trackSelector: TrackSelector?) {
        mTrackSelector = trackSelector
    }

    open fun setRenderersFactory(renderersFactory: RenderersFactory?) {
        mRenderersFactory = renderersFactory
    }

    open fun setLoadControl(loadControl: LoadControl?) {
        mLoadControl = loadControl
    }

    override fun setDataSource(path: String, headers: Map<String, String>?) {
        val use = mCacheConfig != null && mCacheConfig.useBuiltInCache
        mMediaSource = mMediaSourceHelper.getMediaSource(path, headers, use, mCacheConfig)
    }

    override fun setDataSource(fd: AssetFileDescriptor) {
        //no support
    }

    override fun start() {
        mInternalPlayer?.playWhenReady = true
    }

    override fun pause() {
        mInternalPlayer?.playWhenReady = false
    }

    override fun stop() {
        mInternalPlayer?.stop()
    }

    override fun prepareAsync() {
        val player = mInternalPlayer ?: return
        val mediaSource = mMediaSource ?: return
        mSpeedPlaybackParameters?.let { player.playbackParameters = it }
        mIsPreparing = true
        player.setMediaSource(mediaSource)
        player.prepare()
    }

    override fun reset() {
        mInternalPlayer?.let {
            it.stop()
            it.clearMediaItems()
            it.setVideoSurface(null)
            mIsPreparing = false
        }
    }

    override fun isPlaying(): Boolean {
        val player = mInternalPlayer ?: return false
        return when (player.playbackState) {
            Player.STATE_BUFFERING, Player.STATE_READY -> player.playWhenReady
            Player.STATE_IDLE, Player.STATE_ENDED -> false
            else -> false
        }
    }

    override fun seekTo(time: Long) {
        mInternalPlayer?.seekTo(time)
    }

    override fun release() {
        mInternalPlayer?.let {
            it.removeListener(this)
            it.release()
            mInternalPlayer = null
        }

        mIsPreparing = false
        mSpeedPlaybackParameters = null
    }

    override fun getCurrentPosition(): Long {
        return mInternalPlayer?.currentPosition ?: 0
    }

    override fun getDuration(): Long {
        return mInternalPlayer?.duration ?: 0
    }

    override fun getBufferedPercentage(): Int {
        return mInternalPlayer?.bufferedPercentage ?: 0
    }

    override fun setSurface(surface: Surface?) {
        mInternalPlayer?.setVideoSurface(surface)
    }

    override fun setDisplay(holder: SurfaceHolder?) {
        if (holder == null)
            setSurface(null)
        else
            setSurface(holder.surface)
    }

    override fun setVolume(v1: Float, v2: Float) {
        mInternalPlayer?.volume = (v1 + v2) / 2
    }

    override fun setLooping(isLooping: Boolean) {
        mInternalPlayer?.repeatMode = if (isLooping) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
    }

    override fun setOptions() {
        //准备好就开始播放
        mInternalPlayer?.playWhenReady = true
    }

    override fun setSpeed(speed: Float) {
        val playbackParameters = PlaybackParameters(speed)
        mSpeedPlaybackParameters = playbackParameters
        mInternalPlayer?.playbackParameters = playbackParameters
    }

    override fun getSpeed(): Float {
        return mSpeedPlaybackParameters?.speed ?: 1f
    }

    override fun getTcpSpeed(): Long {
        // no support
        return 0
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
        val listener = mPlayerEventListener ?: return
        if (mIsPreparing) {
            if (playbackState == Player.STATE_READY) {
                listener.onPrepared()
                listener.onInfo(MEDIA_INFO_RENDERING_START, 0)
                mIsPreparing = false
            }
            return
        }
        when (playbackState) {
            Player.STATE_BUFFERING -> listener.onInfo(MEDIA_INFO_BUFFERING_START, getBufferedPercentage())
            Player.STATE_READY -> listener.onInfo(MEDIA_INFO_BUFFERING_END, getBufferedPercentage())
            Player.STATE_ENDED -> listener.onCompletion()
            Player.STATE_IDLE -> {
            }
        }
    }

    override fun onPlayerError(error: PlaybackException) {
        mPlayerEventListener?.onError()
    }

    override fun onVideoSizeChanged(videoSize: VideoSize) {
        val listener = mPlayerEventListener ?: return
        listener.onVideoSizeChanged(videoSize.width, videoSize.height)
        if (videoSize.unappliedRotationDegrees > 0) {
            listener.onInfo(MEDIA_INFO_VIDEO_ROTATION_CHANGED, videoSize.unappliedRotationDegrees)
        }
    }
}
