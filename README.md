# DKVideoPlayer

Android 视频播放器，基于 [Doikki/DKVideoPlayer](https://github.com/Doikki/DKVideoPlayer) 重构：全部代码改为 Kotlin，构建升级到 Gradle 9 / AGP 9，ijk 换成自编译的新版本，并新增 Media3 播放器。

## 本次更新

- **全部迁移到 Kotlin**：库和示例里的 Java 代码全部转为 Kotlin，工程中已没有 `.java` 文件。对 Java 调用方保持兼容：静态方法加了 `@JvmStatic`，公开字段加了 `@JvmField`，原来可继承的类和方法都标为 `open`
- **构建升级**：Gradle 9.3.1、AGP 9.1.0（内置 Kotlin 支持）、Kotlin 2.3.21，脚本全部改为 KTS，依赖版本统一放在 `gradle/libs.versions.toml`；删除 `constants.gradle` 和所有 Groovy 脚本
- **SDK 版本**：compileSdk 36、targetSdk 35、minSdk 23，Java 17
- **ijk 更新**：Java 层换成新版 ijkplayer 的 Kotlin 代码，so 换成重新编译的版本（`ff4.0--ijk0.8.8`，`arm64-v8a` + `x86_64`）；库里自带混淆规则（`consumer-rules.pro`）
- **新增 Media3 播放器**：`dkplayer-players/media3Exo`（Media3 1.9.1），示例默认使用它；旧的 `exo` 模块（ExoPlayer 2.19.1）保留
- **移除 videocache**：删除 `dkplayer-videocache` 模块，边下边播改用 Exo / Media3 内置缓存（`CacheConfig`）
- **发布脚本**：`gradle/publish.gradle.kts` 替代原来的 `publish.gradle`，签名和 Sonatype 账号从 `local.properties` 读取

## 模块

| 模块 | 说明 |
|---|---|
| `dkplayer-java` | 核心：`VideoView`、控制器基类、渲染 View、系统 MediaPlayer |
| `dkplayer-ui` | 默认 UI：`StandardVideoController` 及各控制组件 |
| `dkplayer-players:media3Exo` | Media3 ExoPlayer 播放器（推荐） |
| `dkplayer-players:exo` | ExoPlayer 2.x 播放器 |
| `dkplayer-players:ijk` | ijkplayer 播放器（软解，含 so） |
| `dkplayer-sample` | 示例工程 |

## 接入

把需要的模块复制到工程中，在 `settings.gradle.kts` 里 include，然后添加依赖：

```kotlin
dependencies {
    implementation(project(":dkplayer-java"))
    implementation(project(":dkplayer-ui"))                 // 可选，默认 UI
    implementation(project(":dkplayer-players:media3Exo"))  // 按需选择播放器
    // implementation(project(":dkplayer-players:exo"))
    // implementation(project(":dkplayer-players:ijk"))
}
```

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
        // .setPlayerFactory(ExoMediaPlayerFactory.create())     // ExoPlayer 2.x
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

## 混淆

`ijk` 模块已通过 `consumerProguardFiles` 自带规则，接入后会自动生效。Media3 和 ExoPlayer 本身也自带规则。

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

# ExoPlayer 2.x（使用 exo 时）
-keep class com.google.android.exoplayer2.** { *; }
-dontwarn com.google.android.exoplayer2.**
```

示例工程的 release 包开启了 `isMinifyEnabled` 和 `isShrinkResources`，已验证混淆后 ijk 相关类仍被保留、so 可以正常加载。

## ijk 格式支持

当前 so 未重新配置 FFmpeg 的编解码器，支持情况与原版一致：

- **支持**：H.264、HEVC、VP8/VP9、MPEG-4；AAC、MP3、FLAC、Opus；MP4/MOV、FLV、MKV/WebM、AVI、HLS（含 TS 分片）；HTTP/HTTPS、RTMP、RTSP、concat
- **不支持**：DASH（.mpd）；AC3/EAC3/DTS 音频；MPEG-2、MJPEG、WMV/VC-1；PCM/WAV、Ogg/Vorbis；字幕解码（SRT/ASS/WebVTT）；`subfile` 协议
- **ABI**：只提供 `arm64-v8a` 和 `x86_64`，不再包含 32 位 so

需要上述格式时，请改用 Media3 / Exo 播放器（硬解，支持范围取决于设备），或者自行编译 ijk 的 so。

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
