package xyz.doikki.dkplayer.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import xyz.doikki.videoplayer.compose.DKPlayerState
import xyz.doikki.videoplayer.compose.DKVideoPlayer
import xyz.doikki.videoplayer.compose.FullscreenEffect
import xyz.doikki.videoplayer.compose.SurfaceType
import xyz.doikki.videoplayer.compose.VideoScale
import xyz.doikki.videoplayer.compose.formatTime
import xyz.doikki.videoplayer.compose.rememberDKPlayerState

/**
 * 单个播放器页面，点播和直播共用。
 */
@Composable
fun PlayerScreen(
    title: String,
    url: String,
    isLive: Boolean,
    kernel: Kernel,
    onKernelChange: (Kernel) -> Unit,
    surfaceType: SurfaceType,
    onSurfaceTypeChange: (SurfaceType) -> Unit,
    onBack: () -> Unit
) {
    // 内核只在创建时注入一次，之后切换内核走下面的 switchPlayerFactory
    val context = LocalContext.current
    val state = rememberDKPlayerState(playerFactory = remember { kernel.createFactory(context) })
    var isFullscreen by remember { mutableStateOf(false) }
    var scale by remember { mutableStateOf(VideoScale.Fit) }

    LaunchedEffect(url) { state.play(url) }

    FullscreenEffect(isFullscreen = isFullscreen, onExitFullscreen = { isFullscreen = false })

    DemoScaffold(title = title, onBack = onBack, isFullscreen = isFullscreen) {
        DKVideoPlayer(
            state = state,
            // 全屏只是换一个 Modifier，播放器还是同一个，不会重新创建
            modifier = if (isFullscreen) Modifier.fillMaxSize() else Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f),
            title = title,
            scale = scale,
            surfaceType = surfaceType,
            isLive = isLive,
            isFullscreen = isFullscreen,
            onFullscreenChange = { isFullscreen = it },
            // 这个页面的播放器不在滚动区域里，非全屏也开启滑动手势
            gesturesEnabled = true
        )

        if (!isFullscreen) {
            SettingsPanel(
                state = state,
                isLive = isLive,
                kernel = kernel,
                onKernelChange = { newKernel ->
                    onKernelChange(newKernel)
                    state.switchPlayerFactory(newKernel.createFactory(context))
                },
                scale = scale,
                onScaleChange = { scale = it },
                surfaceType = surfaceType,
                onSurfaceTypeChange = onSurfaceTypeChange
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsPanel(
    state: DKPlayerState,
    isLive: Boolean,
    kernel: Kernel,
    onKernelChange: (Kernel) -> Unit,
    scale: VideoScale,
    onScaleChange: (VideoScale) -> Unit,
    surfaceType: SurfaceType,
    onSurfaceTypeChange: (SurfaceType) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 直接读 state 的属性，状态变化时这里会自动重组
        val size = state.videoSize
        Text(
            text = buildString {
                append("状态：${state.playState}")
                if (state.isBuffering) append("（缓冲中）")
                append("\n分辨率：${size.width} × ${size.height}")
                if (!isLive) {
                    append("\n进度：${formatTime(state.currentPosition)} / ${formatTime(state.duration)}")
                    append("，已缓冲 ${state.bufferedPercentage}%")
                }
            },
            style = MaterialTheme.typography.bodyMedium
        )

        SectionTitle("播放内核")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Kernel.entries.forEach { item ->
                FilterChip(
                    selected = item == kernel,
                    onClick = { if (item != kernel) onKernelChange(item) },
                    label = { Text(item.label) }
                )
            }
        }

        if (!isLive) {
            SectionTitle("倍速")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0.5f, 0.75f, 1f, 1.5f, 2f).forEach { speed ->
                    FilterChip(
                        selected = state.speed == speed,
                        onClick = { state.speed = speed },
                        label = { Text("${speed}x") }
                    )
                }
            }
        }

        SectionTitle("画面比例")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VideoScale.entries.forEach { item ->
                FilterChip(
                    selected = item == scale,
                    onClick = { onScaleChange(item) },
                    label = { Text(item.label()) }
                )
            }
        }

        SectionTitle("渲染视图")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SurfaceType.entries.forEach { item ->
                FilterChip(
                    selected = item == surfaceType,
                    onClick = { onSurfaceTypeChange(item) },
                    label = { Text(item.label()) }
                )
            }
        }

        SwitchRow(text = "静音", checked = state.isMuted, onCheckedChange = { state.isMuted = it })
        if (!isLive) {
            SwitchRow(text = "循环播放", checked = state.isLooping, onCheckedChange = { state.isLooping = it })
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
private fun SwitchRow(text: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = text, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun VideoScale.label(): String = when (this) {
    VideoScale.Fit -> "默认"
    VideoScale.Crop -> "居中裁剪"
    VideoScale.Fill -> "拉伸铺满"
    VideoScale.Ratio16x9 -> "16:9"
    VideoScale.Ratio4x3 -> "4:3"
    VideoScale.Original -> "原始大小"
}

@Preview(name = "点播页", showSystemUi = true)
@Composable
private fun VodScreenPreview() {
    DemoTheme {
        PlayerScreen(
            title = "点播",
            url = "",
            isLive = false,
            kernel = Kernel.Media3,
            onKernelChange = {},
            surfaceType = SurfaceType.Texture,
            onSurfaceTypeChange = {},
            onBack = {}
        )
    }
}

@Preview(name = "直播页", showSystemUi = true)
@Composable
private fun LiveScreenPreview() {
    DemoTheme {
        PlayerScreen(
            title = "直播",
            url = "",
            isLive = true,
            kernel = Kernel.Ijk,
            onKernelChange = {},
            surfaceType = SurfaceType.Surface,
            onSurfaceTypeChange = {},
            onBack = {}
        )
    }
}
