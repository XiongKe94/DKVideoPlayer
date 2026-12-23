package xyz.doikki.dkplayer.util

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import android.view.View
import android.widget.FrameLayout
import xyz.doikki.videoplayer.controller.ControlWrapper
import xyz.doikki.videoplayer.player.BaseVideoView
import xyz.doikki.videoplayer.player.PlayerFactory
import xyz.doikki.videoplayer.player.VideoViewManager

object Utils {

    /**
     * 全局配置的播放核心
     */
    @JvmStatic
    fun getCurrentPlayerFactory(): PlayerFactory<*> = VideoViewManager.getConfig().mPlayerFactory

    /**
     * [controlWrapper] 背后的 VideoView 正在使用的播放核心，背后不是 VideoView 时返回 null
     */
    @JvmStatic
    fun getCurrentPlayerFactoryInVideoView(controlWrapper: ControlWrapper): PlayerFactory<*>? {
        return (controlWrapper.getPlayerControl() as? BaseVideoView<*>)?.getPlayerFactory()
    }

    @JvmStatic
    fun getCurrentPlayerFactoryInVideoView(videoView: BaseVideoView<*>): PlayerFactory<*> = videoView.getPlayerFactory()

    /**
     * 将View从父控件中移除
     */
    @JvmStatic
    fun removeViewFormParent(v: View?) {
        if (v == null) return
        val parent = v.parent
        if (parent is FrameLayout) {
            parent.removeView(v)
        }
    }

    /**
     * Returns a string containing player state debugging information.
     */
    @JvmStatic
    fun playState2str(state: Int): String {
        val playStateString = when (state) {
            BaseVideoView.STATE_IDLE -> "idle"
            BaseVideoView.STATE_PREPARING -> "preparing"
            BaseVideoView.STATE_PREPARED -> "prepared"
            BaseVideoView.STATE_PLAYING -> "playing"
            BaseVideoView.STATE_PAUSED -> "pause"
            BaseVideoView.STATE_BUFFERING -> "buffering"
            BaseVideoView.STATE_BUFFERED -> "buffered"
            BaseVideoView.STATE_PLAYBACK_COMPLETED -> "playback completed"
            BaseVideoView.STATE_ERROR -> "error"
            else -> "idle"
        }
        return String.format("playState: %s", playStateString)
    }

    /**
     * Returns a string containing player state debugging information.
     */
    @JvmStatic
    fun playerState2str(state: Int): String {
        val playerStateString = when (state) {
            BaseVideoView.PLAYER_NORMAL -> "normal"
            BaseVideoView.PLAYER_FULL_SCREEN -> "full screen"
            BaseVideoView.PLAYER_TINY_SCREEN -> "tiny screen"
            else -> "normal"
        }
        return String.format("playerState: %s", playerStateString)
    }

    /**
     * Gets the corresponding path to a file from the given content:// URI
     *
     * @param context    Context
     * @param contentUri The content:// URI to find the file path from
     * @return the file path as a string
     */
    @JvmStatic
    fun getFileFromContentUri(context: Context, contentUri: Uri?): String? {
        if (contentUri == null) {
            return null
        }
        if (ContentResolver.SCHEME_FILE == contentUri.scheme) {
            return contentUri.toString()
        }
        val filePathColumn = arrayOf(MediaStore.MediaColumns.DATA, MediaStore.MediaColumns.DISPLAY_NAME)
        val cursor = context.contentResolver.query(contentUri, filePathColumn, null, null, null)
            ?: return null
        return cursor.use {
            val dataIndex = it.getColumnIndex(MediaStore.MediaColumns.DATA)
            if (dataIndex >= 0 && it.moveToFirst()) it.getString(dataIndex) else null
        }
    }
}
