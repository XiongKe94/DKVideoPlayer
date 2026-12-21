package xyz.doikki.videocontroller.component

import android.content.Context
import android.content.pm.ActivityInfo
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.view.animation.Animation
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import xyz.doikki.videocontroller.R
import xyz.doikki.videoplayer.controller.ControlWrapper
import xyz.doikki.videoplayer.controller.IControlComponent
import xyz.doikki.videoplayer.player.VideoView
import xyz.doikki.videoplayer.util.PlayerUtils

/**
 * 直播底部控制栏
 */
open class LiveControlView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr), IControlComponent, View.OnClickListener {

    private var mControlWrapper: ControlWrapper? = null

    private val mFullScreen: ImageView
    private val mBottomContainer: LinearLayout
    private val mPlayButton: ImageView


    init {
        visibility = GONE
        LayoutInflater.from(getContext()).inflate(R.layout.dkplayer_layout_live_control_view, this, true)
        mFullScreen = findViewById(R.id.fullscreen)
        mFullScreen.setOnClickListener(this)
        mBottomContainer = findViewById(R.id.bottom_container)
        mPlayButton = findViewById(R.id.iv_play)
        mPlayButton.setOnClickListener(this)
        val refresh = findViewById<ImageView>(R.id.iv_refresh)
        refresh.setOnClickListener(this)
    }

    override fun attach(controlWrapper: ControlWrapper) {
        mControlWrapper = controlWrapper
    }

    override fun getView(): View? {
        return this
    }

    override fun onVisibilityChanged(isVisible: Boolean, anim: Animation?) {
        if (isVisible) {
            if (visibility == GONE) {
                visibility = VISIBLE
                if (anim != null) {
                    startAnimation(anim)
                }
            }
        } else {
            if (visibility == VISIBLE) {
                visibility = GONE
                if (anim != null) {
                    startAnimation(anim)
                }
            }
        }
    }

    override fun onPlayStateChanged(playState: Int) {
        when (playState) {
            VideoView.STATE_IDLE,
            VideoView.STATE_START_ABORT,
            VideoView.STATE_PREPARING,
            VideoView.STATE_PREPARED,
            VideoView.STATE_ERROR,
            VideoView.STATE_PLAYBACK_COMPLETED -> visibility = GONE
            VideoView.STATE_PLAYING -> mPlayButton.isSelected = true
            VideoView.STATE_PAUSED -> mPlayButton.isSelected = false
            VideoView.STATE_BUFFERING,
            VideoView.STATE_BUFFERED -> mPlayButton.isSelected = mControlWrapper?.isPlaying() == true
        }
    }

    override fun onPlayerStateChanged(playerState: Int) {
        when (playerState) {
            VideoView.PLAYER_NORMAL -> mFullScreen.isSelected = false
            VideoView.PLAYER_FULL_SCREEN -> mFullScreen.isSelected = true
        }

        val activity = PlayerUtils.scanForActivity(context)
        val wrapper = mControlWrapper
        if (activity != null && wrapper != null && wrapper.hasCutout()) {
            val orientation = activity.requestedOrientation
            val cutoutHeight = wrapper.getCutoutHeight()
            if (orientation == ActivityInfo.SCREEN_ORIENTATION_PORTRAIT) {
                mBottomContainer.setPadding(0, 0, 0, 0)
            } else if (orientation == ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE) {
                mBottomContainer.setPadding(cutoutHeight, 0, 0, 0)
            } else if (orientation == ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE) {
                mBottomContainer.setPadding(0, 0, cutoutHeight, 0)
            }
        }
    }

    override fun setProgress(duration: Int, position: Int) {

    }

    override fun onLockStateChanged(isLocked: Boolean) {
        onVisibilityChanged(!isLocked, null)
    }

    override fun onClick(v: View) {
        val id = v.id
        if (id == R.id.fullscreen) {
            toggleFullScreen()
        } else if (id == R.id.iv_play) {
            mControlWrapper?.togglePlay()
        } else if (id == R.id.iv_refresh) {
            mControlWrapper?.replay(true)
        }
    }

    /**
     * 横竖屏切换
     */
    private fun toggleFullScreen() {
        val activity = PlayerUtils.scanForActivity(context)
        mControlWrapper?.toggleFullScreen(activity)
    }
}
