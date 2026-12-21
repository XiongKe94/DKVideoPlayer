@file:Suppress("DEPRECATION")

package xyz.doikki.videoplayer.exo

import android.content.Context
import android.net.Uri
import android.text.TextUtils
import com.google.android.exoplayer2.C
import com.google.android.exoplayer2.MediaItem
import com.google.android.exoplayer2.database.StandaloneDatabaseProvider
import com.google.android.exoplayer2.ext.rtmp.RtmpDataSource
import com.google.android.exoplayer2.source.MediaSource
import com.google.android.exoplayer2.source.ProgressiveMediaSource
import com.google.android.exoplayer2.source.dash.DashMediaSource
import com.google.android.exoplayer2.source.hls.HlsMediaSource
import com.google.android.exoplayer2.source.rtsp.RtspMediaSource
import com.google.android.exoplayer2.upstream.DataSource
import com.google.android.exoplayer2.upstream.DefaultDataSource
import com.google.android.exoplayer2.upstream.DefaultHttpDataSource
import com.google.android.exoplayer2.upstream.HttpDataSource
import com.google.android.exoplayer2.upstream.cache.Cache
import com.google.android.exoplayer2.upstream.cache.CacheDataSource
import com.google.android.exoplayer2.upstream.cache.LeastRecentlyUsedCacheEvictor
import com.google.android.exoplayer2.upstream.cache.SimpleCache
import com.google.android.exoplayer2.util.Util
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap


class ExoMediaSourceHelper private constructor(context: Context) {

    private val mAppContext: Context = context.applicationContext
    private val mUserAgent: String = Util.getUserAgent(mAppContext, mAppContext.applicationInfo.name)
    private var mHttpDataSourceFactory: HttpDataSource.Factory? = null
    private val mCaches: MutableMap<String, Cache> = ConcurrentHashMap()

    fun getMediaSource(uri: String): MediaSource {
        return getMediaSource(uri, null, false, null)
    }

    fun getMediaSource(uri: String, headers: Map<String, String>?, isCache: Boolean, cacheConfig: CacheConfig?): MediaSource {
        val contentUri = Uri.parse(uri)
        if ("rtmp" == contentUri.scheme) {
            return ProgressiveMediaSource.Factory(RtmpDataSource.Factory())
                .createMediaSource(MediaItem.fromUri(contentUri))
        } else if ("rtsp" == contentUri.scheme) {
            return RtspMediaSource.Factory().createMediaSource(MediaItem.fromUri(contentUri))
        }
        val contentType = inferContentType(uri)
        val factory: DataSource.Factory = if (isCache) {
            getCacheDataSourceFactory(cacheConfig)
        } else {
            getDataSourceFactory()
        }
        if (mHttpDataSourceFactory != null) {
            setHeaders(headers)
        }
        return when (contentType) {
            C.CONTENT_TYPE_DASH -> DashMediaSource.Factory(factory).createMediaSource(MediaItem.fromUri(contentUri))
            C.CONTENT_TYPE_HLS -> HlsMediaSource.Factory(factory).createMediaSource(MediaItem.fromUri(contentUri))
            else -> ProgressiveMediaSource.Factory(factory).createMediaSource(MediaItem.fromUri(contentUri))
        }
    }

    private fun inferContentType(fileName: String): Int {
        val lower = fileName.lowercase(Locale.getDefault())
        return if (lower.contains(".mpd")) {
            C.CONTENT_TYPE_DASH
        } else if (lower.contains(".m3u8")) {
            C.CONTENT_TYPE_HLS
        } else {
            C.CONTENT_TYPE_OTHER
        }
    }

    private fun getCacheDataSourceFactory(cacheConfig: CacheConfig?): DataSource.Factory {
        val cache = getOrCreateCache(cacheConfig)
        val factory = CacheDataSource.Factory()
            .setCache(cache)
            .setUpstreamDataSourceFactory(getDataSourceFactory())
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        val resolver = cacheConfig?.cacheKeyResolver
        if (resolver != null) {
            factory.setCacheKeyFactory { dataSpec -> resolver.resolveKey(dataSpec.uri.toString()) }
        }
        return factory
    }

    private fun getOrCreateCache(cacheConfig: CacheConfig?): Cache {
        val dir = cacheConfig?.cacheDir ?: File(mAppContext.externalCacheDir, "exo-video-cache")
        val maxBytes = cacheConfig?.cacheMaxBytes ?: (512L * 1024 * 1024)
        val key = dir.absolutePath + "_" + maxBytes
        var cache = mCaches[key]
        if (cache == null) {
            cache = SimpleCache(
                dir,
                LeastRecentlyUsedCacheEvictor(maxBytes),
                StandaloneDatabaseProvider(mAppContext)
            )
            mCaches[key] = cache
        }
        return cache
    }

    /**
     * Returns a new DataSource factory.
     *
     * @return A new DataSource factory.
     */
    private fun getDataSourceFactory(): DataSource.Factory {
        return DefaultDataSource.Factory(mAppContext, getHttpDataSourceFactory())
    }

    /**
     * Returns a new HttpDataSource factory.
     *
     * @return A new HttpDataSource factory.
     */
    private fun getHttpDataSourceFactory(): DataSource.Factory {
        return mHttpDataSourceFactory ?: DefaultHttpDataSource.Factory()
            .setUserAgent(mUserAgent)
            .setAllowCrossProtocolRedirects(true)
            .also { mHttpDataSourceFactory = it }
    }

    private fun setHeaders(headers: Map<String, String>?) {
        val httpFactory = mHttpDataSourceFactory ?: return
        if (headers != null && headers.isNotEmpty()) {
            // 复制一份，避免修改调用方传入的 Map（Kotlin 中 Map 可能是不可变的）
            val requestHeaders = HashMap(headers)
            //如果发现用户通过header传递了UA，则强行将HttpDataSourceFactory里面的userAgent字段替换成用户的
            if (requestHeaders.containsKey("User-Agent")) {
                val value = requestHeaders.remove("User-Agent")
                if (!TextUtils.isEmpty(value)) {
                    try {
                        val userAgentField = httpFactory.javaClass.getDeclaredField("userAgent")
                        userAgentField.isAccessible = true
                        userAgentField.set(httpFactory, value)
                    } catch (e: Exception) {
                        //ignore
                    }
                }
            }
            httpFactory.setDefaultRequestProperties(requestHeaders)
        }
    }

    companion object {
        @Volatile
        private var sInstance: ExoMediaSourceHelper? = null

        @JvmStatic
        fun getInstance(context: Context): ExoMediaSourceHelper {
            return sInstance ?: synchronized(ExoMediaSourceHelper::class.java) {
                sInstance ?: ExoMediaSourceHelper(context).also { sInstance = it }
            }
        }
    }

}
