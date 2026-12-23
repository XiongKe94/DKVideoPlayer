package xyz.doikki.videoplayer.util

import android.util.Log
import xyz.doikki.videoplayer.player.PlayerConfig

/**
 * 日志类。是否输出由 [PlayerConfig.isLogEnabled] 决定，输出到哪里由 [PlayerConfig.logger] 决定（默认 logcat）。
 * Created by Doikki on 2017/6/5.
 */
object L {

    private const val TAG = "DKPlayer"

    // 每次都读 PlayerConfig，配置晚于第一次打日志才设置也能生效；setDebug 可以单独覆盖
    private var debugOverride: Boolean? = null

    private val isDebug: Boolean
        get() = debugOverride ?: PlayerConfig.isLogEnabled

    @JvmStatic
    fun d(msg: String?) {
        log(Log.DEBUG, msg, null)
    }

    @JvmStatic
    @JvmOverloads
    fun e(msg: String?, throwable: Throwable? = null) {
        log(Log.ERROR, msg, throwable)
    }

    @JvmStatic
    fun i(msg: String?) {
        log(Log.INFO, msg, null)
    }

    @JvmStatic
    @JvmOverloads
    fun w(msg: String?, throwable: Throwable? = null) {
        log(Log.WARN, msg, throwable)
    }

    @JvmStatic
    fun setDebug(isDebug: Boolean) {
        debugOverride = isDebug
    }

    private fun log(priority: Int, msg: String?, throwable: Throwable?) {
        if (!isDebug) return
        val message = msg ?: "null"
        val logger = PlayerConfig.logger
        if (logger != null) {
            logger.log(priority, TAG, message, throwable)
            return
        }
        when (priority) {
            Log.ERROR -> Log.e(TAG, message, throwable)
            Log.WARN -> Log.w(TAG, message, throwable)
            Log.INFO -> Log.i(TAG, message, throwable)
            else -> Log.d(TAG, message, throwable)
        }
    }
}
