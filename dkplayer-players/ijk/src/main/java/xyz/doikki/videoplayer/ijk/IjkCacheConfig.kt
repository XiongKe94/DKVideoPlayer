package xyz.doikki.videoplayer.ijk

import java.io.File

/**
 * ijk 的磁盘缓存配置，交给 [IjkPlayerFactory.setCacheConfig] 后边播边缓存，预缓存也才可用。
 *
 * 只缓存 http / https 的单个文件，HLS、DASH 和直播流不缓存。
 */
class IjkCacheConfig @JvmOverloads constructor(
    val cacheDir: File,
    val maxBytes: Long = DEFAULT_MAX_BYTES
) {
    companion object {
        const val DEFAULT_MAX_BYTES = 512L * 1024 * 1024
    }
}
