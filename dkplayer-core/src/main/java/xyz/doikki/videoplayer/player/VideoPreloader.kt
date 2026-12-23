package xyz.doikki.videoplayer.player

/**
 * 视频预缓存：提前把视频开头的一段数据下载到内核自己的缓存里，真正播放时可以更快起播，
 * 典型场景是短视频上下滑动时预缓存后面几条。
 *
 * 各内核的缓存机制不一样，所以由 [PlayerFactory.createPreloader] 返回对应的实现；
 * 内核不支持时返回 null，调用方用 `?.` 调用即可。
 *
 * 所有方法都可以在主线程调用，实际下载在后台线程进行。
 */
interface VideoPreloader {

    /**
     * 开始预缓存 [url]。已经在缓存中或者正在缓存的地址会被忽略，不支持的地址（例如直播流）也会被忽略。
     */
    fun preload(url: String, headers: Map<String, String>? = null)

    /** 取消 [url] 的预缓存，已经下载的部分会保留 */
    fun cancel(url: String)

    /** 取消所有还没完成的预缓存 */
    fun cancelAll()

    /** 不再使用时调用，取消所有任务并释放线程 */
    fun release()
}
