package xyz.doikki.dkplayer.widget.videoview

import android.content.Context
import android.util.AttributeSet
import com.google.android.exoplayer2.LoadControl
import com.google.android.exoplayer2.RenderersFactory
import com.google.android.exoplayer2.source.MediaSource
import com.google.android.exoplayer2.trackselection.TrackSelector
import xyz.doikki.dkplayer.widget.player.CustomExoMediaPlayer
import xyz.doikki.videoplayer.exo.CacheConfig
import xyz.doikki.videoplayer.exo.ExoMediaSourceHelper
import xyz.doikki.videoplayer.player.BaseVideoView
import xyz.doikki.videoplayer.player.PlayerFactory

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

    private val mHelper: ExoMediaSourceHelper

    init {
        //由于传递了泛型，必须将CustomExoMediaPlayer设置进来，否者报错
        setPlayerFactory(object : PlayerFactory<CustomExoMediaPlayer>() {
            override fun createPlayer(context: Context): CustomExoMediaPlayer {
                return CustomExoMediaPlayer(context)
            }
        })
        mHelper = ExoMediaSourceHelper.getInstance(getContext())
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
     * 设置ExoPlayer的MediaSource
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
