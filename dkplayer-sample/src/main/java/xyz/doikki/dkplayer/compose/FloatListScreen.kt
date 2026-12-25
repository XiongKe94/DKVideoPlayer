package xyz.doikki.dkplayer.compose

import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import coil3.compose.AsyncImage
import xyz.doikki.dkplayer.util.DataUtil
import xyz.doikki.videoplayer.compose.DKVideoPlayer
import xyz.doikki.videoplayer.compose.FullscreenEffect
import xyz.doikki.videoplayer.compose.R as ComposeR
import xyz.doikki.videoplayer.compose.SurfaceType

private const val VIDEO_ASPECT_RATIO = 16f / 9f

/**
 * 列表悬浮窗：点击某一项开始播放，它的画面滑出屏幕后换到系统悬浮窗里接着播，滑回来再接回列表项。
 *
 * - 悬浮窗可以拖动，上面有全屏、关闭、播放 / 暂停；点全屏会回到这个页面全屏播放
 * - 悬浮窗显示期间切到后台、退出这个页面都接着播，再进来时接回列表；没有悬浮窗时退出页面才释放播放器
 * - 没有悬浮窗权限时第一次会跳到系统设置，仍然没有就和列表播放页一样滑出屏幕即停止
 */
@Composable
fun FloatListScreen(
    kernel: Kernel,
    onKernelChange: (Kernel) -> Unit,
    surfaceType: SurfaceType,
    onSurfaceTypeChange: (SurfaceType) -> Unit,
    onBack: () -> Unit
) {
    val videos = remember { DataUtil.getVideoList() }
    val context = LocalContext.current
    // 播放器放在页面之外，退出页面后悬浮窗才能接着播
    val manager = FloatPlayerManager
    val state = remember { manager.obtainState(context = context, kernel = kernel) }
    val listState = rememberLazyListState()
    val playingIndex = manager.playingIndex
    // 从小窗点全屏进来的，第一帧就是全屏，不先闪一下列表
    var isFullscreen by remember { mutableStateOf(manager.consumeFullscreenRequest()) }
    var canDrawOverlays by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var permissionAsked by remember { mutableStateOf(false) }

    val resumeHolder = remember { booleanArrayOf(false) }
    val stopPlayback = {
        // 从权限设置页回来时不能再把已经停掉的视频续播起来
        resumeHolder[0] = false
        manager.stop()
    }

    val isPlayingVideoVisible by remember {
        derivedStateOf { listState.layoutInfo.isVideoVisible(manager.playingIndex) }
    }
    val wantFloat = playingIndex != -1 && !isFullscreen && isPlayingVideoVisible == false
    val showFloat = wantFloat && canDrawOverlays

    SideEffect { manager.surfaceType = surfaceType }
    // 列表还没排好版时不知道该不该显示，先保持原样，免得小窗多弹一次
    val isListLaidOut = isPlayingVideoVisible != null
    LaunchedEffect(showFloat, isFullscreen, isListLaidOut) {
        if (showFloat) {
            manager.showFloat(context)
        } else if (isFullscreen || isListLaidOut) {
            manager.hideFloat()
        }
    }
    LaunchedEffect(manager.fullscreenPending) {
        if (manager.consumeFullscreenRequest()) isFullscreen = true
    }
    DisposableEffect(Unit) {
        onDispose { if (!manager.isFloatShowing) manager.stop() }
    }

    FullscreenEffect(isFullscreen = isFullscreen, onExitFullscreen = { isFullscreen = false })

    val requestOverlayPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        canDrawOverlays = Settings.canDrawOverlays(context)
        if (!canDrawOverlays) {
            stopPlayback()
            Toast.makeText(context, "没有悬浮窗权限，滑出屏幕后会停止播放", Toast.LENGTH_SHORT).show()
        }
    }
    LaunchedEffect(wantFloat, canDrawOverlays) {
        if (!wantFloat || canDrawOverlays) return@LaunchedEffect
        if (permissionAsked) {
            stopPlayback()
        } else {
            permissionAsked = true
            requestOverlayPermission.launch(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, "package:${context.packageName}".toUri())
            )
        }
    }

    LifecycleResumeEffect(state) {
        if (resumeHolder[0]) {
            resumeHolder[0] = false
            state.start()
        }
        onPauseOrDispose {
            if (!manager.isFloatShowing) {
                resumeHolder[0] = state.isPlayingOrWillPlay
                state.pause()
            }
        }
    }

    DemoScaffold(
        title = "列表悬浮窗",
        onBack = onBack,
        isFullscreen = isFullscreen,
        actions = {
            PlayerOptionsButton(
                kernel = kernel,
                onKernelChange = { newKernel ->
                    onKernelChange(newKernel)
                    manager.switchKernel(context = context, kernel = newKernel)
                },
                surfaceType = surfaceType,
                onSurfaceTypeChange = onSurfaceTypeChange,
                modifier = Modifier.padding(end = 8.dp)
            )
        }
    ) {
        val playing = videos.getOrNull(playingIndex)
        if (isFullscreen && playing != null) {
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
                itemsIndexed(
                    items = videos,
                    key = { index, video -> "float_list_${video.getUrl()}_$index" }
                ) { index, video ->
                    Column(modifier = Modifier.padding(bottom = 12.dp)) {
                        val itemModifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(VIDEO_ASPECT_RATIO)
                        if (index == playingIndex && !wantFloat) {
                            DKVideoPlayer(
                                state = state,
                                modifier = itemModifier,
                                title = video.getTitle(),
                                surfaceType = surfaceType,
                                onFullscreenChange = { isFullscreen = it }
                            )
                        } else {
                            Cover(
                                thumb = video.getThumb(),
                                modifier = itemModifier,
                                onClick = {
                                    manager.playingIndex = index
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

/** [index] 这一项的视频画面（不算下面的标题）是否还有一部分在屏幕上，列表还没排版时返回 null */
private fun LazyListLayoutInfo.isVideoVisible(index: Int): Boolean? {
    if (visibleItemsInfo.isEmpty()) return null
    val item = visibleItemsInfo.firstOrNull { it.index == index } ?: return false
    val videoHeight = (viewportSize.width / VIDEO_ASPECT_RATIO).toInt()
    return minOf(item.offset + videoHeight, viewportEndOffset) > maxOf(item.offset, viewportStartOffset)
}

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

@Preview(name = "列表悬浮窗页")
@Composable
private fun FloatListScreenPreview() {
    DemoTheme {
        FloatListScreen(
            kernel = Kernel.Media3,
            onKernelChange = {},
            surfaceType = SurfaceType.Texture,
            onSurfaceTypeChange = {},
            onBack = {}
        )
    }
}
