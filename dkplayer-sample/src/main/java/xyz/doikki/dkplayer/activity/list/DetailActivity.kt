package xyz.doikki.dkplayer.activity.list

import android.os.Build
import android.transition.Transition
import android.view.MenuItem
import android.widget.FrameLayout
import androidx.annotation.RequiresApi
import androidx.core.view.ViewCompat
import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.activity.BaseActivity
import xyz.doikki.dkplayer.util.IntentKeys
import xyz.doikki.dkplayer.util.Tag
import xyz.doikki.dkplayer.util.Utils
import xyz.doikki.videocontroller.StandardVideoController
import xyz.doikki.videoplayer.player.VideoView

class DetailActivity : BaseActivity<VideoView>() {

    companion object {
        const val VIEW_NAME_PLAYER_CONTAINER = "player_container"
    }

    private lateinit var mPlayerContainer: FrameLayout

    override fun getTitleResId(): Int {
        return R.string.str_seamless_play
    }

    override fun getLayoutResId(): Int {
        return R.layout.activity_detail
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            @Suppress("DEPRECATION")
            onBackPressed()
        }
        return true
    }

    override fun initView() {
        super.initView()
        mPlayerContainer = findViewById(R.id.player_container)
        ViewCompat.setTransitionName(mPlayerContainer, VIEW_NAME_PLAYER_CONTAINER)

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP || !addTransitionListener()) {
            initVideoView()
        }
    }

    private fun initVideoView() {
        //拿到VideoView实例
        val videoView: VideoView = getVideoViewManager().get(Tag.SEAMLESS)!!
        mVideoView = videoView
        //如果已经添加到某个父容器，就将其移除
        Utils.removeViewFormParent(videoView)
        //把播放器添加到页面的容器中
        mPlayerContainer.addView(videoView)
        //设置新的控制器
        val controller = StandardVideoController(this@DetailActivity)
        videoView.setVideoController(controller)

        val intent = this.intent
        val seamlessPlay = intent.getBooleanExtra(IntentKeys.SEAMLESS_PLAY, false)
        val title = intent.getStringExtra(IntentKeys.TITLE)
        controller.addDefaultControlComponent(title, false)
        if (seamlessPlay) {
            //无缝播放需还原Controller状态
            controller.setPlayState(videoView.getCurrentPlayState())
            controller.setPlayerState(videoView.getCurrentPlayerState())
        } else {
            //不是无缝播放的情况
            val url = intent.getStringExtra(IntentKeys.URL)
            videoView.setUrl(url)
            videoView.start()
        }
    }

    @RequiresApi(21)
    private fun addTransitionListener(): Boolean {
        val transition = window.sharedElementEnterTransition

        if (transition != null) {
            transition.addListener(object : Transition.TransitionListener {
                override fun onTransitionEnd(transition: Transition) {
                    transition.removeListener(this)
                }

                override fun onTransitionStart(transition: Transition) {
                    initVideoView()
                }

                override fun onTransitionCancel(transition: Transition) {
                    transition.removeListener(this)
                }

                override fun onTransitionPause(transition: Transition) {
                }

                override fun onTransitionResume(transition: Transition) {
                }
            })
            return true
        }
        return false
    }

    override fun onPause() {
        if (isFinishing) {
            //移除Controller
            mVideoView?.setVideoController(null)
            //将VideoView置空，其目的是不执行 super.onPause(); 和 super.onDestroy(); 中的代码
            mVideoView = null
        }
        super.onPause()
    }
}
