package xyz.doikki.dkplayer.compose

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import xyz.doikki.dkplayer.util.DataUtil
import xyz.doikki.videoplayer.compose.DKVideoPlayer
import xyz.doikki.videoplayer.compose.FullscreenEffect
import xyz.doikki.videoplayer.compose.SurfaceType
import xyz.doikki.videoplayer.compose.rememberDKPlayerState

private const val PLAYER_COUNT = 3

/**
 * 多个视频同时播放：每个视频一个 [xyz.doikki.videoplayer.compose.DKPlayerState]，点哪个播哪个，互不打断。
 *
 * - 每个播放器都关掉了音频焦点，否则后开始的会把先开始的挤停
 * - 其中一个全屏时其余的不显示，但还在播
 */
@Composable
fun MultiPlayerScreen(
    kernel: Kernel,
    onKernelChange: (Kernel) -> Unit,
    surfaceType: SurfaceType,
    onSurfaceTypeChange: (SurfaceType) -> Unit,
    onBack: () -> Unit
) {
    val videos = remember { DataUtil.getVideoList().take(PLAYER_COUNT) }
    val context = LocalContext.current
    // 放在列表外面创建，全屏时其余播放器离开界面也不会被释放
    val states = videos.mapIndexed { index, video ->
        key(index) {
            val state = rememberDKPlayerState(
                playerFactory = remember { kernel.createFactory(context) },
                enableAudioFocus = false
            )
            remember(state) { state.setUrl(video.getUrl()) }
            state
        }
    }
    var fullscreenIndex by remember { mutableIntStateOf(-1) }
    val isFullscreen = fullscreenIndex != -1

    FullscreenEffect(isFullscreen = isFullscreen, onExitFullscreen = { fullscreenIndex = -1 })

    DemoScaffold(
        title = "多视频播放",
        onBack = onBack,
        isFullscreen = isFullscreen,
        actions = {
            PlayerOptionsButton(
                kernel = kernel,
                onKernelChange = { newKernel ->
                    onKernelChange(newKernel)
                    states.forEach { it.switchPlayerFactory(newKernel.createFactory(context)) }
                },
                surfaceType = surfaceType,
                onSurfaceTypeChange = onSurfaceTypeChange,
                modifier = Modifier.padding(end = 8.dp)
            )
        }
    ) {
        if (isFullscreen) {
            DKVideoPlayer(
                state = states[fullscreenIndex],
                modifier = Modifier.fillMaxSize(),
                title = videos[fullscreenIndex].getTitle(),
                surfaceType = surfaceType,
                isFullscreen = true,
                onFullscreenChange = { fullscreenIndex = -1 }
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                videos.forEachIndexed { index, video ->
                    DKVideoPlayer(
                        state = states[index],
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f),
                        title = video.getTitle(),
                        surfaceType = surfaceType,
                        onFullscreenChange = { fullscreenIndex = if (it) index else -1 },
                        cover = {
                            AsyncImage(
                                model = video.getThumb(),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                    )
                    Text(
                        text = video.getTitle(),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Preview(name = "多个视频同时播放页")
@Composable
private fun MultiPlayerScreenPreview() {
    DemoTheme {
        MultiPlayerScreen(
            kernel = Kernel.Media3,
            onKernelChange = {},
            surfaceType = SurfaceType.Texture,
            onSurfaceTypeChange = {},
            onBack = {}
        )
    }
}
