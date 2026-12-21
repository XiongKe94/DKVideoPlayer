package xyz.doikki.videoplayer.exo

import android.content.Context
import xyz.doikki.videoplayer.player.PlayerFactory

open class ExoMediaPlayerFactory : PlayerFactory<ExoMediaPlayer>() {

    private var mCacheConfig: CacheConfig? = null

    override fun createPlayer(context: Context): ExoMediaPlayer {
        return ExoMediaPlayer(context, mCacheConfig)
    }

    open fun setCacheConfig(config: CacheConfig?): ExoMediaPlayerFactory {
        mCacheConfig = config
        return this
    }

    companion object {
        @JvmStatic
        fun create(): ExoMediaPlayerFactory {
            return ExoMediaPlayerFactory()
        }
    }
}
