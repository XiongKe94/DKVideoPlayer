package xyz.doikki.dkplayer.activity.api

import android.content.res.AssetFileDescriptor
import android.view.View
import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.activity.BaseActivity
import xyz.doikki.dkplayer.util.Utils
import xyz.doikki.videocontroller.StandardVideoController
import xyz.doikki.videoplayer.media3.Media3ExoPlayerFactory
import xyz.doikki.videoplayer.player.VideoView
import java.io.IOException

/**
 * 播放raw/assets视频
 */
class PlayRawAssetsActivity : BaseActivity<VideoView>() {

    override fun getLayoutResId(): Int {
        return R.layout.activity_play_raw_assets
    }

    override fun getTitleResId(): Int {
        return R.string.str_raw_or_assets
    }

    override fun initView() {
        super.initView()
        val videoView = findViewById<VideoView>(R.id.player)
        mVideoView = videoView
        val controller = StandardVideoController(this)
        controller.addDefaultControlComponent(getString(R.string.str_raw_or_assets), false)
        videoView.setVideoController(controller)
    }

    fun onButtonClick(view: View) {
        val videoView = mVideoView ?: return
        videoView.release()
        val playerFactory: Any? = Utils.getCurrentPlayerFactoryInVideoView(videoView)

        when (view.id) {
            // Media3、ijk、系统播放器都支持 android.resource 协议
            R.id.btn_raw -> videoView.setUrl("android.resource://" + packageName + "/" + R.raw.movie)
            R.id.btn_assets -> if (playerFactory is Media3ExoPlayerFactory) {
                videoView.setUrl("file:///android_asset/" + "test.mp4")
            } else {
                val am = resources.assets
                var afd: AssetFileDescriptor? = null
                try {
                    afd = am.openFd("test.mp4")
                } catch (e: IOException) {
                    e.printStackTrace()
                }
                videoView.setAssetFileDescriptor(afd)
            }
        }

        videoView.start()
    }
}
