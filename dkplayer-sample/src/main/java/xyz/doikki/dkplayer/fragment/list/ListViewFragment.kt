package xyz.doikki.dkplayer.fragment.list

import android.content.pm.ActivityInfo
import android.view.View
import android.widget.AbsListView
import android.widget.FrameLayout
import android.widget.ListView
import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.adapter.VideoListViewAdapter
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
 * ListView demo，不推荐，建议使用[RecyclerViewFragment]
 */
open class ListViewFragment : BaseFragment(), OnItemChildClickListener {

    private val mVideos: MutableList<VideoBean> = ArrayList()
    private lateinit var mAdapter: VideoListViewAdapter

    private lateinit var mVideoView: VideoView
    private lateinit var mController: StandardVideoController
    private var mCurPosition = -1
    private lateinit var mTitleView: TitleView

    override fun getLayoutResId(): Int {
        return R.layout.fragment_list_view
    }

    override fun initView() {
        super.initView()
        mVideoView = VideoView(requireActivity())
        mVideoView.setOnStateChangeListener(object : BaseVideoView.SimpleOnStateChangeListener() {
            override fun onPlayStateChanged(playState: Int) {
                if (playState == BaseVideoView.STATE_IDLE) {
                    Utils.removeViewFormParent(mVideoView)
                    mCurPosition = -1
                }
            }
        })
        mController = StandardVideoController(requireActivity())
        mController.addControlComponent(ErrorView(requireActivity()))
        mController.addControlComponent(CompleteView(requireActivity()))
        mController.addControlComponent(GestureView(requireActivity()))
        mTitleView = TitleView(requireActivity())
        mController.addControlComponent(mTitleView)
        mController.addControlComponent(VodControlView(requireActivity()))
        mController.setEnableOrientation(true)
        mVideoView.setVideoController(mController)

        val listView = findViewById<ListView>(R.id.lv)
        mAdapter = VideoListViewAdapter(mVideos)
        mAdapter.setOnItemChildClickListener(this)
        listView.adapter = mAdapter
        listView.setOnScrollListener(object : AbsListView.OnScrollListener {

            private var firstView: View? = null //记录当前屏幕中第一个可见的item对象
            private var lastView: View? = null //记录当前屏幕中最后个可见的item对象
            private var lastFirstVisibleItem = 0 //记录当前屏幕中第一个可见的item的position
            private var lastVisibleItem = 0 // 记录屏幕中最后一个可见的item的position
            private var scrollFlag = false // 记录滑动状态

            override fun onScrollStateChanged(view: AbsListView, scrollState: Int) {
                when (scrollState) {
                    AbsListView.OnScrollListener.SCROLL_STATE_IDLE -> scrollFlag = false
                    AbsListView.OnScrollListener.SCROLL_STATE_TOUCH_SCROLL -> scrollFlag = true
                    AbsListView.OnScrollListener.SCROLL_STATE_FLING -> scrollFlag = true
                }

            }

            override fun onScroll(view: AbsListView, firstVisibleItem: Int, visibleItemCount: Int, totalItemCount: Int) {
                if (scrollFlag) { // 避免不必要的执行
                    //如果记录的 屏幕中第一个可见的item的position 已经小于当前屏幕中第一个可见item的position，表示item已经完全滑出屏幕了
                    //这种情况一般出现在ListView上滑的时候，故此时我们可以把firstView上的播放器停止
                    if (lastFirstVisibleItem < firstVisibleItem) {
                        gcView(firstView)
                        //通过firstVisibleItem + visibleItemCount - 1我们可以得到当前屏幕上最后一个item的position
                        //如果屏幕中最后一个可见的item的position已经大于当前屏幕上最后一个item的position，表示item已经完全滑出屏幕了
                        //这种情况一般出现在ListView下滑的时候，故此时我们可以把lastView上的播放器停止
                    } else if (lastVisibleItem > firstVisibleItem + visibleItemCount - 1) {
                        gcView(lastView)
                    }
                    lastFirstVisibleItem = firstVisibleItem
                    lastVisibleItem = firstVisibleItem + visibleItemCount - 1
                    firstView = view.getChildAt(0)
                    lastView = view.getChildAt(visibleItemCount - 1)
                }
            }

            private fun gcView(gcView: View?) {
                if (gcView != null) {
                    val playerContainer = gcView.findViewById<FrameLayout>(R.id.player_container)
                    val view = playerContainer.getChildAt(0)
                    if (view != null && view === mVideoView && !mVideoView.isFullScreen()) {
                        releaseVideoView()
                    }
                }
            }
        })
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
        releaseVideoView()
    }

    override fun onResume() {
        super.onResume()
        mVideoView.resume()
    }

    override fun onItemChildClick(position: Int) {
        if (mCurPosition == position) return
        if (mCurPosition != -1) {
            releaseVideoView()
        }
        val videoBean = mVideos[position]
        mVideoView.setUrl(videoBean.getUrl())
        mTitleView.setTitle(videoBean.getTitle())
        val itemView = mAdapter.getItemView(position) ?: return
        val viewHolder = itemView.tag as VideoListViewAdapter.ViewHolder
        //请点进去看isDissociate的解释
        mController.addControlComponent(viewHolder.mPrepareView, true)
        Utils.removeViewFormParent(mVideoView)
        viewHolder.mPlayerContainer.addView(mVideoView, 0)
        //播放之前将VideoView添加到VideoViewManager以便在别的页面也能操作它
        getVideoViewManager().add(mVideoView, Tag.LIST)
        mVideoView.start()
        mCurPosition = position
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
        mCurPosition = -1
    }
}
