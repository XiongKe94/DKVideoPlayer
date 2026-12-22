package xyz.doikki.dkplayer.widget.videoview

import android.content.Context
import android.util.AttributeSet
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.LoadControl
import androidx.media3.exoplayer.RenderersFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.trackselection.TrackSelector
import xyz.doikki.dkplayer.widget.player.CustomExoMediaPlayer
import xyz.doikki.videoplayer.media3.CacheConfig
import xyz.doikki.videoplayer.media3.Media3ExoSourceHelper
import xyz.doikki.videoplayer.media3.Media3ExoSourceHelperImpl
import xyz.doikki.videoplayer.player.BaseVideoView
import xyz.doikki.videoplayer.player.PlayerFactory

@OptIn(UnstableApi::class)
open class ExoVideoView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : BaseVideoView<CustomExoMediaPlayer>(context, attrs, defStyleAttr) {

    private var mMediaSource: MediaSource? = null

    private var mIsCacheEnabled = false

    private var mLoadControl: LoadControl? = null
    private var mRenderersFactory: RenderersFactory? = null
    private var mTrackSelector: TrackSelector? = null

    private val mHelper: Media3ExoSourceHelperImpl

    init {
        //由于传递了泛型，必须将CustomExoMediaPlayer设置进来，否者报错
        setPlayerFactory(object : PlayerFactory<CustomExoMediaPlayer>() {
            override fun createPlayer(context: Context): CustomExoMediaPlayer {
                return CustomExoMediaPlayer(context)
            }
        })
        mHelper = Media3ExoSourceHelper.getInstance(getContext())
    }

    override fun setInitOptions() {
        super.setInitOptions()
        mMediaPlayer?.setLoadControl(mLoadControl)
        mMediaPlayer?.setRenderersFactory(mRenderersFactory)
        mMediaPlayer?.setTrackSelector(mTrackSelector)
    }

    override fun prepareDataSource(): Boolean {
        val mediaSource = mMediaSource
        if (mediaSource != null) {
            mMediaPlayer?.setDataSource(mediaSource)
            return true
        }
        return false
    }

    /**
     * 设置 Media3 ExoPlayer 的 MediaSource
     */
    fun setMediaSource(mediaSource: MediaSource?) {
        mMediaSource = mediaSource
    }

    override fun setUrl(url: String?, headers: Map<String, String>?) {
        if (url == null) return
        mMediaSource = mHelper.getMediaSource(
            url, headers, mIsCacheEnabled,
            CacheConfig.builder().build()
        )
    }

    /**
     * 是否打开缓存
     */
    fun setCacheEnabled(isEnabled: Boolean) {
        mIsCacheEnabled = isEnabled
    }

    fun setLoadControl(loadControl: LoadControl?) {
        mLoadControl = loadControl
    }

    fun setRenderersFactory(renderersFactory: RenderersFactory?) {
        mRenderersFactory = renderersFactory
    }

    fun setTrackSelector(trackSelector: TrackSelector?) {
        mTrackSelector = trackSelector
    }
}
