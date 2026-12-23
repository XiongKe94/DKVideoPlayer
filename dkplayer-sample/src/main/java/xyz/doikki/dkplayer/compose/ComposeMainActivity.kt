package xyz.doikki.dkplayer.compose

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import xyz.doikki.dkplayer.util.DataUtil
import xyz.doikki.videoplayer.ijk.IjkPlayerFactory
import xyz.doikki.videoplayer.media3.CacheConfig
import xyz.doikki.videoplayer.media3.CacheKeyResolver
import xyz.doikki.videoplayer.media3.Media3ExoPlayerFactory
import xyz.doikki.videoplayer.player.AndroidMediaPlayerFactory
import xyz.doikki.videoplayer.player.PlayerFactory
import java.io.File

/**
 * Compose demo 的首页。是否作为桌面入口由 dkplayer-sample/build.gradle.kts 里的 useComposeDemo 决定。
 */
class ComposeMainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) {
                DemoApp()
            }
        }
    }
}

enum class Kernel(val label: String) {
    Media3("Media3Exo"),
    Ijk("IjkPlayer"),
    System("系统 MediaPlayer");

    /**
     * Media3 开启自带的磁盘缓存（和 MyApplication 里的全局配置用同一个目录），
     * 这样边播边缓存，短视频页的预缓存也才能生效。
     */
    fun createFactory(context: Context): PlayerFactory<*> = when (this) {
        Media3 -> Media3ExoPlayerFactory.create().setCacheConfig(
            CacheConfig.builder()
                .setUseBuiltInCache(true)
                .setCacheDir(File(context.applicationContext.cacheDir, "video-cache"))
                .setCacheKeyResolver(CacheKeyResolver { url ->
                    val i = url.indexOf('?')
                    if (i >= 0) url.substring(0, i) else url
                })
                .build()
        )
        Ijk -> IjkPlayerFactory.create()
        System -> AndroidMediaPlayerFactory.create()
    }
}

private enum class Screen(val title: String, val description: String) {
    Home("DKPlayer Compose", ""),
    Vod("点播", "进度条、倍速、画面比例、静音、循环、全屏、切换内核"),
    Live("直播", "HLS 直播流，不显示进度条"),
    List("列表播放", "LazyColumn 里共用一个播放器，滑出屏幕自动停止"),
    Short("短视频", "VerticalPager 上下滑动，自定义 UI，支持的内核会预缓存后面的视频")
}

private const val LIVE_URL = "https://cph-p2p-msl.akamaized.net/hls/live/2000341/test/master.m3u8"

@Composable
private fun DemoApp() {
    var screen by rememberSaveable { mutableStateOf(Screen.Home) }
    var kernel by rememberSaveable { mutableStateOf(Kernel.Media3) }
    val backToHome = { screen = Screen.Home }

    BackHandler(enabled = screen != Screen.Home, onBack = backToHome)

    when (screen) {
        Screen.Home -> HomeScreen(onOpen = { screen = it })

        Screen.Vod -> PlayerScreen(
            title = Screen.Vod.title,
            url = DataUtil.SAMPLE_URL,
            isLive = false,
            kernel = kernel,
            onKernelChange = { kernel = it },
            onBack = backToHome
        )

        Screen.Live -> PlayerScreen(
            title = Screen.Live.title,
            url = LIVE_URL,
            isLive = true,
            kernel = kernel,
            onKernelChange = { kernel = it },
            onBack = backToHome
        )

        Screen.List -> ListScreen(kernel = kernel, onBack = backToHome)

        Screen.Short -> ShortVideoScreen(kernel = kernel, onBack = backToHome)
    }
}

@Composable
private fun HomeScreen(onOpen: (Screen) -> Unit) {
    DemoScaffold(title = Screen.Home.title, onBack = null) {
        Screen.entries.filter { it != Screen.Home }.forEach { item ->
            ListItem(
                headlineContent = { Text(item.title) },
                supportingContent = { Text(item.description) },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpen(item) }
            )
            HorizontalDivider()
        }
        Text(
            text = "想运行原来的 View demo，把 dkplayer-sample/build.gradle.kts 里的 useComposeDemo 改成 false。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}

/**
 * 带标题栏的页面骨架。全屏时去掉标题栏和系统栏留白，内容铺满整个窗口。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DemoScaffold(
    title: String,
    onBack: (() -> Unit)?,
    isFullscreen: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    Scaffold(
        topBar = {
            if (!isFullscreen) {
                TopAppBar(
                    title = { Text(title) },
                    navigationIcon = {
                        if (onBack != null) {
                            IconButton(onClick = onBack) {
                                Icon(
                                    painter = painterResource(xyz.doikki.videoplayer.compose.R.drawable.dkcompose_ic_back),
                                    contentDescription = "返回"
                                )
                            }
                        }
                    }
                )
            }
        },
        contentWindowInsets = if (isFullscreen) WindowInsets(0, 0, 0, 0) else ScaffoldDefaults.contentWindowInsets
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            content = content
        )
    }
}
