package xyz.doikki.videoplayer.compose

import android.graphics.SurfaceTexture
import android.view.Surface
import android.view.TextureView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.viewinterop.AndroidView

/**
 * 视频画面的缩放方式，对应 VideoView 的 SCREEN_SCALE_*。
 */
enum class VideoScale {
    /** 保持视频比例，完整显示在容器内（默认） */
    Fit,

    /** 保持视频比例，铺满容器，超出部分裁掉 */
    Crop,

    /** 不保持比例，拉伸铺满容器 */
    Fill,

    Ratio16x9,

    Ratio4x3,

    /** 按视频原始像素大小显示 */
    Original
}

/**
 * 只负责出画面的 Composable：内部是一个 TextureView，把 Surface 交给 [state] 里的播放器。
 *
 * 容器大小由 [modifier] 决定，画面按 [scale] 在容器里居中摆放；
 * 如果只给了宽度（高度不受限），高度按视频比例计算，视频尺寸未知时按 16:9。
 *
 * 同一个 [state] 可以先后绑定到不同位置的 VideoSurface（全屏、列表切换），后出现的会接管画面。
 */
@Composable
fun VideoSurface(
    state: DKPlayerState,
    modifier: Modifier = Modifier,
    scale: VideoScale = VideoScale.Fit
) {
    val videoSize = state.videoSize
    val rotation = state.videoRotation
    val keepScreenOn = state.isPlaying

    Layout(
        content = {
            // release 之后换一个新的 TextureView，原因见 DKPlayerState.surfaceGeneration
            key(state, state.surfaceGeneration) {
                AndroidView(
                    factory = { context ->
                        TextureView(context).apply {
                            surfaceTextureListener = SurfaceBinder(state)
                        }
                    },
                    modifier = Modifier.graphicsLayer { rotationZ = rotation.toFloat() },
                    update = { it.keepScreenOn = keepScreenOn },
                    onRelease = { it.keepScreenOn = false }
                )
            }
        },
        modifier = modifier.clipToBounds()
    ) { measurables, constraints ->
        val containerWidth: Int
        val containerHeight: Int
        val hasVideoSize = videoSize.width > 0 && videoSize.height > 0
        // 旋转 90/270 度后，画面在容器里占的宽高是对调的
        val swapped = rotation % 180 != 0
        val displayWidth = if (swapped) videoSize.height else videoSize.width
        val displayHeight = if (swapped) videoSize.width else videoSize.height
        when {
            constraints.hasBoundedWidth && constraints.hasBoundedHeight -> {
                containerWidth = constraints.maxWidth
                containerHeight = constraints.maxHeight
            }

            constraints.hasBoundedWidth -> {
                containerWidth = constraints.maxWidth
                val height = if (hasVideoSize) {
                    (containerWidth.toLong() * displayHeight / displayWidth).toInt()
                } else {
                    containerWidth * 9 / 16
                }
                containerHeight = constraints.constrainHeight(height)
            }

            constraints.hasBoundedHeight -> {
                containerHeight = constraints.maxHeight
                val width = if (hasVideoSize) {
                    (containerHeight.toLong() * displayWidth / displayHeight).toInt()
                } else {
                    containerHeight * 16 / 9
                }
                containerWidth = constraints.constrainWidth(width)
            }

            else -> {
                containerWidth = constraints.constrainWidth(displayWidth)
                containerHeight = constraints.constrainHeight(displayHeight)
            }
        }

        // TextureView 自身不旋转时的大小：先在“对调后的容器”里算，再由 graphicsLayer 旋转
        val boxWidth = if (swapped) containerHeight else containerWidth
        val boxHeight = if (swapped) containerWidth else containerHeight
        val content = computeContentSize(scale, boxWidth, boxHeight, videoSize)
        val placeable = measurables.first().measure(
            Constraints.fixed(content.width.coerceAtLeast(0), content.height.coerceAtLeast(0))
        )
        layout(containerWidth, containerHeight) {
            placeable.place(
                (containerWidth - placeable.width) / 2,
                (containerHeight - placeable.height) / 2
            )
        }
    }
}

/** 与 dkplayer-java 的 MeasureHelper 相同的缩放规则 */
private fun computeContentSize(scale: VideoScale, boxWidth: Int, boxHeight: Int, video: IntSize): IntSize {
    if (video.width <= 0 || video.height <= 0 || boxWidth <= 0 || boxHeight <= 0) {
        return IntSize(boxWidth, boxHeight)
    }
    val videoWidth = video.width.toLong()
    val videoHeight = video.height.toLong()
    var width = boxWidth
    var height = boxHeight
    when (scale) {
        VideoScale.Original -> {
            width = video.width
            height = video.height
        }

        VideoScale.Ratio16x9 -> {
            if (height > width * 9 / 16) height = width * 9 / 16 else width = height * 16 / 9
        }

        VideoScale.Ratio4x3 -> {
            if (height > width * 3 / 4) height = width * 3 / 4 else width = height * 4 / 3
        }

        VideoScale.Fill -> Unit

        VideoScale.Crop -> {
            if (videoWidth * height > width * videoHeight) {
                width = (height * videoWidth / videoHeight).toInt()
            } else {
                height = (width * videoHeight / videoWidth).toInt()
            }
        }

        VideoScale.Fit -> {
            if (videoWidth * height < width * videoHeight) {
                width = (height * videoWidth / videoHeight).toInt()
            } else if (videoWidth * height > width * videoHeight) {
                height = (width * videoHeight / videoWidth).toInt()
            }
        }
    }
    return IntSize(width, height)
}

private class SurfaceBinder(private val state: DKPlayerState) : TextureView.SurfaceTextureListener {

    private var surface: Surface? = null

    override fun onSurfaceTextureAvailable(surfaceTexture: SurfaceTexture, width: Int, height: Int) {
        val newSurface = Surface(surfaceTexture)
        surface = newSurface
        state.attachSurface(newSurface)
    }

    override fun onSurfaceTextureSizeChanged(surfaceTexture: SurfaceTexture, width: Int, height: Int) = Unit

    override fun onSurfaceTextureDestroyed(surfaceTexture: SurfaceTexture): Boolean {
        surface?.let {
            state.detachSurface(it)
            it.release()
        }
        surface = null
        return true
    }

    override fun onSurfaceTextureUpdated(surfaceTexture: SurfaceTexture) {
        // 每来一帧都会回调，state 内部只在第一帧时改状态
        surface?.let { state.onFrameRendered(it) }
    }
}
