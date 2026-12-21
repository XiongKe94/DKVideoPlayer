package xyz.doikki.dkplayer.activity.extend

import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.activity.BaseActivity
import xyz.doikki.dkplayer.widget.component.DefinitionControlView
import xyz.doikki.videocontroller.StandardVideoController
import xyz.doikki.videocontroller.component.CompleteView
import xyz.doikki.videocontroller.component.ErrorView
import xyz.doikki.videocontroller.component.GestureView
import xyz.doikki.videocontroller.component.PrepareView
import xyz.doikki.videocontroller.component.TitleView
import xyz.doikki.videoplayer.player.VideoView

/**
 * 清晰度切换
 * Created by Doikki on 2017/4/7.
 */
class DefinitionPlayerActivity : BaseActivity<VideoView>(), DefinitionControlView.OnRateSwitchListener {

    private lateinit var mController: StandardVideoController
    private lateinit var mDefinitionControlView: DefinitionControlView

    override fun getLayoutResId(): Int {
        return R.layout.activity_layout_common
    }

    override fun getTitleResId(): Int {
        return R.string.str_definition
    }

    override fun initView() {
        super.initView()
        val videoView = findViewById<VideoView>(R.id.video_view)
        mVideoView = videoView

        mController = StandardVideoController(this)
        addControlComponents()

        val videos = LinkedHashMap<String, String>()
        videos["标清"] = "https://sf1-cdn-tos.huoshanstatic.com/obj/media-fe/xgplayer_doc_video/mp4/xgplayer-demo-360p.mp4"
        videos["高清"] = "https://sf1-cdn-tos.huoshanstatic.com/obj/media-fe/xgplayer_doc_video/mp4/xgplayer-demo-720p.mp4"
        mDefinitionControlView.setData(videos)
        videoView.setVideoController(mController)
        videoView.setUrl(videos["标清"]) //默认播放标清
        videoView.start()
    }

    private fun addControlComponents() {
        val completeView = CompleteView(this)
        val errorView = ErrorView(this)
        val prepareView = PrepareView(this)
        prepareView.setClickStart()
        val titleView = TitleView(this)
        mDefinitionControlView = DefinitionControlView(this)
        mDefinitionControlView.setOnRateSwitchListener(this)
        val gestureView = GestureView(this)
        mController.addControlComponent(completeView, errorView, prepareView, titleView, mDefinitionControlView, gestureView)
    }

    override fun onRateChange(url: String?) {
        mVideoView?.setUrl(url)
        mVideoView?.replay(false)
    }
}
