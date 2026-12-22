# DKVideoPlayer 迁移进度（2026-12-21）

## 目标
1. 去掉 videocache
2. 参照 AndroidViewAnimations 使用 Kotlin 构建（Gradle 9.3.1 / AGP 9.1.0 内置 Kotlin / Kotlin 2.3.21 / KTS + libs.versions.toml）
3. ijk 的 Java 代码和 so 换成 /Users/sparklab/Documents/GithubProjects/ijkplayer 的新版本（Kotlin 代码 + build-so 产物）
4. ijk 编出来不支持的格式只做说明，不重新编译
5. DK 里的 Java 代码全部转为 Kotlin

## 已完成
- [x] 移除 videocache：删除 `dkplayer-videocache` 模块、示例的 `util/cache`（PreloadManager / PreloadTask / ProxyVideoCacheManager）以及 `clear_cache` 菜单；ADActivity、CacheActivity、Ttkk* 改为直接播放 URL，缓存由 Media3 内置 `CacheConfig` 负责（见 MyApplication）
- [x] 构建迁移：`settings.gradle.kts`、`build.gradle.kts`、`gradle/libs.versions.toml`、各模块 `build.gradle.kts`、`gradle/publish.gradle.kts`（替代旧 publish.gradle），wrapper 升级到 9.3.1；删除 constants.gradle 和所有 Groovy 脚本；manifest 去掉 `package` 属性
  - compileSdk 36、targetSdk 35、minSdk 23
  - Glide compiler 已去掉（工程里没有 @GlideModule）
  - APK 改名逻辑改为 `base.archivesName = dkplayer-<版本>`（AGP 9 新 DSL 不再支持 applicationVariants.all）
  - AGP 9 不再支持 `android.nonFinalResIds=false`，Java 里 `switch(R.id.x)` 无法编译，转 Kotlin 后用 `when` 解决
- [x] ijk 替换：`tv/danmaku/ijk/**` 换成 ijkplayer 的 Kotlin 版本；jniLibs 换成新 so（arm64-v8a + x86_64）；`IjkPlayer` / `IjkPlayerFactory` / `RawDataSourceProvider` 已改写为 Kotlin；新增 `consumer-rules.pro` 保持 JNI 类不被混淆
- [x] 库模块转 Kotlin：dkplayer-java、dkplayer-ui、exo、media3Exo 已全部转换（子代理报告 compileDebugKotlin + assembleRelease 通过，待整体构建复核）
  - 注意：常量 / 嵌套类型实际定义在 `BaseVideoView`，`VideoView` 里重复声明了 const 和 typealias，所以 `VideoView.X` 和 `BaseVideoView.X` 都能用
- [x] 示例转 Kotlin（尚未编译）：activity/、adapter/、app/、bean/、fragment/、util/、widget/component、widget/controller、widget/player、widget/videoview、widget/*.kt

## 构建验证（2026-12-21）
- [x] 全部 Java 已转为 Kotlin（工程里 0 个 .java）
- [x] widget/render/ 共 59 个文件转换完成：gl2/filter 的简单滤镜用脚本批量转，GlFilter、Preview、LUT、Group、Overlay、Watermark、WhiteBalance、ToneCurve、GLSurfaceRenderView 等手动转
- [x] `./gradlew assembleDebug assembleRelease` 通过，产物为 `dkplayer-3.3.7-debug.apk` 和 `dkplayer-3.3.7-release.apk`
- [x] release APK 里包含 arm64-v8a 和 x86_64 的 ijk so，混淆后 ijk 相关类仍保留
- [x] 真机（R5CWB2883LZ）安装 debug 包：启动正常；切换到 IjkPlayer 后三个 so 加载成功，JNI 注册成功（`J4ALoader: OK`，`ff4.0--ijk0.8.8--20210426--001`），没有崩溃

## 待完成
- [ ] 手动播放验证：示例默认的点播地址 `http://vfx.mtime.cn/Video/2019/03/14/mp4/190314223540373995.mp4` 服务端已失效（curl 同样返回 403），需要换一个可用地址，或者用 “RAW OR ASSETS”、直播、rtsp、ffconcat 测试 ijk、exo、media3、系统播放器
- [ ] 可考虑把 `DataUtil.SAMPLE_URL` 换成一个可用的地址
- [x] README 已重写（本次更新、接入、使用、混淆、ijk 格式支持），删除 README-en.md
- [x] 已压成一次提交 4a48f2b，推送到 kotlin-migration 分支；master 回退到 5203b55

## 并行转换时约定的 API 规则（后续修编译错误时参考）
- 公开方法保持方法形式（`getX()` / `isX()` / `setX()`），不改成属性；跨类调用用显式方法语法
- 静态方法放进 companion 并加 `@JvmStatic`，常量用 `const val`，公开 / 受保护字段用 `@JvmField` 且保持原名
- 原来不是 final 的类和方法都标成 `open`；只有一个抽象方法的接口改成 `fun interface`
- 库里的关键签名：`IRenderView.getView(): View`、`doScreenShot(): Bitmap?`；`RenderViewFactory.createRenderView(context: Context)`；`AbstractPlayer.setSurface(Surface?)`；`setDataSource(path: String, headers: Map<String, String>?)`；`ProgressManager.saveProgress(url: String?, progress: Long)`
- `VideoBean` 的 getter 是非空 `String`；`VideoRecyclerViewAdapter` 构造参数是 `MutableList<VideoBean>`；`DataUtil` 是 object

## ijk 格式支持说明（不重新编译）
新旧 libijkffmpeg.so 编译时的 configure 参数对比：解码器、解封装器、协议配置完全一致（都开启了 OpenSSL），新版只多了 `--enable-small` 和 x86_64。
- 支持：H.264、HEVC、VP8/9、MPEG-4、AAC、MP3、FLAC、Opus；MP4/MOV、FLV、MKV/WebM、AVI、HLS（含 TS 分片）、RTMP、RTSP、HTTPS、concat
- 不支持：
  - DASH（.mpd，示例里只在 Exo 演示中用到）
  - AC3/EAC3/DTS 音频
  - MPEG-2、MJPEG、WMV/VC-1
  - PCM/WAV、Ogg/Vorbis
  - 字幕解码（SRT/ASS/WebVTT）
  - `subfile` 协议（ffconcat 演示的白名单里有它，旧版同样没有）

## Exo 统一为 Media3（2026-12-22）
- [x] 删除 `dkplayer-players/exo` 模块（ExoPlayer 2.19.1）及 `libs.versions.toml` 里的 `exoplayer-*` 依赖
- [x] Media3 从 1.9.1 升到 1.11.2
- [x] `media3Exo` 模块：`Media3ExoPlayer` / `Media3ExoPlayerFactory` 改为 `open`，`mediaSource` 可由子类设置；`Media3ExoSourceHelper.kt` 补上缺失的 `package xyz.doikki.videoplayer.media3`；`getMediaSource` 的 headers / isCache 加默认值
- [x] 示例迁移：`ExoVideoView`、`CustomExoMediaPlayer`、`CustomExoPlayerActivity`（`ConcatenatingMediaSource` → `ConcatenatingMediaSource2`，`ClippingMediaSource` 改用 Builder）、`PlayRawAssetsActivity`、GL 渲染（`GlUtil` / `GlProgram` 改用 `androidx.media3.common.util`）；菜单去掉 “ExoPlayer” 选项
- [x] `./gradlew assembleDebug assembleRelease --rerun-tasks` 通过
- [ ] 真机验证：自定义 Exo 页面的拼接 / 裁剪 / 缓存、raw / assets 播放、GL 水印渲染
