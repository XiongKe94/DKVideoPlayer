@file:Suppress("DEPRECATION")

package xyz.doikki.dkplayer.activity.list.ttkk

import android.content.Context
import android.content.Intent
import androidx.recyclerview.widget.OrientationHelper
import androidx.recyclerview.widget.RecyclerView
import android.view.View
import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.activity.BaseActivity
import xyz.doikki.dkplayer.adapter.TtkkAdapter
import xyz.doikki.dkplayer.bean.TtkkBean
import xyz.doikki.dkplayer.util.DataUtil
import xyz.doikki.dkplayer.util.Utils
import xyz.doikki.dkplayer.widget.controller.TtkkController
import xyz.doikki.dkplayer.widget.render.TtkkRenderViewFactory
import xyz.doikki.videoplayer.player.VideoView
import xyz.doikki.videoplayer.util.L

/**
 * 模仿yydd短视频, 使用RecyclerView实现
 * Created by Doikki on 2018/1/6.
 * @deprecated 推荐 [Ttkk2Activity]
 */
@Deprecated("推荐 Ttkk2Activity")
class TtkkActivity : BaseActivity<VideoView>() {

    private lateinit var mController: TtkkController
    private var mCurPos = 0
    private lateinit var mRecyclerView: RecyclerView
    private val mVideoList: MutableList<TtkkBean> = ArrayList()
    private lateinit var mTtkkAdapter: TtkkAdapter

    private var mIndex = 0

    override fun getTitleResId(): Int {
        return R.string.str_ttkk_1
    }

    override fun getLayoutResId(): Int {
        return R.layout.activity_ttkk
    }

    override fun initView() {
        super.initView()
        setStatusBarTransparent()
        val videoView = VideoView(this)
        mVideoView = videoView
        //以下只能二选一，看你的需求
        videoView.setRenderViewFactory(TtkkRenderViewFactory.create())
//        mVideoView.setScreenScaleType(VideoView.SCREEN_SCALE_CENTER_CROP);
        videoView.setLooping(true)
        mController = TtkkController(this)
        videoView.setVideoController(mController)

        initRecyclerView()

        addData(null)

        val extras = intent
        mIndex = extras.getIntExtra(KEY_INDEX, 0)
        mRecyclerView.scrollToPosition(mIndex)
    }

    private fun initRecyclerView() {
        mRecyclerView = findViewById(R.id.rv)

        mTtkkAdapter = TtkkAdapter(mVideoList)
        val layoutManager = ViewPagerLayoutManager(this, OrientationHelper.VERTICAL)

        mRecyclerView.layoutManager = layoutManager
        mRecyclerView.adapter = mTtkkAdapter
        layoutManager.setOnViewPagerListener(object : OnViewPagerListener {
            override fun onInitComplete() {
                //自动播放第index条
                startPlay(mIndex)
            }

            override fun onPageRelease(isNext: Boolean, position: Int) {
                if (mCurPos == position) {
                    mVideoView?.release()
                }
            }

            override fun onPageSelected(position: Int, isBottom: Boolean) {
                if (mCurPos == position) return
                startPlay(position)
            }
        })
    }

    private fun startPlay(position: Int) {
        val videoView = mVideoView ?: return
        val itemView = mRecyclerView.getChildAt(0)
        val viewHolder = itemView.tag as TtkkAdapter.VideoHolder
        videoView.release()
        Utils.removeViewFormParent(videoView)
        val item = mVideoList[position]
        val playUrl = item.videoDownloadUrl
        L.i("startPlay: position: $position  url: $playUrl")
        videoView.setUrl(playUrl)
        //请点进去看isDissociate的解释
        mController.addControlComponent(viewHolder.mTtkkView, true)
        viewHolder.mPlayerContainer.addView(videoView, 0)
        videoView.start()
        mCurPos = position
    }

    fun addData(view: View?) {
        mVideoList.addAll(DataUtil.getTtkkDataFromAssets(this))
        mTtkkAdapter.notifyDataSetChanged()
    }

    companion object {
        private const val KEY_INDEX = "index"

        @JvmStatic
        fun start(context: Context, index: Int) {
            val i = Intent(context, TtkkActivity::class.java)
            i.putExtra(KEY_INDEX, index)
            context.startActivity(i)
        }
    }
}
