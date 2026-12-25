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

## Compose 封装（2026-12-22）
- [x] 新增 `dkplayer-compose` 模块，只依赖 `dkplayer-core` 的 `AbstractPlayer` / `PlayerFactory`，内核由使用方注入
- [x] `dkplayer-java` 拆成两个模块：新增 `dkplayer-core`（内核抽象，不含 View：`AbstractPlayer`、`AndroidMediaPlayer(Factory)`、`PlayerFactory`、`ProgressManager`、`VideoPreloader`、`L`，包名不变），`dkplayer-java` 只留 View 封装并 `api` 依赖 core；新增 `PlayerConfig` 作为内核层全局配置，`VideoViewManager.setConfig()` 会同步过去；compose、ijk、media3Exo 改为依赖 core
- [x] 日志可替换：core 新增 `PlayerLogger` 接口和 `PlayerConfig.logger`，`L` 的输出都经过它（默认 logcat）；`VideoViewConfig.Builder` 新增 `setLogger()`；`L.e` / `L.w` 增加带 `Throwable` 的重载
  - `DKPlayerState`：状态持有者，不持有 View；`rememberDKPlayerState()` 负责释放和前后台暂停/恢复
  - `VideoSurface`：TextureView + 缩放（`VideoScale`）+ 旋转；`DKVideoPlayer`：加上默认控制层 `DefaultPlayerControls`
  - `FullscreenEffect`：横屏、隐藏系统栏、返回键
- [x] 依赖：Compose BOM 2026.06.01、activity-compose 1.13.1、lifecycle-runtime-compose 2.10.0。更新的版本要求 compileSdk 37，工程目前是 36，升 compileSdk 之前不要再往上升
- [x] 示例新增 Compose demo（`xyz.doikki.dkplayer.compose`：点播 / 直播 / 列表播放），View demo 保留；桌面入口是 `.Launcher` 这个 activity-alias，固定指向 Compose 首页（`useComposeDemo` 开关已于 2026-12-23 去掉，见下文）
- [x] 模拟器（API 26）验证：Media3 / ijk / 系统播放器三个内核都能播放，内核来回切换、进度条、进出全屏、列表切换与滑出停止、切后台暂停恢复正常；debug 和 release 都能编译
- 踩过的坑：
  - Surface 被 ijk 软解画过之后不能再给 MediaCodec 用，切回 Media3 会报 `ERROR_CODE_DECODER_INIT_FAILED`，所以 `release()` 时让 `VideoSurface` 重建 TextureView（`surfaceGeneration`）
  - API 26 上退出全屏转回竖屏后 Compose 里的 WindowInsets 还是横屏的值，`FullscreenEffect` 在方向变化 500ms 后补一次 `requestApplyInsets()`
  - 无界面模拟器要加 `-no-audio`，否则播放线程卡在音频初始化，所有内核都一直缓冲
- [x] 滑动手势（2026-12-23，`PlayerGestures.kt`）：横向快进 / 快退（滑满宽度 = 120 秒，松手才 seek）、左半边调窗口亮度、右半边调媒体音量；`gesturesEnabled` 默认等于 `isFullscreen`，因为非全屏时上下滑会和页面滚动冲突；全屏时忽略从屏幕边缘 24dp 内开始的滑动；离开播放器时恢复窗口原来的亮度。模拟器上三种手势均已验证
- [ ] 未做：小窗等 `dkplayer-ui` 里的高级组件（弹幕已于 2026-12-25 补上，见下文）；视频旋转（ijk 上报 rotation）只写了实现，没有找到带旋转信息的片源验证

## 短视频与预缓存（2026-12-23）
- [x] 核心模块新增 `VideoPreloader` 接口和 `PlayerFactory.createPreloader(context)`（默认返回 null）
- [x] Media3 实现 `Media3VideoPreloader`：用 `CacheWriter` 把开头 1MB 写进播放用的同一个 `SimpleCache`，只有工厂开启 `useBuiltInCache` 时才返回；HLS / DASH 忽略。ijk 和系统播放器暂未实现
- [x] `dkplayer-compose` 新增 `rememberVideoPreloader(factory)`
- [x] Compose demo 新增短视频页 `ShortVideoScreen`（`VerticalPager`，自定义 UI，翻页停稳后切换视频并预缓存后面 2 条）；demo 里 Media3 工厂统一开启缓存，目录与 `MyApplication` 的全局配置相同（同一目录只能有一个 `SimpleCache`，两处配置的目录和大小必须保持一致）
- [x] 模拟器验证（Media3）：第一条无缓存起播 2.36s，之后预缓存过的两条 0.98s、0.11s
- [x] 顺带修复：`ttkk_data` 里有效的地址字段是 `videoPlayUrl`，View demo 的 `TtkkActivity` / `Ttkk2Activity` / `Ttkk3Activity` 原来用的 `videoDownloadUrl` 是失效的占位地址，已改
- [ ] 未做：ijk 的预缓存；短视频页在 ijk / 系统播放器内核下没有单独跑过

## 短视频切换闪烁（2026-12-23）
- 现象（录屏逐帧确认）：翻页停稳后 封面 → 黑 3 帧 → 封面 → 黑十几帧 → 视频
- 原因 1：页面用 `pagerState.settledPage` 判断当前页，它变化的那一帧播放器还是上一个视频的 Playing 状态，新页面把封面撤掉了。改为在调用 `play()` 的同一时刻更新 `playingPage`
- 原因 2：用 `playState == Playing` 撤封面，但内核 READY 到第一帧画出来之间还有几帧。`DKPlayerState` 新增 `isVideoRendered`（由 TextureView 的 `onSurfaceTextureUpdated` 驱动，与内核无关），封面改为看它
- `DKPlayerState` 加了调试日志（`setLogEnabled(true)` 时输出，tag `DKPlayer`，前缀 `DKPlayerState@`）：状态切换、surface 绑定/解绑、首帧
- 模拟器和真机（R5CWB2883LZ，Media3）录屏逐帧复测：封面直接切到视频第一帧，中间没有黑帧。注意 oceans.mp4 本身开头是黑色淡入，不是闪烁

## 短视频测试数据换成竖屏（2026-12-23）
- `assets/ttkk_data` 的 100 条数据改为循环使用 11 个 Mixkit 竖屏视频（720×1280，H.264，9–28 秒，**没有音轨**）：`https://assets.mixkit.co/videos/<id>/<id>-720.mp4`，封面用配套首帧图 `<id>-thumb-720-0.jpg`；只改了 `videoPlayUrl`、`coverImgUrl`、`videoWidth`、`videoHeight` 四个字段。View demo 的 Ttkk 页面用的是同一份数据
- 短视频页封面改为常驻、用透明度切换，解决滑走的那一页在播放器移走后露出约 3 帧黑条的问题
- 真机（Media3）录屏逐帧确认：竖屏铺满全屏，封面与视频首帧一致，切换无黑帧

## 短视频改为混排信息流（2026-12-23）
- 新增 `assets/short_feed_data`（40 条）+ `bean/FeedItem.kt` + `DataUtil.getShortFeedFromAssets()`，Compose 短视频页改用这份数据；`ttkk_data` 仍给 View demo 的三个 Ttkk 页面用
- 每 10 条的排列是「竖 竖 横 竖 广告 竖 竖 图文 竖 横」：竖屏视频 24、横屏视频 8、广告 4（横竖各 2）、图文 4（1–4 张图）
- `type` 取值 `video` / `ad` / `image`；竖屏视频 `Crop` 铺满，横屏视频 `Fit` 居中；广告带“广告”标识和跳转按钮；图文页是横向 `HorizontalPager`，停在图文页时播放器 `release()`，预缓存跳过没有 `videoUrl` 的条目
- 横屏视频一半是 Mixkit（无音轨、有封面），一半是带声音的片源（oceans、sintel、bunny 等，没有封面，标题带“（有声音）”）；图片用 picsum
- 真机（API 36，Media3）验证：四种类型都正常显示，图文页左右滑动正常，release 包编译通过
- [ ] 未验证：广告按钮点击跳转；ijk / 系统播放器内核下的混排页

## 切换不同比例视频时闪一下（2026-12-23）
- 现象（用户反馈）：从铺满的竖屏视频滑到横屏小视频时界面闪一下。真机 60fps 录屏没有抓到那一帧，下面是按代码和日志推断的原因
- 原因：`release()` 会把 `videoSize` 清零并重建 TextureView，新 TextureView 先按“尺寸未知”铺满容器；新视频的尺寸回调到重新布局之间隔一帧以上，第一帧如果在这之间到达，就会以上一种大小被拉伸显示
- 修复（`VideoSurface`）：`isVideoRendered` 改为“收到帧 **且** 布局已经用上当前 `videoSize`”才置位；在此之前 `VideoSurface` 自己盖一层黑色，没有封面的页面也不会露出拉伸帧
- 验证：真机日志里每次都是 `videoSize` 先于 `first frame rendered`；竖→横→竖录屏逐帧无异常帧；暂停画面、列表页正常；debug / release 编译通过

## 渲染视图切换、示例菜单、直播修复（2026-12-23）
- `VideoSurface` / `DKVideoPlayer` 新增 `surfaceType` 参数：`SurfaceType.Texture`（默认）/ `SurfaceType.Surface`，播放中切换只换渲染 View，不重建播放器
  - SurfaceView 的限制：不处理 `videoRotation`；没有逐帧回调，`isVideoRendered` 用“内核已开始渲染”估计（`DKPlayerState.hasRenderingStarted`）
- 示例：
  - 桌面入口固定打开 Compose 首页，首页顶部 `清理缓存` 和 `View demo` 两个按钮，后者启动原来的 `MainActivity`；清理缓存走新增的 `Media3ExoSourceHelperImpl.clearCache()`（逐个 `removeResource`，不直接删文件）加 Glide；`build.gradle.kts` 的 `useComposeDemo` 和 `launcherActivity` 占位符已删除
  - 内核和渲染视图的选择提到 `DemoApp` 里，四个页面共用；列表页标题栏右侧、短视频页右上角放 `PlayerOptionsButton`（显示当前内核和渲染视图，点击弹出切换菜单）
  - 直播地址换成 `demo.unified-streaming.com/k8s/live/stable/live.isml/live-audio_eng=128000-video=1000000.m3u8`（原 akamaized 地址的子播放列表 404）。故意用子播放列表而不是主播放列表 `live.isml/.m3u8`：主列表里有纯音频流，ijk 只选第一路，只出声音不出画面
- 修复（`Media3ExoSourceHelper`）：开启内置缓存时 HLS 播放列表 / DASH manifest 也被 `CacheDataSource` 缓存，直播拿不到新分片，播几秒后报 `StuckPlayerException`。现在播放列表不走缓存，分片照常缓存
- 真机（API 36）已验证：首页两个入口和 View demo 跳转；点播页 Media3 下 TextureView ⇄ SurfaceView 来回切换画面正常；修复前直播 Media3 播 8～17 秒必报错（已复现）
- [ ] 未验证：修复后直播长时间播放（只看到正常起播，手机被占用没测完）；ijk / 系统内核播新直播地址（修复前 ijk 14 秒没起播，系统内核约 10 秒起播）；列表页、短视频页的切换按钮 / 菜单和 SurfaceView；首页清理缓存按钮；SurfaceView 下的居中裁剪和全屏

## Compose demo 图片加载换成 Coil（2026-12-23）
- Compose 示例（列表封面、短视频封面和图文页）用 `coil3.compose.AsyncImage`，不再用 `AndroidView + ImageView + Glide`；View demo 仍然用 Glide
- 首页“清理缓存”清的是 Media3 视频缓存和 Coil 的图片缓存，不再清 Glide
- Coil 固定在 3.4.0：它依赖的 kotlin-stdlib 正好是 2.3.21。3.5.0 起会把 stdlib 抬到 2.4.x，3.7.0 是 2.5.0，工程的 Kotlin 2.3.21 直接编译不过。升 Kotlin 之前不要升 Coil
- 真机（API 36）验证：列表页封面正常显示，短视频页翻页正常，无崩溃；图文页的图片没有单独确认


## Compose 弹幕（2026-12-25）
- `dkplayer-compose` 新增纯 Compose 的滚动弹幕，不依赖 DanmakuFlameMaster：`DanmakuState`（状态，不持有 View）、`DanmakuItem`、`DanmakuLayer`（`Canvas` + `withFrameNanos`，每帧只重画不重组）
  - 随发随显，没有时间轴，不跟播放位置对齐；绑定 `DKPlayerState` 的 `DanmakuLayer` 只在 `Playing` 时滚动，`Completed` / `Idle` 时清空
  - 只有从右往左滚动一种；支持描边、外框、圆角背景、文字前的小图。顶部 / 底部固定弹幕、点击、按时间轴加载都没做
  - 分行：优先放进不会追尾的行，都排满时按 `allowOverlap` 叠到最空的一行或丢弃
  - 运行时可调：`speed`（倍率，作用在弹幕自己的时钟上，改的时候屏幕上的弹幕不会跳）、`alpha`、`displayArea`（占播放器高度的比例）、`maxLines`、`allowOverlap`、`isVisible`
- `DKVideoPlayer` 新增 `overlay` 插槽，位于画面之上、控制层之下
- 示例新增 `DanmakuScreen`（首页“弹幕”）：功能对应 View demo 的 `DanmakuActivity`，另加速度、显示区域、重叠开关、不透明度
- 真机（SOG04，Android 12，60Hz，Media3 + TextureView，debug 包）验证：滚动、发送普通 / 自定义弹幕、隐藏、暂停时停住、播完清空、全屏、调速度 / 区域 / 透明度都正常；`gfxinfo` 5 秒约 303 帧，90 分位 18ms，和隐藏弹幕时一样
- [ ] 未验证：ijk / 系统内核、SurfaceView 下的弹幕层；release 包；`maxLines`
