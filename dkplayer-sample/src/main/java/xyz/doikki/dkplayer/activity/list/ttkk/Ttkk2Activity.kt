package xyz.doikki.dkplayer.activity.list.ttkk

import android.content.Context
import android.content.Intent
import android.view.View
import androidx.viewpager.widget.ViewPager
import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.activity.BaseActivity
import xyz.doikki.dkplayer.adapter.Ttkk2Adapter
import xyz.doikki.dkplayer.bean.TtkkBean
import xyz.doikki.dkplayer.util.DataUtil
import xyz.doikki.dkplayer.util.Utils
import xyz.doikki.dkplayer.widget.VerticalViewPager
import xyz.doikki.dkplayer.widget.controller.TtkkController
import xyz.doikki.dkplayer.widget.render.TtkkRenderViewFactory
import xyz.doikki.videoplayer.player.VideoView
import xyz.doikki.videoplayer.util.L

/**
 * 模仿yydd短视频，使用VerticalViewPager实现，实现了预加载功能
 * Created by Doikki on 2019/10/13.
 */
class Ttkk2Activity : BaseActivity<VideoView>() {

    /**
     * 当前播放位置
     */
    private var mCurPos = 0
    private val mVideoList: MutableList<TtkkBean> = ArrayList()
    private lateinit var mTtkk2Adapter: Ttkk2Adapter
    private lateinit var mViewPager: VerticalViewPager

    private lateinit var mController: TtkkController

    override fun getLayoutResId(): Int {
        return R.layout.activity_ttkk2
    }

    override fun getTitleResId(): Int {
        return R.string.str_ttkk_2
    }

    override fun initView() {
        super.initView()
        setStatusBarTransparent()
        initViewPager()
        initVideoView()

        addData(null)
        val extras = intent
        val index = extras.getIntExtra(KEY_INDEX, 0)
        mViewPager.setCurrentItem(index)

        mViewPager.post { startPlay(index) }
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
        mViewPager = findViewById(R.id.vvp)
        mViewPager.setOffscreenPageLimit(4)
        mTtkk2Adapter = Ttkk2Adapter(mVideoList)
        mViewPager.setAdapter(mTtkk2Adapter)
        mViewPager.overScrollMode = View.OVER_SCROLL_NEVER
        mViewPager.setOnPageChangeListener(object : ViewPager.SimpleOnPageChangeListener() {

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
                startPlay(position)
            }

            override fun onPageScrollStateChanged(state: Int) {
                super.onPageScrollStateChanged(state)
                if (state == VerticalViewPager.SCROLL_STATE_DRAGGING) {
                    mCurItem = mViewPager.getCurrentItem()
                }
            }
        })
    }

    private fun startPlay(position: Int) {
        val videoView = mVideoView ?: return
        val count = mViewPager.childCount
        for (i in 0 until count) {
            val itemView = mViewPager.getChildAt(i)
            val viewHolder = itemView.tag as Ttkk2Adapter.ViewHolder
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
        mVideoList.addAll(DataUtil.getTtkkDataFromAssets(this))
        mTtkk2Adapter.notifyDataSetChanged()
    }

    override fun onDestroy() {
        super.onDestroy()
    }

    companion object {
        private const val KEY_INDEX = "index"

        @JvmStatic
        fun start(context: Context, index: Int) {
            val i = Intent(context, Ttkk2Activity::class.java)
            i.putExtra(KEY_INDEX, index)
            context.startActivity(i)
        }
    }
}
