package xyz.doikki.videocontroller

import android.content.Context
import android.content.pm.ActivityInfo
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import android.view.animation.Animation
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.Toast
import androidx.annotation.AttrRes
import xyz.doikki.videocontroller.component.CompleteView
import xyz.doikki.videocontroller.component.ErrorView
import xyz.doikki.videocontroller.component.GestureView
import xyz.doikki.videocontroller.component.LiveControlView
import xyz.doikki.videocontroller.component.PrepareView
import xyz.doikki.videocontroller.component.TitleView
import xyz.doikki.videocontroller.component.VodControlView
import xyz.doikki.videoplayer.controller.GestureVideoController
import xyz.doikki.videoplayer.player.VideoView
import xyz.doikki.videoplayer.util.PlayerUtils

/**
 * 直播/点播控制器
 * 注意：此控制器仅做一个参考，如果想定制ui，你可以直接继承GestureVideoController或者BaseVideoController实现
 * 你自己的控制器
 * Created by Doikki on 2017/4/7.
 */
open class StandardVideoController @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    @AttrRes defStyleAttr: Int = 0
) : GestureVideoController(context, attrs, defStyleAttr), View.OnClickListener {

    // 注意：以下两个属性在父类构造方法调用 initView() 时赋值，因此使用 lateinit（不能带初始值）
    protected lateinit var mLockButton: ImageView

    protected lateinit var mLoadingProgress: ProgressBar

    private var isBuffering: Boolean = false

    override fun getLayoutId(): Int {
        return R.layout.dkplayer_layout_standard_controller
    }

    override fun initView() {
        super.initView()
        mLockButton = findViewById(R.id.lock)
        mLockButton.setOnClickListener(this)
        mLoadingProgress = findViewById(R.id.loading)
    }

    /**
     * 快速添加各个组件
     * @param title  标题
     * @param isLive 是否为直播
     */
    open fun addDefaultControlComponent(title: String?, isLive: Boolean) {
        val completeView = CompleteView(context)
        val errorView = ErrorView(context)
        val prepareView = PrepareView(context)
        prepareView.setClickStart()
        val titleView = TitleView(context)
        titleView.setTitle(title)
        addControlComponent(completeView, errorView, prepareView, titleView)
        if (isLive) {
            addControlComponent(LiveControlView(context))
        } else {
            addControlComponent(VodControlView(context))
        }
        addControlComponent(GestureView(context))
        setCanChangePosition(!isLive)
    }

    override fun onClick(v: View) {
        val i = v.id
        if (i == R.id.lock) {
            mControlWrapper?.toggleLockState()
        }
    }

    override fun onLockStateChanged(isLocked: Boolean) {
        if (isLocked) {
            mLockButton.isSelected = true
            Toast.makeText(context, R.string.dkplayer_locked, Toast.LENGTH_SHORT).show()
        } else {
            mLockButton.isSelected = false
            Toast.makeText(context, R.string.dkplayer_unlocked, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onVisibilityChanged(isVisible: Boolean, anim: Animation?) {
        if (mControlWrapper?.isFullScreen() == true) {
            if (isVisible) {
                if (mLockButton.visibility == GONE) {
                    mLockButton.visibility = VISIBLE
                    if (anim != null) {
                        mLockButton.startAnimation(anim)
                    }
                }
            } else {
                mLockButton.visibility = GONE
                if (anim != null) {
                    mLockButton.startAnimation(anim)
                }
            }
        }
    }

    override fun onPlayerStateChanged(playerState: Int) {
        super.onPlayerStateChanged(playerState)
        when (playerState) {
            VideoView.PLAYER_NORMAL -> {
                layoutParams = LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                mLockButton.visibility = GONE
            }
            VideoView.PLAYER_FULL_SCREEN -> {
                if (isShowing()) {
                    mLockButton.visibility = VISIBLE
                } else {
                    mLockButton.visibility = GONE
                }
            }
        }

        val activity = mActivity
        if (activity != null && hasCutout()) {
            val orientation = activity.requestedOrientation
            val dp24 = PlayerUtils.dp2px(context, 24f)
            val cutoutHeight = getCutoutHeight()
            if (orientation == ActivityInfo.SCREEN_ORIENTATION_PORTRAIT) {
                val lblp = mLockButton.layoutParams as FrameLayout.LayoutParams
                lblp.setMargins(dp24, 0, dp24, 0)
            } else if (orientation == ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE) {
                val layoutParams = mLockButton.layoutParams as FrameLayout.LayoutParams
                layoutParams.setMargins(dp24 + cutoutHeight, 0, dp24 + cutoutHeight, 0)
            } else if (orientation == ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE) {
                val layoutParams = mLockButton.layoutParams as FrameLayout.LayoutParams
                layoutParams.setMargins(dp24, 0, dp24, 0)
            }
        }

    }

    override fun onPlayStateChanged(playState: Int) {
        super.onPlayStateChanged(playState)
        when (playState) {
            //调用release方法会回到此状态
            VideoView.STATE_IDLE -> {
                mLockButton.isSelected = false
                mLoadingProgress.visibility = GONE
            }
            VideoView.STATE_PLAYING,
            VideoView.STATE_PAUSED,
            VideoView.STATE_PREPARED,
            VideoView.STATE_ERROR,
            VideoView.STATE_BUFFERED -> {
                if (playState == VideoView.STATE_BUFFERED) {
                    isBuffering = false
                }
                if (!isBuffering) {
                    mLoadingProgress.visibility = GONE
                }
            }
            VideoView.STATE_PREPARING,
            VideoView.STATE_BUFFERING -> {
                mLoadingProgress.visibility = VISIBLE
                if (playState == VideoView.STATE_BUFFERING) {
                    isBuffering = true
                }
            }
            VideoView.STATE_PLAYBACK_COMPLETED -> {
                mLoadingProgress.visibility = GONE
                mLockButton.visibility = GONE
                mLockButton.isSelected = false
            }
        }
    }

    override fun onBackPressed(): Boolean {
        if (isLocked()) {
            show()
            Toast.makeText(context, R.string.dkplayer_lock_tip, Toast.LENGTH_SHORT).show()
            return true
        }
        if (mControlWrapper?.isFullScreen() == true) {
            return stopFullScreen()
        }
        return super.onBackPressed()
    }
}
