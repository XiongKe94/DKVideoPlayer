package xyz.doikki.dkplayer.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.viewpager.widget.PagerAdapter
import com.bumptech.glide.Glide
import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.bean.TtkkBean
import xyz.doikki.dkplayer.widget.component.TtkkView

class Ttkk2Adapter(
    /**
     * 数据源
     */
    private val mVideoBeans: List<TtkkBean>?
) : PagerAdapter() {

    /**
     * View缓存池，从ViewPager中移除的item将会存到这里面，用来复用
     */
    private val mViewPool: MutableList<View> = ArrayList()

    override fun getCount(): Int {
        return mVideoBeans?.size ?: 0
    }

    override fun isViewFromObject(view: View, o: Any): Boolean {
        return view === o
    }

    override fun instantiateItem(container: ViewGroup, position: Int): Any {
        val context = container.context
        var pooledView: View? = null
        if (mViewPool.size > 0) { //取第一个进行复用
            pooledView = mViewPool[0]
            mViewPool.removeAt(0)
        }

        val view: View
        val viewHolder: ViewHolder
        if (pooledView == null) {
            view = LayoutInflater.from(context).inflate(R.layout.item_ttkk, container, false)
            viewHolder = ViewHolder(view)
        } else {
            view = pooledView
            viewHolder = pooledView.tag as ViewHolder
        }

        val item = mVideoBeans?.get(position)
        if (item != null) {
            Glide.with(context)
                .load(item.coverImgUrl)
                .placeholder(android.R.color.white)
                .into(viewHolder.mThumb)
            viewHolder.mTitle.text = item.title
        }
        viewHolder.mTitle.setOnClickListener {
            Toast.makeText(context, "点击了标题", Toast.LENGTH_SHORT).show()
        }
        viewHolder.mPosition = position
        container.addView(view)
        return view
    }

    override fun destroyItem(container: ViewGroup, position: Int, `object`: Any) {
        val itemView = `object` as View
        container.removeView(itemView)
        //保存起来用来复用
        mViewPool.add(itemView)
    }

    /**
     * 借鉴ListView item复用方法
     */
    class ViewHolder(itemView: View) {

        @JvmField
        var mPosition = 0
        @JvmField
        var mTtkkView: TtkkView = itemView.findViewById(R.id.ttkk_View)
        @JvmField
        var mTitle: TextView = mTtkkView.findViewById(R.id.tv_title) //标题
        @JvmField
        var mThumb: ImageView = mTtkkView.findViewById(R.id.iv_thumb) //封面图
        @JvmField
        var mPlayerContainer: FrameLayout = itemView.findViewById(R.id.container)

        init {
            itemView.tag = this
        }
    }
}
