package xyz.doikki.dkplayer.activity.extend

import android.view.View
import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.activity.BaseActivity
import xyz.doikki.dkplayer.widget.videoview.IjkVideoView
import xyz.doikki.videocontroller.StandardVideoController
import java.io.File
import java.io.FileWriter
import java.io.IOException

/**
 * 自定义的IjkVideoView
 */
class CustomIjkPlayerActivity : BaseActivity<IjkVideoView>(), View.OnClickListener {

    override fun getTitleResId(): Int {
        return super.getTitleResId()
    }

    override fun getLayoutResId(): Int {
        return R.layout.activity_custom_ijk_player
    }

    override fun initView() {
        super.initView()
        val videoView = findViewById<IjkVideoView>(R.id.video_view)
        mVideoView = videoView
        findViewById<View>(R.id.btn_ffconcat).setOnClickListener(this)
        findViewById<View>(R.id.btn_rtsp).setOnClickListener(this)
        val controller = StandardVideoController(this)
        controller.addDefaultControlComponent("custom ijk", false)
//        controller.addControlComponent(new PlayerMonitor());
        videoView.setVideoController(controller)
//        mVideoView.setEnableMediaCodec(true);
//        mVideoView.setEnableAccurateSeek(true);
//        mVideoView.skipPositionWhenPlay(10000);
//        mVideoView.setProgressManager(new ProgressManagerImpl());
    }

    override fun onClick(v: View) {
        val videoView = mVideoView ?: return
        videoView.release()
        when (v.id) {
            R.id.btn_ffconcat -> {
                //支持concat
                videoView.addFormatOption("safe", "0")
                videoView.addFormatOption(
                    "protocol_whitelist",
                    "rtmp,concat,ffconcat,file,subfile,http,https,tls,rtp,tcp,udp,crypto,rtsp"
                )
                val cacheDir = externalCacheDir
                val concat = File(cacheDir, "playlist.ffconcat")
                if (concat.exists()) {
                    concat.delete()
                }
                //注意：播放文件内容一定要按照如下格式编写，详见 https://ffmpeg.org/ffmpeg-formats.html#concat
                try {
                    val writer = FileWriter(concat)
                    //ffconcat版本
                    writer.write("ffconcat version 1.0")
                    writer.write("\r\n")

                    for (m in getConcatData()) {
                        //地址
                        writer.write("file '" + m.url + "'")
                        writer.write("\r\n")
                        //时长
                        writer.write("duration " + m.duration)
                        writer.write("\r\n")
                    }

                    writer.flush()
                    writer.close()
                } catch (e: IOException) {
                    e.printStackTrace()
                }

                val concatUrl = "file://" + concat.absolutePath
                videoView.setUrl(concatUrl)
            }
            R.id.btn_rtsp -> {
                //使用tcp方式拉取rtsp流，默认是通过udp方式
//                mVideoView.addFormatOption("rtsp_transport", "tcp");
//                mVideoView.addFormatOption("protocol_whitelist",
//                        "rtmp,concat,ffconcat,file,subfile,http,https,tls,rtp,tcp,udp,crypto,rtsp");

//                mVideoView.addFormatOption("analyzemaxduration", 100L);
//                mVideoView.addFormatOption("analyzeduration", 1);
//                mVideoView.addFormatOption("probesize", 1024L);
//                mVideoView.addFormatOption("flush_packets", 1L);
//                mVideoView.addPlayerOption("packet-buffering", 0L);
//                mVideoView.addPlayerOption("framedrop", 1L);
//                String rtspUrl = "rtsp://192.168.31.246:8554/test";
                val rtspUrl = "rtsp://wowzaec2demo.streamlock.net/vod/mp4:BigBuckBunny_115k.mov"
                videoView.setUrl(rtspUrl)
            }
        }
        videoView.start()
    }

    internal class ConcatMedia(
        @JvmField var url: String,
        @JvmField var duration: Long
    )

    private fun getConcatData(): List<ConcatMedia> {
        val medias: MutableList<ConcatMedia> = ArrayList()
        medias.add(ConcatMedia("http://vfx.mtime.cn/Video/2019/02/04/mp4/190204084208765161.mp4", 31))
        medias.add(ConcatMedia("http://vfx.mtime.cn/Video/2019/03/21/mp4/190321153853126488.mp4", 100))
        medias.add(ConcatMedia("http://vfx.mtime.cn/Video/2019/03/19/mp4/190319222227698228.mp4", 60))
        return medias
    }
}
