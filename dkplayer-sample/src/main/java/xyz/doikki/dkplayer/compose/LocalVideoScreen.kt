package xyz.doikki.dkplayer.compose

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import xyz.doikki.dkplayer.R
import xyz.doikki.videoplayer.compose.DKVideoPlayer
import xyz.doikki.videoplayer.compose.FullscreenEffect
import xyz.doikki.videoplayer.compose.SurfaceType
import xyz.doikki.videoplayer.compose.rememberDKPlayerState
import java.io.IOException

private const val ASSET_NAME = "test.mp4"

private enum class LocalSource(val label: String) {
    Raw("RAW"),
    Assets("ASSETS"),
    Gallery("相册")
}

/**
 * 播放本地视频。raw 和 assets 对应 View demo 的 PlayRawAssetsActivity，用的是同一份资源。
 *
 * - raw：`android.resource://包名/资源id`，三种内核都支持
 * - assets：Media3 用 `file:///android_asset/文件名`；ijk 和系统播放器不认这个地址，要传 AssetFileDescriptor
 * - 相册：用系统照片选择器选一个视频，拿到 `content://` 地址直接播放，不需要申请存储权限
 */
@Composable
fun LocalVideoScreen(
    kernel: Kernel,
    onKernelChange: (Kernel) -> Unit,
    surfaceType: SurfaceType,
    onSurfaceTypeChange: (SurfaceType) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val state = rememberDKPlayerState(playerFactory = remember { kernel.createFactory(context) })
    var source by rememberSaveable { mutableStateOf(LocalSource.Raw) }
    var galleryUri by rememberSaveable { mutableStateOf<String?>(null) }
    var sourceDescription by remember { mutableStateOf("") }
    var isFullscreen by remember { mutableStateOf(false) }

    val pickVideo = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        // 没选就返回时保持原来的视频
        if (uri != null) {
            galleryUri = uri.toString()
            source = LocalSource.Gallery
        }
    }

    // assets 的传法跟内核有关，所以换内核时不走 switchPlayerFactory 原地续播，而是按新内核重新设置数据源从头播
    LaunchedEffect(source, kernel, galleryUri) {
        state.release()
        state.switchPlayerFactory(kernel.createFactory(context))
        val pickedUri = galleryUri
        sourceDescription = when {
            source == LocalSource.Gallery -> {
                // 进程被回收后恢复时，照片选择器给的临时读权限已经失效，这里会播放出错，重新选一次即可
                if (pickedUri == null) return@LaunchedEffect
                state.setUrl(pickedUri)
                pickedUri
            }

            source == LocalSource.Raw -> {
                val url = "android.resource://${context.packageName}/${R.raw.movie}"
                state.setUrl(url)
                url
            }

            kernel == Kernel.Media3 -> {
                val url = "file:///android_asset/$ASSET_NAME"
                state.setUrl(url)
                url
            }

            else -> try {
                state.setAssetFileDescriptor(context.assets.openFd(ASSET_NAME))
                "AssetFileDescriptor(assets/$ASSET_NAME)"
            } catch (e: IOException) {
                "打开 assets/$ASSET_NAME 失败：${e.message}"
            }
        }
        state.start()
    }

    FullscreenEffect(isFullscreen = isFullscreen, onExitFullscreen = { isFullscreen = false })

    DemoScaffold(
        title = "本地视频",
        onBack = onBack,
        isFullscreen = isFullscreen,
        actions = {
            PlayerOptionsButton(
                kernel = kernel,
                onKernelChange = onKernelChange,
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
            title = "${source.label} 视频",
            surfaceType = surfaceType,
            isFullscreen = isFullscreen,
            onFullscreenChange = { isFullscreen = it },
            gesturesEnabled = true
        )

        if (!isFullscreen) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LocalSource.entries.forEach { item ->
                        FilterChip(
                            selected = item == source,
                            onClick = {
                                if (item == LocalSource.Gallery) {
                                    pickVideo.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                } else {
                                    source = item
                                }
                            },
                            label = { Text(if (item == LocalSource.Gallery) "选择相册视频" else "播放 ${item.label}") }
                        )
                    }
                }
                Text(
                    text = "数据源：$sourceDescription\n状态：${state.playState}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Preview(name = "本地视频页")
@Composable
private fun LocalVideoScreenPreview() {
    DemoTheme {
        LocalVideoScreen(
            kernel = Kernel.Media3,
            onKernelChange = {},
            surfaceType = SurfaceType.Texture,
            onSurfaceTypeChange = {},
            onBack = {}
        )
    }
}
