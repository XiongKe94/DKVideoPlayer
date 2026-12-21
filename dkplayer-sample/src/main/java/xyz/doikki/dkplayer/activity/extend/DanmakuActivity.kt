package xyz.doikki.dkplayer.activity.extend

import android.os.Handler
import android.os.Looper
import android.view.View
import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.activity.BaseActivity
import xyz.doikki.dkplayer.util.DataUtil
import xyz.doikki.dkplayer.widget.component.MyDanmakuView
import xyz.doikki.videocontroller.StandardVideoController
import xyz.doikki.videoplayer.player.BaseVideoView
import xyz.doikki.videoplayer.player.VideoView

/**
 * 弹幕播放
 * Created by Doikki on 17-6-11.
 */
class DanmakuActivity : BaseActivity<VideoView>() {

    private var mMyDanmakuView: MyDanmakuView? = null

    override fun getLayoutResId(): Int {
        return R.layout.activity_danmaku_player
    }

    override fun getTitleResId(): Int {
        return R.string.str_danmu
    }

    override fun initView() {
        super.initView()
        val videoView = findViewById<VideoView>(R.id.player)
        mVideoView = videoView
        val controller = StandardVideoController(this)
        controller.addDefaultControlComponent(getString(R.string.str_danmu), false)
        val danmakuView = MyDanmakuView(this)
        mMyDanmakuView = danmakuView
        controller.addControlComponent(danmakuView)
        videoView.setVideoController(controller)
        videoView.setUrl(DataUtil.SAMPLE_URL)
        videoView.start()

        videoView.addOnStateChangeListener(object : BaseVideoView.SimpleOnStateChangeListener() {
            override fun onPlayStateChanged(playState: Int) {
                if (playState == BaseVideoView.STATE_PREPARED) {
                    simulateDanmu()
                } else if (playState == BaseVideoView.STATE_PLAYBACK_COMPLETED) {
                    mHandler.removeCallbacksAndMessages(null)
                }
            }
        })
    }

    override fun onDestroy() {
        super.onDestroy()
        mHandler.removeCallbacksAndMessages(null)
    }

    fun showDanMu(view: View?) {
        mMyDanmakuView?.show()
    }

    fun hideDanMu(view: View?) {
        mMyDanmakuView?.hide()
    }

    fun addDanmakuWithDrawable(view: View?) {
        mMyDanmakuView?.addDanmakuWithDrawable()
    }

    fun addDanmaku(view: View?) {
        mMyDanmakuView?.addDanmaku("这是一条文字弹幕~", true)
    }

    private val mHandler = Handler(Looper.getMainLooper())

    /**
     * 模拟弹幕
     */
    private fun simulateDanmu() {
        mHandler.post(object : Runnable {
            override fun run() {
                mMyDanmakuView?.addDanmaku("破防了", false)
                mHandler.postDelayed(this, 100)
            }
        })
    }
}
