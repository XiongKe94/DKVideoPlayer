package xyz.doikki.dkplayer.widget.controller

import android.content.Context
import android.content.pm.ActivityInfo
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import xyz.doikki.dkplayer.R
import xyz.doikki.videocontroller.StandardVideoController
import xyz.doikki.videocontroller.component.VodControlView
import xyz.doikki.videoplayer.controller.MediaPlayerControl
import xyz.doikki.videoplayer.player.VideoView

open class PortraitWhenFullScreenController @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : StandardVideoController(context, attrs, defStyleAttr) {

    // 注意：initView() 在父类构造函数中被调用，此处不能有初始化器，否则会被重置
    private lateinit var mFullScreen: View

    override fun initView() {
        super.initView()
        val vodControlView = VodControlView(context)
        vodControlView.showBottomProgress(false)
        mFullScreen = vodControlView.findViewById(R.id.fullscreen)
        mFullScreen.setOnClickListener { toggleFullScreen() }
        addControlComponent(vodControlView)
    }

    override fun setMediaPlayer(mediaPlayer: MediaPlayerControl) {
        super.setMediaPlayer(mediaPlayer)
        //不监听设备方向
        mOrientationHelper?.setOnOrientationChangeListener(null)
    }

    override fun toggleFullScreen() {
        val activity = mActivity ?: return
        val o = activity.requestedOrientation
        if (o == ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE) {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        }
        mFullScreen.isSelected = o != ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        adjustView()
    }

    override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
        if (mControlWrapper?.isFullScreen() != true) {
            mControlWrapper?.startFullScreen()
            return true
        }
        mControlWrapper?.toggleShowState()
        return true
    }

    override fun onPlayerStateChanged(playerState: Int) {
        super.onPlayerStateChanged(playerState)
        if (playerState == VideoView.PLAYER_FULL_SCREEN) {
            mFullScreen.isSelected = false
        } else {
            hide()
        }

        adjustView()

    }

    private fun adjustView() {
        val activity = mActivity
        if (activity != null && hasCutout()) {
            val orientation = activity.requestedOrientation
            val cutoutHeight = getCutoutHeight()
            if (orientation == ActivityInfo.SCREEN_ORIENTATION_PORTRAIT) {
                setPadding(0, cutoutHeight, 0, 0)
            } else if (orientation == ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE) {
                setPadding(cutoutHeight, 0, 0, 0)
            }
        }
    }

    override fun onClick(v: View) {
        val i = v.id
        if (i == R.id.fullscreen) {
            toggleFullScreen()
        } else if (i == R.id.lock) {
            mControlWrapper?.toggleLockState()
        } else if (i == R.id.iv_play) {
            togglePlay()
        } else if (i == R.id.back) {
            stopFullScreen()
        } else if (i == R.id.thumb) {
            mControlWrapper?.start()
            mControlWrapper?.startFullScreen()
        } else if (i == R.id.iv_replay) {
            mControlWrapper?.replay(true)
            mControlWrapper?.startFullScreen()
        }
    }
}
