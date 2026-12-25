package xyz.doikki.videoplayer.ijk

import android.content.Context
import xyz.doikki.videoplayer.player.PlayerFactory
import xyz.doikki.videoplayer.player.VideoPreloader

open class IjkPlayerFactory : PlayerFactory<IjkPlayer>() {

    companion object {
        @JvmStatic
        fun create(): IjkPlayerFactory = IjkPlayerFactory()
    }

    var cacheConfig: IjkCacheConfig? = null
        private set

    override fun createPlayer(context: Context): IjkPlayer = IjkPlayer(context = context, cacheConfig = cacheConfig)

    /** 预缓存依赖磁盘缓存，没设置 [cacheConfig] 时返回 null */
    override fun createPreloader(context: Context): VideoPreloader? {
        val config = cacheConfig ?: return null
        return IjkVideoPreloader(cacheConfig = config)
    }

    open fun setCacheConfig(config: IjkCacheConfig?): IjkPlayerFactory {
        cacheConfig = config
        return this
    }
}
