# DKVideoPlayer

Android 视频播放器，基于 [Doikki/DKVideoPlayer](https://github.com/Doikki/DKVideoPlayer) 重构：全部代码改为 Kotlin，构建升级到 Gradle 9 / AGP 9，ijk 换成自编译的新版本，Exo 播放器统一为 Media3。

## 本次更新

- **全部迁移到 Kotlin**：库和示例里的 Java 代码全部转为 Kotlin，工程中已没有 `.java` 文件。对 Java 调用方保持兼容：静态方法加了 `@JvmStatic`，公开字段加了 `@JvmField`，原来可继承的类和方法都标为 `open`
- **构建升级**：Gradle 9.3.1、AGP 9.1.0（内置 Kotlin 支持）、Kotlin 2.3.21，脚本全部改为 KTS，依赖版本统一放在 `gradle/libs.versions.toml`；删除 `constants.gradle` 和所有 Groovy 脚本
- **SDK 版本**：compileSdk 36、targetSdk 35、minSdk 23，Java 17
- **ijk 更新**：Java 层换成新版 ijkplayer 的 Kotlin 代码，so 换成重新编译的版本（`ff4.0--ijk0.8.8`，`arm64-v8a` + `x86_64`）；库里自带混淆规则（`consumer-rules.pro`）
- **Exo 统一为 Media3**：`dkplayer-players/media3Exo`（`androidx.media3` 1.11.2），示例默认使用它；旧的 `exo` 模块（ExoPlayer 2.19.1，官方已停更）已删除，原来用 `ExoMediaPlayerFactory` 的地方改用 `Media3ExoPlayerFactory`
- **新增 Compose 封装**：`dkplayer-compose` 模块，用 `DKPlayerState` + `VideoSurface` 的方式在 Jetpack Compose 里使用任意内核（ijk / Media3 / 系统播放器）；示例新增一套 Compose demo
- **移除 videocache**：删除 `dkplayer-videocache` 模块，边下边播改用 Media3 内置缓存（`CacheConfig`）
- **发布脚本**：`gradle/publish.gradle.kts` 替代原来的 `publish.gradle`，签名和 Sonatype 账号从 `local.properties` 读取

## 模块

| 模块 | 说明 |
|---|---|
| `dkplayer-core` | 内核抽象，不含任何 View：`AbstractPlayer`、`PlayerFactory`、系统 MediaPlayer、`PlayerConfig`、进度管理和预缓存接口 |
| `dkplayer-java` | View 封装：`VideoView`、控制器基类、渲染 View，依赖并对外传递 `dkplayer-core` |
| `dkplayer-ui` | 默认 UI：`StandardVideoController` 及各控制组件 |
| `dkplayer-compose` | Jetpack Compose 封装：`DKPlayerState`、`VideoSurface`、`DKVideoPlayer` |
| `dkplayer-players:media3Exo` | Media3 ExoPlayer 播放器（推荐） |
| `dkplayer-players:ijk` | ijkplayer 播放器（软解，含 so） |
| `dkplayer-sample` | 示例工程 |

## 接入

把需要的模块复制到工程中，在 `settings.gradle.kts` 里 include，然后添加依赖：

```kotlin
dependencies {
    // View 方式
    implementation(project(":dkplayer-java"))               // 自动带上 dkplayer-core
    implementation(project(":dkplayer-ui"))                 // 可选，默认 UI
    // Compose 方式：不需要 dkplayer-java 和 dkplayer-ui
    // implementation(project(":dkplayer-compose"))         // 自动带上 dkplayer-core
    implementation(project(":dkplayer-players:media3Exo"))  // 按需选择播放器
    // implementation(project(":dkplayer-players:ijk"))
}
```

`dkplayer-core` 不用单独写依赖，但模块本身要复制进工程并 include。纯 Compose 项目只需要 `dkplayer-core`、`dkplayer-compose` 和内核模块，不会带进任何 View 封装的代码。

> Maven Central 上 `xyz.doikki.android.dkplayer` 的已有版本是原作者发布的 Java 旧版，不包含本次修改。如果需要以 Maven 依赖方式引入，请用 `gradle/publish.gradle.kts` 自行发布。

## 使用

### 全局配置（Application）

```kotlin
VideoViewManager.setConfig(
    VideoViewConfig.newBuilder()
        .setLogEnabled(BuildConfig.DEBUG)
        .setPlayerFactory(
            Media3ExoPlayerFactory.create()
                .setCacheConfig(               // 可选：开启边下边播缓存
                    CacheConfig.builder()
                        .setUseBuiltInCache(true)
                        .setCacheDir(File(cacheDir, "video-cache"))
                        .build()
                )
        )
        // .setPlayerFactory(IjkPlayerFactory.create())          // ijk 软解
        // .setPlayerFactory(AndroidMediaPlayerFactory.create()) // 系统播放器，不推荐
        // .setEnableOrientation(true)   // 根据重力感应自动横竖屏，默认 false
        // .setEnableAudioFocus(false)   // 音频焦点，默认 true
        // .setScreenScaleType(VideoView.SCREEN_SCALE_MATCH_PARENT)
        .build()
)
```

### 布局

```xml
<xyz.doikki.videoplayer.player.VideoView
    android:id="@+id/player"
    android:layout_width="match_parent"
    android:layout_height="300dp" />
```

### 播放

```kotlin
val videoView = findViewById<VideoView>(R.id.player)
videoView.setUrl(url)
videoView.setVideoController(StandardVideoController(this).apply {
    addDefaultControlComponent("标题", false)  // 第二个参数：是否直播
})
videoView.start()
```

### 生命周期

```kotlin
override fun onPause() { super.onPause(); videoView.pause() }
override fun onResume() { super.onResume(); videoView.resume() }
override fun onDestroy() { super.onDestroy(); videoView.release() }
override fun onBackPressed() { if (!videoView.onBackPressed()) super.onBackPressed() }
```

更多用法（列表播放、小窗、弹幕、广告、滤镜等）见 [dkplayer-sample](dkplayer-sample)。

## 在 Compose 中使用

依赖 `dkplayer-compose` 和需要的内核模块。全局默认值（内核、进度管理、音频焦点、日志）在 Application 里改 `PlayerConfig`，例如 `PlayerConfig.playerFactory = Media3ExoPlayerFactory.create()`；同时用了 View 封装的项目照旧调用 `VideoViewManager.setConfig()`，它会同步到 `PlayerConfig`，不用配两次。

日志默认输出到 logcat（tag 为 `DKPlayer`）。想接到自己的日志工具（Timber、xlog、写文件等），实现 `PlayerLogger` 接口赋给 `PlayerConfig.logger`，View 方式也可以用 `VideoViewConfig.Builder.setLogger()`：

```kotlin
PlayerConfig.isLogEnabled = true   // 总开关，关着的时候 logger 不会被调用
PlayerConfig.logger = PlayerLogger { priority, tag, message, throwable ->
    Timber.tag(tag).log(priority, throwable, message)
}
```

播放器分成两部分：`DKPlayerState` 持有播放器和状态，`VideoSurface` 只负责出画面；`DKVideoPlayer` 是带默认控制层的成品。

```kotlin
@Composable
fun PlayerScreen(url: String) {
    // 内核通过工厂注入，不传则用 PlayerConfig 的全局配置；离开页面自动释放，切后台自动暂停
    val player = rememberDKPlayerState(playerFactory = remember { IjkPlayerFactory.create() })
    var isFullscreen by remember { mutableStateOf(false) }

    LaunchedEffect(url) { player.play(url) }

    // 全屏：横屏 + 隐藏系统栏 + 返回键退出
    FullscreenEffect(isFullscreen = isFullscreen, onExitFullscreen = { isFullscreen = false })

    DKVideoPlayer(
        state = player,
        modifier = if (isFullscreen) Modifier.fillMaxSize() else Modifier.fillMaxWidth().aspectRatio(16f / 9f),
        title = "标题",
        isFullscreen = isFullscreen,
        onFullscreenChange = { isFullscreen = it }
    )
}
```

- **读状态**：`player.playState`、`isBuffering`、`currentPosition`、`duration`、`videoSize` 都是 Compose state，直接读就会自动重组
- **封面**：想在出画面之前一直盖着封面，判断 `player.isVideoRendered`（第一帧真正画出来才为 true），不要用 `playState == Playing`，否则封面撤掉后会黑几帧
- **控制**：`play(url)`、`start()`、`pause()`、`togglePlay()`、`seekTo()`、`replay()`、`release()`；`isMuted`、`isLooping`、`speed` 直接赋值
- **手势**：默认控制层支持横向滑动快进 / 快退、左半边上下滑调亮度、右半边上下滑调音量；默认只在全屏时启用，页面不滚动时可以给 `DKVideoPlayer` 传 `gesturesEnabled = true` 让非全屏也生效
- **自定义 UI**：给 `DKVideoPlayer` 传 `controls = { ... }` 替换默认控制层，或者只用 `VideoSurface(player)` 自己叠 UI
- **列表播放**：整个列表共用一个 `DKPlayerState`，在哪一项里放 `DKVideoPlayer`，画面就出在哪一项，参考示例的 `ListScreen`（里面还演示了滑动停下后自动播放第一个完整露出的视频）
- **Banner / 横向列表**：示例的 `BannerScreen`（`HorizontalPager` 轮播）和 `HorizontalListScreen`（`LazyRow`）里图片广告和视频混排，滑到视频自动播放，没有控制层、不能暂停；视频右上角的静音开关对整页生效，每次进入页面默认静音
- **本地视频**：示例的 `LocalVideoScreen` 演示三种来源。raw 用 `android.resource://包名/资源id`；assets 在 Media3 下用 `file:///android_asset/文件名`，ijk 和系统播放器用 `player.setAsset("文件名")`（文件由播放器状态自己打开和关闭）；相册用系统照片选择器拿到 `content://` 地址后直接 `play()`，不需要存储权限
- **全屏**：Activity 需要声明 `android:configChanges="orientation|screenSize|screenLayout|smallestScreenSize|keyboardHidden"`，否则横竖屏切换会重建 Activity，播放器状态会丢失
- **短视频 / 预缓存**：示例的 `ShortVideoScreen` 用 `VerticalPager` 实现上下滑动；预缓存用 `rememberVideoPreloader(factory)`，然后 `preloader?.preload(url)`。内核不支持时它返回 null，调用处不用区分内核
- **混排信息流**：示例的短视频页数据在 `assets/short_feed_data`，混有竖屏视频（铺满）、横屏视频（居中不铺满）、广告和图文，按 `FeedItem.type` 分别渲染，停在图文页时会释放播放器。
- **渲染视图**：`VideoSurface` / `DKVideoPlayer` 的 `surfaceType` 参数，默认 `SurfaceType.Texture`（TextureView），可以换成 `SurfaceType.Surface`（SurfaceView，功耗更低，HDR / DRM 需要），播放过程中切换不会重建播放器。SurfaceView 不支持 ijk 软解的旋转信息，`isVideoRendered` 也只能估计
- **换内核**：`player.switchPlayerFactory(Media3ExoPlayerFactory.create())`。有视频在播时换内核后从原位置继续，没有视频时只是记下、下次播放生效

### 运行哪个 demo

示例工程里 View demo 和 Compose demo 并存，桌面图标默认打开 Compose demo；首页顶部的 `View demo` 按钮进入原来的 View 示例，返回键回到 Compose 首页；旁边的 `清理缓存` 清掉 Media3 的视频缓存（含预缓存）和 Compose demo 的图片缓存（Coil）。

Compose demo 的列表播放页标题栏右侧、短视频页右上角有一个显示当前内核和渲染视图的按钮，点击弹出菜单切换播放内核和渲染视图（TextureView / SurfaceView）。

清理 Media3 的播放缓存：`Media3ExoSourceHelper.getInstance(context).clearCache(cacheConfig)`，在子线程调用，返回释放的字节数。

## 预缓存

`PlayerFactory.createPreloader(context)` 返回与内核配套的 `VideoPreloader`（`preload(url)` / `cancel(url)` / `cancelAll()` / `release()`），内核不支持时返回 null。View 和 Compose 都可以用。

| 内核 | 预缓存 |
|---|---|
| Media3 | 支持，前提是工厂开启了 `CacheConfig.setUseBuiltInCache(true)`。用 Media3 自带的磁盘缓存，每个视频预缓存开头 1MB；只处理 http(s) 的普通文件，HLS / DASH 会被忽略 |
| ijk | 暂未实现，返回 null |
| 系统 MediaPlayer | 不支持，返回 null |

播放和预缓存要用同一个工厂（或缓存配置相同的工厂），预缓存的数据播放时才能命中。

## 混淆

`ijk` 模块已通过 `consumerProguardFiles` 自带规则，接入后会自动生效。Media3 本身也自带规则。

播放器内部会通过反射读取 `DefaultHttpDataSource.Factory` 的 `userAgent` 字段，ijk 有 JNI 回调，因此开启混淆时建议在 app 的 `proguard-rules.pro` 中加入以下规则：

```proguard
# DKVideoPlayer
-keep class xyz.doikki.videoplayer.** { *; }
-dontwarn xyz.doikki.videoplayer.**

# ijkplayer（JNI，ijk 模块已自带，这里重复写也无妨）
-keep class tv.danmaku.ijk.media.player.** { *; }
-dontwarn tv.danmaku.ijk.media.player.**

# Media3（使用 media3Exo 时）
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

```

示例工程的 release 包开启了 `isMinifyEnabled` 和 `isShrinkResources`，已验证混淆后 ijk 相关类仍被保留、so 可以正常加载。

## 内核对比：ijk 和 Media3

默认用 Media3，ijk 留给低延迟直播、RTSP 和片源不规范的场景。两个内核可以同时引入，运行时切换。

### 格式支持

按仓库当前的配置：ijk 是自带的精简版 FFmpeg so，Media3 是 `media3-exoplayer` 加 `hls`、`dash`、`rtsp`、`datasource-rtmp` 四个模块。

| | ijk | Media3 |
|---|---|---|
| 封装 | MP4/MOV、FLV、MKV/WebM、AVI、TS、MP3、AAC、FLAC | 左边这些，再加 Ogg、WAV、AMR、PS、AC3/AC4 裸流 |
| 视频解码 | H.264、HEVC、VP8、VP9、MPEG-4、FLV1（软解） | H.264、HEVC、VP8、VP9、MPEG-4、H.263，新机型还有 AV1（硬解，取决于设备） |
| 音频解码 | AAC、MP3、FLAC、Opus | AAC、MP3、FLAC、Opus、Vorbis、PCM、AMR；AC3/EAC3/DTS 取决于设备 |
| 流媒体和协议 | HLS（含 TS 分片）、RTMP、RTSP、HTTP/HTTPS、concat | HLS、DASH、RTMP、RTSP、HTTP/HTTPS |
| 字幕 | 不支持 | SRT、WebVTT、TTML、SSA/ASS、CEA-608/708 |
| DRM | 不支持 | Widevine 等 |

- **ijk 不支持**：DASH（.mpd）；AC3/EAC3/DTS 音频；AV1、MPEG-2、MJPEG、WMV/VC-1；PCM/WAV、Ogg/Vorbis（MKV、AVI 里带这些音轨的视频会没有声音）；字幕解码；`subfile` 协议。需要这些格式时改用 Media3，或者按 `other/module-lite.sh` 改配置后自行编译 so
- **ijk 的 ABI**：只提供 `arm64-v8a` 和 `x86_64`，不包含 32 位 so
- **Media3 未引入的扩展**：解码扩展（ffmpeg 音频、av1、vp9、opus、flac、iamf、mpegh）、SmoothStreaming、MIDI。上表不包含它们；引入解码扩展后可以补上 AC3/DTS 等音频的软解和老机型的 AV1

### 优缺点

| | ijk | Media3 |
|---|---|---|
| 优势 | 软解不挑机型，同一个文件在所有设备上表现一致；缓冲、追帧、丢帧可以细调，RTMP / HTTP-FLV 延迟能压得很低；RTSP 支持的传输方式和编码更宽；对时间戳错乱、头信息不规范的流容错好；缺格式可以改编译脚本重编 so；支持 concat 分段拼接 | Google 持续维护，跟进新系统和新编码；硬解起播快、省电，4K、HDR、高帧率都扛得住；自适应码率、字幕、多音轨、DRM、缓存、预加载、播放列表无缝切换都是现成的；纯 Kotlin/Java，数据源、加载策略、渲染器都能替换，可以断点调试；按模块引入，基础包体积小 |
| 缺点 | 官方基本停更，新系统的适配要自己重编；每个 ABI 多约 7MB 的 so；软解耗电、发热，4K 和高码率容易掉帧；没有字幕、DRM、DASH 和自适应码率，多音轨切换弱；崩溃在 native 层，不好排查 | 依赖设备的解码器，同一个文件在不同机型上结果可能不同；低延迟直播不如 ijk，RTMP 延迟不好控；RTSP 支持的编码和传输方式有限；对不规范的流更严格，可能直接报错；版本迭代快，API 偶尔会变 |

### 按场景选择

| 场景 | 选 | 原因 |
|---|---|---|
| 点播（MP4、HLS、DASH） | Media3 | 自适应码率、缓存、预加载齐全 |
| 短视频列表 | Media3 | 硬解起播快、省电，支持预缓存 |
| 需要字幕、多音轨、DRM | Media3 | ijk 都不支持 |
| 4K、HDR、高码率 | Media3 | 软解会发热掉帧 |
| RTMP / HTTP-FLV 低延迟直播 | ijk | 缓冲和追帧可以细调 |
| RTSP 摄像头、监控 | ijk | 传输方式和编码支持更宽 |
| 片源来路不明（用户上传、老格式、不规范的流） | ijk | 软解不挑机型，容错好 |
| 硬解有问题的机型 | ijk 兜底 | Media3 在这些设备上可能黑屏或花屏 |

## 构建

```bash
./gradlew assembleDebug
```

需要 JDK 17 或更高版本。release 签名使用根目录的 `devlin.jks`，签名参数配置在 `gradle.properties` 中。

## License

```
Copyright (c) 2017 Doikki

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```
