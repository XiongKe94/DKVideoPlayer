package xyz.doikki.dkplayer.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import xyz.doikki.videoplayer.compose.PlayState
import xyz.doikki.videoplayer.compose.SurfaceType
import xyz.doikki.videoplayer.compose.rememberDKPlayerState

private const val BANNER_SIZE = 5
private const val AD_DWELL_MS = 3000L

// HorizontalPager 没有自带的循环，用一个足够大的页数、从中间开始，左右都能一直滑
private const val LOOP_ROUNDS = 10_000

/**
 * 视频 Banner：HorizontalPager 做的横向轮播，图片广告和视频混排，首尾相接循环。
 *
 * - 整个 Banner 只有一个播放器，停在视频页就自动播放，停在广告页时播放器释放
 * - 自动轮播：广告停留 [AD_DWELL_MS]，视频播完才翻到下一页；手指按住拖动时不翻
 * - 没有播放控制，不能暂停；视频右上角的静音开关对所有页生效，每次进入页面恢复 [DEFAULT_MUTED]
 */
@Composable
fun BannerScreen(
    kernel: Kernel,
    onKernelChange: (Kernel) -> Unit,
    surfaceType: SurfaceType,
    onSurfaceTypeChange: (SurfaceType) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val items = remember { demoMediaItems().take(BANNER_SIZE) }
    val state = rememberDKPlayerState(playerFactory = remember { kernel.createFactory(context) })
    var muted by remember { mutableStateOf(DEFAULT_MUTED) }
    val canLoop = items.size > 1
    val pageCount = if (canLoop) items.size * LOOP_ROUNDS else items.size
    val pagerState = rememberPagerState(initialPage = if (canLoop) pageCount / 2 else 0) { pageCount }
    // 播放器当前在哪一页，和短视频页一样不能直接用 settledPage 判断
    var playingPage by remember { mutableIntStateOf(-1) }
    val isDragged by pagerState.interactionSource.collectIsDraggedAsState()
    val settledPage = pagerState.settledPage
    val settledItem = items[settledPage % items.size]

    LaunchedEffect(muted) { state.isMuted = muted }

    LaunchedEffect(settledPage) {
        // 只有一条时没有下一页可翻，让视频自己循环
        state.isLooping = !canLoop
        playingPage = settledPage
        val videoUrl = settledItem.videoUrl
        if (videoUrl != null) state.play(videoUrl) else state.release()
    }

    val playState = state.playState
    val videoEnded = playingPage == settledPage && playState == PlayState.Completed
    val videoFailed = playingPage == settledPage && playState == PlayState.Error
    LaunchedEffect(settledPage, isDragged, videoEnded, videoFailed) {
        if (!canLoop || isDragged) return@LaunchedEffect
        when {
            // 出错的视频当成广告处理，停一会儿翻走
            !settledItem.isVideo || videoFailed -> delay(AD_DWELL_MS)
            !videoEnded -> return@LaunchedEffect
        }
        pagerState.animateScrollToPage(settledPage + 1)
    }

    DemoScaffold(
        title = "视频 Banner",
        onBack = onBack,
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
        Box(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(12.dp))
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                // 提前组合左右各一页，翻页时封面已经加载好
                beyondViewportPageCount = 1
            ) { page ->
                AutoPlayMediaCard(
                    item = items[page % items.size],
                    state = state,
                    isCurrent = page == playingPage,
                    surfaceType = surfaceType,
                    muted = muted,
                    onMutedChange = { muted = it },
                    modifier = Modifier.fillMaxSize()
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
            ) {
                val currentIndex = pagerState.currentPage % items.size
                repeat(items.size) { index ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (index == currentIndex) Color.White else Color.White.copy(alpha = 0.4f))
                    )
                }
            }
        }

        Text(
            text = "${settledItem.title} · ${if (settledItem.isVideo) "视频播完自动翻到下一页" else "广告停留 ${AD_DWELL_MS / 1000} 秒"}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}

@Preview(name = "视频 Banner", showSystemUi = true)
@Composable
private fun BannerScreenPreview() {
    DemoTheme {
        BannerScreen(
            kernel = Kernel.Media3,
            onKernelChange = {},
            surfaceType = SurfaceType.Texture,
            onSurfaceTypeChange = {},
            onBack = {}
        )
    }
}
