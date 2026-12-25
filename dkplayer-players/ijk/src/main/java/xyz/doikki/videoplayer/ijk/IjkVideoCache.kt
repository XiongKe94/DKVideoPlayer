package xyz.doikki.videoplayer.ijk

import java.io.File
import java.io.RandomAccessFile
import java.security.MessageDigest

/**
 * ijk 的磁盘缓存：每个地址一个文件，读过的区间都会存下来（包括跳到末尾读的索引），播放和预缓存共用。
 * 同一个目录全进程只有一个实例，用 [get] 取。
 */
class IjkVideoCache private constructor(private val dir: File, private val maxBytes: Long) {

    companion object {
        private const val DATA_SUFFIX = ".data"
        private const val META_SUFFIX = ".meta"
        private const val META_SAVE_INTERVAL_BYTES = 512L * 1024

        private val caches = HashMap<String, IjkVideoCache>()

        @JvmStatic
        fun get(config: IjkCacheConfig): IjkVideoCache = synchronized(caches) {
            caches.getOrPut(config.cacheDir.absolutePath) {
                IjkVideoCache(dir = config.cacheDir, maxBytes = config.maxBytes)
            }
        }

        private fun keyOf(url: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(url.toByteArray())
            return digest.take(16).joinToString("") { "%02x".format(it) }
        }
    }

    private val entries = HashMap<String, Entry>()

    /** 清空缓存，返回释放的字节数；正在播放或预缓存的文件会跳过。有磁盘 IO，不要在主线程调用 */
    fun clear(): Long = synchronized(entries) {
        var freed = 0L
        dir.listFiles()?.forEach { file ->
            if (isInUse(file)) return@forEach
            val size = file.length()
            if (file.delete()) freed += size
        }
        freed
    }

    internal fun acquire(url: String): Entry = synchronized(entries) {
        val key = keyOf(url)
        val entry = entries.getOrPut(key) { Entry(key) }
        entry.refCount++
        entry
    }

    internal fun release(entry: Entry) {
        synchronized(entries) {
            if (--entry.refCount > 0) return
            entries.remove(entry.key)
            entry.closeFile()
        }
        trim()
    }

    /** 超过上限时从最久没用的删起 */
    private fun trim() = synchronized(entries) {
        val files = dir.listFiles { file -> file.name.endsWith(DATA_SUFFIX) } ?: return@synchronized
        var total = files.sumOf { it.length() }
        if (total <= maxBytes) return@synchronized
        for (file in files.sortedBy { it.lastModified() }) {
            if (total <= maxBytes) break
            if (isInUse(file)) continue
            val size = file.length()
            if (file.delete()) {
                total -= size
                File(dir, file.name.removeSuffix(DATA_SUFFIX) + META_SUFFIX).delete()
            }
        }
    }

    private fun isInUse(file: File): Boolean = entries.containsKey(file.name.substringBeforeLast('.'))

    internal inner class Entry(val key: String) {
        var refCount = 0

        private val dataFile = File(dir, key + DATA_SUFFIX)
        private val metaFile = File(dir, key + META_SUFFIX)
        private var file: RandomAccessFile? = null

        /** 已缓存的区间 [start, end)，按 start 排序、互不相连。数据按原始位置写在文件里，中间没缓存的地方是空洞 */
        private val ranges = ArrayList<LongArray>()
        private var unsavedBytes = 0L

        /** 文件总长度，还不知道时是 -1 */
        @Volatile
        var totalLength = -1L
            private set

        /** 已缓存的总字节数 */
        @Volatile
        var cachedBytes = 0L
            private set

        init {
            loadMeta()
        }

        /** 从头开始连续缓存到了哪里 */
        @get:Synchronized
        val prefixLength: Long
            get() = ranges.firstOrNull()?.takeIf { it[0] == 0L }?.get(1) ?: 0L

        /** [position] 没缓存时返回 0 */
        @Synchronized
        fun read(position: Long, buffer: ByteArray, offset: Int, size: Int): Int {
            val range = ranges.firstOrNull { position >= it[0] && position < it[1] } ?: return 0
            val raf = openFile()
            raf.seek(position)
            return raf.read(buffer, offset, minOf(size.toLong(), range[1] - position).toInt())
        }

        /** 总长度未知（直播流）时不缓存 */
        @Synchronized
        fun write(position: Long, buffer: ByteArray, offset: Int, size: Int) {
            if (totalLength <= 0 || size <= 0) return
            val raf = openFile()
            raf.seek(position)
            raf.write(buffer, offset, size)
            val countBefore = ranges.size
            addRange(start = position, end = position + size)
            unsavedBytes += size
            // 进程被杀时最多丢掉最近这一小段的记录，数据本身不会错
            if (ranges.size != countBefore || unsavedBytes >= META_SAVE_INTERVAL_BYTES) saveMeta()
        }

        @Synchronized
        fun updateTotalLength(length: Long) {
            if (length <= 0 || length == totalLength) return
            // 服务器上的文件换了，旧缓存作废
            if (totalLength > 0) {
                openFile().setLength(0)
                ranges.clear()
                cachedBytes = 0
            }
            totalLength = length
            saveMeta()
        }

        @Synchronized
        fun closeFile() {
            if (unsavedBytes > 0) saveMeta()
            file?.close()
            file = null
        }

        private fun addRange(start: Long, end: Long) {
            var mergedStart = start
            var mergedEnd = end
            val iterator = ranges.iterator()
            while (iterator.hasNext()) {
                val range = iterator.next()
                if (range[1] < mergedStart || range[0] > mergedEnd) continue
                mergedStart = minOf(mergedStart, range[0])
                mergedEnd = maxOf(mergedEnd, range[1])
                iterator.remove()
            }
            val index = ranges.indexOfFirst { it[0] > mergedStart }
            ranges.add(if (index < 0) ranges.size else index, longArrayOf(mergedStart, mergedEnd))
            cachedBytes = ranges.sumOf { it[1] - it[0] }
        }

        /** 第一行是总长度，后面每行一个区间：start,end */
        private fun loadMeta() {
            if (!metaFile.exists() || !dataFile.exists()) return
            val lines = metaFile.readLines()
            totalLength = lines.firstOrNull()?.trim()?.toLongOrNull() ?: return
            val fileLength = dataFile.length()
            for (line in lines.drop(1)) {
                val parts = line.split(',')
                val start = parts.getOrNull(0)?.toLongOrNull() ?: continue
                val end = minOf(parts.getOrNull(1)?.toLongOrNull() ?: continue, fileLength)
                if (start in 0 until end) addRange(start = start, end = end)
            }
        }

        private fun saveMeta() {
            dir.mkdirs()
            val text = buildString {
                append(totalLength).append('\n')
                ranges.forEach { append(it[0]).append(',').append(it[1]).append('\n') }
            }
            metaFile.writeText(text)
            unsavedBytes = 0
        }

        private fun openFile(): RandomAccessFile {
            file?.let { return it }
            dir.mkdirs()
            // 顺便刷新修改时间，淘汰时按它排序
            dataFile.setLastModified(System.currentTimeMillis())
            return RandomAccessFile(dataFile, "rw").also { file = it }
        }
    }
}
