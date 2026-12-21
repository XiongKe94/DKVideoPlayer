package xyz.doikki.dkplayer.widget.component

import android.annotation.SuppressLint
import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.animation.Animation
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.Toast
import xyz.doikki.dkplayer.R
import xyz.doikki.videoplayer.controller.ControlWrapper
import xyz.doikki.videoplayer.controller.IControlComponent
import xyz.doikki.videoplayer.player.VideoView
import xyz.doikki.videoplayer.util.L
import kotlin.math.abs

open class TtkkView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr), IControlComponent {

    private val thumb: ImageView
    private val mPlayBtn: ImageView

    private var mControlWrapper: ControlWrapper? = null
    private val mScaledTouchSlop: Int
    private var mStartX = 0
    private var mStartY = 0

    init {
        LayoutInflater.from(getContext()).inflate(R.layout.layout_ttkk_controller, this, true)
        thumb = findViewById(R.id.iv_thumb)
        mPlayBtn = findViewById(R.id.play_btn)
        setOnClickListener { mControlWrapper?.togglePlay() }
        mScaledTouchSlop = ViewConfiguration.get(getContext()).scaledTouchSlop
    }

    /**
     * 解决点击和VerticalViewPager滑动冲突问题
     */
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val action = event.action
        when (action) {
            MotionEvent.ACTION_DOWN -> {
                mStartX = event.x.toInt()
                mStartY = event.y.toInt()
                return true
            }
            MotionEvent.ACTION_UP -> {
                val endX = event.x.toInt()
                val endY = event.y.toInt()
                if (abs(endX - mStartX) < mScaledTouchSlop
                    && abs(endY - mStartY) < mScaledTouchSlop
                ) {
                    performClick()
                }
            }
        }
        return false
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
            VideoView.STATE_IDLE -> {
                L.e("STATE_IDLE " + hashCode())
                thumb.visibility = VISIBLE
            }
            VideoView.STATE_PLAYING -> {
                L.e("STATE_PLAYING " + hashCode())
                thumb.visibility = GONE
                mPlayBtn.visibility = GONE
            }
            VideoView.STATE_PAUSED -> {
                L.e("STATE_PAUSED " + hashCode())
                thumb.visibility = GONE
                mPlayBtn.visibility = VISIBLE
            }
            VideoView.STATE_PREPARED -> L.e("STATE_PREPARED " + hashCode())
            VideoView.STATE_ERROR -> {
                L.e("STATE_ERROR " + hashCode())
                Toast.makeText(context, R.string.dkplayer_error_message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onPlayerStateChanged(playerState: Int) {

    }

    override fun setProgress(duration: Int, position: Int) {

    }

    override fun onLockStateChanged(isLocked: Boolean) {

    }
}
