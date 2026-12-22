package xyz.doikki.dkplayer.activity.extend

import android.view.View
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.source.ClippingMediaSource
import androidx.media3.exoplayer.source.ConcatenatingMediaSource2
import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.activity.BaseActivity
import xyz.doikki.dkplayer.widget.videoview.ExoVideoView
import xyz.doikki.videocontroller.StandardVideoController
import xyz.doikki.videoplayer.media3.Media3ExoPlayer
import xyz.doikki.videoplayer.media3.Media3ExoSourceHelper
import xyz.doikki.videoplayer.media3.Media3ExoSourceHelperImpl
import xyz.doikki.videoplayer.player.AbstractPlayer

/**
 * 自定义MediaPlayer，有多种情形：
 * 第一：继承某个现成的MediaPlayer，对其功能进行扩展，此demo就演示了通过继承[Media3ExoPlayer]
 * 对其功能进行扩展。
 * 第二：通过继承[AbstractPlayer]扩展一些其他的播放器。
 */
@OptIn(UnstableApi::class)
class CustomExoPlayerActivity : BaseActivity<ExoVideoView>() {

    private lateinit var mHelper: Media3ExoSourceHelperImpl

    override fun getLayoutResId(): Int {
        return R.layout.activity_custom_exo_player
    }

    override fun initView() {
        super.initView()
        val videoView = findViewById<ExoVideoView>(R.id.vv)
        mVideoView = videoView
        val controller = StandardVideoController(this)
        controller.addDefaultControlComponent("custom exo", false)
        videoView.setVideoController(controller)
        mHelper = Media3ExoSourceHelper.getInstance(this)
    }

    fun onButtonClick(view: View) {
        val videoView = mVideoView ?: return
        videoView.release()
        videoView.setCacheEnabled(false)
        when (view.id) {
            R.id.btn_cache -> {
                videoView.setCacheEnabled(true)
                videoView.setUrl("https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8")
            }
            R.id.btn_concat -> {
                //将多个视频拼接在一起播放
                val mediaSource1 = mHelper.getMediaSource("https://media.w3.org/2010/05/bunny/trailer.mp4")
                val mediaSource2 = mHelper.getMediaSource("https://vjs.zencdn.net/v/oceans.mp4")
                val mediaSource3 = mHelper.getMediaSource("https://media.w3.org/2010/05/sintel/trailer.mp4")
                val concatenatingMediaSource = ConcatenatingMediaSource2.Builder()
                    .add(mediaSource1)
                    .add(mediaSource2)
                    .add(mediaSource3)
                    .build()
                videoView.setMediaSource(concatenatingMediaSource)
            }
            R.id.btn_clip -> {
                val mediaSource = mHelper.getMediaSource("https://media.w3.org/2010/05/bunny/trailer.mp4")
                //裁剪10-15秒的内容进行播放
                val clippingMediaSource = ClippingMediaSource.Builder(mediaSource)
                    .setStartPositionMs(10_000L)
                    .setEndPositionMs(15_000L)
                    .build()
                videoView.setMediaSource(clippingMediaSource)
            }
            R.id.btn_dash -> {
                videoView.setUrl("https://dash.akamaized.net/akamai/bbb_30fps/bbb_30fps.mpd")
            }
            R.id.btn_rtsp -> {
                // 公网基本没有长期可用的公开 RTSP 源，可用 mediamtx 等工具在本地推流后替换此地址
                videoView.setUrl("rtsp://127.0.0.1:8554/test")
            }
        }

        videoView.start()
    }
}
