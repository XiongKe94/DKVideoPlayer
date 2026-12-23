package xyz.doikki.videoplayer.player

import xyz.doikki.videoplayer.util.PlayerLogger

/**
 * 内核层的全局默认配置，不涉及任何 View。在 Application 里改，之后创建的播放器生效。
 *
 * 只用 Compose 封装（dkplayer-compose）的项目直接改这里；
 * 用了 View 封装（dkplayer-java）的项目照旧调用 `VideoViewManager.setConfig()`，它会把对应的几项同步过来，
 * 所以两套封装并存时只需要配置一次。
 */
object PlayerConfig {

    /** 默认播放内核，不设置则用系统 MediaPlayer */
    @JvmStatic
    var playerFactory: PlayerFactory<*> = AndroidMediaPlayerFactory.create()

    /** 进度管理器，用于保存和恢复播放进度，默认不保存 */
    @JvmStatic
    var progressManager: ProgressManager? = null

    /** 是否监听音频焦点，默认开启 */
    @JvmStatic
    var isAudioFocusEnabled: Boolean = true

    /** 是否打印调试日志（包括内核自己的日志），默认关闭 */
    @JvmStatic
    var isLogEnabled: Boolean = false

    /**
     * 日志输出到哪里，默认（null）输出到 logcat。实现 [PlayerLogger] 可以接到自己的日志工具，
     * 仍然受 [isLogEnabled] 控制。ijk 内核自己打的日志不走这里
     */
    @JvmStatic
    var logger: PlayerLogger? = null
}
