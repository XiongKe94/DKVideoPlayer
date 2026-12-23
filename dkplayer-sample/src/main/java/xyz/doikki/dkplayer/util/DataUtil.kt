package xyz.doikki.dkplayer.util

import android.content.Context
import xyz.doikki.dkplayer.bean.FeedItem
import xyz.doikki.dkplayer.bean.TtkkBean
import xyz.doikki.dkplayer.bean.VideoBean
import java.io.IOException
import java.nio.charset.Charset

object DataUtil {

    const val SAMPLE_URL = "https://sf1-cdn-tos.huoshanstatic.com/obj/media-fe/xgplayer_doc_video/mp4/xgplayer-demo-720p.mp4"
//    public static final String SAMPLE_URL = "file:///mnt/sdcard/out.webm";

    @JvmStatic
    fun getVideoList(): MutableList<VideoBean> {
        val videoList: MutableList<VideoBean> = ArrayList()
        videoList.add(VideoBean("预告片1",
                "https://picsum.photos/seed/dkplayer1/640/360",
                "https://media.w3.org/2010/05/sintel/trailer.mp4"))

        videoList.add(VideoBean("预告片2",
                "https://picsum.photos/seed/dkplayer2/640/360",
                "https://media.w3.org/2010/05/bunny/trailer.mp4"))

        videoList.add(VideoBean("预告片3",
                "https://picsum.photos/seed/dkplayer3/640/360",
                "https://vjs.zencdn.net/v/oceans.mp4"))

        videoList.add(VideoBean("预告片4",
                "https://picsum.photos/seed/dkplayer4/640/360",
                "https://sf1-cdn-tos.huoshanstatic.com/obj/media-fe/xgplayer_doc_video/mp4/xgplayer-demo-720p.mp4"))

        videoList.add(VideoBean("预告片5",
                "https://picsum.photos/seed/dkplayer5/640/360",
                "https://test-videos.co.uk/vids/jellyfish/mp4/h264/720/Jellyfish_720_10s_5MB.mp4"))

        videoList.add(VideoBean("预告片6",
                "https://picsum.photos/seed/dkplayer6/640/360",
                "https://test-videos.co.uk/vids/sintel/mp4/h264/720/Sintel_720_10s_5MB.mp4"))

        videoList.add(VideoBean("预告片7",
                "https://picsum.photos/seed/dkplayer7/640/360",
                "https://test-videos.co.uk/vids/bigbuckbunny/mp4/h264/720/Big_Buck_Bunny_720_10s_5MB.mp4"))

        videoList.add(VideoBean("预告片8",
                "https://picsum.photos/seed/dkplayer8/640/360",
                "https://download.blender.org/durian/trailer/sintel_trailer-480p.mp4"))

        videoList.add(VideoBean("预告片9",
                "https://picsum.photos/seed/dkplayer9/640/360",
                "https://sf1-cdn-tos.huoshanstatic.com/obj/media-fe/xgplayer_doc_video/mp4/xgplayer-demo-480p.mp4"))

        videoList.add(VideoBean("预告片10",
                "https://picsum.photos/seed/dkplayer10/640/360",
                "https://sf1-cdn-tos.huoshanstatic.com/obj/media-fe/xgplayer_doc_video/mp4/xgplayer-demo-720p.mp4"))

        videoList.add(VideoBean("预告片11",
                "https://picsum.photos/seed/dkplayer10/640/360",
                "https://media.w3.org/2010/05/video/movie_300.mp4"))

        videoList.add(VideoBean("预告片12",
                "https://picsum.photos/seed/dkplayer11/640/360",
                "https://test-videos.co.uk/vids/jellyfish/mp4/h264/360/Jellyfish_360_10s_1MB.mp4"))

        videoList.add(VideoBean("预告片13",
                "https://picsum.photos/seed/dkplayer12/640/360",
                "https://test-videos.co.uk/vids/sintel/mp4/h264/360/Sintel_360_10s_1MB.mp4"))

        videoList.add(VideoBean("预告片14",
                "https://picsum.photos/seed/dkplayer13/640/360",
                "https://test-videos.co.uk/vids/bigbuckbunny/mp4/h264/360/Big_Buck_Bunny_360_10s_1MB.mp4"))

        return videoList
    }

    @JvmField
    var ttkkData: MutableList<TtkkBean>? = null

    @JvmStatic
    fun getTtkkDataFromAssets(context: Context): MutableList<TtkkBean> {
        try {
            if (ttkkData == null) {
                val inputStream = context.assets.open("ttkk_data")
                val length = inputStream.available()
                val buffer = ByteArray(length)
                inputStream.read(buffer)
                inputStream.close()
                val result = String(buffer, Charset.forName("UTF-8"))
                ttkkData = TtkkBean.arrayTtkkBeanFromData(result)
            }
            return ttkkData ?: ArrayList()
        } catch (e: IOException) {
            e.printStackTrace()
        }
        return ArrayList()
    }

    /** 短视频混排信息流（视频 / 广告 / 图文），Compose demo 的短视频页使用 */
    @JvmStatic
    fun getShortFeedFromAssets(context: Context): List<FeedItem> {
        return try {
            val json = context.assets.open("short_feed_data").bufferedReader(Charsets.UTF_8).use { it.readText() }
            FeedItem.listFromJson(json)
        } catch (e: IOException) {
            e.printStackTrace()
            emptyList()
        }
    }
}
