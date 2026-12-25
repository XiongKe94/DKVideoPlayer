package xyz.doikki.dkplayer.compose

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import coil3.compose.AsyncImage
import xyz.doikki.dkplayer.bean.FeedItem
import xyz.doikki.dkplayer.util.DataUtil
import xyz.doikki.videoplayer.compose.DKPlayerState
import xyz.doikki.videoplayer.compose.PlayState
import xyz.doikki.videoplayer.compose.R as ComposeR
import xyz.doikki.videoplayer.compose.SurfaceType
import xyz.doikki.videoplayer.compose.VideoScale
import xyz.doikki.videoplayer.compose.VideoSurface
import xyz.doikki.videoplayer.compose.rememberDKPlayerState
import xyz.doikki.videoplayer.compose.rememberVideoPreloader

private const val PRELOAD_AHEAD = 2

/**
 * 短视频信息流：VerticalPager 上下滑动，对应 View demo 里的 Ttkk2Activity。
 *
 * 数据是混排的（见 [FeedItem]）：竖屏视频、横屏视频、视频广告、图文。
 *
 * - 整个页面只有一个播放器，停在哪一页就在哪一页出画面；停在图文页时播放器释放
 * - 没有用默认控制层，直接在 [VideoSurface] 上叠自己的 UI
 * - 预缓存交给内核：[rememberVideoPreloader] 在内核不支持时返回 null，调用处不用区分内核
 * - 右上角的按钮可以切换内核和渲染视图
 */
@Composable
fun ShortVideoScreen(
    kernel: Kernel,
    onKernelChange: (Kernel) -> Unit,
    surfaceType: SurfaceType,
    onSurfaceTypeChange: (SurfaceType) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val feed = remember { DataUtil.getShortFeedFromAssets(context) }
    // 播放和预缓存用同一个工厂，预缓存的数据播放时才能命中
    val factory = remember(kernel) { kernel.createFactory(context) }
    val state = rememberDKPlayerState(playerFactory = factory)
    val preloader = rememberVideoPreloader(factory)
    val pagerState = rememberPagerState { feed.size }
    // 播放器当前在哪一页。不能直接用 pagerState.settledPage 判断：它变化时播放器还是上一个视频的状态，
    // 新页面会先按“上一个视频正在播放”渲染一帧，把封面撤掉露出黑屏
    var playingPage by remember { mutableIntStateOf(-1) }

    // 菜单里换了内核：当前视频换内核接着播，停在图文页时只是记下
    LaunchedEffect(factory) { state.switchPlayerFactory(factory) }

    // 只在翻页停稳后切换，滑动过程中当前视频继续播放
    LaunchedEffect(pagerState.settledPage) {
        val page = pagerState.settledPage
        val item = feed.getOrNull(page) ?: return@LaunchedEffect
        state.isLooping = true
        playingPage = page
        val videoUrl = item.videoUrl
        if (videoUrl != null) state.play(videoUrl) else state.release()
    }

    // 翻页或换内核（预缓存器跟着内核换）之后重新排预缓存：只保留接下来几条，其余的（包括正在播放的这条）都取消。
    // 两次窗口里都有的地址不动，免得下到一半被取消再重新请求。图文页没有视频地址，自然被跳过
    val preloading = remember(preloader) { mutableSetOf<String>() }
    LaunchedEffect(pagerState.settledPage, preloader) {
        val page = pagerState.settledPage
        val wanted = (1..PRELOAD_AHEAD).mapNotNull { feed.getOrNull(page + it)?.videoUrl }
        (preloading - wanted.toSet()).forEach { preloader?.cancel(it) }
        preloading.clear()
        preloading += wanted
        wanted.forEach { preloader?.preload(it) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            // 提前组合上下各一页，滑动时封面已经加载好
            beyondViewportPageCount = 1,
            key = { feed[it].id }
        ) { page ->
            val item = feed[page]
            when (item.type) {
                FeedItem.TYPE_IMAGE -> ImagePage(item)
                else -> VideoPage(
                    item = item,
                    state = state,
                    isCurrent = page == playingPage,
                    surfaceType = surfaceType
                )
            }
        }

        IconButton(
            onClick = onBack,
            modifier = Modifier
                .statusBarsPadding()
                .padding(4.dp)
        ) {
            Icon(
                painter = painterResource(ComposeR.drawable.dkcompose_ic_back),
                contentDescription = "返回",
                tint = Color.White
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 4.dp, end = 12.dp),
            horizontalAlignment = Alignment.End
        ) {
            PlayerOptionsButton(
                kernel = kernel,
                onKernelChange = onKernelChange,
                surfaceType = surfaceType,
                onSurfaceTypeChange = onSurfaceTypeChange,
                onDarkBackground = true
            )
            Text(
                text = if (preloader != null) "预缓存已开启" else "该内核暂不支持预缓存",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 2.dp, end = 4.dp)
            )
        }
    }
}

/**
 * 视频页，普通视频和视频广告共用。竖屏视频铺满裁剪，横屏视频完整显示在中间；
 * 用数据里的宽高决定，而不是等播放器上报，这样封面和视频从一开始就是同一种摆法。
 */
@Composable
private fun VideoPage(item: FeedItem, state: DKPlayerState, isCurrent: Boolean, surfaceType: SurfaceType) {
    val context = LocalContext.current
    val playState = state.playState
    // 真正有画面之后才撤掉封面。不能用 playState 判断：内核准备好到第一帧出来之间还有几帧是黑的
    val hasFrame = isCurrent && state.isVideoRendered
    val isAd = item.type == FeedItem.TYPE_AD

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = isCurrent
            ) { state.togglePlay() }
    ) {
        if (isCurrent) {
            VideoSurface(
                state = state,
                modifier = Modifier.fillMaxSize(),
                scale = if (item.isPortrait) VideoScale.Crop else VideoScale.Fit,
                surfaceType = surfaceType
            )
        }

        // 封面一直留在组合里，只用透明度切换：播放器离开这一页时封面能立刻盖回来，不用等图片重新加载
        item.coverUrl?.let { cover ->
            NetworkImage(
                url = cover,
                crop = item.isPortrait,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = if (hasFrame) 0f else 1f }
            )
        }

        if (isCurrent && playState == PlayState.Paused) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.4f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(ComposeR.drawable.dkcompose_ic_play),
                    contentDescription = "播放",
                    tint = Color.White,
                    modifier = Modifier.size(44.dp)
                )
            }
        }

        if (isCurrent && playState == PlayState.Error) {
            Text(
                text = "播放出错，点击重试",
                color = Color.White,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        FeedInfo(item = item, badge = if (isAd) "广告" else null) {
            if (isAd) {
                Text(
                    text = item.adButtonText ?: "了解详情",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF2F6BFF))
                        .clickable {
                            item.adUrl?.let { url ->
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) }
                            }
                        }
                        .padding(vertical = 11.dp)
                )
            }

            val lineModifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
            val loading = isCurrent && (playState == PlayState.Preparing || state.isBuffering)
            if (loading) {
                LinearProgressIndicator(
                    modifier = lineModifier,
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.25f),
                    gapSize = 0.dp
                )
            } else {
                LinearProgressIndicator(
                    progress = {
                        if (isCurrent && state.duration > 0) {
                            (state.currentPosition.toFloat() / state.duration).coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                    },
                    modifier = lineModifier,
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.25f),
                    gapSize = 0.dp,
                    drawStopIndicator = {}
                )
            }
        }
    }
}

/** 图文页：一张或多张图片，多张时左右滑动 */
@Composable
private fun ImagePage(item: FeedItem) {
    val images = item.images.orEmpty()
    val imagePager = rememberPagerState { images.size }

    Box(modifier = Modifier.fillMaxSize()) {
        HorizontalPager(state = imagePager, modifier = Modifier.fillMaxSize()) { index ->
            NetworkImage(url = images[index], crop = true, modifier = Modifier.fillMaxSize())
        }

        FeedInfo(item = item, badge = "图文") {
            if (images.size > 1) {
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 12.dp)
                ) {
                    repeat(images.size) { index ->
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (index == imagePager.currentPage) Color.White else Color.White.copy(alpha = 0.4f)
                                )
                        )
                    }
                }
            }
        }
    }
}

/** 页面底部的作者、标题和类型标识，[extra] 放在标题下面 */
@Composable
private fun BoxScope.FeedInfo(
    item: FeedItem,
    badge: String?,
    extra: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.6f))))
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 32.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "@${item.author}",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            if (badge != null) {
                Text(
                    text = badge,
                    color = Color.White,
                    fontSize = 11.sp,
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .border(1.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(3.dp))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }
        }
        Text(
            text = item.title,
            color = Color.White,
            fontSize = 14.sp,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 16.dp, end = 72.dp, top = 6.dp, bottom = 14.dp)
        )
        extra()
    }
}

@Composable
private fun NetworkImage(url: String, crop: Boolean, modifier: Modifier = Modifier) {
    AsyncImage(
        model = url,
        contentDescription = null,
        modifier = modifier,
        contentScale = if (crop) ContentScale.Crop else ContentScale.Fit
    )
}

@Preview(name = "短视频页")
@Composable
private fun ShortVideoScreenPreview() {
    DemoTheme {
        ShortVideoScreen(
            kernel = Kernel.Media3,
            onKernelChange = {},
            surfaceType = SurfaceType.Texture,
            onSurfaceTypeChange = {},
            onBack = {}
        )
    }
}
