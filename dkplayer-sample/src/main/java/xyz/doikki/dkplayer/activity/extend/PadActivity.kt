package xyz.doikki.dkplayer.activity.extend

import android.view.View
import android.widget.Toast
import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.activity.BaseActivity
import xyz.doikki.dkplayer.util.DataUtil
import xyz.doikki.videocontroller.StandardVideoController
import xyz.doikki.videoplayer.player.VideoView

class PadActivity : BaseActivity<VideoView>() {

    private var mController: StandardVideoController? = null

    override fun getLayoutResId(): Int {
        return R.layout.activity_pad
    }

    override fun initView() {
        super.initView()
        val videoView = findViewById<VideoView>(R.id.video_view)
        mVideoView = videoView

        videoView.setUrl(DataUtil.SAMPLE_URL)

        val controller = StandardVideoController(this)
        mController = controller
        controller.addDefaultControlComponent("pad", false)

        controller.findViewById<View>(R.id.fullscreen).setOnClickListener {
            if (videoView.isFullScreen()) {
                videoView.stopFullScreen()
            } else {
                videoView.startFullScreen()
            }
        }

        controller.findViewById<View>(R.id.back).setOnClickListener {
            videoView.stopFullScreen()
        }

        videoView.setVideoController(controller)

        videoView.start()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        val controller = mController
        if (controller != null && controller.isLocked()) {
            controller.show()
            Toast.makeText(this, R.string.dkplayer_lock_tip, Toast.LENGTH_SHORT).show()
            return
        }
        val videoView = mVideoView
        if (videoView != null && videoView.isFullScreen()) {
            videoView.stopFullScreen()
            return
        }
        finish()
    }
}
