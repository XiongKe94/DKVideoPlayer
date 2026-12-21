package xyz.doikki.dkplayer.widget.component

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.view.animation.Animation
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import xyz.doikki.dkplayer.R
import xyz.doikki.videoplayer.controller.ControlWrapper
import xyz.doikki.videoplayer.controller.IControlComponent
import xyz.doikki.videoplayer.player.VideoView
import xyz.doikki.videoplayer.util.PlayerUtils

open class AdControlView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr), IControlComponent, View.OnClickListener {

    @JvmField
    protected var mAdTime: TextView

    @JvmField
    protected var mAdDetail: TextView

    @JvmField
    protected var mBack: ImageView

    @JvmField
    protected var mVolume: ImageView

    @JvmField
    protected var mFullScreen: ImageView

    @JvmField
    protected var mPlayButton: ImageView

    @JvmField
    protected var mListener: AdControlListener? = null

    private var mControlWrapper: ControlWrapper? = null

    init {
        LayoutInflater.from(getContext()).inflate(R.layout.layout_ad_control_view, this, true)
        mAdTime = findViewById(R.id.ad_time)
        mAdDetail = findViewById(R.id.ad_detail)
        mAdDetail.text = "了解详情>"
        mBack = findViewById(R.id.back)
        mBack.visibility = GONE
        mVolume = findViewById(R.id.iv_volume)
        mFullScreen = findViewById(R.id.fullscreen)
        mPlayButton = findViewById(R.id.iv_play)
        mPlayButton.setOnClickListener(this)
        mAdTime.setOnClickListener(this)
        mAdDetail.setOnClickListener(this)
        mBack.setOnClickListener(this)
        mVolume.setOnClickListener(this)
        mFullScreen.setOnClickListener(this)
        this.setOnClickListener { mListener?.onAdClick() }
    }

    override fun attach(controlWrapper: ControlWrapper) {
        mControlWrapper = controlWrapper
    }

    override fun getView(): View? {
        return this
    }

    override fun onVisibilityChanged(isVisible: Boolean, anim: Animation?) {

    }

    override fun onPlayStateChanged(playState: Int) {
        when (playState) {
            VideoView.STATE_PLAYING -> {
                mControlWrapper?.startProgress()
                mPlayButton.isSelected = true
            }
            VideoView.STATE_PAUSED -> mPlayButton.isSelected = false
        }
    }

    override fun onPlayerStateChanged(playerState: Int) {
        when (playerState) {
            VideoView.PLAYER_NORMAL -> {
                mBack.visibility = GONE
                mFullScreen.isSelected = false
            }
            VideoView.PLAYER_FULL_SCREEN -> {
                mBack.visibility = VISIBLE
                mFullScreen.isSelected = true
            }
        }

        //暂未实现全面屏适配逻辑，需要你自己补全
    }

    override fun setProgress(duration: Int, position: Int) {
        mAdTime.text = String.format("%s | 跳过", (duration - position) / 1000)
    }

    override fun onLockStateChanged(isLocked: Boolean) {

    }

    override fun onClick(v: View) {
        val id = v.id
        if (id == R.id.back || id == R.id.fullscreen) {
            toggleFullScreen()
        } else if (id == R.id.iv_volume) {
            doMute()
        } else if (id == R.id.ad_detail) {
            mListener?.onAdClick()
        } else if (id == R.id.ad_time) {
            mListener?.onSkipAd()
        } else if (id == R.id.iv_play) {
            mControlWrapper?.togglePlay()
        }
    }

    private fun doMute() {
        val controlWrapper = mControlWrapper ?: return
        controlWrapper.setMute(!controlWrapper.isMute())
        mVolume.setImageResource(if (controlWrapper.isMute()) R.drawable.dkplayer_ic_action_volume_up else R.drawable.dkplayer_ic_action_volume_off)
    }

    /**
     * 横竖屏切换
     */
    private fun toggleFullScreen() {
        val activity = PlayerUtils.scanForActivity(context) ?: return
        mControlWrapper?.toggleFullScreen(activity)
    }

    fun setListener(listener: AdControlListener?) {
        this.mListener = listener
    }

    interface AdControlListener {

        fun onAdClick()

        fun onSkipAd()
    }
}
