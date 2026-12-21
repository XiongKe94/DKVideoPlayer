package xyz.doikki.videoplayer.media3

fun interface CacheKeyResolver {
    fun resolveKey(url: String): String
}
