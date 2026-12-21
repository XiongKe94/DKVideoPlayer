package xyz.doikki.dkplayer.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.activity.list.ttkk.Ttkk2Activity
import xyz.doikki.dkplayer.activity.list.ttkk.Ttkk3Activity
import xyz.doikki.dkplayer.activity.list.ttkk.TtkkActivity
import xyz.doikki.dkplayer.bean.TtkkBean

class TtkkListAdapter(@JvmField var data: List<TtkkBean>?) :
    RecyclerView.Adapter<TtkkListAdapter.TtkkListViewHolder>() {

    private var mId = 0

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TtkkListViewHolder {
        val itemView = LayoutInflater.from(parent.context).inflate(R.layout.item_ttkk_list, parent, false)
        return TtkkListViewHolder(itemView)
    }

    override fun onBindViewHolder(holder: TtkkListViewHolder, position: Int) {
        val item = data?.get(position) ?: return
        holder.mTitle.text = item.title
        Glide.with(holder.mThumb.context)
            .load(item.coverImgUrl)
            .into(holder.mThumb)

        holder.mPosition = position
    }

    override fun getItemCount(): Int {
        return data?.size ?: 0
    }

    fun setImpl(id: Int) {
        mId = id
    }

    inner class TtkkListViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        @JvmField
        var mThumb: ImageView = itemView.findViewById(R.id.iv_thumb)
        @JvmField
        var mTitle: TextView = itemView.findViewById(R.id.tv_title)

        @JvmField
        var mPosition = 0

        init {
            itemView.setOnClickListener {
                when (mId) {
                    R.id.impl_recycler_view -> //RecyclerView
                        TtkkActivity.start(itemView.context, mPosition)
                    R.id.impl_vertical_view_pager -> //VerticalViewPager
                        Ttkk2Activity.start(itemView.context, mPosition)
                    R.id.impl_view_pager_2 -> //ViewPager2
                        Ttkk3Activity.start(itemView.context, mPosition)
                }
            }
        }
    }
}
