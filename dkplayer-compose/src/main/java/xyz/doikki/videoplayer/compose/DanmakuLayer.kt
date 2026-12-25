package xyz.doikki.videoplayer.compose

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.rememberTextMeasurer

/**
 * 弹幕层，跟着播放器走：播放时滚动，暂停时停住，播放完成或 [DKPlayerState.release] 后清空。
 *
 * 一般放在 [DKVideoPlayer] 的 `overlay` 里，大小由 [modifier] 决定。
 */
@Composable
fun DanmakuLayer(state: DanmakuState, playerState: DKPlayerState, modifier: Modifier = Modifier) {
    val playState = playerState.playState
    LaunchedEffect(state, playState) {
        if (playState == PlayState.Completed || playState == PlayState.Idle) state.clear()
    }
    DanmakuLayer(state = state, isRunning = playState == PlayState.Playing, modifier = modifier)
}

/**
 * 弹幕层，不绑定播放器，滚不滚动由 [isRunning] 决定。
 *
 * 每帧只重画，不重组。同一个 [state] 同时只应该有一个弹幕层在显示。
 */
@Composable
fun DanmakuLayer(state: DanmakuState, isRunning: Boolean, modifier: Modifier = Modifier) {
    // 排好版的文字由 state 自己留着，这里不用再缓存
    val measurer = rememberTextMeasurer(cacheSize = 0)
    LaunchedEffect(state, isRunning) {
        if (!isRunning) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            state.advance(now - last)
            last = now
        }
    }
    Canvas(
        modifier = modifier
            .clipToBounds()
            // 整层一起变透明，描边和文字重叠的地方不会更深
            .graphicsLayer { alpha = state.alpha.coerceIn(0f, 1f) }
    ) {
        state.draw(scope = this, measurer = measurer)
    }
}
