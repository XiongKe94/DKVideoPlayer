package xyz.doikki.videoplayer.compose

import android.content.Context
import android.content.res.AssetFileDescriptor
import android.os.Handler
import android.os.Looper
import android.view.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.compose.LifecycleResumeEffect
import xyz.doikki.videoplayer.player.AbstractPlayer
import xyz.doikki.videoplayer.player.PlayerConfig
import xyz.doikki.videoplayer.player.PlayerFactory
import xyz.doikki.videoplayer.player.ProgressManager
import xyz.doikki.videoplayer.util.L
import java.io.IOException

/**
 * 播放状态。缓冲用 [DKPlayerState.isBuffering] 单独表示，不占用这里的状态。
 */
enum class PlayState {
    /** 未开始，或者已经 [DKPlayerState.release] */
    Idle,

    /** 正在准备，还没有出第一帧 */
    Preparing,

    Playing,

    Paused,

    Completed,

    Error
}

/**
 * Compose 里的播放器状态持有者：持有 [AbstractPlayer]，把播放器回调转成 Compose state。
 *
 * 它不持有任何 View，只用 applicationContext，所以可以 `remember`，也可以放进 ViewModel。
 * 画面由 [VideoSurface] 负责，同一个 state 在哪里放 [VideoSurface]，画面就出在哪里。
 *
 * 内核通过 [playerFactory] 注入（`IjkPlayerFactory.create()`、`Media3ExoPlayerFactory.create()` 等），
 * 默认读取 [PlayerConfig] 的全局配置。
 *
 * 所有方法都必须在主线程调用。不用 [rememberDKPlayerState] 创建时，要自己在合适的时机调用 [release]。
 */
@Stable
class DKPlayerState(
    context: Context,
    playerFactory: PlayerFactory<*> = PlayerConfig.playerFactory,
    enableAudioFocus: Boolean = PlayerConfig.isAudioFocusEnabled,
    private val progressManager: ProgressManager? = PlayerConfig.progressManager
) {

    private companion object {
        const val PROGRESS_INTERVAL_MS = 300L
    }

    private val appContext: Context = context.applicationContext ?: context
    private val mainHandler = Handler(Looper.getMainLooper())

    /** 当前的播放内核工厂，用 [switchPlayerFactory] 切换 */
    var playerFactory: PlayerFactory<*> = playerFactory
        private set

    private var player: AbstractPlayer? = null
    /** 所有绑定着的 VideoSurface 的 surface，最后一个是当前出画面的 */
    private val surfaces = ArrayList<Surface>()

    /**
     * 每次 [release] 加一，[VideoSurface] 据此重建渲染 View。
     *
     * 一个 Surface 被软解内核（ijk）画过之后就不能再交给 MediaCodec 用了，
     * 换内核或换视频时必须换一个新的 Surface，否则硬解内核会报解码器初始化失败。
     * 这和 VideoView 每次开始播放都新建渲染 View 是一个道理。
     */
    internal var surfaceGeneration: Int by mutableIntStateOf(0)
        private set
    private var isPrepared = false

    /** Android Studio 预览里不创建真正的播放器，内核在预览环境里跑不起来 */
    internal var isInPreview = false

    /** 用户是否希望播放：准备期间调用 [pause] 后，准备完成不会自动开始 */
    private var playWhenReady = true

    /** 准备完成后要跳转到的位置（进度记忆、出错重试） */
    private var pendingSeekPosition = 0L

    private var headers: Map<String, String>? = null
    private var assetPath: String? = null

    /** 当前播放器正在用的 assets 文件，每次准备播放时按 [assetPath] 打开，播放器释放时关闭 */
    private var openedAsset: AssetFileDescriptor? = null

    private val audioFocus: AudioFocusController? =
        if (enableAudioFocus) AudioFocusController(appContext, this) else null

    var url: String? by mutableStateOf(null)
        private set

    var playState: PlayState by mutableStateOf(PlayState.Idle)
        private set

    /** 是否正在缓冲（播放过程中卡顿）。准备阶段看 [playState] 是否为 [PlayState.Preparing] */
    var isBuffering: Boolean by mutableStateOf(false)
        private set

    /**
     * 当前视频是否已经有画面画到 [VideoSurface] 上了。
     *
     * [playState] 变成 [PlayState.Playing] 只表示内核准备好了，真正的第一帧往往要晚几帧才出来；
     * 想在出画面之前一直盖着封面（短视频、列表），应该看这个值而不是 playState。
     * [release]、换 surface 之后会回到 false。
     */
    var isVideoRendered: Boolean by mutableStateOf(false)
        private set

    /** 视频宽高，未知时为 [IntSize.Zero] */
    var videoSize: IntSize by mutableStateOf(IntSize.Zero)
        private set

    /** 视频旋转角度，只有软解（ijk）时内核会上报，由 [VideoSurface] 处理 */
    var videoRotation: Int by mutableIntStateOf(0)
        private set

    /** 当前播放位置（毫秒），播放过程中定时刷新 */
    var currentPosition: Long by mutableLongStateOf(0L)
        private set

    /** 视频总时长（毫秒），直播或未知时为 0 */
    var duration: Long by mutableLongStateOf(0L)
        private set

    var bufferedPercentage: Int by mutableIntStateOf(0)
        private set

    private var mutedState by mutableStateOf(false)
    private var loopingState by mutableStateOf(false)
    private var speedState by mutableFloatStateOf(1f)

    var isMuted: Boolean
        get() = mutedState
        set(value) {
            mutedState = value
            val volume = if (value) 0f else 1f
            player?.setVolume(volume, volume)
            if (value) {
                audioFocus?.abandonFocus()
            } else if (playState == PlayState.Playing) {
                audioFocus?.requestFocus()
            }
        }

    var isLooping: Boolean
        get() = loopingState
        set(value) {
            loopingState = value
            player?.setLooping(value)
        }

    /** 倍速。还没准备好时先记下来，准备完成后生效 */
    var speed: Float
        get() = speedState
        set(value) {
            speedState = value
            if (isPrepared) player?.setSpeed(value)
        }

    val isPlaying: Boolean
        get() = playState == PlayState.Playing

    /** 是否处于或即将处于播放中，包含“正在准备且准备完会自动播放” */
    val isPlayingOrWillPlay: Boolean
        get() = playState == PlayState.Playing || (playState == PlayState.Preparing && playWhenReady)

    private val listener = object : AbstractPlayer.PlayerEventListener {

        override fun onPrepared() {
            val p = player ?: return
            isPrepared = true
            duration = p.getDuration().coerceAtLeast(0L)
            if (speed != 1f) p.setSpeed(speed)
            if (pendingSeekPosition > 0) {
                p.seekTo(pendingSeekPosition)
                pendingSeekPosition = 0
            }
            if (playWhenReady) {
                if (!isMuted) audioFocus?.requestFocus()
            } else {
                p.pause()
            }
        }

        override fun onInfo(what: Int, extra: Int) {
            when (what) {
                AbstractPlayer.MEDIA_INFO_BUFFERING_START -> isBuffering = true
                AbstractPlayer.MEDIA_INFO_BUFFERING_END -> isBuffering = false
                AbstractPlayer.MEDIA_INFO_RENDERING_START -> {
                    isBuffering = false
                    if (playWhenReady) {
                        updatePlayState(PlayState.Playing)
                    } else {
                        // 有的内核准备完成后会自己开始播放，这里再暂停一次
                        player?.pause()
                        updatePlayState(PlayState.Paused)
                    }
                }
                AbstractPlayer.MEDIA_INFO_VIDEO_ROTATION_CHANGED -> videoRotation = extra
            }
        }

        override fun onError() {
            // 记住出错时的位置，重试时从这里继续
            if (currentPosition > 0) pendingSeekPosition = currentPosition
            isBuffering = false
            isPrepared = false
            updatePlayState(PlayState.Error)
        }

        override fun onCompletion() {
            isBuffering = false
            pendingSeekPosition = 0
            if (duration > 0) currentPosition = duration
            progressManager?.saveProgress(url, 0)
            updatePlayState(PlayState.Completed)
        }

        override fun onVideoSizeChanged(width: Int, height: Int) {
            videoSize = IntSize(width, height)
            log("videoSize=${width}x$height")
        }
    }

    private val progressTicker = object : Runnable {
        override fun run() {
            val p = player ?: return
            if (playState != PlayState.Playing) return
            currentPosition = p.getCurrentPosition().coerceAtLeast(0L)
            bufferedPercentage = p.getBufferedPercentage()
            val d = p.getDuration()
            if (d > 0) duration = d
            mainHandler.postDelayed(this, PROGRESS_INTERVAL_MS)
        }
    }

    /**
     * 设置播放地址。只是记录地址，调用 [start] 才开始播放；
     * 如果正在播放别的视频，请先 [release]，或者直接用 [play]。
     */
    fun setUrl(url: String, headers: Map<String, String>? = null) {
        assetPath = null
        this.url = url
        this.headers = headers
    }

    /**
     * 播放 assets 里的文件，[path] 是相对 assets 目录的路径（如 `test.mp4`）。和 [setUrl] 一样只是记录，调用 [start] 才开始播放。
     *
     * 文件由这里打开和关闭，调用方不用管；重播、出错重试、换内核时会重新打开。
     * Media3 内核不支持这种方式，它请用 `setUrl("file:///android_asset/xxx")`。
     */
    fun setAsset(path: String) {
        url = null
        headers = null
        assetPath = path
    }

    /** 停掉当前视频，换成 [url] 并开始播放 */
    fun play(url: String, headers: Map<String, String>? = null) {
        release()
        setUrl(url, headers)
        start()
    }

    /**
     * 开始或继续播放：
     * - 未开始：创建播放器并准备
     * - 已暂停：继续
     * - 播放完成：从头重播
     * - 出错：从出错位置重试
     */
    fun start() {
        playWhenReady = true
        when (playState) {
            PlayState.Idle -> startPlay()
            PlayState.Preparing -> if (isPrepared) resumeInternal()
            PlayState.Paused -> resumeInternal()
            PlayState.Playing -> Unit
            PlayState.Completed -> replay(resetPosition = true)
            PlayState.Error -> replay(resetPosition = false)
        }
    }

    fun pause() {
        playWhenReady = false
        val p = player ?: return
        when (playState) {
            PlayState.Playing -> {
                p.pause()
                currentPosition = p.getCurrentPosition().coerceAtLeast(0L)
                updatePlayState(PlayState.Paused)
                audioFocus?.abandonFocus()
            }
            // 已经准备好但还没出第一帧
            PlayState.Preparing -> if (isPrepared) p.pause()
            else -> Unit
        }
    }

    fun togglePlay() {
        if (isPlayingOrWillPlay) pause() else start()
    }

    fun seekTo(positionMs: Long) {
        val p = player ?: return
        if (!isPrepared || playState == PlayState.Error) return
        val target = if (duration > 0) positionMs.coerceIn(0L, duration) else positionMs.coerceAtLeast(0L)
        p.seekTo(target)
        currentPosition = target
    }

    /**
     * 重新播放当前视频。
     * @param resetPosition true 从头开始；false 从上次的位置继续（用于出错重试）
     */
    fun replay(resetPosition: Boolean = true) {
        val p = player
        if (p == null) {
            if (resetPosition) pendingSeekPosition = 0
            playState = PlayState.Idle
            start()
            return
        }
        if (resetPosition) {
            pendingSeekPosition = 0
            currentPosition = 0
        }
        playWhenReady = true
        p.reset()
        applyOptions(p)
        // 有的内核 reset 时会把 surface 清掉
        surfaces.lastOrNull()?.let { p.setSurface(it) }
        prepare(p)
    }

    /**
     * 切换播放内核。
     *
     * - 当前有视频（准备中、播放、暂停、出错）：换成新内核后从原来的位置继续，原来是暂停的仍然暂停；
     *   直播没有进度，会重新拉流；已经播放完成的会从头重播
     * - 当前没有视频（[PlayState.Idle]）：只记下新内核，下一次 [start] / [play] 时生效。
     *   这时不会自动开始播放，哪怕之前设置过播放地址
     *
     * 传入的就是当前这个工厂实例时什么都不做。
     */
    fun switchPlayerFactory(factory: PlayerFactory<*>) {
        if (factory === playerFactory) return
        playerFactory = factory
        if (playState == PlayState.Idle) return

        val p = player
        val resumePosition = when {
            playState == PlayState.Completed || duration <= 0 -> 0L
            p != null && isPrepared && playState != PlayState.Error -> p.getCurrentPosition().coerceAtLeast(0L)
            else -> maxOf(pendingSeekPosition, currentPosition)
        }
        val wasPlayWhenReady = playWhenReady || playState == PlayState.Completed || playState == PlayState.Error
        release()
        pendingSeekPosition = resumePosition
        start()
        if (!wasPlayWhenReady) pause()
    }

    /**
     * 释放播放器并回到 [PlayState.Idle]。播放地址会保留，之后可以再次 [start]。
     */
    fun release() {
        mainHandler.removeCallbacks(progressTicker)
        val p = player
        if (p != null) {
            if (isPrepared && playState != PlayState.Completed && playState != PlayState.Error) {
                val position = p.getCurrentPosition()
                if (position > 0) progressManager?.saveProgress(url, position)
            }
            p.setPlayerEventListener(null)
            // 先让内核放开 surface，再释放
            p.setSurface(null)
            p.release()
            player = null
        }
        closeOpenedAsset()
        // 旧的 surface 不再复用，VideoSurface 会重建出新的再绑定过来
        surfaces.clear()
        surfaceGeneration++
        isVideoRendered = false
        log("release, surfaceGeneration=$surfaceGeneration")
        audioFocus?.abandonFocus()
        isPrepared = false
        playWhenReady = true
        pendingSeekPosition = 0
        isBuffering = false
        currentPosition = 0
        duration = 0
        bufferedPercentage = 0
        videoSize = IntSize.Zero
        videoRotation = 0
        if (playState != PlayState.Idle) log("playState $playState -> Idle")
        playState = PlayState.Idle
    }

    /** 当前缓冲网速（字节/秒），只有 ijk 内核支持，其他内核返回 0 */
    fun getTcpSpeed(): Long = player?.getTcpSpeed() ?: 0L

    private fun startPlay() {
        if (isInPreview || (url.isNullOrEmpty() && assetPath.isNullOrEmpty())) return
        log("startPlay url=$url asset=$assetPath")
        if (pendingSeekPosition <= 0) {
            pendingSeekPosition = progressManager?.getSavedProgress(url) ?: 0L
        }
        val p = playerFactory.createPlayer(appContext)
        player = p
        p.setPlayerEventListener(listener)
        p.initPlayer()
        applyOptions(p)
        surfaces.lastOrNull()?.let { p.setSurface(it) }
        prepare(p)
    }

    private fun applyOptions(p: AbstractPlayer) {
        p.setLooping(isLooping)
        val volume = if (isMuted) 0f else 1f
        p.setVolume(volume, volume)
    }

    private fun prepare(p: AbstractPlayer) {
        isPrepared = false
        isBuffering = false
        updatePlayState(PlayState.Preparing)
        // 重播时上一次打开的还在，有的内核已经把它关了不能再用，每次都重新打开
        closeOpenedAsset()
        val currentAsset = assetPath
        val currentUrl = url
        when {
            !currentAsset.isNullOrEmpty() -> {
                val fd = try {
                    appContext.assets.openFd(currentAsset)
                } catch (e: IOException) {
                    L.e("open asset failed: $currentAsset", e)
                    updatePlayState(PlayState.Error)
                    return
                }
                openedAsset = fd
                p.setDataSource(fd)
            }

            !currentUrl.isNullOrEmpty() -> p.setDataSource(currentUrl, headers)
            else -> {
                updatePlayState(PlayState.Error)
                return
            }
        }
        // 设置数据源时内核可能已经同步报错
        if (playState == PlayState.Error) return
        p.prepareAsync()
    }

    private fun resumeInternal() {
        val p = player ?: return
        p.start()
        if (playState == PlayState.Paused) updatePlayState(PlayState.Playing)
        if (!isMuted) audioFocus?.requestFocus()
    }

    private fun updatePlayState(newState: PlayState) {
        if (playState != newState) log("playState ${playState} -> $newState")
        playState = newState
        mainHandler.removeCallbacks(progressTicker)
        if (newState == PlayState.Playing) mainHandler.post(progressTicker)
    }

    private fun closeOpenedAsset() {
        try {
            openedAsset?.close()
        } catch (e: IOException) {
            L.e("close asset failed", e)
        }
        openedAsset = null
    }

    /** 音频焦点被抢走或恢复时临时调整音量，不改变 [isMuted] */
    internal fun setVolumeForAudioFocus(volume: Float) {
        if (!isMuted) player?.setVolume(volume, volume)
    }

    internal fun attachSurface(newSurface: Surface) {
        surfaces.remove(newSurface)
        surfaces.add(newSurface)
        isVideoRendered = false
        log("surface attached, count=${surfaces.size}, hasPlayer=${player != null}")
        bindSurface(newSurface)
    }

    /** [VideoSurface] 确认当前 surface 上已经有画面时调用 */
    internal fun onFrameRendered(surface: Surface) {
        if (isVideoRendered || surfaces.lastOrNull() !== surface || player == null) return
        isVideoRendered = true
        log("first frame rendered, playState=$playState, videoSize=$videoSize")
    }

    internal fun detachSurface(oldSurface: Surface) {
        val wasCurrent = surfaces.lastOrNull() === oldSurface
        surfaces.remove(oldSurface)
        // 不是当前在用的 surface（已经被另一个 VideoSurface 接管），不用处理
        log("surface detached, wasCurrent=$wasCurrent, remaining=${surfaces.size}")
        if (!wasCurrent) return
        isVideoRendered = false
        // surface 销毁前必须先解绑，否则内核还会往里面渲染；如果还有别的 VideoSurface，就交还给它
        bindSurface(surfaces.lastOrNull())
    }

    private fun bindSurface(target: Surface?) {
        val p = player ?: return
        p.setSurface(target)
        // 暂停状态下换了 surface，软解内核不会自动出画面，seek 一下触发渲染
        if (target != null && isPrepared && playState == PlayState.Paused) p.seekTo(currentPosition)
    }

    /** 内核已经上报过开始渲染。给拿不到帧回调的 SurfaceView 判断有没有画面用 */
    internal val hasRenderingStarted: Boolean
        get() = player != null && isPrepared &&
            (playState == PlayState.Playing || playState == PlayState.Paused || playState == PlayState.Completed)

    /**
     * 只给 @Preview 用：不经过内核，直接把状态摆成指定的样子，这样控制层的各种状态都能预览。
     * 不在预览环境里调用没有效果。
     */
    internal fun applyPreviewState(
        playState: PlayState,
        isBuffering: Boolean = false,
        currentPosition: Long = 0L,
        duration: Long = 0L
    ) {
        if (!isInPreview) return
        this.playState = playState
        this.isBuffering = isBuffering
        this.currentPosition = currentPosition
        this.duration = duration
    }

    /** 调试日志，只有 PlayerConfig.isLogEnabled 开启时才输出 */
    private fun log(message: String) {
        L.d("DKPlayerState@${Integer.toHexString(hashCode())}: $message")
    }
}

/**
 * 创建并记住一个 [DKPlayerState]，离开组合时自动 [DKPlayerState.release]。
 *
 * @param playerFactory 播放内核，不传则用 [PlayerConfig] 的全局配置
 * @param pauseOnBackground 页面不可见（ON_PAUSE）时自动暂停，回来后如果之前在播放则自动继续
 * @param enableAudioFocus 是否管理音频焦点；同一个页面要同时播放多个视频时必须传 false，否则它们会互相抢焦点
 */
@Composable
fun rememberDKPlayerState(
    playerFactory: PlayerFactory<*>? = null,
    pauseOnBackground: Boolean = true,
    enableAudioFocus: Boolean = PlayerConfig.isAudioFocusEnabled
): DKPlayerState {
    val context = LocalContext.current.applicationContext
    val state = remember {
        DKPlayerState(
            context = context,
            playerFactory = playerFactory ?: PlayerConfig.playerFactory,
            enableAudioFocus = enableAudioFocus
        )
    }
    state.isInPreview = LocalInspectionMode.current
    DisposableEffect(state) {
        onDispose { state.release() }
    }
    if (pauseOnBackground) {
        val resumeHolder = remember { booleanArrayOf(false) }
        LifecycleResumeEffect(state) {
            if (resumeHolder[0]) {
                resumeHolder[0] = false
                state.start()
            }
            onPauseOrDispose {
                resumeHolder[0] = state.isPlayingOrWillPlay
                state.pause()
            }
        }
    }
    return state
}
