package xyz.doikki.videoplayer.player

import xyz.doikki.videoplayer.render.RenderViewFactory
import xyz.doikki.videoplayer.render.TextureRenderViewFactory
import xyz.doikki.videoplayer.util.PlayerLogger

/**
 * 播放器全局配置
 */
open class VideoViewConfig private constructor(builder: Builder) {

    companion object {
        @JvmStatic
        fun newBuilder(): Builder {
            return Builder()
        }
    }

    @JvmField
    val mPlayOnMobileNetwork: Boolean = builder.mPlayOnMobileNetwork

    @JvmField
    val mEnableOrientation: Boolean = builder.mEnableOrientation

    @JvmField
    val mEnableAudioFocus: Boolean = builder.mEnableAudioFocus

    @JvmField
    val mIsEnableLog: Boolean = builder.mIsEnableLog

    @JvmField
    val mLogger: PlayerLogger? = builder.mLogger

    @JvmField
    val mProgressManager: ProgressManager? = builder.mProgressManager

    //没有设置时沿用 PlayerConfig 里的内核，默认为AndroidMediaPlayer
    @JvmField
    val mPlayerFactory: PlayerFactory<*> = builder.mPlayerFactory ?: PlayerConfig.playerFactory

    @JvmField
    val mScreenScaleType: Int = builder.mScreenScaleType

    //默认使用TextureView渲染视频
    @JvmField
    val mRenderViewFactory: RenderViewFactory = builder.mRenderViewFactory ?: TextureRenderViewFactory.create()

    @JvmField
    val mAdaptCutout: Boolean = builder.mAdaptCutout


    class Builder {

        internal var mIsEnableLog = false
        internal var mLogger: PlayerLogger? = null
        internal var mPlayOnMobileNetwork = true
        internal var mEnableOrientation = false
        internal var mEnableAudioFocus = true
        internal var mProgressManager: ProgressManager? = null
        internal var mPlayerFactory: PlayerFactory<*>? = null
        internal var mScreenScaleType = 0
        internal var mRenderViewFactory: RenderViewFactory? = null
        internal var mAdaptCutout = true

        /**
         * 是否监听设备方向来切换全屏/半屏， 默认不开启
         */
        fun setEnableOrientation(enableOrientation: Boolean): Builder {
            mEnableOrientation = enableOrientation
            return this
        }

        /**
         * 在移动环境下调用start()后是否继续播放，默认继续播放
         */
        fun setPlayOnMobileNetwork(playOnMobileNetwork: Boolean): Builder {
            mPlayOnMobileNetwork = playOnMobileNetwork
            return this
        }

        /**
         * 是否开启AudioFocus监听， 默认开启
         */
        fun setEnableAudioFocus(enableAudioFocus: Boolean): Builder {
            mEnableAudioFocus = enableAudioFocus
            return this
        }

        /**
         * 设置进度管理器，用于保存播放进度
         */
        fun setProgressManager(progressManager: ProgressManager?): Builder {
            mProgressManager = progressManager
            return this
        }

        /**
         * 是否打印日志
         */
        fun setLogEnabled(enableLog: Boolean): Builder {
            mIsEnableLog = enableLog
            return this
        }

        /**
         * 自定义日志输出，不设置则输出到logcat，需要同时打开 [setLogEnabled]
         */
        fun setLogger(logger: PlayerLogger?): Builder {
            mLogger = logger
            return this
        }

        /**
         * 自定义播放核心
         */
        fun setPlayerFactory(playerFactory: PlayerFactory<*>?): Builder {
            mPlayerFactory = playerFactory
            return this
        }

        /**
         * 设置视频比例
         */
        fun setScreenScaleType(screenScaleType: Int): Builder {
            mScreenScaleType = screenScaleType
            return this
        }

        /**
         * 自定义RenderView
         */
        fun setRenderViewFactory(renderViewFactory: RenderViewFactory?): Builder {
            mRenderViewFactory = renderViewFactory
            return this
        }

        /**
         * 是否适配刘海屏，默认适配
         */
        fun setAdaptCutout(adaptCutout: Boolean): Builder {
            mAdaptCutout = adaptCutout
            return this
        }

        fun build(): VideoViewConfig {
            return VideoViewConfig(this)
        }
    }
}
