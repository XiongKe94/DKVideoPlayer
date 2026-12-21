package xyz.doikki.dkplayer.util

import android.view.View
import xyz.doikki.dkplayer.app.MyApplication
import xyz.doikki.dkplayer.widget.FloatView
import xyz.doikki.dkplayer.widget.controller.FloatController
import xyz.doikki.videoplayer.player.VideoView
import xyz.doikki.videoplayer.player.VideoViewManager

/**
 * 悬浮播放
 * Created by Doikki on 2018/3/30.
 */
class PIPManager private constructor() {

    companion object {
        @Volatile
        private var sInstance: PIPManager? = null

        @JvmStatic
        fun getInstance(): PIPManager {
            return sInstance ?: synchronized(PIPManager::class.java) {
                sInstance ?: PIPManager().also { sInstance = it }
            }
        }
    }

    private val mVideoView: VideoView = VideoView(MyApplication.getInstance())
    private val mFloatView: FloatView
    private val mFloatController: FloatController
    private var mIsShowing = false
    private var mPlayingPosition = -1
    private var mActClass: Class<*>? = null

    init {
        VideoViewManager.instance().add(mVideoView, Tag.PIP)
        mFloatController = FloatController(MyApplication.getInstance())
        mFloatView = FloatView(MyApplication.getInstance(), 0, 0)
    }

    fun startFloatWindow() {
        if (mIsShowing) return
        Utils.removeViewFormParent(mVideoView)
        mVideoView.setVideoController(mFloatController)
        mFloatController.setPlayState(mVideoView.getCurrentPlayState())
        mFloatController.setPlayerState(mVideoView.getCurrentPlayerState())
        mFloatView.addView(mVideoView)
        mFloatView.addToWindow()
        mIsShowing = true
    }

    fun stopFloatWindow() {
        if (!mIsShowing) return
        mFloatView.removeFromWindow()
        Utils.removeViewFormParent(mVideoView)
        mIsShowing = false
    }

    fun setPlayingPosition(position: Int) {
        mPlayingPosition = position
    }

    fun getPlayingPosition(): Int {
        return mPlayingPosition
    }

    fun pause() {
        if (mIsShowing) return
        mVideoView.pause()
    }

    fun resume() {
        if (mIsShowing) return
        mVideoView.resume()
    }

    fun reset() {
        if (mIsShowing) return
        Utils.removeViewFormParent(mVideoView)
        mVideoView.release()
        mVideoView.setVideoController(null)
        mPlayingPosition = -1
        mActClass = null
    }

    fun onBackPress(): Boolean {
        return !mIsShowing && mVideoView.onBackPressed()
    }

    fun isStartFloatWindow(): Boolean {
        return mIsShowing
    }

    /**
     * 显示悬浮窗
     */
    fun setFloatViewVisible() {
        if (mIsShowing) {
            mVideoView.resume()
            mFloatView.visibility = View.VISIBLE
        }
    }

    fun setActClass(cls: Class<*>?) {
        mActClass = cls
    }

    fun getActClass(): Class<*>? {
        return mActClass
    }
}
