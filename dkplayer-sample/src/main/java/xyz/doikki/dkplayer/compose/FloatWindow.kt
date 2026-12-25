package xyz.doikki.dkplayer.compose

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import xyz.doikki.dkplayer.widget.FloatView
import xyz.doikki.videocontroller.R as UiR
import xyz.doikki.videoplayer.compose.DKPlayerState
import xyz.doikki.videoplayer.compose.PlayState
import xyz.doikki.videoplayer.compose.R as ComposeR
import xyz.doikki.videoplayer.compose.SurfaceType
import xyz.doikki.videoplayer.compose.VideoSurface
import xyz.doikki.videoplayer.compose.rememberDKPlayerState
import xyz.doikki.videoplayer.util.L

/**
 * 列表悬浮窗页的播放器和悬浮窗（[FloatView]，需要悬浮窗权限）。
 * 放在页面之外持有，退出页面后小窗还能接着播，再进页面时接回列表。
 */
object FloatPlayerManager {

    private var state: DKPlayerState? = null
    private var kernel: Kernel? = null
    private var floatView: FloatView? = null
    private var floatOwner: FloatWindowOwner? = null

    /** 正在播放的列表项，-1 表示没有 */
    var playingIndex: Int by mutableIntStateOf(-1)

    var surfaceType: SurfaceType by mutableStateOf(SurfaceType.Texture)

    var isFloatShowing: Boolean by mutableStateOf(false)
        private set

    /** 点了小窗上的全屏，等页面打开后进全屏 */
    var fullscreenPending: Boolean by mutableStateOf(false)

    /** 取走全屏请求，有视频在播才算数 */
    fun consumeFullscreenRequest(): Boolean {
        val requested = fullscreenPending && playingIndex >= 0
        fullscreenPending = false
        return requested
    }

    /** 小窗还在播时沿用原来的播放器，内核换过才切换 */
    fun obtainState(context: Context, kernel: Kernel): DKPlayerState {
        val current = state
        if (current != null && this.kernel != kernel) {
            current.switchPlayerFactory(kernel.createFactory(context))
        }
        this.kernel = kernel
        return current ?: DKPlayerState(
            context = context,
            playerFactory = kernel.createFactory(context)
        ).also { state = it }
    }

    fun switchKernel(context: Context, kernel: Kernel) {
        this.kernel = kernel
        state?.switchPlayerFactory(kernel.createFactory(context))
    }

    fun showFloat(context: Context) {
        val playerState = state ?: return
        if (isFloatShowing) return
        val appContext = context.applicationContext
        // 一直用同一个 FloatView，拖动后的位置才能留住
        val view = floatView ?: run {
            val metrics = appContext.resources.displayMetrics
            // FloatView 固定宽 250dp；初始放在右下，不挡标题栏
            FloatView(
                context = appContext,
                x = metrics.widthPixels - ((250 + 12) * metrics.density).toInt(),
                y = (metrics.heightPixels * 0.62f).toInt(),
                animated = false
            ).also { floatView = it }
        }
        // 窗口有自己的 Lifecycle，页面退到后台或者已经退出时里面的界面照常刷新
        val owner = FloatWindowOwner()
        floatOwner = owner
        view.setViewTreeLifecycleOwner(owner)
        view.setViewTreeSavedStateRegistryOwner(owner)
        view.addView(
            ComposeView(appContext).apply {
                setContent {
                    FloatPlayer(
                        state = playerState,
                        surfaceType = surfaceType,
                        onClose = { stop() },
                        onFullscreen = {
                            fullscreenPending = true
                            appContext.bringAppToFront()
                        }
                    )
                }
            }
        )
        owner.resume()
        view.addToWindow()
        isFloatShowing = true
        L.d("FloatPlayerManager: show float")
    }

    fun hideFloat() {
        if (!isFloatShowing) return
        floatView?.let {
            it.removeFromWindow()
            it.removeAllViews()
        }
        floatOwner?.destroy()
        floatOwner = null
        isFloatShowing = false
        L.d("FloatPlayerManager: hide float")
    }

    /** 关掉小窗并停止播放 */
    fun stop() {
        hideFloat()
        state?.release()
        playingIndex = -1
        fullscreenPending = false
    }
}

private fun Context.bringAppToFront() {
    val intent = packageManager.getLaunchIntentForPackage(packageName) ?: return
    startActivity(intent)
}

/** 悬浮窗不属于任何 Activity，ComposeView 需要的 Lifecycle 和 SavedStateRegistry 由它提供 */
private class FloatWindowOwner : LifecycleOwner, SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    init {
        savedStateController.performRestore(null)
    }

    fun resume() = lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

    fun destroy() = lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
}

/** 悬浮窗里的画面和按钮：全屏、关闭、播放 / 暂停 */
@Composable
fun FloatPlayer(
    state: DKPlayerState,
    surfaceType: SurfaceType,
    onClose: () -> Unit,
    onFullscreen: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(onClick = { state.togglePlay() }),
        contentAlignment = Alignment.Center
    ) {
        VideoSurface(state = state, modifier = Modifier.fillMaxSize(), surfaceType = surfaceType)

        when {
            state.playState == PlayState.Error -> Text(text = "播放出错，点击重试", color = Color.White)

            state.playState == PlayState.Preparing || state.isBuffering -> CircularProgressIndicator(
                modifier = Modifier.size(32.dp),
                color = Color.White,
                strokeWidth = 3.dp
            )

            !state.isPlaying -> FloatButton(
                iconRes = if (state.playState == PlayState.Completed) {
                    ComposeR.drawable.dkcompose_ic_replay
                } else {
                    ComposeR.drawable.dkcompose_ic_play
                },
                description = "播放",
                size = 44,
                onClick = { state.start() }
            )
        }

        FloatButton(
            iconRes = ComposeR.drawable.dkcompose_ic_fullscreen,
            description = "全屏",
            size = 30,
            onClick = onFullscreen,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(6.dp)
        )
        FloatButton(
            iconRes = UiR.drawable.dkplayer_ic_action_close,
            description = "关闭",
            size = 30,
            onClick = onClose,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
        )
    }
}

@Composable
private fun FloatButton(
    iconRes: Int,
    description: String,
    size: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = description,
            tint = Color.White,
            modifier = Modifier.size((size * 0.6f).dp)
        )
    }
}

@Preview(name = "悬浮窗内容", widthDp = 250, heightDp = 141)
@Composable
private fun FloatPlayerPreview() {
    FloatPlayer(
        state = rememberDKPlayerState(),
        surfaceType = SurfaceType.Texture,
        onClose = {},
        onFullscreen = {}
    )
}
