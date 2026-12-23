package xyz.doikki.videoplayer.controller

import android.app.Activity
import android.content.pm.ActivityInfo
import android.graphics.Bitmap

/**
 * 此类的目的是为了在ControlComponent中既能调用VideoView的api又能调用BaseVideoController的api，
 * 并对部分api做了封装，方便使用
 */
open class ControlWrapper(
    private val mPlayerControl: MediaPlayerControl,
    private val mController: IVideoController
) : MediaPlayerControl, IVideoController {

    /**
     * 被包装的播放器，一般是 VideoView。ControlComponent 需要 [MediaPlayerControl] 以外的信息（例如当前内核）时从这里取
     */
    fun getPlayerControl(): MediaPlayerControl = mPlayerControl

    override fun start() {
        mPlayerControl.start()
    }

    override fun pause() {
        mPlayerControl.pause()
    }

    override fun getDuration(): Long {
        return mPlayerControl.getDuration()
    }

    override fun getCurrentPosition(): Long {
        return mPlayerControl.getCurrentPosition()
    }

    override fun seekTo(pos: Long) {
        mPlayerControl.seekTo(pos)
    }

    override fun isPlaying(): Boolean {
        return mPlayerControl.isPlaying()
    }

    override fun getBufferedPercentage(): Int {
        return mPlayerControl.getBufferedPercentage()
    }

    override fun startFullScreen() {
        mPlayerControl.startFullScreen()
    }

    override fun stopFullScreen() {
        mPlayerControl.stopFullScreen()
    }

    override fun isFullScreen(): Boolean {
        return mPlayerControl.isFullScreen()
    }

    override fun setMute(isMute: Boolean) {
        mPlayerControl.setMute(isMute)
    }

    override fun isMute(): Boolean {
        return mPlayerControl.isMute()
    }

    override fun setScreenScaleType(screenScaleType: Int) {
        mPlayerControl.setScreenScaleType(screenScaleType)
    }

    override fun setSpeed(speed: Float) {
        mPlayerControl.setSpeed(speed)
    }

    override fun getSpeed(): Float {
        return mPlayerControl.getSpeed()
    }

    override fun getTcpSpeed(): Long {
        return mPlayerControl.getTcpSpeed()
    }

    override fun replay(resetPosition: Boolean) {
        mPlayerControl.replay(resetPosition)
    }

    override fun setMirrorRotation(enable: Boolean) {
        mPlayerControl.setMirrorRotation(enable)
    }

    override fun doScreenShot(): Bitmap? {
        return mPlayerControl.doScreenShot()
    }

    override fun getVideoSize(): IntArray {
        return mPlayerControl.getVideoSize()
    }

    override fun setRotation(rotation: Float) {
        mPlayerControl.setRotation(rotation)
    }

    override fun startTinyScreen() {
        mPlayerControl.startTinyScreen()
    }

    override fun stopTinyScreen() {
        mPlayerControl.stopTinyScreen()
    }

    override fun isTinyScreen(): Boolean {
        return mPlayerControl.isTinyScreen()
    }

    /**
     * 播放和暂停
     */
    open fun togglePlay() {
        if (isPlaying()) {
            pause()
        } else {
            start()
        }
    }

    /**
     * 横竖屏切换，会旋转屏幕
     */
    open fun toggleFullScreen(activity: Activity?) {
        if (activity == null || activity.isFinishing)
            return
        if (isFullScreen()) {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            stopFullScreen()
        } else {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            startFullScreen()
        }
    }

    /**
     * 横竖屏切换，不会旋转屏幕
     */
    open fun toggleFullScreen() {
        if (isFullScreen()) {
            stopFullScreen()
        } else {
            startFullScreen()
        }
    }

    /**
     * 横竖屏切换，根据适配宽高决定是否旋转屏幕
     */
    open fun toggleFullScreenByVideoSize(activity: Activity?) {
        if (activity == null || activity.isFinishing)
            return
        val size = getVideoSize()
        val width = size[0]
        val height = size[1]
        if (isFullScreen()) {
            stopFullScreen()
            if (width > height) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
        } else {
            startFullScreen()
            if (width > height) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            }
        }
    }

    override fun startFadeOut() {
        mController.startFadeOut()
    }

    override fun stopFadeOut() {
        mController.stopFadeOut()
    }

    override fun isShowing(): Boolean {
        return mController.isShowing()
    }

    override fun setLocked(locked: Boolean) {
        mController.setLocked(locked)
    }

    override fun isLocked(): Boolean {
        return mController.isLocked()
    }

    override fun startProgress() {
        mController.startProgress()
    }

    override fun stopProgress() {
        mController.stopProgress()
    }

    override fun hide() {
        mController.hide()
    }

    override fun show() {
        mController.show()
    }

    override fun hasCutout(): Boolean {
        return mController.hasCutout()
    }

    override fun getCutoutHeight(): Int {
        return mController.getCutoutHeight()
    }

    /**
     * 切换锁定状态
     */
    open fun toggleLockState() {
        setLocked(!isLocked())
    }


    /**
     * 切换显示/隐藏状态
     */
    open fun toggleShowState() {
        if (isShowing()) {
            hide()
        } else {
            show()
        }
    }
}
