package xyz.doikki.dkplayer.bean

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * 短视频信息流里的一条数据，对应 assets/short_feed_data。
 * 同一个流里混排了几种内容，用 [type] 区分：
 * - [TYPE_VIDEO]：普通视频，竖屏的铺满全屏，横屏的完整显示在中间
 * - [TYPE_AD]：视频广告，多了 [adButtonText] 和 [adUrl]
 * - [TYPE_IMAGE]：图文，没有视频，[images] 里是一张或多张图片
 */
class FeedItem {
    companion object {
        const val TYPE_VIDEO = "video"
        const val TYPE_AD = "ad"
        const val TYPE_IMAGE = "image"

        fun listFromJson(json: String): List<FeedItem> {
            return Gson().fromJson(json, object : TypeToken<ArrayList<FeedItem>>() {}.type)
        }
    }

    var id: Int = 0
    var type: String = TYPE_VIDEO
    var author: String = ""
    var title: String = ""
    var videoUrl: String? = null
    var coverUrl: String? = null
    var width: Int = 0
    var height: Int = 0
    var images: List<String>? = null
    var adButtonText: String? = null
    var adUrl: String? = null

    val isPortrait: Boolean
        get() = height > width
}
