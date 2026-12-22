package xyz.doikki.dkplayer.widget.player

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.source.MediaSource
import xyz.doikki.videoplayer.media3.Media3ExoPlayer

/**
 * 自定义 Media3ExoPlayer，目前扩展了可以直接设置 Media3 自己的 MediaSource。
 */
@OptIn(UnstableApi::class)
open class CustomExoMediaPlayer(context: Context) : Media3ExoPlayer(context) {

    fun setDataSource(dataSource: MediaSource) {
        mediaSource = dataSource
    }
}
