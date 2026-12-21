package xyz.doikki.videocontroller.component

import android.content.Context
import android.content.pm.ActivityInfo
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.view.animation.Animation
import android.widget.FrameLayout
import android.widget.ImageView
import xyz.doikki.videocontroller.R
import xyz.doikki.videoplayer.controller.ControlWrapper
import xyz.doikki.videoplayer.controller.IControlComponent
import xyz.doikki.videoplayer.player.VideoView
import xyz.doikki.videoplayer.util.PlayerUtils

/**
 * 自动播放完成界面
 */
open class CompleteView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr), IControlComponent {

    private var mControlWrapper: ControlWrapper? = null

    private val mStopFullscreen: ImageView

    init {
        visibility = GONE
        LayoutInflater.from(getContext()).inflate(R.layout.dkplayer_layout_complete_view, this, true)
        findViewById<View>(R.id.iv_replay).setOnClickListener { mControlWrapper?.replay(true) }
        mStopFullscreen = findViewById(R.id.stop_fullscreen)
        mStopFullscreen.setOnClickListener {
            val wrapper = mControlWrapper
            if (wrapper != null && wrapper.isFullScreen()) {
                val activity = PlayerUtils.scanForActivity(getContext())
                if (activity != null && !activity.isFinishing) {
                    activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    wrapper.stopFullScreen()
                }
            }
        }
        isClickable = true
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
        if (playState == VideoView.STATE_PLAYBACK_COMPLETED) {
            visibility = VISIBLE
            mStopFullscreen.visibility = if (mControlWrapper?.isFullScreen() == true) VISIBLE else GONE
            bringToFront()
        } else {
            visibility = GONE
        }
    }

    override fun onPlayerStateChanged(playerState: Int) {
        if (playerState == VideoView.PLAYER_FULL_SCREEN) {
            mStopFullscreen.visibility = VISIBLE
        } else if (playerState == VideoView.PLAYER_NORMAL) {
            mStopFullscreen.visibility = GONE
        }

        val activity = PlayerUtils.scanForActivity(context)
        val wrapper = mControlWrapper
        if (activity != null && wrapper != null && wrapper.hasCutout()) {
            val orientation = activity.requestedOrientation
            val cutoutHeight = wrapper.getCutoutHeight()
            val sflp = mStopFullscreen.layoutParams as LayoutParams
            if (orientation == ActivityInfo.SCREEN_ORIENTATION_PORTRAIT) {
                sflp.setMargins(0, 0, 0, 0)
            } else if (orientation == ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE) {
                sflp.setMargins(cutoutHeight, 0, 0, 0)
            } else if (orientation == ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE) {
                sflp.setMargins(0, 0, 0, 0)
            }
        }
    }

    override fun setProgress(duration: Int, position: Int) {

    }

    override fun onLockStateChanged(isLocked: Boolean) {

    }
}
