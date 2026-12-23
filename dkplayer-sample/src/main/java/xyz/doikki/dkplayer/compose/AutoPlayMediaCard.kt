package xyz.doikki.dkplayer.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.util.DataUtil
import xyz.doikki.videoplayer.compose.DKPlayerState
import xyz.doikki.videoplayer.compose.PlayState
import xyz.doikki.videoplayer.compose.SurfaceType
import xyz.doikki.videoplayer.compose.VideoScale
import xyz.doikki.videoplayer.compose.VideoSurface
import xyz.doikki.videoplayer.compose.rememberDKPlayerState

/** Banner 页和横向列表页每次进入时的静音状态，页面内切换后离开就丢掉，下次进来还是这个值 */
const val DEFAULT_MUTED = true

/** Banner / 横向列表里的一项：[videoUrl] 为空是图片广告，否则是视频，[imageUrl] 是广告图或视频封面 */
data class MediaItem(
    val id: Int,
    val title: String,
    val imageUrl: String,
    val videoUrl: String? = null
) {
    val isVideo: Boolean get() = videoUrl != null
}

/** 示例数据：视频里每隔两条插一条图片广告 */
fun demoMediaItems(): List<MediaItem> {
    // 跳过前面几条较长的预告片，后面的多是 10 秒短片，轮播效果看得快
    val videos = DataUtil.getVideoList().drop(4)
    val items = ArrayList<MediaItem>()
    var adCount = 0
    videos.forEachIndexed { index, video ->
        items += MediaItem(items.size, video.getTitle(), video.getThumb(), video.getUrl())
        if (index % 2 == 0) {
            adCount++
            items += MediaItem(items.size, "广告 $adCount", "https://picsum.photos/seed/dkad$adCount/640/360")
        }
    }
    return items
}

/**
 * 自动播放的卡片，Banner 页和横向列表页共用。没有播放控制，不能暂停。
 *
 * 所有卡片共用一个 [state]，[isCurrent] 为 true 的那一张才出画面，其余的只显示封面。
 * 视频卡片右上角有静音开关；[muted] 由页面持有，所以切一次对所有卡片都生效。
 */
@Composable
fun AutoPlayMediaCard(
    item: MediaItem,
    state: DKPlayerState,
    isCurrent: Boolean,
    surfaceType: SurfaceType,
    muted: Boolean,
    onMutedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val isPlayingHere = isCurrent && item.isVideo
    Box(modifier = modifier.background(Color.Black)) {
        if (isPlayingHere) {
            VideoSurface(
                state = state,
                modifier = Modifier.fillMaxSize(),
                scale = VideoScale.Crop,
                surfaceType = surfaceType
            )
        }

        // 封面一直留在组合里，只用透明度切换：有画面之后才撤掉，播放器离开时能立刻盖回来
        AsyncImage(
            model = item.imageUrl,
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = if (isPlayingHere && state.isVideoRendered) 0f else 1f },
            contentScale = ContentScale.Crop
        )

        if (!item.isVideo) {
            Text(
                text = "广告",
                color = Color.White,
                fontSize = 11.sp,
                modifier = Modifier
                    .padding(8.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable { onMutedChange(!muted) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(
                        if (muted) R.drawable.ic_compose_volume_off else R.drawable.ic_compose_volume_on
                    ),
                    contentDescription = if (muted) "取消静音" else "静音",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (isPlayingHere && state.playState == PlayState.Error) {
            Text(
                text = "播放出错",
                color = Color.White,
                fontSize = 13.sp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Preview(name = "视频卡片", widthDp = 320, heightDp = 180)
@Composable
private fun VideoCardPreview() {
    DemoTheme {
        AutoPlayMediaCard(
            item = MediaItem(0, "视频", "", "https://example.com/a.mp4"),
            state = rememberDKPlayerState(),
            isCurrent = true,
            surfaceType = SurfaceType.Texture,
            muted = true,
            onMutedChange = {},
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Preview(name = "广告卡片", widthDp = 320, heightDp = 180)
@Composable
private fun AdCardPreview() {
    DemoTheme {
        AutoPlayMediaCard(
            item = MediaItem(0, "广告", ""),
            state = rememberDKPlayerState(),
            isCurrent = false,
            surfaceType = SurfaceType.Texture,
            muted = false,
            onMutedChange = {},
            modifier = Modifier.fillMaxSize()
        )
    }
}
