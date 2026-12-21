package xyz.doikki.dkplayer.widget.component

import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.Animation
import android.widget.FrameLayout
import android.widget.TextView
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.content.ContextCompat
import xyz.doikki.dkplayer.util.Utils
import xyz.doikki.videoplayer.controller.ControlWrapper
import xyz.doikki.videoplayer.controller.IControlComponent
import xyz.doikki.videoplayer.exo.ExoMediaPlayerFactory
import xyz.doikki.videoplayer.ijk.IjkPlayerFactory
import xyz.doikki.videoplayer.media3.Media3ExoPlayerFactory
import xyz.doikki.videoplayer.player.AndroidMediaPlayerFactory

/**
 * 调试信息
 */
open class DebugInfoView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = android.R.attr.textViewStyle
) : AppCompatTextView(context, attrs, defStyleAttr), IControlComponent {

    private var mControlWrapper: ControlWrapper? = null

    init {
        setTextColor(ContextCompat.getColor(getContext(), android.R.color.white))
        setBackgroundResource(android.R.color.black)
        textSize = 10f
        val lp = FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.gravity = Gravity.CENTER_HORIZONTAL
        layoutParams = lp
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
        text = getDebugString(playState)
        bringToFront()
    }

    /**
     * Returns the debugging information string to be shown by the target [TextView].
     */
    protected open fun getDebugString(playState: Int): String {
        val videoSize = mControlWrapper?.getVideoSize()
        return (getCurrentPlayer() + Utils.playState2str(playState) + "\n"
                + "video width: " + videoSize?.get(0) + " , height: " + videoSize?.get(1))
    }

    protected open fun getCurrentPlayer(): String {
        val player: String
        val controlWrapper = mControlWrapper
        val playerFactory: Any? =
            if (controlWrapper != null) Utils.getCurrentPlayerFactoryInVideoView(controlWrapper) else null
        player = if (playerFactory is Media3ExoPlayerFactory) {
            "Media3Exo"
        } else if (playerFactory is ExoMediaPlayerFactory) {
            "ExoPlayer"
        } else if (playerFactory is IjkPlayerFactory) {
            "IjkPlayer"
        } else if (playerFactory is AndroidMediaPlayerFactory) {
            "原生MediaPlayer"
        } else {
            "unknown"
        }
        return String.format("player: %s ", player)
    }

    override fun onPlayerStateChanged(playerState: Int) {
        bringToFront()
    }

    override fun setProgress(duration: Int, position: Int) {

    }

    override fun onLockStateChanged(isLocked: Boolean) {

    }
}
