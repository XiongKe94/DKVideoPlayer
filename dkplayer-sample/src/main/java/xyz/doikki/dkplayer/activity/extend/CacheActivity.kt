package xyz.doikki.dkplayer.activity.extend

import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.activity.BaseActivity
import xyz.doikki.dkplayer.util.DataUtil
import xyz.doikki.videocontroller.StandardVideoController
import xyz.doikki.videoplayer.player.VideoView

class CacheActivity : BaseActivity<VideoView>() {

    override fun getLayoutResId(): Int {
        return R.layout.activity_layout_common
    }

    override fun getTitleResId(): Int {
        return R.string.str_cache
    }

    override fun initView() {
        super.initView()
        val videoView = findViewById<VideoView>(R.id.video_view)
        mVideoView = videoView
        // 已移除 AndroidVideoCache 代理缓存，缓存由 Media3 内置 CacheConfig（见 MyApplication）完成
        videoView.setUrl(DataUtil.SAMPLE_URL)
        val controller = StandardVideoController(this)
        controller.addDefaultControlComponent(getString(R.string.str_cache), false)
        videoView.setVideoController(controller)
        videoView.start()
    }
}
