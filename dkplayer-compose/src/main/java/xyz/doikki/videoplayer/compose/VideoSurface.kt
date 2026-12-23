package xyz.doikki.videoplayer.compose

import android.graphics.SurfaceTexture
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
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
 * [VideoSurface] 内部用哪种 View 出画面。
 */
enum class SurfaceType {
    /** TextureView（默认）：和普通 View 一样参与绘制，动画、滑动、旋转都跟手 */
    Texture,

    /**
     * SurfaceView：画面走独立的图层，功耗更低，HDR、DRM 视频需要用它。限制：
     * - 不支持 [DKPlayerState.videoRotation]（ijk 软解带旋转信息的视频会按未旋转的方向显示）
     * - 拿不到“新的一帧已经画出来”的回调，[DKPlayerState.isVideoRendered] 只能按内核上报的开始渲染来估计，
     *   封面可能比真正出画面早撤几帧
     * - 页面不可见时 surface 会被销毁，回来后暂停状态下要等内核重新出一帧才有画面
     */
    Surface
}

/**
 * 只负责出画面的 Composable：内部是一个 TextureView 或 SurfaceView（见 [surfaceType]），
 * 把 Surface 交给 [state] 里的播放器。
 *
 * 容器大小由 [modifier] 决定，画面按 [scale] 在容器里居中摆放；
 * 如果只给了宽度（高度不受限），高度按视频比例计算，视频尺寸未知时按 16:9。
 *
 * 同一个 [state] 可以先后绑定到不同位置的 VideoSurface（全屏、列表切换），后出现的会接管画面。
 *
 * [surfaceType] 可以在播放过程中修改，播放器不会重建，只是换一个 View 接着出画面。
 */
@Composable
fun VideoSurface(
    state: DKPlayerState,
    modifier: Modifier = Modifier,
    scale: VideoScale = VideoScale.Fit,
    surfaceType: SurfaceType = SurfaceType.Texture
) {
    val videoSize = state.videoSize
    // SurfaceView 的内容不会跟着 View 旋转，只能按未旋转处理
    val rotation = if (surfaceType == SurfaceType.Texture) state.videoRotation else 0
    val keepScreenOn = state.isPlaying
    val binder = remember(state, state.surfaceGeneration, surfaceType) {
        when (surfaceType) {
            SurfaceType.Texture -> TextureBinder(state)
            SurfaceType.Surface -> SurfaceHolderBinder(state)
        }
    }

    // 暂停状态下不会再有新的一帧来触发上报，所以尺寸变化并完成布局后这里补报一次；
    // SurfaceView 没有帧回调，靠 playState 变化走到这里上报
    LaunchedEffect(binder, videoSize, state.playState) {
        withFrameNanos { }
        binder.reportFrameIfReady()
    }

    Layout(
        content = {
            // release 之后换一个新的渲染 View，原因见 DKPlayerState.surfaceGeneration
            key(binder) {
                when (binder) {
                    is TextureBinder -> AndroidView(
                        factory = { context ->
                            TextureView(context).apply { surfaceTextureListener = binder }
                        },
                        modifier = Modifier.graphicsLayer { rotationZ = rotation.toFloat() },
                        update = { it.keepScreenOn = keepScreenOn },
                        onRelease = { it.keepScreenOn = false }
                    )

                    is SurfaceHolderBinder -> AndroidView(
                        factory = { context ->
                            SurfaceView(context).apply { holder.addCallback(binder) }
                        },
                        update = { it.keepScreenOn = keepScreenOn },
                        onRelease = {
                            it.keepScreenOn = false
                            it.holder.removeCallback(binder)
                            // View 从窗口移除时系统才会回调 surfaceDestroyed，这里先解绑，避免内核往已经没人显示的 surface 上画
                            binder.surfaceDestroyed(it.holder)
                        }
                    )
                }
            }
            // 画面还没按当前视频的比例排好之前先用黑色挡住，否则上一个尺寸下被拉伸的那一帧会露出来
            if (!state.isVideoRendered) {
                Spacer(Modifier.background(Color.Black))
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
        val shutter = measurables.getOrNull(1)?.measure(Constraints.fixed(containerWidth, containerHeight))
        layout(containerWidth, containerHeight) {
            binder.laidOutVideoSize = videoSize
            placeable.place(
                (containerWidth - placeable.width) / 2,
                (containerHeight - placeable.height) / 2
            )
            shutter?.place(0, 0)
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

private sealed class SurfaceBinder(protected val state: DKPlayerState) {

    protected var surface: Surface? = null

    var laidOutVideoSize: IntSize = IntSize.Zero

    protected abstract val frameArrived: Boolean

    /**
     * 第一帧可能比视频尺寸先到，或者尺寸到了但渲染 View 还是上一种比例的大小，
     * 这时画面是被拉伸的。等布局用上了当前的视频尺寸再告诉 state 有画面了，外面才会撤封面。
     */
    fun reportFrameIfReady() {
        if (!frameArrived) return
        val size = state.videoSize
        if (size.width <= 0 || size.height <= 0 || size != laidOutVideoSize) return
        surface?.let { state.onFrameRendered(it) }
    }
}

private class TextureBinder(state: DKPlayerState) : SurfaceBinder(state), TextureView.SurfaceTextureListener {

    override var frameArrived = false
        private set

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
        frameArrived = false
        return true
    }

    override fun onSurfaceTextureUpdated(surfaceTexture: SurfaceTexture) {
        frameArrived = true
        reportFrameIfReady()
    }
}

private class SurfaceHolderBinder(state: DKPlayerState) : SurfaceBinder(state), SurfaceHolder.Callback {

    // SurfaceView 没有逐帧回调，只能认为内核开始渲染之后 surface 上就有画面了
    override val frameArrived: Boolean
        get() = state.hasRenderingStarted

    override fun surfaceCreated(holder: SurfaceHolder) {
        val newSurface = holder.surface
        surface = newSurface
        state.attachSurface(newSurface)
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        reportFrameIfReady()
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        // holder.surface 归 SurfaceView 所有，不能在这里 release
        surface?.let { state.detachSurface(it) }
        surface = null
    }
}
