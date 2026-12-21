package xyz.doikki.dkplayer.activity.extend

import android.widget.Toast
import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.activity.BaseActivity
import xyz.doikki.dkplayer.util.DataUtil
import xyz.doikki.dkplayer.widget.component.AdControlView
import xyz.doikki.videocontroller.StandardVideoController
import xyz.doikki.videoplayer.player.BaseVideoView
import xyz.doikki.videoplayer.player.VideoView

/**
 * 广告
 * Created by Doikki on 2017/4/7.
 */
class ADActivity : BaseActivity<VideoView>() {

    companion object {
        private const val URL_AD = "https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4"
    }

    private lateinit var mController: StandardVideoController

    override fun getLayoutResId(): Int {
        return R.layout.activity_layout_common
    }

    override fun getTitleResId(): Int {
        return R.string.str_ad
    }

    override fun initView() {
        super.initView()
        val videoView = findViewById<VideoView>(R.id.video_view)
        mVideoView = videoView
        mController = StandardVideoController(this)
        val adControlView = AdControlView(this)
        adControlView.setListener(object : AdControlView.AdControlListener {
            override fun onAdClick() {
                Toast.makeText(this@ADActivity, "广告点击跳转", Toast.LENGTH_SHORT).show()
            }

            override fun onSkipAd() {
                playVideo()
            }
        })
        mController.addControlComponent(adControlView)

        videoView.setUrl(URL_AD)
        videoView.setVideoController(mController)

        //监听播放结束
        videoView.addOnStateChangeListener(object : BaseVideoView.SimpleOnStateChangeListener() {
            override fun onPlayStateChanged(playState: Int) {
                if (playState == BaseVideoView.STATE_PLAYBACK_COMPLETED) {
                    playVideo()
                }
            }
        })

        videoView.start()
    }

    /**
     * 播放正片
     */
    private fun playVideo() {
        val videoView = mVideoView ?: return
        videoView.release()
        mController.removeAllControlComponent()
        mController.addDefaultControlComponent("正片", false)
        //重新设置数据
        videoView.setUrl(DataUtil.SAMPLE_URL)
        //开始播放
        videoView.start()
    }
}
