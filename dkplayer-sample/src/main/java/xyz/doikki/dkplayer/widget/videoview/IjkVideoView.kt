package xyz.doikki.dkplayer.widget.videoview

import android.content.Context
import android.util.AttributeSet
import xyz.doikki.dkplayer.widget.player.CustomIjkMediaPlayer
import xyz.doikki.videoplayer.player.BaseVideoView
import xyz.doikki.videoplayer.player.PlayerFactory

open class IjkVideoView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : BaseVideoView<CustomIjkMediaPlayer>(context, attrs, defStyleAttr) {

    private val mPlayerOptions = HashMap<String, Any>()
    private val mFormatOptions = HashMap<String, Any>()
    private val mCodecOptions = HashMap<String, Any>()
    private val mSwsOptions = HashMap<String, Any>()

    init {
        setPlayerFactory(object : PlayerFactory<CustomIjkMediaPlayer>() {
            override fun createPlayer(context: Context): CustomIjkMediaPlayer {
                return CustomIjkMediaPlayer(context)
            }
        })
    }

    override fun setOptions() {
        super.setOptions()
        val player = mMediaPlayer ?: return
        for ((key, value) in mPlayerOptions) {
            if (value is String) {
                player.setPlayerOption(key, value)
            } else if (value is Long) {
                player.setPlayerOption(key, value)
            }
        }
        for ((key, value) in mFormatOptions) {
            if (value is String) {
                player.setFormatOption(key, value)
            } else if (value is Long) {
                player.setFormatOption(key, value)
            }
        }
        for ((key, value) in mCodecOptions) {
            if (value is String) {
                player.setCodecOption(key, value)
            } else if (value is Long) {
                player.setCodecOption(key, value)
            }
        }
        for ((key, value) in mSwsOptions) {
            if (value is String) {
                player.setSwsOption(key, value)
            } else if (value is Long) {
                player.setSwsOption(key, value)
            }
        }
    }

    /**
     * 开启硬解
     */
    fun setEnableMediaCodec(isEnable: Boolean) {
        val value: Long = if (isEnable) 1L else 0L
        addPlayerOption("mediacodec-all-videos", value)
        addPlayerOption("mediacodec-sync", value)
        addPlayerOption("mediacodec-auto-rotate", value)
        addPlayerOption("mediacodec-handle-resolution-change", value)
    }

    /**
     * 开启精准seek，可以解决由于视频关键帧较少导致的seek不准确问题
     */
    fun setEnableAccurateSeek(isEnable: Boolean) {
        addPlayerOption("enable-accurate-seek", if (isEnable) 1L else 0L)
    }


    fun addPlayerOption(name: String, value: String) {
        mPlayerOptions[name] = value
    }

    fun addPlayerOption(name: String, value: Long) {
        mPlayerOptions[name] = value
    }


    fun addFormatOption(name: String, value: String) {
        mFormatOptions[name] = value
    }

    fun addFormatOption(name: String, value: Long) {
        mFormatOptions[name] = value
    }


    fun addCodecOption(name: String, value: String) {
        mCodecOptions[name] = value
    }

    fun addCodecOption(name: String, value: Long) {
        mCodecOptions[name] = value
    }


    fun addSwsOption(name: String, value: String) {
        mSwsOptions[name] = value
    }

    fun addSwsOption(name: String, value: Long) {
        mSwsOptions[name] = value
    }
}
