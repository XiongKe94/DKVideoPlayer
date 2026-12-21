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

    companion object {
        //    private const val VOD_URL = "http://mov.bn.netease.com/open-movie/nos/flv/2017/01/03/SC8U8K7BC_hd.flv";
    //    private const val VOD_URL = "http://vfx.mtime.cn/Video/2019/03/18/mp4/190318231014076505.mp4"
        private const val VOD_URL = DataUtil.SAMPLE_URL
    //        private const val VOD_URL = "https://wolongzywcdn2.com:65/20220402/Vd6iSsrO/index.m3u8"
    //    private const val VOD_URL = "http://youku163.zuida-bofang.com/20190113/24356_0cbc9d8f/index.m3u8"
    //    private const val VOD_URL = "http://sohu.zuida-163sina.com/20190303/ZRkvZAiK/index.m3u8"
    //    private const val VOD_URL = "http://vfile.hshan.com/2018/1524/9156/4430/152491564430.ssm/152491564430.m3u8"
    //    private const val VOD_URL = "https://yydd.example.com/yydd/v1/play/?video_id=3fdb4876a7f34bad8fa957db4b5ed159&line=0&ratio=720p&media_type=4&vr_type=0"
    //    private const val VOD_URL = "http://videofile2.cutv.com/mg/010061_t/2019/07/23/G15/G15fgfflggklinnkggoez2_cug.mp4.m3u8"
        //断线自动重连,需加上ijkhttphook:
    //    private const val VOD_URL = "ijkhttphook:http://mov.bn.netease.com/open-movie/nos/flv/2017/01/03/SC8U8K7BC_hd.flv"

        //    private const val LIVE_URL = "rtmp://live.hkstv.hk.lxdns.com/live/hks";
    //    private const val LIVE_URL = "http://ivi.bupt.edu.cn/hls/sztv.m3u8"
        private const val LIVE_URL = "http://220.161.87.62:8800/hls/0/index.m3u8"
    //    private const val LIVE_URL = "http://ivi.bupt.edu.cn/hls/cctv6.m3u8"
    //    private const val LIVE_URL = "rtmp://media3.sinovision.net:1935/live/livestream"
    //    private const val LIVE_URL = "http://media3.sinovision.net:1935/live/livestream/playlist.m3u8"
    //    private const val LIVE_URL = "http://223.110.241.204:6610/cntv/live1/HD-2500k-1080P-shenzhenstv/HD-2500k-1080P-shenzhenstv"

        //断线自动重连,需加上ijklivehook:
    //    private const val LIVE_URL = "ijklivehook:rtmp://live.hkstv.hk.lxdns.com/live/hks"

        // 音频
        private const val MUSIC_URL = "https://music.163.com/song/media/outer/url?id=516497142.mp3"
    }
}
