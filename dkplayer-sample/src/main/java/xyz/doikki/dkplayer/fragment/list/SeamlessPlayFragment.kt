package xyz.doikki.dkplayer.fragment.list

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.transition.Transition
import androidx.annotation.RequiresApi
import androidx.core.app.ActivityCompat
import androidx.core.app.ActivityOptionsCompat
import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.activity.list.DetailActivity
import xyz.doikki.dkplayer.adapter.VideoRecyclerViewAdapter
import xyz.doikki.dkplayer.adapter.listener.OnItemClickListener
import xyz.doikki.dkplayer.util.IntentKeys
import xyz.doikki.dkplayer.util.Tag
import xyz.doikki.dkplayer.util.Utils
import xyz.doikki.videoplayer.player.BaseVideoView

/**
 * 无缝播放
 */
open class SeamlessPlayFragment : RecyclerViewAutoPlayFragment() {

    private var mSkipToDetail = false

    override fun getLayoutResId(): Int {
        return R.layout.fragment_recycler_view
    }

    override fun initView() {
        super.initView()

        //提前添加到VideoViewManager，供详情使用
        getVideoViewManager().add(mVideoView, Tag.SEAMLESS)

        mAdapter.setOnItemClickListener(OnItemClickListener { position ->
            mSkipToDetail = true
            val intent = Intent(activity, DetailActivity::class.java)
            val bundle = Bundle()
            val videoBean = mVideos[position]
            if (mCurPos == position) {
                //需要无缝播放
                bundle.putBoolean(IntentKeys.SEAMLESS_PLAY, true)
                bundle.putString(IntentKeys.TITLE, videoBean.getTitle())
            } else {
                //无需无缝播放，把相应数据传到详情页
                mVideoView.release()
                //需要把控制器还原
                mController.setPlayState(BaseVideoView.STATE_IDLE)
                bundle.putBoolean(IntentKeys.SEAMLESS_PLAY, false)
                bundle.putString(IntentKeys.URL, videoBean.getUrl())
                bundle.putString(IntentKeys.TITLE, videoBean.getTitle())
                mCurPos = position
            }
            intent.putExtras(bundle)
            val sharedView = mLinearLayoutManager.findViewByPosition(position)
                ?.findViewById<android.view.View>(R.id.player_container)
                ?: return@OnItemClickListener
            //使用共享元素动画
            val options = ActivityOptionsCompat
                .makeSceneTransitionAnimation(requireActivity(), sharedView, DetailActivity.VIEW_NAME_PLAYER_CONTAINER)
            ActivityCompat.startActivity(requireActivity(), intent, options.toBundle())
        })
    }

    override fun startPlay(position: Int) {
        mVideoView.setVideoController(mController)
        super.startPlay(position)
    }

    override fun pause() {
        if (!mSkipToDetail) {
            super.pause()
        }
    }

    override fun resume() {
        if (mSkipToDetail) {
            mSkipToDetail = false
        } else {
            super.resume()
        }
    }

    override fun onStart() {
        super.onStart()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP || !addTransitionListener()) {
            restoreVideoView()
        }
    }

    @RequiresApi(21)
    private fun addTransitionListener(): Boolean {
        val transition = activity?.window?.sharedElementExitTransition
        if (transition != null) {
            transition.addListener(object : Transition.TransitionListener {
                override fun onTransitionEnd(transition: Transition) {
                    restoreVideoView()
                    transition.removeListener(this)
                }

                override fun onTransitionStart(transition: Transition) {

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

    private fun restoreVideoView() {
        //还原播放器
        val itemView = mLinearLayoutManager.findViewByPosition(mCurPos) ?: return
        val viewHolder = itemView.tag as VideoRecyclerViewAdapter.VideoHolder
        mVideoView = getVideoViewManager().get(Tag.SEAMLESS) ?: return
        Utils.removeViewFormParent(mVideoView)
        viewHolder.mPlayerContainer.addView(mVideoView, 0)
        // 请点进去看isDissociate的解释
        mController.addControlComponent(viewHolder.mPrepareView, true)
        mController.setPlayState(mVideoView.getCurrentPlayState())
        mController.setPlayerState(mVideoView.getCurrentPlayerState())

        mRecyclerView.postDelayed({ mVideoView.setVideoController(mController) }, 100)
    }
}
