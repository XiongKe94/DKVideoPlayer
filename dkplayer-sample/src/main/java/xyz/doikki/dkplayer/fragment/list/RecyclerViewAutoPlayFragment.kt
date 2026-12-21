package xyz.doikki.dkplayer.fragment.list

import android.graphics.Rect
import androidx.recyclerview.widget.RecyclerView
import xyz.doikki.dkplayer.adapter.VideoRecyclerViewAdapter
import xyz.doikki.videoplayer.util.L

/**
 * 滑动列表自动播放，仅包含自动播放的逻辑
 */
open class RecyclerViewAutoPlayFragment : RecyclerViewFragment() {

    override fun initView() {
        super.initView()
        mRecyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {

            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                super.onScrollStateChanged(recyclerView, newState)
                if (newState == RecyclerView.SCROLL_STATE_IDLE) { //滚动停止
                    autoPlayVideo(recyclerView)
                }
            }

            private fun autoPlayVideo(view: RecyclerView?) {
                if (view == null) return
                //遍历RecyclerView子控件,如果mPlayerContainer完全可见就开始播放
                val count = view.childCount
                L.d("ChildCount:$count")
                for (i in 0 until count) {
                    val itemView = view.getChildAt(i) ?: continue
                    val holder = itemView.tag as VideoRecyclerViewAdapter.VideoHolder
                    val rect = Rect()
                    holder.mPlayerContainer.getLocalVisibleRect(rect)
                    val height = holder.mPlayerContainer.height
                    if (rect.top == 0 && rect.bottom == height) {
                        startPlay(holder.mPosition)
                        break
                    }
                }
            }
        })
    }

    override fun initData() {
        super.initData()

        mRecyclerView.post {
            //自动播放第一个
            startPlay(0)
        }
    }
}
