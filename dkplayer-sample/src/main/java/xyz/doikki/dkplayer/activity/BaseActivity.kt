package xyz.doikki.dkplayer.activity

import android.annotation.SuppressLint
import android.os.Build
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import xyz.doikki.dkplayer.R
import xyz.doikki.videoplayer.player.BaseVideoView
import xyz.doikki.videoplayer.player.VideoViewManager

/**
 * 页面以及播放器共有逻辑封装
 * @param <T>
 */
@SuppressLint("Registered")
open class BaseActivity<T : BaseVideoView<*>> : AppCompatActivity() {

    @JvmField
    protected var mVideoView: T? = null

    protected open fun getTitleResId(): Int {
        return R.string.app_name
    }

    protected open fun getLayoutResId(): Int {
        return 0
    }

    protected open fun getContentView(): View? {
        return null
    }

    protected open fun enableBack(): Boolean {
        return true
    }

    protected open fun getVideoViewManager(): VideoViewManager {
        return VideoViewManager.instance()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (getLayoutResId() != 0) {
            setContentView(getLayoutResId())
        } else {
            val contentView = getContentView()
            if (contentView != null) {
                setContentView(contentView)
            }
        }

        //标题栏设置
        val actionBar = supportActionBar
        if (actionBar != null) {
            actionBar.setTitle(getTitleResId())
            if (enableBack()) {
                actionBar.setDisplayHomeAsUpEnabled(true)
            }
        }

        initView()
    }

    protected open fun setTitle(title: String?) {
        val actionBar = supportActionBar
        if (actionBar != null) {
            actionBar.title = title
        }
    }

    protected open fun initView() {
    }

    /**
     * 把状态栏设成透明
     */
    @Suppress("DEPRECATION")
    protected open fun setStatusBarTransparent() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            val decorView = window.decorView
            decorView.setOnApplyWindowInsetsListener { v, insets ->
                val defaultInsets = v.onApplyWindowInsets(insets)
                defaultInsets.replaceSystemWindowInsets(
                    defaultInsets.systemWindowInsetLeft,
                    0,
                    defaultInsets.systemWindowInsetRight,
                    defaultInsets.systemWindowInsetBottom
                )
            }
            ViewCompat.requestApplyInsets(decorView)
            window.statusBarColor = ContextCompat.getColor(this, android.R.color.transparent)
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
        }
        return super.onOptionsItemSelected(item)
    }

    override fun onResume() {
        super.onResume()
        mVideoView?.resume()
    }

    override fun onPause() {
        super.onPause()
        mVideoView?.pause()
    }

    override fun onDestroy() {
        super.onDestroy()
        mVideoView?.release()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        val videoView = mVideoView
        if (videoView == null || !videoView.onBackPressed()) {
            super.onBackPressed()
        }
    }
}
