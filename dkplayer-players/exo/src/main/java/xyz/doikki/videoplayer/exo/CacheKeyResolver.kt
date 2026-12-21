package xyz.doikki.videoplayer.exo

fun interface CacheKeyResolver {
    fun resolveKey(url: String): String
}
