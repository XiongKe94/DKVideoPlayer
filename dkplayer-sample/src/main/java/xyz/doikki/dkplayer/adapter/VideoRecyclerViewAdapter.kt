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
import xyz.doikki.dkplayer.adapter.listener.OnItemChildClickListener
import xyz.doikki.dkplayer.adapter.listener.OnItemClickListener
import xyz.doikki.dkplayer.bean.VideoBean
import xyz.doikki.videocontroller.component.PrepareView

class VideoRecyclerViewAdapter(private val videos: MutableList<VideoBean>) :
    RecyclerView.Adapter<VideoRecyclerViewAdapter.VideoHolder>() {

    private var mOnItemChildClickListener: OnItemChildClickListener? = null

    private var mOnItemClickListener: OnItemClickListener? = null

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VideoHolder {
        val itemView = LayoutInflater.from(parent.context).inflate(R.layout.item_video, parent, false)
        return VideoHolder(itemView)
    }

    override fun onBindViewHolder(holder: VideoHolder, position: Int) {

        val videoBean = videos[position]

        Glide.with(holder.mThumb.context)
            .load(videoBean.getThumb())
            .placeholder(android.R.color.darker_gray)
            .into(holder.mThumb)
        holder.mTitle.text = videoBean.getTitle()

        holder.mPosition = position
    }

    override fun getItemCount(): Int {
        return videos.size
    }

    fun addData(videoList: List<VideoBean>) {
        val size = videos.size
        videos.addAll(videoList)
        //使用此方法添加数据，使用notifyDataSetChanged会导致正在播放的视频中断
        notifyItemRangeChanged(size, videos.size)
    }

    inner class VideoHolder internal constructor(itemView: View) : RecyclerView.ViewHolder(itemView),
        View.OnClickListener {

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
            if (mOnItemChildClickListener != null) {
                mPlayerContainer.setOnClickListener(this)
            }
            if (mOnItemClickListener != null) {
                itemView.setOnClickListener(this)
            }
            //通过tag将ViewHolder和itemView绑定
            itemView.tag = this
        }

        override fun onClick(v: View) {
            if (v.id == R.id.player_container) {
                mOnItemChildClickListener?.onItemChildClick(mPosition)
            } else {
                mOnItemClickListener?.onItemClick(mPosition)
            }
        }
    }


    fun setOnItemChildClickListener(onItemChildClickListener: OnItemChildClickListener?) {
        mOnItemChildClickListener = onItemChildClickListener
    }

    fun setOnItemClickListener(onItemClickListener: OnItemClickListener?) {
        mOnItemClickListener = onItemClickListener
    }
}
