package xyz.doikki.dkplayer.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import com.bumptech.glide.Glide
import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.adapter.listener.OnItemChildClickListener
import xyz.doikki.dkplayer.bean.VideoBean
import xyz.doikki.videocontroller.component.PrepareView

class VideoListViewAdapter(private val videos: List<VideoBean>) : BaseAdapter() {

    private var mOnItemChildClickListener: OnItemChildClickListener? = null

    private var mListView: ViewGroup? = null

    override fun getCount(): Int {
        return videos.size
    }

    override fun getItem(position: Int): Any {
        return videos[position]
    }

    override fun getItemId(position: Int): Long {
        return position.toLong()
    }

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        mListView = parent
        val itemView: View
        val viewHolder: ViewHolder
        val videoBean = videos[position]
        if (convertView == null) {
            itemView = LayoutInflater.from(parent.context).inflate(R.layout.item_video, parent, false)
            viewHolder = ViewHolder(itemView)
            itemView.tag = viewHolder
        } else {
            itemView = convertView
            viewHolder = convertView.tag as ViewHolder
        }

        Glide.with(viewHolder.mThumb.context)
            .load(videoBean.getThumb())
            .placeholder(android.R.color.darker_gray)
            .into(viewHolder.mThumb)

        viewHolder.mTitle.text = videoBean.getTitle()

        viewHolder.mPosition = position

        return itemView
    }


    inner class ViewHolder internal constructor(itemView: View) : View.OnClickListener {

        @JvmField
        var mPosition = 0
        @JvmField
        var mPlayerContainer: FrameLayout = itemView.findViewById(R.id.player_container)
        @JvmField
        var mTitle: TextView = itemView.findViewById(R.id.tv_title)
        @JvmField
        var mPrepareView: PrepareView = itemView.findViewById(R.id.prepare_view)
        @JvmField
        var mThumb: ImageView = mPrepareView.findViewById(R.id.thumb)

        init {
            mPlayerContainer.setOnClickListener(this)
        }

        override fun onClick(v: View) {
            mOnItemChildClickListener?.onItemChildClick(mPosition)
        }
    }

    fun setOnItemChildClickListener(onItemChildClickListener: OnItemChildClickListener?) {
        mOnItemChildClickListener = onItemChildClickListener
    }

    fun getItemView(position: Int): View? {
        val listView = mListView ?: return null
        val count = listView.childCount
        for (i in 0 until count) {
            val itemView = listView.getChildAt(i)
            val viewHolder = itemView.tag as ViewHolder
            if (position == viewHolder.mPosition) {
                return itemView
            }
        }
        return null
    }
}
