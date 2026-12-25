package xyz.doikki.videoplayer.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview

/**
 * 开箱即用的播放器：黑色背景 + [VideoSurface] + 控制层。
 *
 * 大小由 [modifier] 决定，常见写法是 `Modifier.fillMaxWidth().aspectRatio(16f / 9f)`。
 *
 * 全屏状态由调用方持有：把 [isFullscreen] 和 [onFullscreenChange] 接到自己的状态上，
 * 全屏时让这个 Composable 铺满屏幕，并配合 [FullscreenEffect] 切横屏、隐藏系统栏。
 *
 * @param title 标题，全屏时显示在顶部
 * @param scale 画面缩放方式
 * @param surfaceType 用 TextureView 还是 SurfaceView 出画面，播放过程中可以切换
 * @param isLive 直播：不显示进度条和时长
 * @param onFullscreenChange 传 null 则不显示全屏按钮
 * @param gesturesEnabled 滑动手势（快进、亮度、音量），默认只在全屏时启用，见 [DefaultPlayerControls]
 * @param cover 还没开始播放时显示的封面
 * @param overlay 叠在画面上面、控制层下面的内容，比如 [DanmakuLayer]
 * @param controls 控制层，默认是 [DefaultPlayerControls]，可以整体替换成自己的 UI
 */
@Composable
fun DKVideoPlayer(
    state: DKPlayerState,
    modifier: Modifier = Modifier,
    title: String = "",
    scale: VideoScale = VideoScale.Fit,
    surfaceType: SurfaceType = SurfaceType.Texture,
    isLive: Boolean = false,
    isFullscreen: Boolean = false,
    onFullscreenChange: ((Boolean) -> Unit)? = null,
    gesturesEnabled: Boolean = isFullscreen,
    cover: (@Composable BoxScope.() -> Unit)? = null,
    overlay: (@Composable BoxScope.() -> Unit)? = null,
    controls: @Composable BoxScope.() -> Unit = {
        DefaultPlayerControls(
            state = state,
            title = title,
            isLive = isLive,
            isFullscreen = isFullscreen,
            onFullscreenChange = onFullscreenChange,
            gesturesEnabled = gesturesEnabled,
            cover = cover
        )
    }
) {
    Box(modifier = modifier.background(Color.Black)) {
        VideoSurface(state = state, modifier = Modifier.fillMaxSize(), scale = scale, surfaceType = surfaceType)
        overlay?.invoke(this)
        controls()
    }
}

@Preview(name = "播放器（未开始）", widthDp = 360)
@Composable
private fun DKVideoPlayerPreview() {
    DKVideoPlayer(
        state = rememberDKPlayerState(),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f),
        title = "视频标题",
        onFullscreenChange = {}
    )
}

@Preview(name = "播放器（全屏）", widthDp = 720, heightDp = 360)
@Composable
private fun DKVideoPlayerFullscreenPreview() {
    DKVideoPlayer(
        state = rememberDKPlayerState(),
        modifier = Modifier.fillMaxSize(),
        title = "视频标题",
        isFullscreen = true,
        onFullscreenChange = {}
    )
}
