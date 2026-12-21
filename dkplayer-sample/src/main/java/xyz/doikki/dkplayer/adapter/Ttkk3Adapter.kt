package xyz.doikki.dkplayer.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.bean.TtkkBean
import xyz.doikki.dkplayer.widget.component.TtkkView

class Ttkk3Adapter(
    /**
     * 数据源
     */
    private val mVideoBeans: List<TtkkBean>?
) : RecyclerView.Adapter<Ttkk3Adapter.ViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val itemView = LayoutInflater.from(parent.context).inflate(R.layout.item_ttkk, parent, false)
        return ViewHolder(itemView)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val context = holder.itemView.context
        val item = mVideoBeans?.get(position) ?: return
        Glide.with(context)
            .load(item.coverImgUrl)
            .placeholder(android.R.color.white)
            .into(holder.mThumb)
        holder.mTitle.text = item.title
        holder.mPosition = position
    }

    override fun onViewDetachedFromWindow(holder: ViewHolder) {
        super.onViewDetachedFromWindow(holder)
    }

    override fun getItemCount(): Int {
        return mVideoBeans?.size ?: 0
    }

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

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
