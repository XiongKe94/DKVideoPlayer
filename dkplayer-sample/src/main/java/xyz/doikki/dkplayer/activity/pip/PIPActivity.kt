package xyz.doikki.dkplayer.activity.pip

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.MenuItem
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import com.bumptech.glide.Glide
import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.activity.BaseActivity
import xyz.doikki.dkplayer.util.DataUtil
import xyz.doikki.dkplayer.util.PIPManager
import xyz.doikki.dkplayer.util.Tag
import xyz.doikki.videocontroller.StandardVideoController
import xyz.doikki.videoplayer.player.VideoView

class PIPActivity : BaseActivity<VideoView>() {

    private lateinit var mPIPManager: PIPManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pip)
        val actionBar = supportActionBar
        if (actionBar != null) {
            actionBar.setTitle(R.string.str_pip_demo)
            actionBar.setDisplayHomeAsUpEnabled(true)
        }
        val playerContainer = findViewById<FrameLayout>(R.id.player_container)
        mPIPManager = PIPManager.getInstance()
        val videoView: VideoView = getVideoViewManager().get(Tag.PIP)!!
        val controller = StandardVideoController(this)
        controller.addDefaultControlComponent(getString(R.string.str_pip), false)
        videoView.setVideoController(controller)
        if (mPIPManager.isStartFloatWindow()) {
            mPIPManager.stopFloatWindow()
            controller.setPlayerState(videoView.getCurrentPlayerState())
            controller.setPlayState(videoView.getCurrentPlayState())
        } else {
            mPIPManager.setActClass(PIPActivity::class.java)
            val thumb = controller.findViewById<ImageView>(R.id.thumb)
            Glide.with(this)
                .load("http://sh.people.com.cn/NMediaFile/2016/0112/LOCAL201601121344000138197365721.jpg")
                .placeholder(android.R.color.darker_gray)
                .into(thumb)
            videoView.setUrl(DataUtil.SAMPLE_URL)
        }
        playerContainer.addView(videoView)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
        }
        return super.onOptionsItemSelected(item)
    }

    override fun onPause() {
        super.onPause()
        mPIPManager.pause()
    }

    override fun onResume() {
        super.onResume()
        mPIPManager.resume()
    }

    override fun onDestroy() {
        super.onDestroy()
        mPIPManager.reset()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (mPIPManager.onBackPress()) return
        super.onBackPressed()
    }

    fun startFloatWindow(view: View?) {
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            @Suppress("DEPRECATION")
            startActivityForResult(intent, 10000)
        } else {
            mPIPManager.startFloatWindow()
            mPIPManager.resume()
            finish()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (requestCode == 10000 && Settings.canDrawOverlays(this)) {
                mPIPManager.startFloatWindow()
                mPIPManager.resume()
                finish()
            }
        }
    }
}
