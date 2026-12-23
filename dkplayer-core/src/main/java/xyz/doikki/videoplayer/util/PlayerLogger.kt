package xyz.doikki.videoplayer.util

/**
 * 日志输出接口。想把播放器的日志接到自己的日志工具（Timber、xlog、写文件等）时实现它，
 * 在 Application 里赋给 [xyz.doikki.videoplayer.player.PlayerConfig.logger]：
 *
 * ```
 * PlayerConfig.isLogEnabled = true
 * PlayerConfig.logger = PlayerLogger { priority, tag, message, throwable ->
 *     Timber.tag(tag).log(priority, throwable, message)
 * }
 * ```
 *
 * 只有 `PlayerConfig.isLogEnabled` 打开时才会被调用；可能在任意线程调用。
 */
fun interface PlayerLogger {

    /**
     * @param priority [android.util.Log.DEBUG]、[android.util.Log.INFO]、[android.util.Log.WARN]、[android.util.Log.ERROR] 之一
     * @param tag 固定为 `DKPlayer`
     */
    fun log(priority: Int, tag: String, message: String, throwable: Throwable?)
}
