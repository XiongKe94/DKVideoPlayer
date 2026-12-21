package xyz.doikki.dkplayer.activity.extend

import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.activity.BaseActivity
import xyz.doikki.dkplayer.bean.VideoBean
import xyz.doikki.dkplayer.util.DataUtil
import xyz.doikki.dkplayer.widget.component.PlayerMonitor
import xyz.doikki.videocontroller.StandardVideoController
import xyz.doikki.videocontroller.component.CompleteView
import xyz.doikki.videocontroller.component.ErrorView
import xyz.doikki.videocontroller.component.GestureView
import xyz.doikki.videocontroller.component.PrepareView
import xyz.doikki.videocontroller.component.TitleView
import xyz.doikki.videocontroller.component.VodControlView
import xyz.doikki.videoplayer.player.BaseVideoView
import xyz.doikki.videoplayer.player.VideoView

/**
 * 连续播放一个列表
 * Created by Doikki on 2017/4/7.
 */
class PlayListActivity : BaseActivity<VideoView>() {

    private val data: List<VideoBean>? = DataUtil.getVideoList()

    private lateinit var mController: StandardVideoController
    private lateinit var mTitleView: TitleView

    override fun getLayoutResId(): Int {
        return R.layout.activity_layout_common
    }

    override fun getTitleResId(): Int {
        return R.string.str_play_list
    }

    override fun initView() {
        super.initView()
        val videoView = findViewById<VideoView>(R.id.video_view)
        mVideoView = videoView
        mController = StandardVideoController(this)
        addControlComponents()
        mController.addControlComponent(PlayerMonitor())

        //加载第一条数据
        val videoBean = data!![0]
        videoView.setUrl(videoBean.getUrl())
        mTitleView.setTitle(videoBean.getTitle())
        videoView.setVideoController(mController)

        //监听播放结束
        videoView.addOnStateChangeListener(object : BaseVideoView.SimpleOnStateChangeListener() {
            private var mCurrentVideoPosition = 0

            override fun onPlayStateChanged(playState: Int) {
                if (playState == BaseVideoView.STATE_PLAYBACK_COMPLETED) {
                    if (data != null) {
                        mCurrentVideoPosition++
                        if (mCurrentVideoPosition >= data.size) return
                        videoView.release()
                        //重新设置数据
                        val videoBean = data[mCurrentVideoPosition]
                        videoView.setUrl(videoBean.getUrl())
                        mTitleView.setTitle(videoBean.getTitle())
                        videoView.setVideoController(mController)
                        //开始播放
                        videoView.start()
                    }
                }
            }
        })

        videoView.start()
    }

    private fun addControlComponents() {
        val completeView = CompleteView(this)
        val errorView = ErrorView(this)
        val prepareView = PrepareView(this)
        prepareView.setClickStart()
        mTitleView = TitleView(this)
        val vodControlView = VodControlView(this)
        val gestureView = GestureView(this)
        mController.addControlComponent(completeView, errorView, prepareView, mTitleView, vodControlView, gestureView)
    }
}
