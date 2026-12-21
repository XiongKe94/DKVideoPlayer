@file:Suppress("DEPRECATION")

package xyz.doikki.dkplayer.activity.list.ttkk

import android.content.Context
import android.view.View
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.PagerSnapHelper
import androidx.recyclerview.widget.RecyclerView

@Deprecated("Deprecated")
open class ViewPagerLayoutManager @JvmOverloads constructor(
    context: Context?,
    orientation: Int,
    reverseLayout: Boolean = false
) : LinearLayoutManager(context, orientation, reverseLayout), RecyclerView.OnChildAttachStateChangeListener {

    private val mPagerSnapHelper: PagerSnapHelper = PagerSnapHelper()
    private var mOnViewPagerListener: OnViewPagerListener? = null
    private var mDrift = 0 //位移，用来判断移动方向

    override fun onAttachedToWindow(recyclerView: RecyclerView) {
        super.onAttachedToWindow(recyclerView)
        mPagerSnapHelper.attachToRecyclerView(recyclerView)
        recyclerView.addOnChildAttachStateChangeListener(this)
    }

    override fun onScrollStateChanged(state: Int) {
        if (state == RecyclerView.SCROLL_STATE_IDLE) {
            val viewIdle = mPagerSnapHelper.findSnapView(this@ViewPagerLayoutManager) ?: return
            val positionIdle = getPosition(viewIdle)
            if (mOnViewPagerListener != null && childCount == 1) {
                mOnViewPagerListener?.onPageSelected(positionIdle, positionIdle == itemCount - 1)
            }
        }
    }

    /**
     * 监听竖直方向的相对偏移量
     */
    override fun scrollVerticallyBy(dy: Int, recycler: RecyclerView.Recycler, state: RecyclerView.State): Int {
        this.mDrift = dy
        return super.scrollVerticallyBy(dy, recycler, state)
    }

    /**
     * 监听水平方向的相对偏移量
     */
    override fun scrollHorizontallyBy(dx: Int, recycler: RecyclerView.Recycler, state: RecyclerView.State): Int {
        this.mDrift = dx
        return super.scrollHorizontallyBy(dx, recycler, state)
    }

    /**
     * 设置监听
     */
    fun setOnViewPagerListener(listener: OnViewPagerListener?) {
        this.mOnViewPagerListener = listener
    }

    override fun onChildViewAttachedToWindow(view: View) {
        if (mOnViewPagerListener != null && childCount == 1) {
            mOnViewPagerListener?.onInitComplete()
        }
    }

    override fun onChildViewDetachedFromWindow(view: View) {
        if (mDrift >= 0) {
            mOnViewPagerListener?.onPageRelease(true, getPosition(view))
        } else {
            mOnViewPagerListener?.onPageRelease(false, getPosition(view))
        }
    }
}
