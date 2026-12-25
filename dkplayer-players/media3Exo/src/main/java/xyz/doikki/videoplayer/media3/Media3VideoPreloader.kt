package xyz.doikki.videoplayer.media3

import android.content.Context
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.CacheWriter
import xyz.doikki.videoplayer.player.VideoPreloader
import xyz.doikki.videoplayer.util.L
import xyz.doikki.videoplayer.util.toTryUri
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

/**
 * 基于 Media3 自带缓存的预缓存：用 [CacheWriter] 把视频开头的 [preloadBytes] 字节写进播放用的同一个缓存，
 * 播放时 CacheDataSource 会先读缓存，读完再接着从网络加载。
 *
 * 只处理 http / https 的普通文件（mp4 等）。HLS / DASH 是分片的，预缓存播放列表本身没有意义，这里直接忽略。
 *
 * @param preloadBytes 每个视频预缓存的字节数，默认 1MB
 */
@UnstableApi
class Media3VideoPreloader @JvmOverloads constructor(
    context: Context,
    private val cacheConfig: CacheConfig,
    private val preloadBytes: Long = DEFAULT_PRELOAD_BYTES
) : VideoPreloader {

    companion object {
        const val DEFAULT_PRELOAD_BYTES = 1024L * 1024

        private const val MAX_PARALLEL_TASKS = 2
        private const val IDLE_TIMEOUT_SECONDS = 30L
    }

    private val helper = Media3ExoSourceHelper.getInstance(context)
    // 空闲线程超时退出，忘了 release 也不会泄漏
    private val executor = ThreadPoolExecutor(
        MAX_PARALLEL_TASKS,
        MAX_PARALLEL_TASKS,
        IDLE_TIMEOUT_SECONDS,
        TimeUnit.SECONDS,
        LinkedBlockingQueue()
    ).apply { allowCoreThreadTimeOut(true) }
    private val tasks = ConcurrentHashMap<String, Task>()

    override fun preload(url: String, headers: Map<String, String>?) {
        if (executor.isShutdown || !isSupported(url)) return
        val task = Task(url, headers)
        if (tasks.putIfAbsent(url, task) != null) return
        executor.execute(task)
    }

    override fun cancel(url: String) {
        tasks.remove(url)?.cancel()
    }

    override fun cancelAll() {
        val running = tasks.values.toList()
        tasks.clear()
        running.forEach { it.cancel() }
    }

    override fun release() {
        cancelAll()
        executor.shutdownNow()
    }

    private fun isSupported(url: String): Boolean {
        val scheme = url.toTryUri()?.scheme?.lowercase()
        if (scheme != "http" && scheme != "https") return false
        val lower = url.lowercase()
        return !lower.contains(".m3u8") && !lower.contains(".mpd")
    }

    private inner class Task(
        private val url: String,
        private val headers: Map<String, String>?
    ) : Runnable {

        @Volatile
        private var cancelled = false

        @Volatile
        private var writer: CacheWriter? = null

        override fun run() {
            try {
                if (cancelled) return
                val dataSpec = DataSpec.Builder()
                    .setUri(url)
                    .setPosition(0)
                    .setLength(preloadBytes)
                    .build()
                val cacheWriter = CacheWriter(
                    helper.createCacheDataSource(headers, cacheConfig),
                    dataSpec,
                    null
                ) { _, bytesCached, _ ->
                    if (bytesCached >= preloadBytes) L.d("preload done: $url ($bytesCached bytes)")
                }
                writer = cacheWriter
                if (cancelled) return
                L.d("preload start: $url")
                cacheWriter.cache()
            } catch (e: Exception) {
                // 取消、网络错误、文件比预缓存长度短都会走到这里，已经写入的部分仍然有效
                L.d("preload stopped: $url (${e.javaClass.simpleName})")
            } finally {
                tasks.remove(url, this)
            }
        }

        fun cancel() {
            cancelled = true
            writer?.cancel()
        }
    }
}
