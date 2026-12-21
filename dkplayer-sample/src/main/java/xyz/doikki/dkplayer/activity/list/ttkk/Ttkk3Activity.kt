package xyz.doikki.dkplayer.activity.list.ttkk

import android.content.Context
import android.content.Intent
import android.view.View
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.activity.BaseActivity
import xyz.doikki.dkplayer.adapter.Ttkk3Adapter
import xyz.doikki.dkplayer.bean.TtkkBean
import xyz.doikki.dkplayer.util.DataUtil
import xyz.doikki.dkplayer.util.Utils
import xyz.doikki.dkplayer.widget.VerticalViewPager
import xyz.doikki.dkplayer.widget.controller.TtkkController
import xyz.doikki.dkplayer.widget.render.TtkkRenderViewFactory
import xyz.doikki.videoplayer.player.VideoView
import xyz.doikki.videoplayer.util.L

/**
 * 模仿yydd短视频，使用ViewPager2实现，(实验性)
 * Created by Doikki on 2019/12/04.
 */
class Ttkk3Activity : BaseActivity<VideoView>() {

    /**
     * 当前播放位置
     */
    private var mCurPos = 0
    private val mVideoList: MutableList<TtkkBean> = ArrayList()
    private lateinit var mTtkk3Adapter: Ttkk3Adapter
    private lateinit var mViewPager: ViewPager2

    private lateinit var mController: TtkkController

    private lateinit var mViewPagerImpl: RecyclerView

    override fun getLayoutResId(): Int {
        return R.layout.activity_ttkk3
    }

    override fun getTitleResId(): Int {
        return R.string.str_ttkk_3
    }

    override fun initView() {
        super.initView()
        setStatusBarTransparent()
        initViewPager()
        initVideoView()

        addData(null)
        val extras = intent
        val index = extras.getIntExtra(KEY_INDEX, 0)

        mViewPager.post {
            if (index == 0) {
                startPlay(0)
            } else {
                mViewPager.setCurrentItem(index, false)
            }
        }
    }

    private fun initVideoView() {
        val videoView = VideoView(this)
        mVideoView = videoView
        videoView.setLooping(true)
        //以下只能二选一，看你的需求
        videoView.setRenderViewFactory(TtkkRenderViewFactory.create())
//        mVideoView.setScreenScaleType(VideoView.SCREEN_SCALE_CENTER_CROP);

        mController = TtkkController(this)
        videoView.setVideoController(mController)
    }

    private fun initViewPager() {
        mViewPager = findViewById(R.id.vp2)
        mViewPager.offscreenPageLimit = 4
        mTtkk3Adapter = Ttkk3Adapter(mVideoList)
        mViewPager.adapter = mTtkk3Adapter
        mViewPager.overScrollMode = View.OVER_SCROLL_NEVER
        mViewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {

            private var mCurItem = 0

            /**
             * VerticalViewPager是否反向滑动
             */
            private var mIsReverseScroll = false

            override fun onPageScrolled(position: Int, positionOffset: Float, positionOffsetPixels: Int) {
                super.onPageScrolled(position, positionOffset, positionOffsetPixels)
                if (position == mCurItem) {
                    return
                }
                mIsReverseScroll = position < mCurItem
            }

            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                if (position == mCurPos) return
                mViewPager.post { startPlay(position) }
            }

            override fun onPageScrollStateChanged(state: Int) {
                super.onPageScrollStateChanged(state)
                if (state == VerticalViewPager.SCROLL_STATE_DRAGGING) {
                    mCurItem = mViewPager.currentItem
                }
            }
        })

        //ViewPage2内部是通过RecyclerView去实现的，它位于ViewPager2的第0个位置
        mViewPagerImpl = mViewPager.getChildAt(0) as RecyclerView
    }

    private fun startPlay(position: Int) {
        val videoView = mVideoView ?: return
        val count = mViewPagerImpl.childCount
        for (i in 0 until count) {
            val itemView = mViewPagerImpl.getChildAt(i)
            val viewHolder = itemView.tag as Ttkk3Adapter.ViewHolder
            if (viewHolder.mPosition == position) {
                videoView.release()
                Utils.removeViewFormParent(videoView)
                val ttkkBean = mVideoList[position]
                val playUrl = ttkkBean.videoDownloadUrl
                L.i("startPlay: position: $position  url: $playUrl")
                videoView.setUrl(playUrl)
                //请点进去看isDissociate的解释
                mController.addControlComponent(viewHolder.mTtkkView, true)
                viewHolder.mPlayerContainer.addView(videoView, 0)
                videoView.start()
                mCurPos = position
                break
            }
        }
    }

    fun addData(view: View?) {
        val size = mVideoList.size
        mVideoList.addAll(DataUtil.getTtkkDataFromAssets(this))
        //使用此方法添加数据，使用notifyDataSetChanged会导致正在播放的视频中断
        mTtkk3Adapter.notifyItemRangeChanged(size, mVideoList.size)
    }

    override fun onDestroy() {
        super.onDestroy()
    }

    companion object {
        private const val KEY_INDEX = "index"

        @JvmStatic
        fun start(context: Context, index: Int) {
            val i = Intent(context, Ttkk3Activity::class.java)
            i.putExtra(KEY_INDEX, index)
            context.startActivity(i)
        }
    }
}
