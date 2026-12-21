package xyz.doikki.dkplayer.fragment.list

import android.content.pm.ActivityInfo
import android.view.View
import android.widget.FrameLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.activity.MainActivity
import xyz.doikki.dkplayer.adapter.VideoRecyclerViewAdapter
import xyz.doikki.dkplayer.adapter.listener.OnItemChildClickListener
import xyz.doikki.dkplayer.bean.VideoBean
import xyz.doikki.dkplayer.fragment.BaseFragment
import xyz.doikki.dkplayer.util.DataUtil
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
 * RecyclerView demo
 */
open class RecyclerViewFragment : BaseFragment(), OnItemChildClickListener {

    protected var mVideos: MutableList<VideoBean> = ArrayList()
    protected lateinit var mAdapter: VideoRecyclerViewAdapter
    protected lateinit var mRecyclerView: RecyclerView
    protected lateinit var mLinearLayoutManager: LinearLayoutManager

    protected lateinit var mVideoView: VideoView
    protected lateinit var mController: StandardVideoController
    protected lateinit var mErrorView: ErrorView
    protected lateinit var mCompleteView: CompleteView
    protected lateinit var mTitleView: TitleView

    /**
     * 当前播放的位置
     */
    protected var mCurPos = -1
    /**
     * 上次播放的位置，用于页面切回来之后恢复播放
     */
    protected var mLastPos = mCurPos

    override fun getLayoutResId(): Int {
        return R.layout.fragment_recycler_view
    }

    override fun initView() {
        super.initView()

        initVideoView()
        //保存进度
//        mVideoView.setProgressManager(ProgressManagerImpl())

        mRecyclerView = findViewById(R.id.rv)
        mLinearLayoutManager = LinearLayoutManager(context)
        mRecyclerView.layoutManager = mLinearLayoutManager
        mAdapter = VideoRecyclerViewAdapter(mVideos)
        mAdapter.setOnItemChildClickListener(this)
        mRecyclerView.adapter = mAdapter
        mRecyclerView.addOnChildAttachStateChangeListener(object : RecyclerView.OnChildAttachStateChangeListener {
            override fun onChildViewAttachedToWindow(view: View) {

            }

            override fun onChildViewDetachedFromWindow(view: View) {
                val playerContainer = view.findViewById<FrameLayout>(R.id.player_container)
                val v = playerContainer.getChildAt(0)
                if (v != null && v === mVideoView && !mVideoView.isFullScreen()) {
                    releaseVideoView()
                }
            }
        })

        val view = findViewById<View>(R.id.add)
        view.visibility = View.VISIBLE
        view.setOnClickListener { mAdapter.addData(DataUtil.getVideoList()) }
    }

    protected open fun initVideoView() {
        mVideoView = VideoView(requireActivity())
        mVideoView.setOnStateChangeListener(object : BaseVideoView.SimpleOnStateChangeListener() {
            override fun onPlayStateChanged(playState: Int) {
                //监听VideoViewManager释放，重置状态
                if (playState == BaseVideoView.STATE_IDLE) {
                    Utils.removeViewFormParent(mVideoView)
                    mLastPos = mCurPos
                    mCurPos = -1
                }
            }
        })
        mController = StandardVideoController(requireActivity())
        mErrorView = ErrorView(requireActivity())
        mController.addControlComponent(mErrorView)
        mCompleteView = CompleteView(requireActivity())
        mController.addControlComponent(mCompleteView)
        mTitleView = TitleView(requireActivity())
        mController.addControlComponent(mTitleView)
        mController.addControlComponent(VodControlView(requireActivity()))
        mController.addControlComponent(GestureView(requireActivity()))
        mController.setEnableOrientation(true)
        mVideoView.setVideoController(mController)
    }

    override fun initData() {
        super.initData()
        val videoList = DataUtil.getVideoList()
        mVideos.addAll(videoList)
        mAdapter.notifyDataSetChanged()
    }

    override fun isLazyLoad(): Boolean {
        return true
    }

    override fun onPause() {
        super.onPause()
        pause()
    }

    /**
     * 由于onPause必须调用super。故增加此方法，
     * 子类将会重写此方法，改变onPause的逻辑
     */
    protected open fun pause() {
        releaseVideoView()
    }

    override fun onResume() {
        super.onResume()
        resume()
    }

    /**
     * 由于onResume必须调用super。故增加此方法，
     * 子类将会重写此方法，改变onResume的逻辑
     */
    protected open fun resume() {
        if (mLastPos == -1)
            return
        if (MainActivity.mCurrentIndex != 1)
            return
        //恢复上次播放的位置
        startPlay(mLastPos)
    }

    /**
     * PrepareView被点击
     */
    override fun onItemChildClick(position: Int) {
        startPlay(position)
    }

    /**
     * 开始播放
     * @param position 列表位置
     */
    protected open fun startPlay(position: Int) {
        if (mCurPos == position) return
        if (mCurPos != -1) {
            releaseVideoView()
        }
        val videoBean = mVideos[position]
        //边播边存
//        mVideoView.setUrl(proxyUrl)

        mVideoView.setUrl(videoBean.getUrl())
        mTitleView.setTitle(videoBean.getTitle())
        val itemView = mLinearLayoutManager.findViewByPosition(position) ?: return
        val viewHolder = itemView.tag as VideoRecyclerViewAdapter.VideoHolder
        //把列表中预置的PrepareView添加到控制器中，注意isDissociate此处只能为true, 请点进去看isDissociate的解释
        mController.addControlComponent(viewHolder.mPrepareView, true)
        Utils.removeViewFormParent(mVideoView)
        viewHolder.mPlayerContainer.addView(mVideoView, 0)
        //播放之前将VideoView添加到VideoViewManager以便在别的页面也能操作它
        getVideoViewManager().add(mVideoView, Tag.LIST)
        mVideoView.start()
        mCurPos = position

    }

    private fun releaseVideoView() {
        mVideoView.release()
        if (mVideoView.isFullScreen()) {
            mVideoView.stopFullScreen()
        }
        val activity = activity
        if (activity != null && activity.requestedOrientation != ActivityInfo.SCREEN_ORIENTATION_PORTRAIT) {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        mCurPos = -1
    }
}
