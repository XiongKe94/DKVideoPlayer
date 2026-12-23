package xyz.doikki.dkplayer.compose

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
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import xyz.doikki.dkplayer.util.DataUtil
import xyz.doikki.videoplayer.compose.DKVideoPlayer
import xyz.doikki.videoplayer.compose.FullscreenEffect
import xyz.doikki.videoplayer.compose.PlayState
import xyz.doikki.videoplayer.compose.R as ComposeR
import xyz.doikki.videoplayer.compose.SurfaceType
import xyz.doikki.videoplayer.compose.rememberDKPlayerState

private const val VIDEO_ASPECT_RATIO = 16f / 9f

/**
 * 列表播放：整个列表共用一个 [xyz.doikki.videoplayer.compose.DKPlayerState]，
 * 哪一项在播放就在哪一项里放 [DKVideoPlayer]；正在播放的那一项滑出屏幕时释放播放器。
 *
 * - 自动播放：进入页面和每次往下翻停下来时，播放第一个画面完整露出来的视频（见 [firstMostVisibleVideo]）；
 *   往回翻时，正在播的视频只要画面还完整露着就不换，没有在播的或者它被挡住了才按同样的规则选
 * - 也可以直接点某一项的封面播放它；手动点的这一项不受自动播放影响，直到它滑出屏幕才恢复自动播放
 * - 标题栏右侧的按钮可以切换内核和渲染视图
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
    var isManualPlay by remember { mutableStateOf(false) }
    var isFullscreen by remember { mutableStateOf(false) }
    // 列表项的 onDispose 里要读到最新的全屏状态
    val latestFullscreen by rememberUpdatedState(isFullscreen)

    FullscreenEffect(isFullscreen = isFullscreen, onExitFullscreen = { isFullscreen = false })

    // 滑动过程中返回 null，停下来才去算该播哪一项，所以滑动时不会频繁切换视频
    LaunchedEffect(listState) {
        var lastStopIndex = 0
        var lastStopOffset = 0
        snapshotFlow {
            if (listState.isScrollInProgress) null else listState.layoutInfo.firstMostVisibleVideo()
        }.collect { target ->
            // 全屏时列表不在界面上，布局信息是旧的；目标就是正在播的那一项时不打断它（包括用户手动暂停的情况）；
            // 用户手动点的那一项还在屏幕上时，尊重用户的选择，不自动换
            if (target == null) return@collect
            // 跟上一次停下的位置比出这次是不是往回翻。不用 lastScrolledBackward：滑到顶被挡住时它是 false
            val index = listState.firstVisibleItemIndex
            val offset = listState.firstVisibleItemScrollOffset
            val scrolledBackward = index < lastStopIndex || (index == lastStopIndex && offset < lastStopOffset)
            lastStopIndex = index
            lastStopOffset = offset
            if (latestFullscreen || isManualPlay || target == playingIndex) return@collect
            // 往回翻时上面的项会先完整露出来，这时不抢正在播的视频
            val isPlaying = playingIndex != -1 &&
                state.playState != PlayState.Completed && state.playState != PlayState.Error
            if (scrolledBackward && isPlaying &&
                listState.layoutInfo.isVideoFullyVisible(playingIndex)
            ) return@collect
            val video = videos.getOrNull(target) ?: return@collect
            playingIndex = target
            state.play(video.getUrl())
        }
    }

    DemoScaffold(
        title = "列表播放",
        onBack = onBack,
        isFullscreen = isFullscreen,
        actions = {
            PlayerOptionsButton(
                kernel = kernel,
                onKernelChange = { newKernel ->
                    onKernelChange(newKernel)
                    // 有视频在播就换内核接着播；没有的话只是记下，下次点击某一项时生效
                    state.switchPlayerFactory(newKernel.createFactory(context))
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
                            .aspectRatio(VIDEO_ASPECT_RATIO)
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
                                        isManualPlay = false
                                    }
                                }
                            }
                        } else {
                            Cover(
                                thumb = video.getThumb(),
                                modifier = itemModifier,
                                onClick = {
                                    playingIndex = index
                                    isManualPlay = true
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

/**
 * 当前该自动播放哪一项：从上往下第一个视频画面完整露出来的；一个完整的都没有时，取露出最多的那个。
 *
 * 只看视频画面那一块（每一项顶部、宽度铺满、比例 [VIDEO_ASPECT_RATIO]），不算下面的标题，
 * 所以标题被挡住一部分的项也算完整。列表还没有布局出来时返回 null。
 */
private fun LazyListLayoutInfo.firstMostVisibleVideo(): Int? {
    val videoHeight = videoHeight()
    if (videoHeight <= 0) return null
    var best: Int? = null
    var bestVisible = 0
    for (item in visibleItemsInfo) {
        val visible = visibleVideoHeight(item, videoHeight)
        if (visible >= videoHeight) return item.index
        if (visible > bestVisible) {
            bestVisible = visible
            best = item.index
        }
    }
    return best
}

private fun LazyListLayoutInfo.isVideoFullyVisible(index: Int): Boolean {
    val videoHeight = videoHeight()
    val item = visibleItemsInfo.firstOrNull { it.index == index } ?: return false
    return videoHeight > 0 && visibleVideoHeight(item, videoHeight) >= videoHeight
}

private fun LazyListLayoutInfo.videoHeight(): Int = (viewportSize.width / VIDEO_ASPECT_RATIO).toInt()

private fun LazyListLayoutInfo.visibleVideoHeight(item: LazyListItemInfo, videoHeight: Int): Int =
    minOf(item.offset + videoHeight, viewportEndOffset) - maxOf(item.offset, viewportStartOffset)

@Composable
private fun Cover(thumb: String, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .background(Color.Black)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = thumb,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.55f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(ComposeR.drawable.dkcompose_ic_play),
                contentDescription = "播放",
                tint = Color.White,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Preview(name = "列表播放页")
@Composable
private fun ListScreenPreview() {
    DemoTheme {
        ListScreen(
            kernel = Kernel.Media3,
            onKernelChange = {},
            surfaceType = SurfaceType.Texture,
            onSurfaceTypeChange = {},
            onBack = {}
        )
    }
}
