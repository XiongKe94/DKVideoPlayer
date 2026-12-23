package xyz.doikki.videoplayer.media3

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import xyz.doikki.videoplayer.player.PlayerFactory
import xyz.doikki.videoplayer.player.VideoPreloader

open class Media3ExoPlayerFactory : PlayerFactory<Media3ExoPlayer>() {

    companion object {
        @JvmStatic
        fun create(): Media3ExoPlayerFactory = Media3ExoPlayerFactory()
    }

    var cacheConfig: CacheConfig? = null
        private set

    @OptIn(UnstableApi::class)
    override fun createPlayer(context: Context): Media3ExoPlayer {
        return Media3ExoPlayer(context, cacheConfig)
    }

    /**
     * Media3 用自带的磁盘缓存做预缓存，所以只有开启了 [CacheConfig.useBuiltInCache] 才支持；
     * 没开缓存时预缓存的数据播放时用不上，返回 null。
     */
    @OptIn(UnstableApi::class)
    override fun createPreloader(context: Context): VideoPreloader? {
        val config = cacheConfig ?: return null
        if (!config.useBuiltInCache) return null
        return Media3VideoPreloader(context, config)
    }

    open fun setCacheConfig(config: CacheConfig?): Media3ExoPlayerFactory {
        cacheConfig = config
        return this
    }
}
