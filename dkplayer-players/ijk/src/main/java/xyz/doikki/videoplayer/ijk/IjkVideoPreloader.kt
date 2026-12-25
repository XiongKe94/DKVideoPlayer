package xyz.doikki.videoplayer.ijk

import xyz.doikki.videoplayer.player.VideoPreloader
import xyz.doikki.videoplayer.util.L
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

/**
 * ijk 的预缓存：把视频开头的 [preloadBytes] 字节下载进 [IjkVideoCache]，播放时 [IjkPlayer] 先读这部分。
 *
 * @param preloadBytes 每个视频预缓存的字节数，默认 1MB
 */
class IjkVideoPreloader @JvmOverloads constructor(
    cacheConfig: IjkCacheConfig,
    private val preloadBytes: Long = DEFAULT_PRELOAD_BYTES
) : VideoPreloader {

    companion object {
        const val DEFAULT_PRELOAD_BYTES = 1024L * 1024

        private const val MAX_PARALLEL_TASKS = 2
        private const val IDLE_TIMEOUT_SECONDS = 30L
        private const val BUFFER_SIZE = 64 * 1024
    }

    private val cache = IjkVideoCache.get(cacheConfig)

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
        if (executor.isShutdown || !IjkCacheDataSource.isCacheable(url)) return
        val task = Task(url = url, headers = headers)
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

    private inner class Task(
        private val url: String,
        private val headers: Map<String, String>?
    ) : Runnable {

        @Volatile
        private var cancelled = false

        @Volatile
        private var source: IjkCacheDataSource? = null

        override fun run() {
            if (cancelled) return
            val dataSource = IjkCacheDataSource(cache = cache, url = url, headers = headers, endExclusive = preloadBytes)
            source = dataSource
            try {
                L.d("ijk preload start: $url")
                val buffer = ByteArray(BUFFER_SIZE)
                var position = 0L
                while (position < preloadBytes && !cancelled) {
                    val size = minOf(buffer.size.toLong(), preloadBytes - position).toInt()
                    val read = dataSource.readAt(position = position, buffer = buffer, offset = 0, size = size)
                    if (read <= 0) break
                    position += read
                }
                L.d("ijk preload ${if (cancelled) "cancelled" else "done"}: $url ($position bytes)")
            } catch (e: Exception) {
                // 取消、网络错误都会走到这里，已经写入的部分仍然有效
                L.d("ijk preload stopped: $url (${e.javaClass.simpleName})")
            } finally {
                dataSource.close()
                tasks.remove(url, this)
            }
        }

        fun cancel() {
            cancelled = true
            val running = source ?: return
            // 断开连接会碰 socket，主线程上不允许
            Thread { running.abort() }.start()
        }
    }
}
