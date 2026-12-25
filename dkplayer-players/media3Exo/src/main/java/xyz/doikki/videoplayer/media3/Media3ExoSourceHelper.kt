package xyz.doikki.videoplayer.media3

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.text.TextUtils
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheKeyFactory
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.rtmp.RtmpDataSource
import androidx.media3.exoplayer.dash.DashMediaSource
import androidx.media3.exoplayer.dash.DefaultDashChunkSource
import androidx.media3.exoplayer.hls.HlsDataSourceFactory
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.rtsp.RtspMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import xyz.doikki.videoplayer.util.toTryUri
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Media3 媒体源辅助类，根据 URI 创建对应的 MediaSource（DASH / HLS / RTSP / RTMP / 渐进式）。
 */
object Media3ExoSourceHelper {

    @Volatile
    private var instance: Media3ExoSourceHelperImpl? = null

    @JvmStatic
    fun getInstance(context: Context): Media3ExoSourceHelperImpl {
        return instance ?: synchronized(this) {
            instance ?: Media3ExoSourceHelperImpl(context.applicationContext).also { instance = it }
        }
    }
}

@SuppressLint("UnsafeOptInUsageError")
class Media3ExoSourceHelperImpl(private val appContext: Context) {
    private val userAgent: String = Util.getUserAgent(appContext, appContext.applicationInfo.name)
    private var httpDataSourceFactory: DefaultHttpDataSource.Factory? = null
    private val caches = ConcurrentHashMap<String, Cache>()

    @JvmOverloads
    fun getMediaSource(
        uri: String,
        headers: Map<String, String>? = null,
        isCache: Boolean = false,
        cacheConfig: CacheConfig? = null
    ): MediaSource {
        val contentUri = uri.toTryUri() ?: Uri.EMPTY
        when (contentUri.scheme) {
            "rtmp" -> {
                return ProgressiveMediaSource.Factory(RtmpDataSource.Factory())
                    .createMediaSource(MediaItem.fromUri(contentUri))
            }
            "rtsp" -> {
                return RtspMediaSource.Factory().createMediaSource(MediaItem.fromUri(contentUri))
            }
        }
        val contentType = inferContentType(uri)
        val factory: DataSource.Factory = if (isCache) {
            cacheDataSourceFactory(cacheConfig)
        } else {
            dataSourceFactory()
        }
        httpDataSourceFactory?.let { setHeaders(headers, it) }
        // 播放列表 / manifest 不能走缓存：直播时它是不断更新的，缓存下来之后播放器永远拿不到新分片，
        // 播完已缓冲的几秒就会卡住报错。分片照常走缓存
        val manifestFactory = dataSourceFactory()
        return when (contentType) {
            C.CONTENT_TYPE_DASH -> {
                DashMediaSource.Factory(DefaultDashChunkSource.Factory(factory), manifestFactory)
                    .createMediaSource(MediaItem.fromUri(contentUri))
            }
            C.CONTENT_TYPE_HLS -> {
                val hlsDataSourceFactory = HlsDataSourceFactory { dataType ->
                    if (dataType == C.DATA_TYPE_MANIFEST) manifestFactory.createDataSource() else factory.createDataSource()
                }
                HlsMediaSource.Factory(hlsDataSourceFactory).createMediaSource(MediaItem.fromUri(contentUri))
            }
            else -> {
                ProgressiveMediaSource.Factory(factory).createMediaSource(MediaItem.fromUri(contentUri))
            }
        }
    }

    private fun inferContentType(fileName: String): @C.ContentType Int {
        val lower = fileName.lowercase()
        return when {
            lower.contains(".mpd") -> C.CONTENT_TYPE_DASH
            lower.contains(".m3u8") -> C.CONTENT_TYPE_HLS
            else -> C.CONTENT_TYPE_OTHER
        }
    }

    /**
     * 创建一个读写播放缓存的数据源，给 [Media3VideoPreloader] 预缓存用。
     * 它和播放时用的是同一个缓存目录、同一套缓存 key，所以预缓存的数据播放时能直接命中。
     */
    fun createCacheDataSource(headers: Map<String, String>?, cacheConfig: CacheConfig?): CacheDataSource {
        val factory = cacheDataSourceFactory(cacheConfig)
        httpDataSourceFactory?.let { setHeaders(headers, it) }
        return factory.createDataSource()
    }

    /**
     * 清空 [cacheConfig] 对应目录里的播放缓存（包括预缓存的数据），返回释放的字节数。
     *
     * 有磁盘 IO，不要在主线程调用。正在播放的视频不受影响，只是之后的数据要重新从网络读。
     */
    @JvmOverloads
    fun clearCache(cacheConfig: CacheConfig? = null): Long {
        val cache = getOrCreateCache(cacheConfig)
        val before = cache.cacheSpace
        // 必须通过 Cache 的接口删，直接删目录里的文件会让还开着的 SimpleCache 索引和文件对不上
        cache.keys.toList().forEach { cache.removeResource(it) }
        return (before - cache.cacheSpace).coerceAtLeast(0L)
    }

    private fun cacheDataSourceFactory(cacheConfig: CacheConfig?): CacheDataSource.Factory {
        val cache = getOrCreateCache(cacheConfig)
        val factory = CacheDataSource.Factory()
            .setCache(cache)
            .setUpstreamDataSourceFactory(dataSourceFactory())
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        cacheConfig?.cacheKeyResolver?.let { resolver ->
            factory.setCacheKeyFactory { dataSpec -> resolver.resolveKey(dataSpec.uri.toString()) }
        }
        return factory
    }

    private fun getOrCreateCache(cacheConfig: CacheConfig?): Cache {
        val dir = cacheConfig?.cacheDir ?: File(appContext.externalCacheDir, "media3Exo-video-cache")
        val maxBytes = cacheConfig?.cacheMaxBytes ?: (512L * 1024 * 1024)
        val key = dir.absolutePath + "_" + maxBytes
        return caches.getOrPut(key) {
            SimpleCache(dir,
                LeastRecentlyUsedCacheEvictor(maxBytes),
                StandaloneDatabaseProvider(appContext)
            )
        }
    }

    private fun dataSourceFactory(): DataSource.Factory {
        return DefaultDataSource.Factory(appContext, httpDataSourceFactory())
    }

    private fun httpDataSourceFactory(): DefaultHttpDataSource.Factory {
        if (httpDataSourceFactory == null) {
            httpDataSourceFactory = DefaultHttpDataSource.Factory()
                .setUserAgent(userAgent)
                .setAllowCrossProtocolRedirects(true)
        }
        return httpDataSourceFactory!!
    }

    private fun setHeaders(headers: Map<String, String>?, factory: DefaultHttpDataSource.Factory) {
        if (headers.isNullOrEmpty()) return
        val mutableHeaders = ConcurrentHashMap(headers)
        mutableHeaders["User-Agent"]?.takeIf { TextUtils.isEmpty(it).not() }?.let { ua ->
            try {
                val field = factory.javaClass.getDeclaredField("userAgent")
                field.isAccessible = true
                field.set(factory, ua)
            } catch (_: Exception) { }
            mutableHeaders.remove("User-Agent")
        }
        factory.setDefaultRequestProperties(mutableHeaders)
    }

}
