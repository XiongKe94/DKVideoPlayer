package xyz.doikki.dkplayer.bean

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class TtkkBean {

    companion object {
        @JvmStatic
        fun arrayTtkkBeanFromData(str: String?): MutableList<TtkkBean>? {
            val listType = object : TypeToken<ArrayList<TtkkBean>>() {}.type
            return Gson().fromJson<ArrayList<TtkkBean>>(str, listType)
        }
    }

    /**
     * authorImgUrl : https://yydd.example.com/yydd/100x100/1e19c00014b66991215ba.jpeg
     * authorName : 相相啊
     * authorSex : 0
     * coverImgUrl : http://yydd.example.com/large/tos-cn-p-0015/13f8180ea2bd44779449b82702b4e47b.jpeg
     * createTime : 1571047431000
     * dynamicCover : https://yydd.example.com/obj/tos-cn-p-0015/9991ae92508340ae9b71f132b52a6c70
     * filterMusicNameStr : 青柠（手机摄影）@卡点音乐模版08
     * filterTitleStr : 昨天刷到yydd今天就马不停蹄去买了好多人排队#南洋大师...
     * filterUserNameStr : 相相啊
     * formatLikeCountStr :
     * formatPlayCountStr : 82
     * formatTimeStr : 2019.10.14
     * likeCount : 301
     * musicAuthorName : 青柠（手机摄影）
     * musicImgUrl : https://yydd.example.com/yydd/100x100/2dce4000796963dec1a63.jpeg
     * musicName : 卡点音乐模版08
     * playCount : 82
     * title : 昨天刷到yydd今天就马不停蹄去买了  好多人排队  #南洋大师傅 @yydd小助手
     * type : 0
     * videoDownloadUrl : https://yydd.example.com/yydd/v1/play/?video_id=v0300fd00000bmi4fdabr0flkdiivurg&line=0&ratio=540p&watermark=1&media_type=4&vr_type=0&improve_bitrate=0&logo_name=yydd
     * videoHeight : 720
     * videoPlayUrl : http://yydd.example.com/4413f7d529ce8e0d0a60ce24e84ab535/5da4a52a/video/m/220b506942d480c47ada07abbc83b49a4581163dc7510000041d7a9a627d/?a=1128&br=1570&cr=0&cs=0&dr=0&ds=6&er=&l=20191014234102010155051013879290&lr=&rc=anhsZ28zZWc3cDMzM2kzM0ApZ2YzOjo5NDszNzY6ZDo5O2dvc2ZoY29eY2ZfLS1hLTBzcy4xM2IuMi1jLy8zMC8wMzA6Yw%3D%3D
     * videoWidth : 720
     */

    @JvmField var authorImgUrl: String? = null
    @JvmField var authorName: String? = null
    @JvmField var authorSex: Int = 0
    @JvmField var coverImgUrl: String? = null
    @JvmField var createTime: Long = 0
    @JvmField var dynamicCover: String? = null
    @JvmField var filterMusicNameStr: String? = null
    @JvmField var filterTitleStr: String? = null
    @JvmField var filterUserNameStr: String? = null
    @JvmField var formatLikeCountStr: String? = null
    @JvmField var formatPlayCountStr: String? = null
    @JvmField var formatTimeStr: String? = null
    @JvmField var likeCount: Int = 0
    @JvmField var musicAuthorName: String? = null
    @JvmField var musicImgUrl: String? = null
    @JvmField var musicName: String? = null
    @JvmField var playCount: Int = 0
    @JvmField var title: String? = null
    @JvmField var type: Int = 0
    @JvmField var videoDownloadUrl: String? = null
    @JvmField var videoHeight: Int = 0
    @JvmField var videoPlayUrl: String? = null
    @JvmField var videoWidth: Int = 0
}
