package xyz.doikki.dkplayer.activity.extend

import android.view.View
import com.google.android.exoplayer2.source.ClippingMediaSource
import com.google.android.exoplayer2.source.ConcatenatingMediaSource
import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.activity.BaseActivity
import xyz.doikki.dkplayer.widget.videoview.ExoVideoView
import xyz.doikki.videocontroller.StandardVideoController
import xyz.doikki.videoplayer.exo.ExoMediaPlayer
import xyz.doikki.videoplayer.exo.ExoMediaSourceHelper
import xyz.doikki.videoplayer.player.AbstractPlayer

/**
 * 自定义MediaPlayer，有多种情形：
 * 第一：继承某个现成的MediaPlayer，对其功能进行扩展，此demo就演示了通过继承[ExoMediaPlayer]
 * 对其功能进行扩展。
 * 第二：通过继承[AbstractPlayer]扩展一些其他的播放器。
 */
class CustomExoPlayerActivity : BaseActivity<ExoVideoView>() {

    private lateinit var mHelper: ExoMediaSourceHelper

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
        mHelper = ExoMediaSourceHelper.getInstance(this)
    }

    fun onButtonClick(view: View) {
        val videoView = mVideoView ?: return
        videoView.release()
        videoView.setCacheEnabled(false)
        when (view.id) {
            R.id.btn_cache -> {
                videoView.setCacheEnabled(true)
                videoView.setUrl("http://playertest.longtailvideo.com/adaptive/bipbop/gear4/prog_index.m3u8")
            }
            R.id.btn_concat -> {
                //将多个视频拼接在一起播放
                val concatenatingMediaSource = ConcatenatingMediaSource()
                val mediaSource1 = mHelper.getMediaSource("http://vfx.mtime.cn/Video/2019/02/04/mp4/190204084208765161.mp4")
                val mediaSource2 = mHelper.getMediaSource("http://vfx.mtime.cn/Video/2019/03/21/mp4/190321153853126488.mp4")
                val mediaSource3 = mHelper.getMediaSource("http://vfx.mtime.cn/Video/2019/03/19/mp4/190319222227698228.mp4")
                concatenatingMediaSource.addMediaSource(mediaSource1)
                concatenatingMediaSource.addMediaSource(mediaSource2)
                concatenatingMediaSource.addMediaSource(mediaSource3)
                videoView.setMediaSource(concatenatingMediaSource)
            }
            R.id.btn_clip -> {
                val mediaSource = mHelper.getMediaSource("http://vfx.mtime.cn/Video/2019/02/04/mp4/190204084208765161.mp4")
                //裁剪10-15秒的内容进行播放
                val clippingMediaSource = ClippingMediaSource(mediaSource, 10_000_000L, 15_000_000L)
                videoView.setMediaSource(clippingMediaSource)
            }
            R.id.btn_dash -> {
                videoView.setUrl("http://www.bok.net/dash/tears_of_steel/cleartext/stream.mpd")
            }
            R.id.btn_rtsp -> {
                videoView.setUrl("rtsp://wowzaec2demo.streamlock.net/vod/mp4:BigBuckBunny_115k.mov")
            }
        }

        videoView.start()
    }
}
