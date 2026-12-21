package xyz.doikki.dkplayer.widget.player

import android.content.Context
import com.google.android.exoplayer2.source.MediaSource
import xyz.doikki.videoplayer.exo.ExoMediaPlayer

/**
 * 自定义ExoMediaPlayer，目前扩展了诸如边播边存，以及可以直接设置Exo自己的MediaSource。
 */
open class CustomExoMediaPlayer(context: Context) : ExoMediaPlayer(context) {

    fun setDataSource(dataSource: MediaSource) {
        mMediaSource = dataSource
    }
}
