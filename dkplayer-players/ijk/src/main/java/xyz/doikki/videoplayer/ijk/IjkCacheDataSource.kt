package xyz.doikki.videoplayer.ijk

import tv.danmaku.ijk.media.player.misc.IMediaDataSource
import xyz.doikki.videoplayer.util.toTryUri
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * 带磁盘缓存的网络数据源：已缓存的部分读文件，其余用 Range 请求从网络读，读到的都写进缓存。
 *
 * @param endExclusive 网络请求只读到这个位置，预缓存用；播放时不限制
 */
internal class IjkCacheDataSource(
    private val cache: IjkVideoCache,
    private val url: String,
    private val headers: Map<String, String>?,
    private val endExclusive: Long = Long.MAX_VALUE
) : IMediaDataSource {

    companion object {
        private const val CONNECT_TIMEOUT_MS = 10_000
        private const val READ_TIMEOUT_MS = 15_000
        private const val HTTP_RANGE_NOT_SATISFIABLE = 416

        /** 只有 http / https 的单个文件能缓存，HLS / DASH 的分片由 native 自己请求 */
        fun isCacheable(url: String): Boolean {
            val scheme = url.toTryUri()?.scheme?.lowercase()
            if (scheme != "http" && scheme != "https") return false
            val lower = url.lowercase()
            return !lower.contains(".m3u8") && !lower.contains(".mpd")
        }
    }

    @Volatile
    private var entry: IjkVideoCache.Entry? = null

    /** 已经缓存了百分之多少，总长度未知时是 0 */
    val cachedPercent: Int
        get() {
            val current = entry ?: return 0
            val total = current.totalLength
            return if (total > 0) (current.cachedBytes * 100 / total).toInt() else 0
        }

    @Volatile
    private var closed = false

    @Volatile
    private var connection: HttpURLConnection? = null
    private var stream: InputStream? = null
    private var streamPosition = -1L

    @Synchronized
    override fun getSize(): Long {
        val entry = requireEntry()
        // 总长度要从响应头里拿；从已缓存的开头部分后面开始请求，接下来的读取正好能用上这条连接
        if (entry.totalLength < 0) openStream(entry = entry, position = entry.prefixLength)
        return entry.totalLength
    }

    @Synchronized
    override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int {
        if (size == 0) return 0
        val entry = requireEntry()
        if (entry.totalLength in 0..position) return -1
        val cached = entry.read(position = position, buffer = buffer, offset = offset, size = size)
        if (cached > 0) return cached
        if (position >= endExclusive) return -1
        return try {
            readNetwork(entry = entry, position = position, buffer = buffer, offset = offset, size = size)
        } catch (e: IOException) {
            closeStream()
            if (closed) throw e
            // 连接中途断开时重连一次
            readNetwork(entry = entry, position = position, buffer = buffer, offset = offset, size = size)
        }
    }

    override fun close() {
        abort()
        synchronized(this) {
            closeStream()
            entry?.let { cache.release(it) }
            entry = null
        }
    }

    /** 打断正在阻塞的网络读取，不等锁。会碰 socket，不要在主线程调用 */
    fun abort() {
        closed = true
        connection?.disconnect()
    }

    private fun requireEntry(): IjkVideoCache.Entry {
        if (closed) throw IOException("data source closed")
        return entry ?: cache.acquire(url).also { entry = it }
    }

    private fun readNetwork(entry: IjkVideoCache.Entry, position: Long, buffer: ByteArray, offset: Int, size: Int): Int {
        if (stream == null || streamPosition != position) {
            closeStream()
            openStream(entry = entry, position = position)
        }
        val input = stream ?: return -1
        val read = input.read(buffer, offset, size)
        if (read <= 0) {
            closeStream()
            return -1
        }
        entry.write(position = position, buffer = buffer, offset = offset, size = read)
        streamPosition += read
        return read
    }

    private fun openStream(entry: IjkVideoCache.Entry, position: Long) {
        val conn = URL(url).openConnection() as HttpURLConnection
        connection = conn
        conn.connectTimeout = CONNECT_TIMEOUT_MS
        conn.readTimeout = READ_TIMEOUT_MS
        headers?.forEach { (name, value) -> conn.setRequestProperty(name, value) }
        // 压缩后的长度和位置对不上
        conn.setRequestProperty("Accept-Encoding", "identity")
        val end = if (endExclusive == Long.MAX_VALUE) "" else (endExclusive - 1).toString()
        if (position > 0 || end.isNotEmpty()) conn.setRequestProperty("Range", "bytes=$position-$end")

        when (val code = conn.responseCode) {
            HttpURLConnection.HTTP_PARTIAL -> {
                totalFromContentRange(conn)?.let { entry.updateTotalLength(it) }
                stream = conn.inputStream
            }
            HttpURLConnection.HTTP_OK -> {
                // contentLengthLong 要 API 24
                conn.getHeaderField("Content-Length")?.trim()?.toLongOrNull()?.let { entry.updateTotalLength(it) }
                // 服务器不支持 Range，只能从头读到要的位置
                stream = conn.inputStream.also { skipFully(input = it, count = position) }
            }
            HTTP_RANGE_NOT_SATISFIABLE -> {
                totalFromContentRange(conn)?.let { entry.updateTotalLength(it) }
                closeStream()
                return
            }
            else -> {
                closeStream()
                throw IOException("HTTP $code: $url")
            }
        }
        streamPosition = position
        if (closed) {
            closeStream()
            throw IOException("data source closed")
        }
    }

    /** Content-Range: bytes 0-1023/4096 */
    private fun totalFromContentRange(conn: HttpURLConnection): Long? =
        conn.getHeaderField("Content-Range")?.substringAfterLast('/')?.trim()?.toLongOrNull()

    private fun skipFully(input: InputStream, count: Long) {
        val buffer = ByteArray(16 * 1024)
        var remaining = count
        while (remaining > 0) {
            val read = input.read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
            if (read < 0) throw IOException("unexpected end of stream")
            remaining -= read
        }
    }

    private fun closeStream() {
        try {
            stream?.close()
        } catch (_: IOException) {
        }
        stream = null
        streamPosition = -1
        connection?.disconnect()
        connection = null
    }
}
