package xyz.doikki.dkplayer.fragment.main

import android.content.Intent
import android.view.View
import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.activity.api.PlayerActivity
import xyz.doikki.dkplayer.activity.extend.ADActivity
import xyz.doikki.dkplayer.activity.extend.CacheActivity
import xyz.doikki.dkplayer.activity.extend.CustomExoPlayerActivity
import xyz.doikki.dkplayer.activity.extend.CustomIjkPlayerActivity
import xyz.doikki.dkplayer.activity.extend.DanmakuActivity
import xyz.doikki.dkplayer.activity.extend.DefinitionPlayerActivity
import xyz.doikki.dkplayer.activity.extend.FullScreenActivity
import xyz.doikki.dkplayer.activity.extend.PadActivity
import xyz.doikki.dkplayer.activity.extend.PlayListActivity
import xyz.doikki.dkplayer.fragment.BaseFragment
import xyz.doikki.dkplayer.util.DataUtil

open class ExtensionFragment : BaseFragment(), View.OnClickListener {

    override fun getLayoutResId(): Int {
        return R.layout.fragment_extension
    }

    override fun initView() {
        super.initView()
        findViewById<View>(R.id.btn_fullscreen).setOnClickListener(this)
        findViewById<View>(R.id.btn_danmu).setOnClickListener(this)
        findViewById<View>(R.id.btn_ad).setOnClickListener(this)
        findViewById<View>(R.id.btn_proxy_cache).setOnClickListener(this)
        findViewById<View>(R.id.btn_play_list).setOnClickListener(this)
        findViewById<View>(R.id.btn_pad).setOnClickListener(this)
        findViewById<View>(R.id.btn_custom_exo_player).setOnClickListener(this)
        findViewById<View>(R.id.btn_custom_ijk_player).setOnClickListener(this)
        findViewById<View>(R.id.btn_definition).setOnClickListener(this)
        findViewById<View>(R.id.btn_custom_render_view).setOnClickListener(this)
    }

    override fun onClick(v: View) {
        when (v.id) {
            R.id.btn_fullscreen -> startActivity(Intent(activity, FullScreenActivity::class.java))
            R.id.btn_danmu -> startActivity(Intent(activity, DanmakuActivity::class.java))
            R.id.btn_ad -> startActivity(Intent(activity, ADActivity::class.java))
            R.id.btn_proxy_cache -> startActivity(Intent(activity, CacheActivity::class.java))
            R.id.btn_play_list -> startActivity(Intent(activity, PlayListActivity::class.java))
            R.id.btn_pad -> startActivity(Intent(activity, PadActivity::class.java))
            R.id.btn_custom_exo_player -> startActivity(Intent(activity, CustomExoPlayerActivity::class.java))
            R.id.btn_custom_ijk_player -> startActivity(Intent(activity, CustomIjkPlayerActivity::class.java))
            R.id.btn_definition -> startActivity(Intent(activity, DefinitionPlayerActivity::class.java))
            R.id.btn_custom_render_view -> PlayerActivity.start(
                requireActivity(),
                DataUtil.SAMPLE_URL,
                getString(R.string.str_custom_render_view),
                false,
                true
            )
        }
    }
}
