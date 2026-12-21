package xyz.doikki.dkplayer.activity.extend

import android.os.Build
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.activity.BaseActivity
import xyz.doikki.dkplayer.util.DataUtil
import xyz.doikki.videocontroller.StandardVideoController
import xyz.doikki.videocontroller.component.CompleteView
import xyz.doikki.videocontroller.component.ErrorView
import xyz.doikki.videocontroller.component.GestureView
import xyz.doikki.videocontroller.component.PrepareView
import xyz.doikki.videocontroller.component.TitleView
import xyz.doikki.videocontroller.component.VodControlView
import xyz.doikki.videoplayer.player.BaseVideoView
import xyz.doikki.videoplayer.player.VideoView
import xyz.doikki.videoplayer.util.PlayerUtils

/**
 * 全屏播放
 * Created by Doikki on 2017/4/21.
 */
class FullScreenActivity : BaseActivity<VideoView>() {

    private var mController: StandardVideoController? = null

    override fun getContentView(): View? {
        val videoView = VideoView(this)
        mVideoView = videoView
        adaptCutoutAboveAndroidP()
        return videoView
    }

    override fun getTitleResId(): Int {
        return R.string.str_fullscreen_directly
    }

    override fun initView() {
        super.initView()
        val videoView = mVideoView ?: return
        videoView.startFullScreen()
        videoView.setUrl(DataUtil.SAMPLE_URL)
        val controller = StandardVideoController(this)
        mController = controller
        controller.addControlComponent(CompleteView(this))
        controller.addControlComponent(ErrorView(this))
        controller.addControlComponent(PrepareView(this))

        val titleView = TitleView(this)
        // 我这里改变了返回按钮的逻辑，我不推荐这样做，我这样只是为了方便，
        // 如果你想对某个组件进行定制，直接将该组件的代码复制一份，改成你想要的样子
        titleView.findViewById<View>(R.id.back).setOnClickListener { finish() }
        titleView.setTitle(getString(R.string.str_fullscreen_directly))
        controller.addControlComponent(titleView)
        val vodControlView = VodControlView(this)
        // 我这里隐藏了全屏按钮并且调整了边距，我不推荐这样做，我这样只是为了方便，
        // 如果你想对某个组件进行定制，直接将该组件的代码复制一份，改成你想要的样子
        vodControlView.findViewById<View>(R.id.fullscreen).visibility = View.GONE
        val lp = vodControlView.findViewById<View>(R.id.total_time).layoutParams as LinearLayout.LayoutParams
        lp.rightMargin = PlayerUtils.dp2px(this, 16f)
        controller.addControlComponent(vodControlView)
        controller.addControlComponent(GestureView(this))
        videoView.setVideoController(controller)
        videoView.setScreenScaleType(BaseVideoView.SCREEN_SCALE_16_9)
        videoView.start()
    }

    private fun adaptCutoutAboveAndroidP() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val lp = window.attributes
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            window.attributes = lp
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (mController?.isLocked() != true) {
            finish()
        }
    }
}
