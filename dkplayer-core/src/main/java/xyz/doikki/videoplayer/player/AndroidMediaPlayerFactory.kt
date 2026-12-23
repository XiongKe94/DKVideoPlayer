package xyz.doikki.videoplayer.player

import android.content.Context

/**
 * 创建[AndroidMediaPlayer]的工厂类，不推荐，系统的MediaPlayer兼容性较差，建议使用IjkPlayer或者ExoPlayer
 */
open class AndroidMediaPlayerFactory : PlayerFactory<AndroidMediaPlayer>() {

    companion object {
        @JvmStatic
        fun create(): AndroidMediaPlayerFactory {
            return AndroidMediaPlayerFactory()
        }
    }

    override fun createPlayer(context: Context): AndroidMediaPlayer {
        return AndroidMediaPlayer(context)
    }
}
