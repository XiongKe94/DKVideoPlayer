package xyz.doikki.dkplayer.activity.pip

import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Build
import android.provider.Settings
import android.view.View
import androidx.core.net.toUri
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.activity.BaseActivity
import xyz.doikki.dkplayer.adapter.VideoRecyclerViewAdapter
import xyz.doikki.dkplayer.adapter.listener.OnItemChildClickListener
import xyz.doikki.dkplayer.bean.VideoBean
import xyz.doikki.dkplayer.util.DataUtil
import xyz.doikki.dkplayer.util.PIPManager
import xyz.doikki.dkplayer.util.Tag
import xyz.doikki.dkplayer.util.Utils
import xyz.doikki.videocontroller.StandardVideoController
import xyz.doikki.videocontroller.component.CompleteView
import xyz.doikki.videocontroller.component.ErrorView
import xyz.doikki.videocontroller.component.GestureView
import xyz.doikki.videocontroller.component.TitleView
import xyz.doikki.videocontroller.component.VodControlView
import xyz.doikki.videoplayer.player.BaseVideoView
import xyz.doikki.videoplayer.player.VideoView

/**
 * 悬浮播放终极版
 * Created by Doikki on 2017/5/31.
 */
class PIPListActivity : BaseActivity<VideoView>(), OnItemChildClickListener {

    private lateinit var mPIPManager: PIPManager

    /**
     * 注意：此处为本页面私有的 VideoView（来自 VideoViewManager），不赋值给 BaseActivity 的 mVideoView，
     * 与原 Java 代码中同名私有字段遮蔽父类字段的行为一致
     */
    private lateinit var mPipVideoView: VideoView
    private lateinit var mController: StandardVideoController
    private lateinit var mVideos: MutableList<VideoBean>
    private lateinit var mLinearLayoutManager: LinearLayoutManager
    private lateinit var mTitleView: TitleView

    override fun getTitleResId(): Int {
        return R.string.str_pip_in_list
    }

    override fun getLayoutResId(): Int {
        return R.layout.fragment_recycler_view
    }

    override fun initView() {
        mPIPManager = PIPManager.getInstance()
        mPipVideoView = getVideoViewManager().get(Tag.PIP)!!
        mController = StandardVideoController(this)
        addControlComponent()

        initRecyclerView()
    }

    private fun addControlComponent() {
        val completeView = CompleteView(this)
        val errorView = ErrorView(this)
        mTitleView = TitleView(this)
        mController.addControlComponent(completeView, errorView, mTitleView)
        mController.addControlComponent(VodControlView(this))
        mController.addControlComponent(GestureView(this))
    }

    private fun initRecyclerView() {
        val recyclerView = findViewById<RecyclerView>(R.id.rv)
        mLinearLayoutManager = LinearLayoutManager(this)
        recyclerView.layoutManager = mLinearLayoutManager
        mVideos = DataUtil.getVideoList()
        val adapter = VideoRecyclerViewAdapter(mVideos)
        adapter.setOnItemChildClickListener(this)
        recyclerView.adapter = adapter
        recyclerView.addOnChildAttachStateChangeListener(object : RecyclerView.OnChildAttachStateChangeListener {
            override fun onChildViewAttachedToWindow(view: View) {
                val holder = view.tag as VideoRecyclerViewAdapter.VideoHolder
                val position = holder.mPosition
                if (position == mPIPManager.getPlayingPosition()) {
                    startPlay(position, false)
                }
            }

            override fun onChildViewDetachedFromWindow(view: View) {
                val holder = view.tag as VideoRecyclerViewAdapter.VideoHolder
                val position = holder.mPosition
                if (position == mPIPManager.getPlayingPosition()) {
                    startFloatWindow()
                    mController.setPlayState(BaseVideoView.STATE_IDLE)
                }
            }
        })
    }

    private fun startFloatWindow() {
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, "package:$packageName".toUri())
            @Suppress("DEPRECATION")
            startActivityForResult(intent, 10000)
        } else {
            mPIPManager.startFloatWindow()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (requestCode == 10000 && Settings.canDrawOverlays(this)) {
                mPIPManager.startFloatWindow()
            }
        }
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

    override fun onItemChildClick(position: Int) {
        startPlay(position, true)
    }

    /**
     * 开始播放
     *
     * @param position 列表位置
     */
    protected fun startPlay(position: Int, isRelease: Boolean) {
        if (mPIPManager.isStartFloatWindow())
            mPIPManager.stopFloatWindow()
        if (mPIPManager.getPlayingPosition() != -1 && isRelease) {
            releaseVideoView()
        }
        val videoBean = mVideos[position]
        mPipVideoView.setUrl(videoBean.getUrl())
        mTitleView.setTitle(videoBean.getTitle())
        val itemView = mLinearLayoutManager.findViewByPosition(position) ?: return
        //注意：要先设置控制才能去设置控制器的状态。
        mPipVideoView.setVideoController(mController)
        mController.setPlayState(mPipVideoView.getCurrentPlayState())

        val viewHolder = itemView.tag as VideoRecyclerViewAdapter.VideoHolder
        //把列表中预置的PrepareView添加到控制器中，注意isDissociate此处只能为true。请点进去看isDissociate的解释
        mController.addControlComponent(viewHolder.mPrepareView, true)
        Utils.removeViewFormParent(mPipVideoView)
        viewHolder.mPlayerContainer.addView(mPipVideoView, 0)
        mPipVideoView.start()
        mPIPManager.setPlayingPosition(position)
    }

    private fun releaseVideoView() {
        mPipVideoView.release()
        if (mPipVideoView.isFullScreen()) {
            mPipVideoView.stopFullScreen()
        }
        if (requestedOrientation != ActivityInfo.SCREEN_ORIENTATION_PORTRAIT) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        mPIPManager.setPlayingPosition(-1)
    }
}
