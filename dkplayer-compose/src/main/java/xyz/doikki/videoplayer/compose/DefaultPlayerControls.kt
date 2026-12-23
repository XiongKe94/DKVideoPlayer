package xyz.doikki.videoplayer.compose

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlinx.coroutines.delay

private const val AUTO_HIDE_DELAY_MS = 4000L
private val Scrim = Color.Black.copy(alpha = 0.55f)

/**
 * 默认控制层，放在 [DKVideoPlayer] 的 Box 里，铺满整个播放器。
 *
 * - 单击显示 / 隐藏控制栏，播放中 4 秒无操作自动隐藏；双击播放 / 暂停
 * - 滑动手势（见 [gesturesEnabled]）：横向快进 / 快退，左半边上下调亮度，右半边上下调音量
 * - 准备中和缓冲时显示加载圈，出错显示重试，播放完成显示重播
 * - 底部：当前位置、进度条、总时长、全屏按钮；控制栏隐藏时显示一条细进度线
 * - 顶部：标题，全屏时带返回按钮
 *
 * @param gesturesEnabled 是否启用滑动手势。默认只在全屏时启用，因为非全屏时播放器常常放在可滚动的页面里，
 * 上下滑动手势会和页面滚动冲突；页面不滚动时可以传 true
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoxScope.DefaultPlayerControls(
    state: DKPlayerState,
    title: String = "",
    isLive: Boolean = false,
    isFullscreen: Boolean = false,
    onFullscreenChange: ((Boolean) -> Unit)? = null,
    gesturesEnabled: Boolean = isFullscreen,
    cover: (@Composable BoxScope.() -> Unit)? = null
) {
    val playState = state.playState
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val audioManager = remember(context) {
        context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager?
    }
    var gestureFeedback by remember { mutableStateOf<GestureFeedback?>(null) }

    // 手势调过亮度的话，离开播放器时恢复窗口原来的亮度设置
    DisposableEffect(activity) {
        val original = activity?.window?.attributes?.screenBrightness
        onDispose {
            val window = activity?.window ?: return@onDispose
            val attributes = window.attributes
            if (original != null && attributes.screenBrightness != original) {
                attributes.screenBrightness = original
                window.attributes = attributes
            }
        }
    }
    var barsVisible by remember { mutableStateOf(true) }
    // 每次有操作就加一，用来重置自动隐藏的计时
    var interaction by remember { mutableIntStateOf(0) }
    var isDragging by remember { mutableStateOf(false) }

    LaunchedEffect(barsVisible, playState, interaction, isDragging) {
        if (barsVisible && playState == PlayState.Playing && !isDragging) {
            delay(AUTO_HIDE_DELAY_MS)
            barsVisible = false
        }
    }

    val inPlayback = playState == PlayState.Playing || playState == PlayState.Paused

    Box(
        modifier = Modifier
            .matchParentSize()
            .pointerInput(inPlayback) {
                detectTapGestures(
                    onTap = {
                        if (inPlayback) {
                            barsVisible = !barsVisible
                            interaction++
                        }
                    },
                    onDoubleTap = {
                        if (inPlayback) {
                            state.togglePlay()
                            interaction++
                        }
                    }
                )
            }
            .playerGestures(
                enabled = gesturesEnabled && inPlayback,
                seekEnabled = !isLive,
                isFullscreen = isFullscreen,
                state = state,
                activity = activity,
                audioManager = audioManager,
                onFeedback = {
                    gestureFeedback = it
                    interaction++
                }
            )
    )

    when (playState) {
        PlayState.Idle -> {
            cover?.let { Box(modifier = Modifier.matchParentSize(), content = it) }
            CenterButton(
                iconRes = R.drawable.dkcompose_ic_play,
                description = stringResource(R.string.dkcompose_play),
                onClick = { state.start() }
            )
        }

        PlayState.Preparing -> LoadingIndicator()

        PlayState.Error -> CenterMessage(
            message = stringResource(R.string.dkcompose_error),
            action = stringResource(R.string.dkcompose_retry),
            onAction = { state.replay(resetPosition = false) }
        )

        PlayState.Completed -> CenterMessage(
            message = null,
            action = stringResource(R.string.dkcompose_replay),
            iconRes = R.drawable.dkcompose_ic_replay,
            onAction = { state.replay(resetPosition = true) }
        )

        PlayState.Playing, PlayState.Paused -> {
            val feedback = gestureFeedback
            if (feedback != null) {
                GestureFeedbackView(feedback = feedback, modifier = Modifier.align(Alignment.Center))
            } else if (state.isBuffering) {
                LoadingIndicator()
            } else {
                AnimatedVisibility(
                    visible = barsVisible,
                    modifier = Modifier.align(Alignment.Center),
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    val playing = playState == PlayState.Playing
                    CenterButtonContent(
                        iconRes = if (playing) R.drawable.dkcompose_ic_pause else R.drawable.dkcompose_ic_play,
                        description = stringResource(if (playing) R.string.dkcompose_pause else R.string.dkcompose_play),
                        onClick = {
                            state.togglePlay()
                            interaction++
                        }
                    )
                }
            }
        }
    }

    // 顶部标题栏：全屏时始终跟随控制栏显示；非全屏只在有标题时显示
    val showTopBar = (isFullscreen || title.isNotEmpty()) && (barsVisible || !inPlayback)
    AnimatedVisibility(
        visible = showTopBar,
        modifier = Modifier.align(Alignment.TopCenter),
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Scrim, Color.Transparent)))
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isFullscreen && onFullscreenChange != null) {
                BarIcon(
                    iconRes = R.drawable.dkcompose_ic_back,
                    description = stringResource(R.string.dkcompose_back),
                    onClick = { onFullscreenChange(false) }
                )
            } else {
                Spacer(Modifier.width(12.dp))
            }
            Text(
                text = title,
                color = Color.White,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 10.dp)
            )
        }
    }

    AnimatedVisibility(
        visible = inPlayback && barsVisible,
        modifier = Modifier.align(Alignment.BottomCenter),
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Scrim)))
                .padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isLive) {
                Spacer(Modifier.weight(1f))
            } else {
                var dragFraction by remember { mutableStateOf(0f) }
                val duration = state.duration
                val fraction = when {
                    isDragging -> dragFraction
                    duration > 0 -> (state.currentPosition.toFloat() / duration).coerceIn(0f, 1f)
                    else -> 0f
                }
                val shownPosition = if (isDragging) (dragFraction * duration).toLong() else state.currentPosition
                val sliderColors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White,
                    inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                )
                TimeText(shownPosition)
                Slider(
                    value = fraction,
                    onValueChange = {
                        isDragging = true
                        dragFraction = it
                    },
                    onValueChangeFinished = {
                        state.seekTo((dragFraction * duration).toLong())
                        isDragging = false
                        interaction++
                    },
                    enabled = duration > 0,
                    colors = sliderColors,
                    // 默认的 Material3 滑块太粗，换成细轨道 + 小圆点
                    thumb = {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .background(Color.White, CircleShape)
                        )
                    },
                    track = { sliderState ->
                        SliderDefaults.Track(
                            sliderState = sliderState,
                            modifier = Modifier.height(3.dp),
                            colors = sliderColors,
                            drawStopIndicator = null,
                            thumbTrackGapSize = 0.dp,
                            trackInsideCornerSize = 0.dp
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                )
                TimeText(duration)
            }
            if (onFullscreenChange != null) {
                BarIcon(
                    iconRes = if (isFullscreen) R.drawable.dkcompose_ic_fullscreen_exit else R.drawable.dkcompose_ic_fullscreen,
                    description = stringResource(
                        if (isFullscreen) R.string.dkcompose_exit_fullscreen else R.string.dkcompose_fullscreen
                    ),
                    onClick = { onFullscreenChange(!isFullscreen) }
                )
            } else {
                Spacer(Modifier.width(8.dp))
            }
        }
    }

    if (!isLive && inPlayback && !barsVisible && state.duration > 0) {
        LinearProgressIndicator(
            progress = { (state.currentPosition.toFloat() / state.duration).coerceIn(0f, 1f) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(2.dp),
            color = Color.White,
            trackColor = Color.White.copy(alpha = 0.25f),
            gapSize = 0.dp,
            drawStopIndicator = {}
        )
    }
}

@Composable
private fun BoxScope.LoadingIndicator() {
    CircularProgressIndicator(
        color = Color.White,
        strokeWidth = 3.dp,
        modifier = Modifier
            .align(Alignment.Center)
            .size(40.dp)
    )
}

@Composable
private fun BoxScope.CenterButton(iconRes: Int, description: String, onClick: () -> Unit) {
    Box(modifier = Modifier.align(Alignment.Center)) {
        CenterButtonContent(iconRes, description, onClick)
    }
}

@Composable
private fun CenterButtonContent(iconRes: Int, description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(Scrim)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = description,
            tint = Color.White,
            modifier = Modifier.size(32.dp)
        )
    }
}

@Composable
private fun BoxScope.CenterMessage(
    message: String?,
    action: String,
    iconRes: Int? = null,
    onAction: () -> Unit
) {
    Column(
        modifier = Modifier
            .matchParentSize()
            .background(Scrim),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (message != null) {
            Text(text = message, color = Color.White, fontSize = 14.sp)
            Spacer(Modifier.height(12.dp))
        }
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.2f))
                .clickable(onClick = onAction)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (iconRes != null) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(text = action, color = Color.White, fontSize = 14.sp)
        }
    }
}

@Composable
private fun BarIcon(iconRes: Int, description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = description,
            tint = Color.White,
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
private fun TimeText(millis: Long) {
    Text(text = formatTime(millis), color = Color.White, fontSize = 12.sp)
}

/** 毫秒转 mm:ss 或 h:mm:ss */
fun formatTime(millis: Long): String {
    val totalSeconds = (millis.coerceAtLeast(0L) / 1000).toInt()
    val seconds = totalSeconds % 60
    val minutes = totalSeconds / 60 % 60
    val hours = totalSeconds / 3600
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

/** 预览用：把播放器摆成 [playState] 对应的状态，再套上默认控制层 */
@SuppressLint("RememberReturnType")
@Composable
private fun ControlsPreview(
    playState: PlayState,
    isBuffering: Boolean = false,
    isLive: Boolean = false,
    isFullscreen: Boolean = false
) {
    val state = rememberDKPlayerState()
    remember(state) {
        state.applyPreviewState(
            playState = playState,
            isBuffering = isBuffering,
            currentPosition = if (isLive) 0L else 83_000L,
            duration = if (isLive) 0L else 300_000L
        )
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .background(Color.DarkGray)
    ) {
        DefaultPlayerControls(
            state = state,
            title = "视频标题",
            isLive = isLive,
            isFullscreen = isFullscreen,
            onFullscreenChange = {}
        )
    }
}

@Preview(name = "未开始", widthDp = 360)
@Composable
private fun ControlsIdlePreview() = ControlsPreview(PlayState.Idle)

@Preview(name = "准备中", widthDp = 360)
@Composable
private fun ControlsPreparingPreview() = ControlsPreview(PlayState.Preparing)

@Preview(name = "播放中", widthDp = 360)
@Composable
private fun ControlsPlayingPreview() = ControlsPreview(PlayState.Playing)

@Preview(name = "暂停", widthDp = 360)
@Composable
private fun ControlsPausedPreview() = ControlsPreview(PlayState.Paused)

@Preview(name = "缓冲中", widthDp = 360)
@Composable
private fun ControlsBufferingPreview() = ControlsPreview(PlayState.Playing, isBuffering = true)

@Preview(name = "出错", widthDp = 360)
@Composable
private fun ControlsErrorPreview() = ControlsPreview(PlayState.Error)

@Preview(name = "播放完成", widthDp = 360)
@Composable
private fun ControlsCompletedPreview() = ControlsPreview(PlayState.Completed)

@Preview(name = "直播", widthDp = 360)
@Composable
private fun ControlsLivePreview() = ControlsPreview(PlayState.Playing, isLive = true)

@Preview(name = "全屏播放中", widthDp = 720)
@Composable
private fun ControlsFullscreenPreview() = ControlsPreview(PlayState.Playing, isFullscreen = true)
