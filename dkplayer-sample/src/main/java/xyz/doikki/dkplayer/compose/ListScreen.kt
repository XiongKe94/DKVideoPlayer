package xyz.doikki.dkplayer.compose

import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.bumptech.glide.Glide
import xyz.doikki.dkplayer.util.DataUtil
import xyz.doikki.videoplayer.compose.DKVideoPlayer
import xyz.doikki.videoplayer.compose.FullscreenEffect
import xyz.doikki.videoplayer.compose.PlayState
import xyz.doikki.videoplayer.compose.SurfaceType
import xyz.doikki.videoplayer.compose.rememberDKPlayerState

/**
 * 列表播放：整个列表共用一个 [xyz.doikki.videoplayer.compose.DKPlayerState]，
 * 点哪一项就在哪一项里放 [DKVideoPlayer]；正在播放的那一项滑出屏幕时释放播放器。
 *
 * 标题栏右侧的按钮可以切换内核和渲染视图。
 */
@Composable
fun ListScreen(
    kernel: Kernel,
    onKernelChange: (Kernel) -> Unit,
    surfaceType: SurfaceType,
    onSurfaceTypeChange: (SurfaceType) -> Unit,
    onBack: () -> Unit
) {
    val videos = remember { DataUtil.getVideoList() }
    val context = LocalContext.current
    val state = rememberDKPlayerState(playerFactory = remember { kernel.createFactory(context) })
    val listState = rememberLazyListState()
    var playingIndex by remember { mutableIntStateOf(-1) }
    var isFullscreen by remember { mutableStateOf(false) }
    // 列表项的 onDispose 里要读到最新的全屏状态
    val latestFullscreen by rememberUpdatedState(isFullscreen)

    FullscreenEffect(isFullscreen = isFullscreen, onExitFullscreen = { isFullscreen = false })

    DemoScaffold(
        title = "列表播放",
        onBack = onBack,
        isFullscreen = isFullscreen,
        actions = {
            PlayerOptionsButton(
                kernel = kernel,
                onKernelChange = { newKernel ->
                    onKernelChange(newKernel)
                    state.playerFactory = newKernel.createFactory(context)
                    // 正在播放的那一项用新内核重新开始，没有在播放的话下次点击时生效
                    if (state.playState != PlayState.Idle) {
                        state.release()
                        state.start()
                    }
                },
                surfaceType = surfaceType,
                onSurfaceTypeChange = onSurfaceTypeChange,
                modifier = Modifier.padding(end = 8.dp)
            )
        }
    ) {
        val playing = videos.getOrNull(playingIndex)
        if (isFullscreen && playing != null) {
            // 全屏时不显示列表，同一个 state 换一个地方出画面；
            // 退出全屏后列表按原来的滚动位置恢复，画面回到列表项里
            DKVideoPlayer(
                state = state,
                modifier = Modifier.fillMaxSize(),
                title = playing.getTitle(),
                surfaceType = surfaceType,
                isFullscreen = true,
                onFullscreenChange = { isFullscreen = it }
            )
        } else {
            LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                itemsIndexed(videos) { index, video ->
                    Column(modifier = Modifier.padding(bottom = 12.dp)) {
                        val itemModifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                        if (index == playingIndex) {
                            DKVideoPlayer(
                                state = state,
                                modifier = itemModifier,
                                title = video.getTitle(),
                                surfaceType = surfaceType,
                                onFullscreenChange = { isFullscreen = it }
                            )
                            // 这一项滑出屏幕（离开组合）时停止播放；进入全屏导致的离开不算
                            DisposableEffect(Unit) {
                                onDispose {
                                    if (!latestFullscreen && playingIndex == index) {
                                        state.release()
                                        playingIndex = -1
                                    }
                                }
                            }
                        } else {
                            Cover(
                                thumb = video.getThumb(),
                                modifier = itemModifier,
                                onClick = {
                                    playingIndex = index
                                    state.play(video.getUrl())
                                }
                            )
                        }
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
}

@Composable
private fun Cover(thumb: String, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .background(Color.Black)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        // 工程里已经有 Glide，封面直接用 ImageView 加载，不再引入别的图片库
        AndroidView(
            factory = { context ->
                ImageView(context).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
            },
            modifier = Modifier.fillMaxSize(),
            update = { Glide.with(it).load(thumb).into(it) }
        )
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.55f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(xyz.doikki.videoplayer.compose.R.drawable.dkcompose_ic_play),
                contentDescription = "播放",
                tint = Color.White,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}
