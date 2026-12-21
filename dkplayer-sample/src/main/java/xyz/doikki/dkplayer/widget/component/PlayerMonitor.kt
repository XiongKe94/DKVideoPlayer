package xyz.doikki.dkplayer.widget.component

import android.view.View
import android.view.animation.Animation
import xyz.doikki.dkplayer.util.Utils
import xyz.doikki.videoplayer.controller.ControlWrapper
import xyz.doikki.videoplayer.controller.IControlComponent
import xyz.doikki.videoplayer.util.L

open class PlayerMonitor : IControlComponent {

    private var mControlWrapper: ControlWrapper? = null

    override fun attach(controlWrapper: ControlWrapper) {
        mControlWrapper = controlWrapper
    }

    override fun getView(): View? {
        return null
    }

    override fun onVisibilityChanged(isVisible: Boolean, anim: Animation?) {
        L.d("onVisibilityChanged: $isVisible")
    }

    override fun onPlayStateChanged(playState: Int) {
        L.d("onPlayStateChanged: " + Utils.playState2str(playState))
    }

    override fun onPlayerStateChanged(playerState: Int) {
        L.d("onPlayerStateChanged: " + Utils.playerState2str(playerState))
    }

    override fun setProgress(duration: Int, position: Int) {
        L.d("setProgress: duration: " + duration + " position: " + position + " buffered percent: " + mControlWrapper?.getBufferedPercentage())
        L.d("network speed: " + mControlWrapper?.getTcpSpeed())
    }

    override fun onLockStateChanged(isLocked: Boolean) {
        L.d("onLockStateChanged: $isLocked")
    }
}
