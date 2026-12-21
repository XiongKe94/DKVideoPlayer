package xyz.doikki.videoplayer.exo

import java.io.File

open class CacheConfig private constructor(b: Builder) {

    @JvmField
    val useBuiltInCache: Boolean = b.useBuiltInCache

    @JvmField
    val cacheDir: File? = b.cacheDir

    @JvmField
    val cacheMaxBytes: Long = b.cacheMaxBytes

    @JvmField
    val cacheKeyResolver: CacheKeyResolver? = b.cacheKeyResolver

    open class Builder {
        internal var useBuiltInCache = false
        internal var cacheDir: File? = null
        internal var cacheMaxBytes = DEFAULT_CACHE_MAX_BYTES
        internal var cacheKeyResolver: CacheKeyResolver? = null

        open fun setUseBuiltInCache(use: Boolean): Builder {
            this.useBuiltInCache = use
            return this
        }

        open fun setCacheDir(dir: File?): Builder {
            this.cacheDir = dir
            return this
        }

        open fun setCacheMaxBytes(bytes: Long): Builder {
            this.cacheMaxBytes = bytes
            return this
        }

        open fun setCacheKeyResolver(resolver: CacheKeyResolver?): Builder {
            this.cacheKeyResolver = resolver
            return this
        }

        open fun build(): CacheConfig {
            return CacheConfig(this)
        }
    }

    companion object {
        const val DEFAULT_CACHE_MAX_BYTES = 512L * 1024 * 1024

        @JvmStatic
        fun builder(): Builder {
            return Builder()
        }
    }
}
