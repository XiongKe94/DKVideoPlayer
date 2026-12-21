package xyz.doikki.dkplayer.widget.component

import android.content.Context
import android.content.Intent
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.view.animation.Animation
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.ProgressBar
import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.util.PIPManager
import xyz.doikki.videoplayer.controller.ControlWrapper
import xyz.doikki.videoplayer.controller.IControlComponent
import xyz.doikki.videoplayer.player.VideoView

open class PipControlView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr), IControlComponent, View.OnClickListener {

    private var mControlWrapper: ControlWrapper? = null

    private val mPlay: ImageView
    private val mClose: ImageView
    private val mLoading: ProgressBar

    init {
        LayoutInflater.from(getContext()).inflate(R.layout.layout_float_controller, this, true)
        mPlay = findViewById(R.id.start_play)
        mLoading = findViewById(R.id.loading)
        mClose = findViewById(R.id.btn_close)
        mClose.setOnClickListener(this)
        mPlay.setOnClickListener(this)
        findViewById<View>(R.id.btn_skip).setOnClickListener(this)
    }

    override fun onClick(v: View) {
        val id = v.id
        if (id == R.id.btn_close) {
            PIPManager.getInstance().stopFloatWindow()
            PIPManager.getInstance().reset()
        } else if (id == R.id.start_play) {
            mControlWrapper?.togglePlay()
        } else if (id == R.id.btn_skip) {
            val actClass = PIPManager.getInstance().getActClass()
            if (actClass != null) {
                val intent = Intent(context, actClass)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                context.startActivity(intent)
            }
        }
    }

    override fun attach(controlWrapper: ControlWrapper) {
        mControlWrapper = controlWrapper
    }

    override fun getView(): View? {
        return this
    }

    override fun onVisibilityChanged(isVisible: Boolean, anim: Animation?) {
        if (isVisible) {
            if (mPlay.visibility == VISIBLE)
                return
            mPlay.visibility = VISIBLE
        } else {
            if (mPlay.visibility == GONE)
                return
            mPlay.visibility = GONE
        }
        if (anim != null) mPlay.startAnimation(anim)
    }

    override fun onPlayStateChanged(playState: Int) {
        when (playState) {
            VideoView.STATE_IDLE, VideoView.STATE_PAUSED -> {
                mPlay.isSelected = false
                mPlay.visibility = VISIBLE
                mLoading.visibility = GONE
            }
            VideoView.STATE_PLAYING -> {
                mPlay.isSelected = true
                mPlay.visibility = GONE
                mLoading.visibility = GONE
            }
            VideoView.STATE_PREPARING, VideoView.STATE_BUFFERING -> {
                mPlay.visibility = GONE
                mLoading.visibility = VISIBLE
            }
            VideoView.STATE_PREPARED -> {
                mPlay.visibility = GONE
                mLoading.visibility = GONE
            }
            VideoView.STATE_ERROR -> {
                mLoading.visibility = GONE
                mPlay.visibility = GONE
                bringToFront()
            }
            VideoView.STATE_BUFFERED -> {
                mPlay.visibility = GONE
                mLoading.visibility = GONE
                mPlay.isSelected = mControlWrapper?.isPlaying() == true
            }
            VideoView.STATE_PLAYBACK_COMPLETED -> bringToFront()
        }
    }

    override fun onPlayerStateChanged(playerState: Int) {

    }

    override fun setProgress(duration: Int, position: Int) {

    }

    override fun onLockStateChanged(isLocked: Boolean) {

    }

}
