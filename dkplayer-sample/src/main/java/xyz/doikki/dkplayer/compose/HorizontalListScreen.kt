package xyz.doikki.dkplayer.compose

import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import xyz.doikki.videoplayer.compose.FullscreenEffect
import xyz.doikki.videoplayer.compose.SurfaceType
import xyz.doikki.videoplayer.compose.rememberDKPlayerState

private const val NO_VIDEO = -1

/**
 * 横向列表：LazyRow 里图片广告和视频混排，滑动停下后自动播放第一个完整露出的视频（见 [autoPlayTarget]）。
 *
 * - 整个列表只有一个播放器；完整露出的只有广告时不播放
 * - 没有播放控制，不能暂停，视频循环播放
 * - 视频右上角的静音开关对所有项生效，每次进入页面恢复 [DEFAULT_MUTED]
 * - 正在播放的视频右下角有全屏按钮：全屏时不显示列表，同一个播放器换个地方出画面，播放不中断
 */
@Composable
fun HorizontalListScreen(
    kernel: Kernel,
    onKernelChange: (Kernel) -> Unit,
    surfaceType: SurfaceType,
    onSurfaceTypeChange: (SurfaceType) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val items = remember { demoMediaItems() }
    val state = rememberDKPlayerState(playerFactory = remember { kernel.createFactory(context) })
    val listState = rememberLazyListState()
    var muted by remember { mutableStateOf(DEFAULT_MUTED) }
    var playingIndex by remember { mutableIntStateOf(NO_VIDEO) }
    var isFullscreen by remember { mutableStateOf(false) }
    // 列表项的 onDispose 和下面的 collect 里要读到最新的全屏状态
    val latestFullscreen by rememberUpdatedState(isFullscreen)

    FullscreenEffect(isFullscreen = isFullscreen, onExitFullscreen = { isFullscreen = false })

    LaunchedEffect(muted) { state.isMuted = muted }

    // 滑动过程中返回 null，停下来才去算该播哪一项，所以滑动时当前视频继续播、不会频繁切换
    LaunchedEffect(listState) {
        state.isLooping = true
        snapshotFlow {
            if (listState.isScrollInProgress) null else listState.layoutInfo.autoPlayTarget(items)
        }.collect { target ->
            // 全屏时列表不在界面上，布局信息是旧的
            if (target == null || latestFullscreen || target == playingIndex) return@collect
            playingIndex = target
            val videoUrl = items.getOrNull(target)?.videoUrl
            if (videoUrl != null) state.play(videoUrl) else state.release()
        }
    }

    DemoScaffold(
        title = "横向列表",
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
        val playing = items.getOrNull(playingIndex)
        if (isFullscreen && playing != null) {
            // 退出全屏后列表按原来的滚动位置恢复，画面回到列表项里
            AutoPlayMediaCard(
                item = playing,
                state = state,
                isCurrent = true,
                surfaceType = surfaceType,
                muted = muted,
                onMutedChange = { muted = it },
                modifier = Modifier.fillMaxSize(),
                isFullscreen = true,
                onFullscreenChange = { isFullscreen = it }
            )
            return@DemoScaffold
        }
        LazyRow(
            state = listState,
            modifier = Modifier
                .padding(vertical = 16.dp)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            // 松手后吸附到某一项的左边，停下时总有一项是完整的
            flingBehavior = rememberSnapFlingBehavior(listState, SnapPosition.Start)
        ) {
            itemsIndexed(items, key = { _, item -> item.id }) { index, item ->
                Column(modifier = Modifier.fillParentMaxWidth(0.8f)) {
                    AutoPlayMediaCard(
                        item = item,
                        state = state,
                        isCurrent = index == playingIndex,
                        surfaceType = surfaceType,
                        muted = muted,
                        onMutedChange = { muted = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(12.dp)),
                        onFullscreenChange = { isFullscreen = it }
                    )
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    if (index == playingIndex) {
                        // 正在播的这一项滑出屏幕（离开组合）时停止播放；进入全屏导致的离开不算
                        DisposableEffect(Unit) {
                            onDispose {
                                if (!latestFullscreen && playingIndex == index) {
                                    state.release()
                                    playingIndex = NO_VIDEO
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 当前该自动播放哪一项：从左往右第一个完整露出来的视频。
 *
 * 完整露出的只有广告时返回 [NO_VIDEO]，不去播旁边只露出一截的视频；
 * 一项完整的都没有时，露出最多的那一项是视频就播它。列表还没有布局出来时返回 null。
 */
private fun LazyListLayoutInfo.autoPlayTarget(items: List<MediaItem>): Int? {
    if (visibleItemsInfo.isEmpty()) return null
    var hasFullyVisibleItem = false
    var mostVisible = NO_VIDEO
    var mostVisibleSize = 0
    for (info in visibleItemsInfo) {
        val visible = minOf(info.offset + info.size, viewportEndOffset) - maxOf(info.offset, viewportStartOffset)
        if (visible >= info.size) {
            if (items[info.index].isVideo) return info.index
            hasFullyVisibleItem = true
        } else if (visible > mostVisibleSize) {
            mostVisibleSize = visible
            mostVisible = info.index
        }
    }
    if (hasFullyVisibleItem) return NO_VIDEO
    return if (items.getOrNull(mostVisible)?.isVideo == true) mostVisible else NO_VIDEO
}

@Preview(name = "横向列表")
@Composable
private fun HorizontalListScreenPreview() {
    DemoTheme {
        HorizontalListScreen(
            kernel = Kernel.Media3,
            onKernelChange = {},
            surfaceType = SurfaceType.Texture,
            onSurfaceTypeChange = {},
            onBack = {}
        )
    }
}
