package xyz.doikki.videoplayer.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import xyz.doikki.videoplayer.player.PlayerFactory
import xyz.doikki.videoplayer.player.VideoPreloader

/**
 * 创建并记住 [playerFactory] 对应内核的预缓存器，离开组合时自动释放。
 *
 * 内核不支持预缓存时返回 null（目前开启了缓存的 Media3 和 ijk 支持），所以调用处统一写成
 * `preloader?.preload(url)`，换内核时不用改代码。
 *
 * 要让预缓存的数据在播放时命中，播放用的 [DKPlayerState] 必须使用同一个 [playerFactory]（或者配置相同的工厂）。
 */
@Composable
fun rememberVideoPreloader(playerFactory: PlayerFactory<*>): VideoPreloader? {
    val context = LocalContext.current.applicationContext
    // 预览里不创建预缓存器（它会打开磁盘缓存）
    val isPreview = LocalInspectionMode.current
    val preloader = remember(playerFactory) { if (isPreview) null else playerFactory.createPreloader(context) }
    DisposableEffect(preloader) {
        onDispose { preloader?.release() }
    }
    return preloader
}
