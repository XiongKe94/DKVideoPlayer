package xyz.doikki.dkplayer.compose

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.SingletonImageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import xyz.doikki.dkplayer.activity.MainActivity
import xyz.doikki.dkplayer.util.DataUtil
import xyz.doikki.videoplayer.compose.R as ComposeR
import xyz.doikki.videoplayer.compose.SurfaceType
import xyz.doikki.videoplayer.ijk.IjkCacheConfig
import xyz.doikki.videoplayer.ijk.IjkPlayerFactory
import xyz.doikki.videoplayer.ijk.IjkVideoCache
import xyz.doikki.videoplayer.media3.CacheConfig
import xyz.doikki.videoplayer.media3.CacheKeyResolver
import xyz.doikki.videoplayer.media3.Media3ExoPlayerFactory
import xyz.doikki.videoplayer.media3.Media3ExoSourceHelper
import xyz.doikki.videoplayer.player.AndroidMediaPlayerFactory
import xyz.doikki.videoplayer.player.PlayerFactory
import java.io.File

/**
 * 示例的桌面入口，默认显示 Compose demo；原来的 View demo（[MainActivity]）从首页顶部的按钮进入。
 */
class ComposeMainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            DemoTheme { DemoApp() }
        }
    }
}

@Composable
fun DemoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme(),
        content = content
    )
}

enum class Kernel(val label: String) {
    Media3("Media3Exo"),
    Ijk("IjkPlayer"),
    System("系统 MediaPlayer");

    /**
     * Media3 开启自带的磁盘缓存（和 MyApplication 里的全局配置用同一个目录），
     * 这样边播边缓存，短视频页的预缓存也才能生效。ijk 用自己单独的缓存目录，两边不通用。
     */
    fun createFactory(context: Context): PlayerFactory<*> = when (this) {
        Media3 -> Media3ExoPlayerFactory.create().setCacheConfig(media3CacheConfig(context))
        Ijk -> IjkPlayerFactory.create().setCacheConfig(ijkCacheConfig(context))
        System -> AndroidMediaPlayerFactory.create()
    }
}

private fun media3CacheConfig(context: Context): CacheConfig = CacheConfig.builder()
    .setUseBuiltInCache(true)
    .setCacheDir(File(context.applicationContext.cacheDir, "video-cache"))
    .setCacheKeyResolver(CacheKeyResolver { url ->
        val i = url.indexOf('?')
        if (i >= 0) url.substring(0, i) else url
    })
    .build()

private fun ijkCacheConfig(context: Context): IjkCacheConfig =
    IjkCacheConfig(cacheDir = File(context.applicationContext.cacheDir, "ijk-video-cache"))

/** 清掉 Media3 和 ijk 的视频缓存（含预缓存）以及 Compose demo 的图片缓存（Coil），返回释放的视频缓存字节数 */
private suspend fun clearDemoCaches(context: Context): Long {
    val appContext = context.applicationContext
    val freed = withContext(Dispatchers.IO) {
        SingletonImageLoader.get(appContext).diskCache?.clear()
        Media3ExoSourceHelper.getInstance(appContext).clearCache(media3CacheConfig(appContext)) +
            IjkVideoCache.get(ijkCacheConfig(appContext)).clear()
    }
    SingletonImageLoader.get(appContext).memoryCache?.clear()
    return freed
}

private enum class Screen(val title: String, val description: String) {
    Home("DKPlayer Compose", ""),
    Vod("点播", "进度条、倍速、画面比例、静音、循环、全屏、切换内核"),
    Live("直播", "HLS 直播流，不显示进度条"),
    Local("本地视频", "播放 raw、assets 里的视频，或者从系统相册选一个"),
    Danmaku("弹幕", "纯 Compose 画的滚动弹幕，跟着播放和暂停走，支持描边、外框、图文和圆角背景"),
    Multi("多视频播放", "一个页面放多个播放器，各播各的，互不打断"),
    List("列表播放", "LazyColumn 里共用一个播放器，滑出屏幕自动停止"),
    FloatList("列表悬浮窗", "正在播放的那一项滑出屏幕后，换到可拖动的系统悬浮窗里接着播"),
    Short("短视频", "VerticalPager 上下滑动，自定义 UI，支持的内核会预缓存后面的视频"),
    Banner("视频 Banner", "横向轮播，广告和视频混排，滑到视频自动播放，带静音开关"),
    HorizontalList("横向列表", "LazyRow 里广告和视频混排，滑动停下自动播放，带静音开关")
}

// 直接用其中一路音视频合流的子播放列表：主播放列表（live.isml/.m3u8）里排在前面的有纯音频流，
// ijk 只会选第一路，结果只有声音没有画面
private const val LIVE_URL =
    "https://demo.unified-streaming.com/k8s/live/stable/live.isml/live-audio_eng=128000-video=1000000.m3u8"

@Composable
private fun DemoApp() {
    var screen by rememberSaveable { mutableStateOf(Screen.Home) }
    var kernel by rememberSaveable { mutableStateOf(Kernel.Media3) }
    var surfaceType by rememberSaveable { mutableStateOf(SurfaceType.Texture) }
    val backToHome = { screen = Screen.Home }

    BackHandler(enabled = screen != Screen.Home, onBack = backToHome)

    // 点了悬浮窗上的全屏：不在列表悬浮窗页就先切过去
    LaunchedEffect(FloatPlayerManager.fullscreenPending) {
        if (FloatPlayerManager.fullscreenPending) screen = Screen.FloatList
    }

    when (screen) {
        Screen.Home -> HomeScreen(onOpen = { screen = it })

        Screen.Vod -> PlayerScreen(
            title = Screen.Vod.title,
            url = DataUtil.SAMPLE_URL,
            isLive = false,
            kernel = kernel,
            onKernelChange = { kernel = it },
            surfaceType = surfaceType,
            onSurfaceTypeChange = { surfaceType = it },
            onBack = backToHome
        )

        Screen.Live -> PlayerScreen(
            title = Screen.Live.title,
            url = LIVE_URL,
            isLive = true,
            kernel = kernel,
            onKernelChange = { kernel = it },
            surfaceType = surfaceType,
            onSurfaceTypeChange = { surfaceType = it },
            onBack = backToHome
        )

        Screen.Local -> LocalVideoScreen(
            kernel = kernel,
            onKernelChange = { kernel = it },
            surfaceType = surfaceType,
            onSurfaceTypeChange = { surfaceType = it },
            onBack = backToHome
        )

        Screen.Danmaku -> DanmakuScreen(
            kernel = kernel,
            onKernelChange = { kernel = it },
            surfaceType = surfaceType,
            onSurfaceTypeChange = { surfaceType = it },
            onBack = backToHome
        )

        Screen.Multi -> MultiPlayerScreen(
            kernel = kernel,
            onKernelChange = { kernel = it },
            surfaceType = surfaceType,
            onSurfaceTypeChange = { surfaceType = it },
            onBack = backToHome
        )

        Screen.List -> ListScreen(
            kernel = kernel,
            onKernelChange = { kernel = it },
            surfaceType = surfaceType,
            onSurfaceTypeChange = { surfaceType = it },
            onBack = backToHome
        )

        Screen.FloatList -> FloatListScreen(
            kernel = kernel,
            onKernelChange = { kernel = it },
            surfaceType = surfaceType,
            onSurfaceTypeChange = { surfaceType = it },
            onBack = backToHome
        )

        Screen.Short -> ShortVideoScreen(
            kernel = kernel,
            onKernelChange = { kernel = it },
            surfaceType = surfaceType,
            onSurfaceTypeChange = { surfaceType = it },
            onBack = backToHome
        )

        Screen.Banner -> BannerScreen(
            kernel = kernel,
            onKernelChange = { kernel = it },
            surfaceType = surfaceType,
            onSurfaceTypeChange = { surfaceType = it },
            onBack = backToHome
        )

        Screen.HorizontalList -> HorizontalListScreen(
            kernel = kernel,
            onKernelChange = { kernel = it },
            surfaceType = surfaceType,
            onSurfaceTypeChange = { surfaceType = it },
            onBack = backToHome
        )
    }
}

@Composable
private fun HomeScreen(onOpen: (Screen) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var clearing by remember { mutableStateOf(false) }
    DemoScaffold(title = Screen.Home.title, onBack = null) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FilledTonalButton(
                onClick = {
                    clearing = true
                    scope.launch {
                        val message = try {
                            "已清理缓存，释放视频缓存 %.1f MB".format(clearDemoCaches(context) / 1024f / 1024f)
                        } catch (e: Exception) {
                            "清理缓存失败：${e.message}"
                        }
                        clearing = false
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    }
                },
                enabled = !clearing,
                modifier = Modifier.weight(1f)
            ) { Text(if (clearing) "清理中…" else "清理缓存") }
            Button(
                onClick = { context.startActivity(Intent(context, MainActivity::class.java)) },
                modifier = Modifier.weight(1f)
            ) { Text("View demo") }
        }
        HorizontalDivider()
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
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
        }
    }
}

/**
 * 带标题栏的页面骨架。全屏时去掉标题栏和系统栏留白，内容铺满整个窗口。
 *
 * @param actions 标题栏右侧的按钮，一般放 [PlayerOptionsButton]
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DemoScaffold(
    title: String,
    onBack: (() -> Unit)?,
    isFullscreen: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    Scaffold(
        topBar = {
            if (!isFullscreen) {
                TopAppBar(
                    title = { Text(title) },
                    actions = actions,
                    navigationIcon = {
                        if (onBack != null) {
                            IconButton(onClick = onBack) {
                                Icon(
                                    painter = painterResource(ComposeR.drawable.dkcompose_ic_back),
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

/**
 * 显示当前内核和渲染视图的按钮，点击弹出切换菜单，列表页和短视频页共用。
 * 菜单选中后不自动收起，方便连续切换对比。
 *
 * @param onDarkBackground 叠在视频上面时用半透明白底，否则用主题的 tonal 配色
 */
@Composable
fun PlayerOptionsButton(
    kernel: Kernel,
    onKernelChange: (Kernel) -> Unit,
    surfaceType: SurfaceType,
    onSurfaceTypeChange: (SurfaceType) -> Unit,
    modifier: Modifier = Modifier,
    onDarkBackground: Boolean = false
) {
    var expanded by remember { mutableStateOf(false) }
    FilledTonalButton(
        onClick = { expanded = true },
        modifier = modifier,
        colors = if (onDarkBackground) {
            ButtonDefaults.filledTonalButtonColors(
                containerColor = Color.White.copy(alpha = 0.22f),
                contentColor = Color.White
            )
        } else {
            ButtonDefaults.filledTonalButtonColors()
        },
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text("${kernel.label} · ${surfaceType.label()} ▾", maxLines = 1)
        PlayerOptionsMenu(
            expanded = expanded,
            onDismiss = { expanded = false },
            kernel = kernel,
            onKernelChange = onKernelChange,
            surfaceType = surfaceType,
            onSurfaceTypeChange = onSurfaceTypeChange
        )
    }
}

@Composable
private fun PlayerOptionsMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    kernel: Kernel,
    onKernelChange: (Kernel) -> Unit,
    surfaceType: SurfaceType,
    onSurfaceTypeChange: (SurfaceType) -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        MenuSectionTitle("播放内核")
        Kernel.entries.forEach { item ->
            DropdownMenuItem(
                text = { Text(item.label) },
                leadingIcon = { RadioButton(selected = item == kernel, onClick = null) },
                onClick = { if (item != kernel) onKernelChange(item) }
            )
        }
        HorizontalDivider()
        MenuSectionTitle("渲染视图")
        SurfaceType.entries.forEach { item ->
            DropdownMenuItem(
                text = { Text(item.label()) },
                leadingIcon = { RadioButton(selected = item == surfaceType, onClick = null) },
                onClick = { onSurfaceTypeChange(item) }
            )
        }
    }
}

@Composable
private fun MenuSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

fun SurfaceType.label(): String = when (this) {
    SurfaceType.Texture -> "TextureView"
    SurfaceType.Surface -> "SurfaceView"
}

@Preview(name = "首页")
@Composable
private fun HomeScreenPreview() {
    DemoTheme { HomeScreen(onOpen = {}) }
}

@Preview(name = "切换按钮", showBackground = true)
@Composable
private fun PlayerOptionsButtonPreview() {
    DemoTheme {
        Column(modifier = Modifier.padding(16.dp)) {
            PlayerOptionsButton(
                kernel = Kernel.Media3,
                onKernelChange = {},
                surfaceType = SurfaceType.Texture,
                onSurfaceTypeChange = {}
            )
            PlayerOptionsButton(
                kernel = Kernel.System,
                onKernelChange = {},
                surfaceType = SurfaceType.Surface,
                onSurfaceTypeChange = {},
                modifier = Modifier
                    .padding(top = 12.dp)
                    .background(Color.Black)
                    .padding(8.dp),
                onDarkBackground = true
            )
        }
    }
}
