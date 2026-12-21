package xyz.doikki.videoplayer.player

import android.content.Context
import android.util.AttributeSet

/**
 * 可播放在线和本地url
 * Created by Doikki on 2022/7/18.
 */
open class VideoView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : BaseVideoView<AbstractPlayer>(context, attrs, defStyleAttr) {

    companion object {
        const val SCREEN_SCALE_DEFAULT = BaseVideoView.SCREEN_SCALE_DEFAULT
        const val SCREEN_SCALE_16_9 = BaseVideoView.SCREEN_SCALE_16_9
        const val SCREEN_SCALE_4_3 = BaseVideoView.SCREEN_SCALE_4_3
        const val SCREEN_SCALE_MATCH_PARENT = BaseVideoView.SCREEN_SCALE_MATCH_PARENT
        const val SCREEN_SCALE_ORIGINAL = BaseVideoView.SCREEN_SCALE_ORIGINAL
        const val SCREEN_SCALE_CENTER_CROP = BaseVideoView.SCREEN_SCALE_CENTER_CROP

        const val STATE_ERROR = BaseVideoView.STATE_ERROR
        const val STATE_IDLE = BaseVideoView.STATE_IDLE
        const val STATE_PREPARING = BaseVideoView.STATE_PREPARING
        const val STATE_PREPARED = BaseVideoView.STATE_PREPARED
        const val STATE_PLAYING = BaseVideoView.STATE_PLAYING
        const val STATE_PAUSED = BaseVideoView.STATE_PAUSED
        const val STATE_PLAYBACK_COMPLETED = BaseVideoView.STATE_PLAYBACK_COMPLETED
        const val STATE_BUFFERING = BaseVideoView.STATE_BUFFERING
        const val STATE_BUFFERED = BaseVideoView.STATE_BUFFERED
        const val STATE_START_ABORT = BaseVideoView.STATE_START_ABORT

        const val PLAYER_NORMAL = BaseVideoView.PLAYER_NORMAL
        const val PLAYER_FULL_SCREEN = BaseVideoView.PLAYER_FULL_SCREEN
        const val PLAYER_TINY_SCREEN = BaseVideoView.PLAYER_TINY_SCREEN
    }

    // Kotlin 中伴生对象和嵌套类型不会被子类继承，这里重新声明一份，
    // 以便 Kotlin 代码中也可以通过 VideoView.STATE_PLAYING、VideoView.SimpleOnStateChangeListener 等方式访问
    typealias OnStateChangeListener = BaseVideoView.OnStateChangeListener
    typealias SimpleOnStateChangeListener = BaseVideoView.SimpleOnStateChangeListener
}
