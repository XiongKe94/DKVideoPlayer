package xyz.doikki.videoplayer.compose

import android.app.Activity
import android.media.AudioManager
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt

/** 横向滑满整个播放器宽度对应的快进时长，与 dkplayer-ui 的手势一致 */
private const val SEEK_RANGE_MS = 120_000L

internal sealed interface GestureFeedback {
    data class Seek(val position: Long, val duration: Long) : GestureFeedback
    data class Brightness(val fraction: Float) : GestureFeedback
    data class Volume(val fraction: Float) : GestureFeedback
}

private enum class GestureMode { Undecided, Ignored, Seek, Brightness, Volume }

/**
 * 播放器滑动手势：
 * - 横向滑动：快进 / 快退，松手后才真正跳转
 * - 左半边上下滑动：调节当前窗口的屏幕亮度
 * - 右半边上下滑动：调节媒体音量
 *
 * @param seekEnabled 直播或时长未知时传 false，横向滑动不生效
 * @param isFullscreen 全屏时忽略从屏幕边缘开始的滑动，避免和系统手势（下拉状态栏、返回）冲突
 * @param onFeedback 手势过程中回调当前数值，结束时回调 null
 */
internal fun Modifier.playerGestures(
    enabled: Boolean,
    seekEnabled: Boolean,
    isFullscreen: Boolean,
    state: DKPlayerState,
    activity: Activity?,
    audioManager: AudioManager?,
    onFeedback: (GestureFeedback?) -> Unit
): Modifier {
    if (!enabled) return this
    return pointerInput(seekEnabled, isFullscreen, state, activity, audioManager) {
        val edge = 24.dp.toPx()
        var mode = GestureMode.Ignored
        var startOffset = Offset.Zero
        var total = Offset.Zero
        var startPosition = 0L
        var seekTarget = 0L
        var startBrightness = 0f
        var startVolume = 0f

        detectDragGestures(
            onDragStart = { offset ->
                startOffset = offset
                total = Offset.Zero
                val onEdge = offset.x < edge || offset.x > size.width - edge ||
                        offset.y < edge || offset.y > size.height - edge
                mode = if (isFullscreen && onEdge) GestureMode.Ignored else GestureMode.Undecided
            },
            onDragEnd = {
                if (mode == GestureMode.Seek) state.seekTo(seekTarget)
                mode = GestureMode.Ignored
                onFeedback(null)
            },
            onDragCancel = {
                mode = GestureMode.Ignored
                onFeedback(null)
            },
            onDrag = { change, dragAmount ->
                if (mode == GestureMode.Ignored) return@detectDragGestures
                total += dragAmount

                if (mode == GestureMode.Undecided) {
                    // 第一次移动的方向决定这次手势做什么
                    mode = when {
                        abs(total.x) > abs(total.y) ->
                            if (seekEnabled && state.duration > 0) GestureMode.Seek else GestureMode.Ignored

                        startOffset.x < size.width / 2f ->
                            if (activity != null) GestureMode.Brightness else GestureMode.Ignored

                        else -> if (audioManager != null) GestureMode.Volume else GestureMode.Ignored
                    }
                    when (mode) {
                        GestureMode.Seek -> startPosition = state.currentPosition
                        GestureMode.Brightness -> {
                            val current = activity?.window?.attributes?.screenBrightness ?: -1f
                            // 小于 0 表示跟随系统亮度，读不到具体数值，从中间开始调
                            startBrightness = if (current < 0f) 0.5f else current
                        }

                        GestureMode.Volume -> {
                            val max = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 0
                            val current = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
                            startVolume = if (max > 0) current.toFloat() / max else 0f
                        }

                        else -> Unit
                    }
                }

                when (mode) {
                    GestureMode.Seek -> {
                        val duration = state.duration
                        val delta = (total.x / size.width * SEEK_RANGE_MS).toLong()
                        seekTarget = (startPosition + delta).coerceIn(0L, duration)
                        onFeedback(GestureFeedback.Seek(seekTarget, duration))
                    }

                    GestureMode.Brightness -> {
                        // 向上滑为正
                        val fraction = (startBrightness - total.y / size.height).coerceIn(0.01f, 1f)
                        activity?.window?.let { window ->
                            val attributes = window.attributes
                            attributes.screenBrightness = fraction
                            window.attributes = attributes
                        }
                        onFeedback(GestureFeedback.Brightness(fraction))
                    }

                    GestureMode.Volume -> {
                        val fraction = (startVolume - total.y / size.height).coerceIn(0f, 1f)
                        audioManager?.let {
                            val max = it.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                            it.setStreamVolume(AudioManager.STREAM_MUSIC, (fraction * max).roundToInt(), 0)
                        }
                        onFeedback(GestureFeedback.Volume(fraction))
                    }

                    else -> return@detectDragGestures
                }
                change.consume()
            }
        )
    }
}

@Composable
internal fun GestureFeedbackView(feedback: GestureFeedback, modifier: Modifier = Modifier) {
    val text: String
    val fraction: Float
    when (feedback) {
        is GestureFeedback.Seek -> {
            text = "${formatTime(feedback.position)} / ${formatTime(feedback.duration)}"
            fraction = if (feedback.duration > 0) feedback.position.toFloat() / feedback.duration else 0f
        }

        is GestureFeedback.Brightness -> {
            fraction = feedback.fraction
            text = stringResource(R.string.dkcompose_brightness, (fraction * 100).roundToInt())
        }

        is GestureFeedback.Volume -> {
            fraction = feedback.fraction
            text = stringResource(R.string.dkcompose_volume, (fraction * 100).roundToInt())
        }
    }
    Column(
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = text, color = Color.White, fontSize = 15.sp)
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { fraction.coerceIn(0f, 1f) },
            modifier = Modifier
                .width(120.dp)
                .height(3.dp),
            color = Color.White,
            trackColor = Color.White.copy(alpha = 0.3f),
            gapSize = 0.dp,
            drawStopIndicator = {}
        )
    }
}

@Preview(name = "手势提示")
@Composable
private fun GestureFeedbackPreview() {
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GestureFeedbackView(GestureFeedback.Seek(position = 83_000L, duration = 300_000L))
        GestureFeedbackView(GestureFeedback.Brightness(0.6f))
        GestureFeedbackView(GestureFeedback.Volume(0.35f))
    }
}
