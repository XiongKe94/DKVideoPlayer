package xyz.doikki.dkplayer.activity.api

import android.os.Bundle
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.util.DataUtil
import xyz.doikki.videocontroller.StandardVideoController
import xyz.doikki.videoplayer.player.VideoView

/**
 * 多开
 */
class ParallelPlayActivity : AppCompatActivity() {

    private val mVideoViews: MutableList<VideoView> = ArrayList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_parallel_play)
        val actionBar = supportActionBar
        if (actionBar != null) {
            actionBar.setTitle(R.string.str_multi_player)
            actionBar.setDisplayHomeAsUpEnabled(true)
        }

        val player1 = findViewById<VideoView>(R.id.player_1)
        player1.setUrl(VOD_URL_1)

        //必须设置
        player1.setEnableAudioFocus(false)
        val controller1 = StandardVideoController(this)
        controller1.addDefaultControlComponent(getString(R.string.str_multi_player), false)
        player1.setVideoController(controller1)
        mVideoViews.add(player1)

        val player2 = findViewById<VideoView>(R.id.player_2)
        player2.setUrl(VOD_URL_2)
        //必须设置
        player2.setEnableAudioFocus(false)
        val controller2 = StandardVideoController(this)
        controller2.addDefaultControlComponent(getString(R.string.str_multi_player), false)
        player2.setVideoController(controller2)
        mVideoViews.add(player2)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
        }
        return super.onOptionsItemSelected(item)
    }

    override fun onPause() {
        super.onPause()
        for (vv in mVideoViews) {
            vv.pause()
        }
    }

    override fun onResume() {
        super.onResume()
        for (vv in mVideoViews) {
            vv.resume()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        for (vv in mVideoViews) {
            vv.release()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        for (vv in mVideoViews) {
            if (vv.onBackPressed())
                return
        }
        super.onBackPressed()
    }

    companion object {
        private const val VOD_URL_1 = "http://vfx.mtime.cn/Video/2019/03/18/mp4/190318231014076505.mp4"
        private val VOD_URL_2: String = DataUtil.SAMPLE_URL
    }
}
