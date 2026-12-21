package xyz.doikki.videoplayer.ijk

import android.content.Context
import android.content.res.AssetFileDescriptor
import android.net.Uri
import tv.danmaku.ijk.media.player.misc.IMediaDataSource
import java.io.FileNotFoundException

/**
 * 播放 raw / assets 资源：一次性把数据读入内存，由 ijk 通过 [readAt] 回调读取
 */
open class RawDataSourceProvider(private var mDescriptor: AssetFileDescriptor?) : IMediaDataSource {

    companion object {
        @JvmStatic
        fun create(context: Context, uri: Uri): RawDataSourceProvider? {
            return try {
                val fileDescriptor = context.contentResolver.openAssetFileDescriptor(uri, "r")
                fileDescriptor?.let { RawDataSourceProvider(it) }
            } catch (e: FileNotFoundException) {
                e.printStackTrace()
                null
            }
        }
    }

    private var mMediaBytes: ByteArray? = null

    override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int {
        val bytes = mMediaBytes ?: return -1
        if (position + 1 >= bytes.size) {
            return -1
        }
        var length: Int
        if (position + size < bytes.size) {
            length = size
        } else {
            length = (bytes.size - position).toInt()
            if (length > buffer.size) length = buffer.size
            length--
        }
        System.arraycopy(bytes, position.toInt(), buffer, offset, length)
        return length
    }

    override fun getSize(): Long {
        val descriptor = mDescriptor ?: return 0
        val length = descriptor.length
        if (mMediaBytes == null) {
            mMediaBytes = descriptor.createInputStream().use { it.readBytes() }
        }
        return length
    }

    override fun close() {
        mDescriptor?.close()
        mDescriptor = null
        mMediaBytes = null
    }
}
