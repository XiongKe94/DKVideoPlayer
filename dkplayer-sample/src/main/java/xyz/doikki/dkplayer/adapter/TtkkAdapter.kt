package xyz.doikki.dkplayer.adapter

import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.bean.TtkkBean
import xyz.doikki.dkplayer.widget.component.TtkkView

@Deprecated("Deprecated")
class TtkkAdapter(private val videos: List<TtkkBean>) :
    RecyclerView.Adapter<TtkkAdapter.VideoHolder>() {

    companion object {
        private const val TAG = "TtkkAdapter"
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VideoHolder {
        Log.d(TAG, "onCreateViewHolder: ")
        val itemView = LayoutInflater.from(parent.context).inflate(R.layout.item_ttkk, parent, false)
        return VideoHolder(itemView)
    }

    override fun onBindViewHolder(holder: VideoHolder, position: Int) {
        Log.d(TAG, "onBindViewHolder: $position")
        val item = videos[position]
        Glide.with(holder.thumb.context)
            .load(item.coverImgUrl)
            .placeholder(android.R.color.white)
            .into(holder.thumb)
        holder.mPosition = position
    }

    override fun onViewDetachedFromWindow(holder: VideoHolder) {
        super.onViewDetachedFromWindow(holder)
    }

    override fun getItemCount(): Int {
        return videos.size
    }

    class VideoHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        @JvmField
        var mTtkkView: TtkkView = itemView.findViewById(R.id.ttkk_View)
        internal val thumb: ImageView = mTtkkView.findViewById(R.id.iv_thumb)
        @JvmField
        var mPosition = 0
        @JvmField
        var mPlayerContainer: FrameLayout = itemView.findViewById(R.id.container)

        init {
            itemView.tag = this
        }
    }
}
