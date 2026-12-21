package xyz.doikki.dkplayer.bean

/**
 * Created by Doikki on 2017/6/1.
 */
class VideoBean(title: String, thumb: String, url: String) {

    private var title: String = title
    private var url: String = url
    private var thumb: String = thumb

    fun getTitle(): String {
        return title
    }

    fun setTitle(title: String) {
        this.title = title
    }

    fun getUrl(): String {
        return url
    }

    fun setUrl(url: String) {
        this.url = url
    }

    fun getThumb(): String {
        return thumb
    }

    fun setThumb(thumb: String) {
        this.thumb = thumb
    }
}
