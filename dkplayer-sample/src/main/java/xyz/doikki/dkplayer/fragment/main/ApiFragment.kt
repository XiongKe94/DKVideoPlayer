package xyz.doikki.dkplayer.fragment.main

import android.content.Intent
import android.view.View
import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.activity.api.ParallelPlayActivity
import xyz.doikki.dkplayer.activity.api.PlayRawAssetsActivity
import xyz.doikki.dkplayer.activity.api.PlayerActivity
import xyz.doikki.dkplayer.fragment.BaseFragment
import xyz.doikki.dkplayer.util.DataUtil
import xyz.doikki.videoplayer.util.L

open class ApiFragment : BaseFragment(), View.OnClickListener {

    companion object {
        private const val VOD_URL = DataUtil.SAMPLE_URL
        // 以下为其他公开测试地址，可自行切换
        // FLV
    //    private const val VOD_URL = "https://sf1-cdn-tos.huoshanstatic.com/obj/media-fe/xgplayer_doc_video/flv/xgplayer-demo-720p.flv"
        // MP4
    //    private const val VOD_URL = "https://media.w3.org/2010/05/sintel/trailer.mp4"
        // HLS
    //    private const val VOD_URL = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8"
    //    private const val VOD_URL = "https://sf1-cdn-tos.huoshanstatic.com/obj/media-fe/xgplayer_doc_video/hls/xgplayer-demo.m3u8"
    //    private const val VOD_URL = "https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8"
        // DASH
    //    private const val VOD_URL = "https://dash.akamaized.net/akamai/bbb_30fps/bbb_30fps.mpd"
        //断线自动重连,需加上ijkhttphook:
    //    private const val VOD_URL = "ijkhttphook:https://sf1-cdn-tos.huoshanstatic.com/obj/media-fe/xgplayer_doc_video/flv/xgplayer-demo-720p.flv"

        private const val LIVE_URL = "https://cph-p2p-msl.akamaized.net/hls/live/2000341/test/master.m3u8"
    //    private const val LIVE_URL = "https://demo.unified-streaming.com/k8s/live/stable/live.isml/.m3u8"

        //断线自动重连,需加上ijklivehook:
    //    private const val LIVE_URL = "ijklivehook:https://cph-p2p-msl.akamaized.net/hls/live/2000341/test/master.m3u8"

        // 音频
        private const val MUSIC_URL = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3"
    }

    override fun getLayoutResId(): Int {
        return R.layout.fragment_api
    }

    override fun initView() {
        super.initView()
        findViewById<View>(R.id.btn_vod).setOnClickListener(this)
        findViewById<View>(R.id.btn_live).setOnClickListener(this)
        findViewById<View>(R.id.btn_music).setOnClickListener(this)
        findViewById<View>(R.id.btn_raw_assets).setOnClickListener(this)
        findViewById<View>(R.id.btn_parallel_play).setOnClickListener(this)
        findViewById<View>(R.id.btn_file).setOnClickListener(this)
    }

    override fun onClick(v: View) {
        when (v.id) {
            R.id.btn_vod -> PlayerActivity.start(requireActivity(), VOD_URL, getString(R.string.str_api_vod), false, false)
            R.id.btn_live -> PlayerActivity.start(requireActivity(), LIVE_URL, getString(R.string.str_api_live), true, false)
            R.id.btn_music -> PlayerActivity.start(requireActivity(), MUSIC_URL, getString(R.string.str_api_music), false, false)
            R.id.btn_file -> {
                // 此处演示的是播放私有目录的文件，如果是共有目录需要存储权限
                val url = "file://" + requireContext().externalCacheDir?.absolutePath + "/test.mp4"
                L.d("play local file: $url")
                PlayerActivity.start(requireActivity(), url, getString(R.string.str_file), false, false)
            }
            R.id.btn_raw_assets -> startActivity(Intent(activity, PlayRawAssetsActivity::class.java))
            R.id.btn_parallel_play -> startActivity(Intent(activity, ParallelPlayActivity::class.java))
        }
    }
}
