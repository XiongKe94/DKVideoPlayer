package xyz.doikki.videoplayer.player

import android.app.Activity
import android.content.ContentResolver
import android.content.Context
import android.content.res.AssetFileDescriptor
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Parcelable
import android.text.TextUtils
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import xyz.doikki.videoplayer.R
import xyz.doikki.videoplayer.controller.BaseVideoController
import xyz.doikki.videoplayer.controller.MediaPlayerControl
import xyz.doikki.videoplayer.render.IRenderView
import xyz.doikki.videoplayer.render.RenderViewFactory
import xyz.doikki.videoplayer.util.L
import xyz.doikki.videoplayer.util.PlayerUtils
import xyz.doikki.videoplayer.util.toTryUri
import java.io.IOException

/**
 * 带泛型的播放器，可继承 AbstractPlayer 扩展自己的播放器
 * Created by Doikki on 2017/4/7.
 */
open class BaseVideoView<P : AbstractPlayer> @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr), MediaPlayerControl, AbstractPlayer.PlayerEventListener {

    companion object {
        const val SCREEN_SCALE_DEFAULT = 0
        const val SCREEN_SCALE_16_9 = 1
        const val SCREEN_SCALE_4_3 = 2
        const val SCREEN_SCALE_MATCH_PARENT = 3
        const val SCREEN_SCALE_ORIGINAL = 4
        const val SCREEN_SCALE_CENTER_CROP = 5

        //播放器的各种状态
        const val STATE_ERROR = -1
        const val STATE_IDLE = 0
        const val STATE_PREPARING = 1
        const val STATE_PREPARED = 2
        const val STATE_PLAYING = 3
        const val STATE_PAUSED = 4
        const val STATE_PLAYBACK_COMPLETED = 5
        const val STATE_BUFFERING = 6
        const val STATE_BUFFERED = 7
        const val STATE_START_ABORT = 8//开始播放中止

        const val PLAYER_NORMAL = 10        // 普通播放器
        const val PLAYER_FULL_SCREEN = 11   // 全屏播放器
        const val PLAYER_TINY_SCREEN = 12   // 小屏播放器
    }

    @JvmField
    protected var mMediaPlayer: P? = null//播放器

    @JvmField
    protected var mPlayerFactory: PlayerFactory<P>//工厂类，用于实例化播放核心

    @JvmField
    protected var mVideoController: BaseVideoController? = null//控制器

    /**
     * 真正承载播放器视图的容器
     */
    @JvmField
    protected var mPlayerContainer: FrameLayout = FrameLayout(context)

    @JvmField
    protected var mRenderView: IRenderView? = null

    @JvmField
    protected var mRenderViewFactory: RenderViewFactory

    @JvmField
    protected var mCurrentScreenScaleType: Int

    @JvmField
    protected var mVideoSize = intArrayOf(0, 0)

    @JvmField
    protected var mIsMute = false//是否静音

    //--------- data sources ---------//
    @JvmField
    protected var mUrl: String? = null//当前播放视频的地址

    @JvmField
    protected var mHeaders: Map<String, String>? = null//当前视频地址的请求头

    @JvmField
    protected var mAssetFileDescriptor: AssetFileDescriptor? = null//assets文件

    @JvmField
    protected var mCurrentPosition: Long = 0//当前正在播放视频的位置

    @JvmField
    protected var mCurrentPlayState = STATE_IDLE//当前播放器的状态

    @JvmField
    protected var mCurrentPlayerState = PLAYER_NORMAL

    @JvmField
    protected var mIsFullScreen = false//是否处于全屏状态

    @JvmField
    protected var mIsTinyScreen = false//是否处于小屏状态

    @JvmField
    protected var mTinyScreenSize = intArrayOf(0, 0)

    /**
     * 监听系统中音频焦点改变，见[setEnableAudioFocus]
     */
    @JvmField
    protected var mEnableAudioFocus: Boolean

    @JvmField
    protected var mAudioFocusHelper: AudioFocusHelper? = null

    /**
     * OnStateChangeListener集合，保存了所有开发者设置的监听器
     */
    @JvmField
    protected var mOnStateChangeListeners: MutableList<OnStateChangeListener>? = null

    /**
     * 进度管理器，设置之后播放器会记录播放进度，以便下次播放恢复进度
     */
    @JvmField
    protected var mProgressManager: ProgressManager?

    /**
     * 循环播放
     */
    @JvmField
    protected var mIsLooping: Boolean

    /**
     * [mPlayerContainer]背景色，默认黑色
     */
    private val mPlayerBackgroundColor: Int

    init {
        //读取全局配置
        val config = VideoViewManager.getConfig()
        mEnableAudioFocus = config.mEnableAudioFocus
        mProgressManager = config.mProgressManager
        @Suppress("UNCHECKED_CAST")
        mPlayerFactory = config.mPlayerFactory as PlayerFactory<P>
        mCurrentScreenScaleType = config.mScreenScaleType
        mRenderViewFactory = config.mRenderViewFactory

        //读取xml中的配置，并综合全局配置
        val a = context.obtainStyledAttributes(attrs, R.styleable.BaseVideoView)
        mEnableAudioFocus = a.getBoolean(R.styleable.BaseVideoView_enableAudioFocus, mEnableAudioFocus)
        mIsLooping = a.getBoolean(R.styleable.BaseVideoView_looping, false)
        mCurrentScreenScaleType = a.getInt(R.styleable.BaseVideoView_screenScaleType, mCurrentScreenScaleType)
        mPlayerBackgroundColor = a.getColor(R.styleable.BaseVideoView_playerBackgroundColor, Color.BLACK)
        a.recycle()

        initView()
    }

    /**
     * 初始化播放器视图
     */
    protected open fun initView() {
        mPlayerContainer.setBackgroundColor(mPlayerBackgroundColor)
        val params = LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        this.addView(mPlayerContainer, params)
    }

    /**
     * 设置[mPlayerContainer]的背景色
     */
    open fun setPlayerBackgroundColor(color: Int) {
        mPlayerContainer.setBackgroundColor(color)
    }

    /**
     * 开始播放，注意：调用此方法后必须调用[release]释放播放器，否则会导致内存泄漏
     */
    override fun start() {
        if (isInIdleState()
            || isInStartAbortState()
        ) {
            startPlay()
        } else if (isInPlaybackState()) {
            startInPlaybackState()
        }
    }

    /**
     * 第一次播放
     * @return 是否成功开始播放
     */
    protected open fun startPlay(): Boolean {
        //如果要显示移动网络提示则不继续播放
        if (showNetWarning()) {
            //中止播放
            setPlayState(STATE_START_ABORT)
            return false
        }
        //监听音频焦点改变
        if (mEnableAudioFocus) {
            mAudioFocusHelper = AudioFocusHelper(this)
        }
        //读取播放进度
        mProgressManager?.let {
            mCurrentPosition = it.getSavedProgress(mUrl)
        }
        initPlayer()
        addDisplay()
        startPrepare(false)
        return true
    }

    /**
     * 是否显示移动网络提示，可在Controller中配置
     */
    protected open fun showNetWarning(): Boolean {
        //播放本地数据源时不检测网络
        if (isLocalDataSource()) return false
        return mVideoController?.showNetWarning() == true
    }

    /**
     * 判断是否为本地数据源，包括 本地文件、Asset、raw
     */
    protected open fun isLocalDataSource(): Boolean {
        if (mAssetFileDescriptor != null) {
            return true
        } else if (!TextUtils.isEmpty(mUrl)) {
            val uri = mUrl.toTryUri() ?: return false
            return ContentResolver.SCHEME_ANDROID_RESOURCE == uri.scheme
                    || ContentResolver.SCHEME_FILE == uri.scheme
                    || "rawresource" == uri.scheme
        }
        return false
    }

    /**
     * 初始化播放器
     */
    protected open fun initPlayer() {
        val player = mPlayerFactory.createPlayer(context)
        mMediaPlayer = player
        player.setPlayerEventListener(this)
        setInitOptions()
        player.initPlayer()
        setOptions()
    }

    /**
     * 初始化之前的配置项
     */
    protected open fun setInitOptions() {
    }

    /**
     * 初始化之后的配置项
     */
    protected open fun setOptions() {
        val player = mMediaPlayer ?: return
        player.setLooping(mIsLooping)
        val volume = if (mIsMute) 0.0f else 1.0f
        player.setVolume(volume, volume)
    }

    /**
     * 初始化视频渲染View
     */
    protected open fun addDisplay() {
        mRenderView?.let {
            mPlayerContainer.removeView(it.getView())
            it.release()
        }
        val renderView = mRenderViewFactory.createRenderView(context)
        mRenderView = renderView
        mMediaPlayer?.let { renderView.attachToPlayer(it) }
        val params = LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
            Gravity.CENTER
        )
        mPlayerContainer.addView(renderView.getView(), 0, params)
    }

    /**
     * 开始准备播放（直接播放）
     */
    protected open fun startPrepare(reset: Boolean) {
        if (reset) {
            mMediaPlayer?.reset()
            //重新设置option，media player reset之后，option会失效
            setOptions()
        }
        if (prepareDataSource()) {
            mMediaPlayer?.prepareAsync()
            setPlayState(STATE_PREPARING)
            setPlayerState(if (isFullScreen()) PLAYER_FULL_SCREEN else if (isTinyScreen()) PLAYER_TINY_SCREEN else PLAYER_NORMAL)
        }
    }

    /**
     * 设置播放数据
     * @return 播放数据是否设置成功
     */
    protected open fun prepareDataSource(): Boolean {
        val afd = mAssetFileDescriptor
        val url = mUrl
        if (afd != null) {
            mMediaPlayer?.setDataSource(afd)
            return true
        } else if (!url.isNullOrEmpty()) {
            mMediaPlayer?.setDataSource(url, mHeaders)
            return true
        }
        return false
    }

    /**
     * 播放状态下开始播放
     */
    protected open fun startInPlaybackState() {
        mMediaPlayer?.start()
        setPlayState(STATE_PLAYING)
        if (mAudioFocusHelper != null && !isMute()) {
            mAudioFocusHelper?.requestFocus()
        }
        mPlayerContainer.keepScreenOn = true
    }

    /**
     * 暂停播放
     */
    override fun pause() {
        val player = mMediaPlayer
        if (isInPlaybackState()
            && player != null && player.isPlaying()
        ) {
            player.pause()
            setPlayState(STATE_PAUSED)
            if (mAudioFocusHelper != null && !isMute()) {
                mAudioFocusHelper?.abandonFocus()
            }
            mPlayerContainer.keepScreenOn = false
        }
    }

    /**
     * 继续播放
     */
    open fun resume() {
        val player = mMediaPlayer
        if (isInPlaybackState()
            && player != null && !player.isPlaying()
        ) {
            player.start()
            setPlayState(STATE_PLAYING)
            if (mAudioFocusHelper != null && !isMute()) {
                mAudioFocusHelper?.requestFocus()
            }
            mPlayerContainer.keepScreenOn = true
        }
    }

    /**
     * 释放播放器
     */
    open fun release() {
        if (!isInIdleState()) {
            //释放播放器
            mMediaPlayer?.let {
                it.release()
                mMediaPlayer = null
            }
            //释放renderView
            mRenderView?.let {
                mPlayerContainer.removeView(it.getView())
                it.release()
                mRenderView = null
            }
            //释放Assets资源
            mAssetFileDescriptor?.let {
                try {
                    it.close()
                } catch (e: IOException) {
                    e.printStackTrace()
                }
            }
            //关闭AudioFocus监听
            mAudioFocusHelper?.let {
                it.abandonFocus()
                mAudioFocusHelper = null
            }
            //关闭屏幕常亮
            mPlayerContainer.keepScreenOn = false
            //保存播放进度
            saveProgress()
            //重置播放进度
            mCurrentPosition = 0
            //切换转态
            setPlayState(STATE_IDLE)
        }
    }

    /**
     * 保存播放进度
     */
    protected open fun saveProgress() {
        val progressManager = mProgressManager
        if (progressManager != null && mCurrentPosition > 0) {
            L.d("saveProgress: $mCurrentPosition")
            progressManager.saveProgress(mUrl, mCurrentPosition)
        }
    }

    /**
     * 是否处于播放状态
     */
    protected open fun isInPlaybackState(): Boolean {
        return mMediaPlayer != null
                && mCurrentPlayState != STATE_ERROR
                && mCurrentPlayState != STATE_IDLE
                && mCurrentPlayState != STATE_PREPARING
                && mCurrentPlayState != STATE_START_ABORT
                && mCurrentPlayState != STATE_PLAYBACK_COMPLETED
    }

    /**
     * 是否处于未播放状态
     */
    protected open fun isInIdleState(): Boolean {
        return mCurrentPlayState == STATE_IDLE
    }

    /**
     * 播放中止状态
     */
    private fun isInStartAbortState(): Boolean {
        return mCurrentPlayState == STATE_START_ABORT
    }

    /**
     * 重新播放
     *
     * @param resetPosition 是否从头开始播放
     */
    override fun replay(resetPosition: Boolean) {
        if (resetPosition) {
            mCurrentPosition = 0
        }
        addDisplay()
        startPrepare(true)
    }

    /**
     * 获取视频总时长
     */
    override fun getDuration(): Long {
        if (isInPlaybackState()) {
            return mMediaPlayer?.getDuration() ?: 0
        }
        return 0
    }

    /**
     * 获取当前播放的位置
     */
    override fun getCurrentPosition(): Long {
        if (isInPlaybackState()) {
            mCurrentPosition = mMediaPlayer?.getCurrentPosition() ?: 0
            return mCurrentPosition
        }
        return 0
    }

    /**
     * 调整播放进度
     */
    override fun seekTo(pos: Long) {
        if (isInPlaybackState()) {
            mMediaPlayer?.seekTo(pos)
        }
    }

    /**
     * 是否处于播放状态
     */
    override fun isPlaying(): Boolean {
        return isInPlaybackState() && mMediaPlayer?.isPlaying() == true
    }

    /**
     * 获取当前缓冲百分比
     */
    override fun getBufferedPercentage(): Int {
        return mMediaPlayer?.getBufferedPercentage() ?: 0
    }

    /**
     * 设置静音
     */
    override fun setMute(isMute: Boolean) {
        this.mIsMute = isMute
        mMediaPlayer?.let {
            val volume = if (isMute) 0.0f else 1.0f
            it.setVolume(volume, volume)
        }
    }

    /**
     * 是否处于静音状态
     */
    override fun isMute(): Boolean {
        return mIsMute
    }

    /**
     * 视频缓冲完毕，准备开始播放时回调
     */
    override fun onPrepared() {
        setPlayState(STATE_PREPARED)
        if (!isMute() && mAudioFocusHelper != null) {
            mAudioFocusHelper?.requestFocus()
        }
        if (mCurrentPosition > 0) {
            seekTo(mCurrentPosition)
        }
    }

    /**
     * 播放信息回调，播放中的缓冲开始与结束，开始渲染视频第一帧，视频旋转信息
     */
    override fun onInfo(what: Int, extra: Int) {
        when (what) {
            AbstractPlayer.MEDIA_INFO_BUFFERING_START -> setPlayState(STATE_BUFFERING)
            AbstractPlayer.MEDIA_INFO_BUFFERING_END -> setPlayState(STATE_BUFFERED)
            AbstractPlayer.MEDIA_INFO_RENDERING_START -> { // 视频/音频开始渲染
                setPlayState(STATE_PLAYING)
                mPlayerContainer.keepScreenOn = true
            }
            AbstractPlayer.MEDIA_INFO_VIDEO_ROTATION_CHANGED -> mRenderView?.setVideoRotation(extra)
        }
    }

    /**
     * 视频播放出错回调
     */
    override fun onError() {
        mPlayerContainer.keepScreenOn = false
        setPlayState(STATE_ERROR)
    }

    /**
     * 视频播放完成回调
     */
    override fun onCompletion() {
        mPlayerContainer.keepScreenOn = false
        mCurrentPosition = 0
        //播放完成，清除进度
        mProgressManager?.saveProgress(mUrl, 0)
        setPlayState(STATE_PLAYBACK_COMPLETED)
    }

    /**
     * 获取当前播放器的状态
     */
    open fun getCurrentPlayerState(): Int {
        return mCurrentPlayerState
    }

    /**
     * 获取当前的播放状态
     */
    open fun getCurrentPlayState(): Int {
        return mCurrentPlayState
    }

    /**
     * 获取缓冲速度
     */
    override fun getTcpSpeed(): Long {
        return mMediaPlayer?.getTcpSpeed() ?: 0
    }

    /**
     * 设置播放速度
     */
    override fun setSpeed(speed: Float) {
        if (isInPlaybackState()) {
            mMediaPlayer?.setSpeed(speed)
        }
    }

    override fun getSpeed(): Float {
        if (isInPlaybackState()) {
            return mMediaPlayer?.getSpeed() ?: 1f
        }
        return 1f
    }

    /**
     * 设置视频地址
     */
    open fun setUrl(url: String?) {
        setUrl(url, null)
    }

    /**
     * 设置包含请求头信息的视频地址
     *
     * @param url     视频地址
     * @param headers 请求头
     */
    open fun setUrl(url: String?, headers: Map<String, String>?) {
        mAssetFileDescriptor = null
        mUrl = url
        mHeaders = headers
    }

    /**
     * 用于播放assets里面的视频文件
     */
    open fun setAssetFileDescriptor(fd: AssetFileDescriptor?) {
        mUrl = null
        this.mAssetFileDescriptor = fd
    }

    /**
     * 一开始播放就seek到预先设置好的位置
     */
    open fun skipPositionWhenPlay(position: Int) {
        this.mCurrentPosition = position.toLong()
    }

    /**
     * 设置音量 0.0f-1.0f 之间
     *
     * @param v1 左声道音量
     * @param v2 右声道音量
     */
    open fun setVolume(v1: Float, v2: Float) {
        mMediaPlayer?.setVolume(v1, v2)
    }

    /**
     * 设置进度管理器，用于保存播放进度
     */
    open fun setProgressManager(progressManager: ProgressManager?) {
        this.mProgressManager = progressManager
    }

    /**
     * 循环播放， 默认不循环播放
     */
    open fun setLooping(looping: Boolean) {
        mIsLooping = looping
        mMediaPlayer?.setLooping(looping)
    }

    /**
     * 是否开启AudioFocus监听， 默认开启，用于监听其它地方是否获取音频焦点，如果有其它地方获取了
     * 音频焦点，此播放器将做出相应反应，具体实现见[AudioFocusHelper]
     */
    open fun setEnableAudioFocus(enableAudioFocus: Boolean) {
        mEnableAudioFocus = enableAudioFocus
    }

    /**
     * 当前使用的播放核心工厂：没有调用过[setPlayerFactory]时是[VideoViewManager]的全局配置
     */
    open fun getPlayerFactory(): PlayerFactory<*> = mPlayerFactory

    /**
     * 自定义播放核心，继承[PlayerFactory]实现自己的播放核心
     */
    open fun setPlayerFactory(playerFactory: PlayerFactory<*>?) {
        requireNotNull(playerFactory) { "PlayerFactory can not be null!" }
        @Suppress("UNCHECKED_CAST")
        mPlayerFactory = playerFactory as PlayerFactory<P>
    }

    /**
     * 自定义RenderView，继承[RenderViewFactory]实现自己的RenderView
     */
    open fun setRenderViewFactory(renderViewFactory: RenderViewFactory?) {
        requireNotNull(renderViewFactory) { "RenderViewFactory can not be null!" }
        mRenderViewFactory = renderViewFactory
    }

    /**
     * 进入全屏
     */
    override fun startFullScreen() {
        if (mIsFullScreen)
            return

        val decorView = getDecorView() ?: return

        mIsFullScreen = true

        //隐藏NavigationBar和StatusBar
        hideSysBar(decorView)

        //从当前FrameLayout中移除播放器视图
        this.removeView(mPlayerContainer)
        //将播放器视图添加到DecorView中即实现了全屏
        decorView.addView(mPlayerContainer)

        setPlayerState(PLAYER_FULL_SCREEN)
    }

    @Suppress("DEPRECATION")
    private fun hideSysBar(decorView: ViewGroup) {
        var uiOptions = decorView.systemUiVisibility
        uiOptions = uiOptions or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
        uiOptions = uiOptions or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        decorView.systemUiVisibility = uiOptions
        getActivity()?.window?.setFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN,
            WindowManager.LayoutParams.FLAG_FULLSCREEN
        )
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        if (hasWindowFocus && mIsFullScreen) {
            //重新获得焦点时保持全屏状态
            getDecorView()?.let { hideSysBar(it) }
        }
    }

    /**
     * 退出全屏
     */
    override fun stopFullScreen() {
        if (!mIsFullScreen)
            return

        val decorView = getDecorView() ?: return

        mIsFullScreen = false

        //显示NavigationBar和StatusBar
        showSysBar(decorView)

        //把播放器视图从DecorView中移除并添加到当前FrameLayout中即退出了全屏
        decorView.removeView(mPlayerContainer)
        this.addView(mPlayerContainer)

        setPlayerState(PLAYER_NORMAL)
    }

    @Suppress("DEPRECATION")
    private fun showSysBar(decorView: ViewGroup) {
        var uiOptions = decorView.systemUiVisibility
        uiOptions = uiOptions and View.SYSTEM_UI_FLAG_HIDE_NAVIGATION.inv()
        uiOptions = uiOptions and View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY.inv()
        decorView.systemUiVisibility = uiOptions
        getActivity()?.window?.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
    }

    /**
     * 获取DecorView
     */
    protected open fun getDecorView(): ViewGroup? {
        val activity = getActivity() ?: return null
        return activity.window.decorView as ViewGroup
    }

    /**
     * 获取activity中的content view,其id为android.R.id.content
     */
    protected open fun getContentView(): ViewGroup? {
        val activity = getActivity() ?: return null
        return activity.findViewById(android.R.id.content)
    }

    /**
     * 获取Activity，优先通过Controller去获取Activity
     */
    protected open fun getActivity(): Activity? {
        var activity: Activity?
        val controller = mVideoController
        if (controller != null) {
            activity = PlayerUtils.scanForActivity(controller.context)
            if (activity == null) {
                activity = PlayerUtils.scanForActivity(context)
            }
        } else {
            activity = PlayerUtils.scanForActivity(context)
        }
        return activity
    }

    /**
     * 判断是否处于全屏状态
     */
    override fun isFullScreen(): Boolean {
        return mIsFullScreen
    }

    /**
     * 开启小屏
     */
    override fun startTinyScreen() {
        if (mIsTinyScreen) return
        val contentView = getContentView() ?: return
        this.removeView(mPlayerContainer)
        var width = mTinyScreenSize[0]
        if (width <= 0) {
            width = PlayerUtils.getScreenWidth(context, false) / 2
        }

        var height = mTinyScreenSize[1]
        if (height <= 0) {
            height = width * 9 / 16
        }

        val params = LayoutParams(width, height)
        params.gravity = Gravity.BOTTOM or Gravity.END
        contentView.addView(mPlayerContainer, params)
        mIsTinyScreen = true
        setPlayerState(PLAYER_TINY_SCREEN)
    }

    /**
     * 退出小屏
     */
    override fun stopTinyScreen() {
        if (!mIsTinyScreen) return

        val contentView = getContentView() ?: return
        contentView.removeView(mPlayerContainer)
        val params = LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        this.addView(mPlayerContainer, params)

        mIsTinyScreen = false
        setPlayerState(PLAYER_NORMAL)
    }

    override fun isTinyScreen(): Boolean {
        return mIsTinyScreen
    }

    override fun onVideoSizeChanged(width: Int, height: Int) {
        mVideoSize[0] = width
        mVideoSize[1] = height

        mRenderView?.let {
            it.setScaleType(mCurrentScreenScaleType)
            it.setVideoSize(width, height)
        }
    }

    /**
     * 设置控制器，传null表示移除控制器
     */
    open fun setVideoController(mediaController: BaseVideoController?) {
        mPlayerContainer.removeView(mVideoController)
        mVideoController = mediaController
        if (mediaController != null) {
            mediaController.setMediaPlayer(this)
            val params = LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            mPlayerContainer.addView(mediaController, params)
        }
    }

    /**
     * 设置视频比例
     */
    override fun setScreenScaleType(screenScaleType: Int) {
        mCurrentScreenScaleType = screenScaleType
        mRenderView?.setScaleType(screenScaleType)
    }

    /**
     * 设置镜像旋转，暂不支持SurfaceView
     */
    override fun setMirrorRotation(enable: Boolean) {
        mRenderView?.getView()?.scaleX = if (enable) -1f else 1f
    }

    /**
     * 截图，暂不支持SurfaceView
     */
    override fun doScreenShot(): Bitmap? {
        return mRenderView?.doScreenShot()
    }

    /**
     * 获取视频宽高,其中width: mVideoSize[0], height: mVideoSize[1]
     */
    override fun getVideoSize(): IntArray {
        return mVideoSize
    }

    /**
     * 旋转视频画面
     *
     * @param rotation 角度
     */
    override fun setRotation(rotation: Float) {
        // 注意：View 的构造方法中可能会调用此方法，此时 mRenderView 尚未初始化（为 null）
        mRenderView?.setVideoRotation(rotation.toInt())
    }

    /**
     * 设置小屏的宽高
     *
     * @param tinyScreenSize 其中tinyScreenSize[0]是宽，tinyScreenSize[1]是高
     */
    open fun setTinyScreenSize(tinyScreenSize: IntArray) {
        this.mTinyScreenSize = tinyScreenSize
    }

    /**
     * 向Controller设置播放状态，用于控制Controller的ui展示
     */
    protected open fun setPlayState(playState: Int) {
        mCurrentPlayState = playState
        mVideoController?.setPlayState(playState)
        mOnStateChangeListeners?.let { listeners ->
            for (l in PlayerUtils.getSnapshot(listeners)) {
                l.onPlayStateChanged(playState)
            }
        }
    }

    /**
     * 向Controller设置播放器状态，包含全屏状态和非全屏状态
     */
    protected open fun setPlayerState(playerState: Int) {
        mCurrentPlayerState = playerState
        mVideoController?.setPlayerState(playerState)
        mOnStateChangeListeners?.let { listeners ->
            for (l in PlayerUtils.getSnapshot(listeners)) {
                l.onPlayerStateChanged(playerState)
            }
        }
    }

    /**
     * 播放状态改变监听器
     */
    interface OnStateChangeListener {
        fun onPlayerStateChanged(playerState: Int)
        fun onPlayStateChanged(playState: Int)
    }

    /**
     * OnStateChangeListener的空实现。用的时候只需要重写需要的方法
     */
    open class SimpleOnStateChangeListener : OnStateChangeListener {
        override fun onPlayerStateChanged(playerState: Int) {}
        override fun onPlayStateChanged(playState: Int) {}
    }

    /**
     * 添加一个播放状态监听器，播放状态发生变化时将会调用。
     */
    open fun addOnStateChangeListener(listener: OnStateChangeListener) {
        val listeners = mOnStateChangeListeners ?: ArrayList<OnStateChangeListener>().also {
            mOnStateChangeListeners = it
        }
        listeners.add(listener)
    }

    /**
     * 移除某个播放状态监听
     */
    open fun removeOnStateChangeListener(listener: OnStateChangeListener) {
        mOnStateChangeListeners?.remove(listener)
    }

    /**
     * 设置一个播放状态监听器，播放状态发生变化时将会调用，
     * 如果你想同时设置多个监听器，推荐 [addOnStateChangeListener]。
     */
    open fun setOnStateChangeListener(listener: OnStateChangeListener) {
        val listeners = mOnStateChangeListeners
        if (listeners == null) {
            mOnStateChangeListeners = ArrayList<OnStateChangeListener>().apply { add(listener) }
        } else {
            listeners.clear()
            listeners.add(listener)
        }
    }

    /**
     * 移除所有播放状态监听
     */
    open fun clearOnStateChangeListeners() {
        mOnStateChangeListeners?.clear()
    }

    /**
     * 改变返回键逻辑，用于activity
     */
    open fun onBackPressed(): Boolean {
        return mVideoController?.onBackPressed() == true
    }

    override fun onSaveInstanceState(): Parcelable? {
        L.d("onSaveInstanceState: $mCurrentPosition")
        //activity切到后台后可能被系统回收，故在此处进行进度保存
        saveProgress()
        return super.onSaveInstanceState()
    }
}
