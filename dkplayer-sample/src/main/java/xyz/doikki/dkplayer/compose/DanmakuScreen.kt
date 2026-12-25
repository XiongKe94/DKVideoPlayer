package xyz.doikki.dkplayer.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.util.DataUtil
import xyz.doikki.videoplayer.compose.DKVideoPlayer
import xyz.doikki.videoplayer.compose.DanmakuItem
import xyz.doikki.videoplayer.compose.DanmakuLayer
import xyz.doikki.videoplayer.compose.FullscreenEffect
import xyz.doikki.videoplayer.compose.SurfaceType
import xyz.doikki.videoplayer.compose.rememberDKPlayerState
import xyz.doikki.videoplayer.compose.rememberDanmakuState

/**
 * 弹幕：播放时每 100ms 模拟一条，也可以手动发文字弹幕和带图标、圆角背景的弹幕；速度、密度、透明度可调。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DanmakuScreen(
    kernel: Kernel,
    onKernelChange: (Kernel) -> Unit,
    surfaceType: SurfaceType,
    onSurfaceTypeChange: (SurfaceType) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val state = rememberDKPlayerState(playerFactory = remember { kernel.createFactory(context) })
    val danmaku = rememberDanmakuState()
    var isFullscreen by remember { mutableStateOf(false) }
    // 桌面图标是 adaptive icon，painterResource 读不了，转成位图
    val icon = remember {
        ContextCompat.getDrawable(context, R.mipmap.ic_launcher_round)?.toBitmap()?.asImageBitmap()
    }

    LaunchedEffect(Unit) { state.play(DataUtil.SAMPLE_URL) }

    val isPlaying = state.isPlaying
    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            danmaku.add(DanmakuItem(text = "破防了"))
            delay(100)
        }
    }

    FullscreenEffect(isFullscreen = isFullscreen, onExitFullscreen = { isFullscreen = false })

    DemoScaffold(
        title = "弹幕",
        onBack = onBack,
        isFullscreen = isFullscreen,
        actions = {
            PlayerOptionsButton(
                kernel = kernel,
                onKernelChange = { newKernel ->
                    onKernelChange(newKernel)
                    state.switchPlayerFactory(newKernel.createFactory(context))
                },
                surfaceType = surfaceType,
                onSurfaceTypeChange = onSurfaceTypeChange,
                modifier = Modifier.padding(end = 8.dp)
            )
        }
    ) {
        DKVideoPlayer(
            state = state,
            modifier = if (isFullscreen) Modifier.fillMaxSize() else Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f),
            title = "弹幕",
            surfaceType = surfaceType,
            isFullscreen = isFullscreen,
            onFullscreenChange = { isFullscreen = it },
            overlay = {
                DanmakuLayer(state = danmaku, playerState = state, modifier = Modifier.fillMaxSize())
            }
        )

        if (!isFullscreen) Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { danmaku.isVisible = true }) { Text("显示弹幕") }
                Button(onClick = { danmaku.isVisible = false }) { Text("隐藏弹幕") }
                Button(
                    onClick = {
                        danmaku.add(DanmakuItem(text = "这是一条文字弹幕~", borderColor = Color.Green))
                    }
                ) { Text("发送一条普通弹幕") }
                Button(
                    onClick = {
                        danmaku.add(
                            DanmakuItem(
                                text = "这是一条自定义弹幕~",
                                textColor = Color.Red,
                                backgroundColor = Color(0x65777777),
                                icon = icon
                            )
                        )
                    }
                ) { Text("发送一条自定义弹幕") }
            }

            Text(text = "速度", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0.5f, 1f, 1.5f, 2f).forEach { speed ->
                    FilterChip(
                        selected = danmaku.speed == speed,
                        onClick = { danmaku.speed = speed },
                        label = { Text("${speed}x") }
                    )
                }
            }

            Text(text = "密度（显示区域）", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0.25f to "1/4 屏", 0.5f to "半屏", 1f to "全屏").forEach { (area, label) ->
                    FilterChip(
                        selected = danmaku.displayArea == area,
                        onClick = { danmaku.displayArea = area },
                        label = { Text(label) }
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(text = "排满后允许重叠", modifier = Modifier.weight(1f))
                Switch(checked = danmaku.allowOverlap, onCheckedChange = { danmaku.allowOverlap = it })
            }

            Text(
                text = "不透明度 ${(danmaku.alpha * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelLarge
            )
            Slider(value = danmaku.alpha, onValueChange = { danmaku.alpha = it }, valueRange = 0.1f..1f)
        }
    }
}

@Preview(name = "弹幕页")
@Composable
private fun DanmakuScreenPreview() {
    DemoTheme {
        DanmakuScreen(
            kernel = Kernel.Media3,
            onKernelChange = {},
            surfaceType = SurfaceType.Texture,
            onSurfaceTypeChange = {},
            onBack = {}
        )
    }
}
