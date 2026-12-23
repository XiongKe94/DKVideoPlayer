package xyz.doikki.videoplayer.player

import android.content.Context

/**
 * 此接口使用方法：
 * 1.继承[AbstractPlayer]扩展自己的播放器。
 * 2.继承此接口并实现[createPlayer]，返回步骤1中的播放器。
 * 可参照[AndroidMediaPlayer]和[AndroidMediaPlayerFactory]的实现。
 */
abstract class PlayerFactory<P : AbstractPlayer> {

    abstract fun createPlayer(context: Context): P

    /**
     * 创建与这个内核配套的预缓存器，见 [VideoPreloader]。
     * 默认返回 null，表示这个内核不支持预缓存；支持的内核（例如 Media3）会重写这个方法。
     */
    open fun createPreloader(context: Context): VideoPreloader? = null
}
