package xyz.doikki.dkplayer.util

import android.text.TextUtils
import androidx.collection.LruCache
import xyz.doikki.videoplayer.player.ProgressManager

class ProgressManagerImpl : ProgressManager() {

    companion object {
        //保存100条记录
        private val mCache = LruCache<Int, Long>(100)
    }

    override fun saveProgress(url: String?, progress: Long) {
        if (url == null || TextUtils.isEmpty(url)) return
        if (progress == 0L) {
            clearSavedProgressByUrl(url)
            return
        }
        mCache.put(url.hashCode(), progress)
    }

    override fun getSavedProgress(url: String?): Long {
        if (url == null || TextUtils.isEmpty(url)) return 0
        val pro = mCache.get(url.hashCode()) ?: return 0
        return pro
    }

    fun clearAllSavedProgress() {
        mCache.evictAll()
    }

    fun clearSavedProgressByUrl(url: String) {
        mCache.remove(url.hashCode())
    }
}
