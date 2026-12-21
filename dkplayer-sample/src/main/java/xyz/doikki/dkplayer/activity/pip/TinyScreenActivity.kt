package xyz.doikki.dkplayer.activity.pip

import android.content.pm.ActivityInfo
import android.view.View
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.activity.BaseActivity
import xyz.doikki.dkplayer.adapter.VideoRecyclerViewAdapter
import xyz.doikki.dkplayer.adapter.listener.OnItemChildClickListener
import xyz.doikki.dkplayer.bean.VideoBean
import xyz.doikki.dkplayer.util.DataUtil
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
 * 小窗播放
 * Created by Doikki on 2017/5/31.
 */
class TinyScreenActivity : BaseActivity<VideoView>(), OnItemChildClickListener {

    private lateinit var mController: StandardVideoController
    private lateinit var mVideos: MutableList<VideoBean>
    private lateinit var mLinearLayoutManager: LinearLayoutManager
    private lateinit var mTitleView: TitleView
    private var mCurPos = -1

    override fun getTitleResId(): Int {
        return R.string.str_tiny_screen
    }

    override fun getLayoutResId(): Int {
        return R.layout.fragment_recycler_view
    }

    override fun initView() {
        val videoView = VideoView(this)
        mVideoView = videoView
        videoView.setOnStateChangeListener(object : BaseVideoView.SimpleOnStateChangeListener() {
            override fun onPlayStateChanged(playState: Int) {
                if (playState == BaseVideoView.STATE_PLAYBACK_COMPLETED) {
                    if (videoView.isTinyScreen()) {
                        videoView.stopTinyScreen()
                        releaseVideoView()
                    }
                }
            }
        })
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
                if (position == mCurPos) {
                    startPlay(position, false)
                }
            }

            override fun onChildViewDetachedFromWindow(view: View) {
                val holder = view.tag as VideoRecyclerViewAdapter.VideoHolder
                val position = holder.mPosition
                val videoView = mVideoView ?: return
                if (position == mCurPos && !videoView.isFullScreen()) {
                    videoView.startTinyScreen()
                    videoView.setVideoController(null)
                    mController.setPlayState(BaseVideoView.STATE_IDLE)
                }
            }
        })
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
        val videoView = mVideoView ?: return
        if (videoView.isTinyScreen())
            videoView.stopTinyScreen()
        if (mCurPos != -1 && isRelease) {
            releaseVideoView()
        }
        val videoBean = mVideos[position]
        videoView.setUrl(videoBean.getUrl())
        mTitleView.setTitle(videoBean.getTitle())
        val itemView = mLinearLayoutManager.findViewByPosition(position) ?: return
        //注意：要先设置控制才能去设置控制器的状态。
        videoView.setVideoController(mController)
        mController.setPlayState(videoView.getCurrentPlayState())

        val viewHolder = itemView.tag as VideoRecyclerViewAdapter.VideoHolder
        //把列表中预置的PrepareView添加到控制器中，注意isDissociate此处只能为true。请点进去看isDissociate的解释
        mController.addControlComponent(viewHolder.mPrepareView, true)
        Utils.removeViewFormParent(videoView)
        viewHolder.mPlayerContainer.addView(videoView, 0)
        videoView.start()
        mCurPos = position
    }

    private fun releaseVideoView() {
        val videoView = mVideoView ?: return
        videoView.release()
        if (videoView.isFullScreen()) {
            videoView.stopFullScreen()
        }
        if (requestedOrientation != ActivityInfo.SCREEN_ORIENTATION_PORTRAIT) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        mCurPos = -1
    }
}
