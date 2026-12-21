package xyz.doikki.videoplayer.controller

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.OrientationEventListener
import android.view.animation.AlphaAnimation
import android.view.animation.Animation
import android.widget.FrameLayout
import androidx.annotation.AttrRes
import androidx.annotation.CallSuper
import xyz.doikki.videoplayer.player.VideoView
import xyz.doikki.videoplayer.player.VideoViewManager
import xyz.doikki.videoplayer.util.CutoutUtil
import xyz.doikki.videoplayer.util.L
import xyz.doikki.videoplayer.util.PlayerUtils

/**
 * 控制器基类
 * 此类集成各种事件的处理逻辑，包括
 * 1.播放器状态改变: [handlePlayerStateChanged]
 * 2.播放状态改变: [handlePlayStateChanged]
 * 3.控制视图的显示和隐藏: [handleVisibilityChanged]
 * 4.播放进度改变: [handleSetProgress]
 * 5.锁定状态改变: [handleLockStateChanged]
 * 6.设备方向监听: [onOrientationChanged]
 * Created by Doikki on 2017/4/12.
 */
abstract class BaseVideoController @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    @AttrRes defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr),
    IVideoController,
    OrientationHelper.OnOrientationChangeListener {

    //播放器包装类，集合了MediaPlayerControl的api和IVideoController的api
    @JvmField
    protected var mControlWrapper: ControlWrapper? = null

    @JvmField
    protected var mActivity: Activity? = null

    //控制器是否处于显示状态
    @JvmField
    protected var mShowing = false

    //是否处于锁定状态
    @JvmField
    protected var mIsLocked = false

    //播放视图隐藏超时
    @JvmField
    protected var mDefaultTimeout = 4000

    //是否开启根据屏幕方向进入/退出全屏
    private var mEnableOrientation = false

    //屏幕方向监听辅助类
    @JvmField
    protected var mOrientationHelper: OrientationHelper = OrientationHelper(context.applicationContext)

    //用户设置是否适配刘海屏
    private var mAdaptCutout = false

    //是否有刘海
    private var mHasCutout: Boolean? = null

    //刘海的高度
    private var mCutoutHeight = 0

    //是否开始刷新进度
    private var mIsStartProgress = false

    //保存了所有的控制组件
    @JvmField
    protected var mControlComponents: LinkedHashMap<IControlComponent, Boolean> = LinkedHashMap()

    private var mShowAnim: Animation = AlphaAnimation(0f, 1f)
    private var mHideAnim: Animation = AlphaAnimation(1f, 0f)

    private var mOrientation = 0

    /**
     * 隐藏播放视图Runnable
     */
    @JvmField
    protected val mFadeOut: Runnable = Runnable { hide() }

    /**
     * 刷新进度Runnable
     */
    @JvmField
    protected var mShowProgress: Runnable = object : Runnable {
        override fun run() {
            val pos = setProgress()
            val wrapper = mControlWrapper
            if (wrapper != null && wrapper.isPlaying()) {
                postDelayed(this, ((1000 - pos % 1000) / wrapper.getSpeed()).toLong())
            } else {
                mIsStartProgress = false
            }
        }
    }

    init {
        // 注意：init 块必须放在所有属性声明之后，否则 initView() 中赋值的属性会被后面的属性初始化器覆盖
        initView()
    }

    protected open fun initView() {
        if (getLayoutId() != 0) {
            LayoutInflater.from(context).inflate(getLayoutId(), this, true)
        }
        mOrientationHelper = OrientationHelper(context.applicationContext)
        mEnableOrientation = VideoViewManager.getConfig().mEnableOrientation
        mAdaptCutout = VideoViewManager.getConfig().mAdaptCutout

        mShowAnim = AlphaAnimation(0f, 1f)
        mShowAnim.duration = 300
        mHideAnim = AlphaAnimation(1f, 0f)
        mHideAnim.duration = 300

        mActivity = PlayerUtils.scanForActivity(context)
    }

    /**
     * 设置控制器布局文件，子类必须实现
     */
    protected abstract fun getLayoutId(): Int

    /**
     * 重要：此方法用于将[VideoView] 和控制器绑定
     */
    @CallSuper
    open fun setMediaPlayer(mediaPlayer: MediaPlayerControl) {
        val wrapper = ControlWrapper(mediaPlayer, this)
        mControlWrapper = wrapper
        //绑定ControlComponent和Controller
        for ((component, _) in mControlComponents) {
            component.attach(wrapper)
        }
        //开始监听设备方向
        mOrientationHelper.setOnOrientationChangeListener(this)
    }

    /**
     * 添加控制组件，最后面添加的在最下面，合理组织添加顺序，可让ControlComponent位于不同的层级
     */
    open fun addControlComponent(vararg component: IControlComponent) {
        for (item in component) {
            addControlComponent(item, false)
        }
    }

    /**
     * 添加控制组件，最后面添加的在最下面，合理组织添加顺序，可让ControlComponent位于不同的层级
     *
     * @param isDissociate 是否为游离的控制组件，
     *                     如果为 true ControlComponent 不会添加到控制器中，ControlComponent 将独立于控制器而存在，
     *                     如果为 false ControlComponent 将会被添加到控制器中，并显示出来。
     *                     为什么要让 ControlComponent 将独立于控制器而存在，假设有如下几种情况：
     *                     情况一：
     *                     如果在一个列表中控制器是复用的，但是控制器的某些部分是不能复用的，比如封面图，
     *                     此时你就可以将封面图拆分成一个游离的 ControlComponent，并把这个 ControlComponent
     *                     放在 item 的布局中，就可以实现每个item的封面图都是不一样，并且封面图可以随着播放器的状态显示和隐藏。
     *                     demo中演示的就是这种情况。
     *                     情况二：
     *                     假设有这样一种需求，播放器控制区域在显示区域的下面，此时你就可以通过自定义 ControlComponent
     *                     并将 isDissociate 设置为 true 来实现这种效果。
     */
    open fun addControlComponent(component: IControlComponent, isDissociate: Boolean) {
        mControlComponents[component] = isDissociate
        mControlWrapper?.let { component.attach(it) }
        val view = component.getView()
        if (view != null && !isDissociate) {
            addView(view, 0)
        }
    }

    /**
     * 移除某个控制组件
     */
    open fun removeControlComponent(component: IControlComponent) {
        removeView(component.getView())
        mControlComponents.remove(component)
    }

    /**
     * 移除所有控制组件
     */
    open fun removeAllControlComponent() {
        for ((component, _) in mControlComponents) {
            removeView(component.getView())
        }
        mControlComponents.clear()
    }

    /**
     * 移除所有的游离控制组件
     * 关于游离控制组件的定义请看 [addControlComponent] 关于 isDissociate 的解释
     */
    open fun removeAllDissociateComponents() {
        val it = mControlComponents.entries.iterator()
        while (it.hasNext()) {
            val next = it.next()
            if (next.value) {
                it.remove()
            }
        }
    }

    /**
     * [VideoView]调用此方法向控制器设置播放状态
     */
    @CallSuper
    open fun setPlayState(playState: Int) {
        handlePlayStateChanged(playState)
    }

    /**
     * [VideoView]调用此方法向控制器设置播放器状态
     */
    @CallSuper
    open fun setPlayerState(playerState: Int) {
        handlePlayerStateChanged(playerState)
    }

    /**
     * 设置播放视图自动隐藏超时
     */
    open fun setDismissTimeout(timeout: Int) {
        if (timeout > 0) {
            mDefaultTimeout = timeout
        }
    }

    /**
     * 隐藏播放视图
     */
    override fun hide() {
        if (mShowing) {
            stopFadeOut()
            handleVisibilityChanged(false, mHideAnim)
            mShowing = false
        }
    }

    /**
     * 显示播放视图
     */
    override fun show() {
        if (!mShowing) {
            handleVisibilityChanged(true, mShowAnim)
            startFadeOut()
            mShowing = true
        }
    }

    override fun isShowing(): Boolean {
        return mShowing
    }

    /**
     * 开始计时
     */
    override fun startFadeOut() {
        //重新开始计时
        stopFadeOut()
        postDelayed(mFadeOut, mDefaultTimeout.toLong())
    }

    /**
     * 取消计时
     */
    override fun stopFadeOut() {
        removeCallbacks(mFadeOut)
    }

    override fun setLocked(locked: Boolean) {
        mIsLocked = locked
        handleLockStateChanged(locked)
    }

    override fun isLocked(): Boolean {
        return mIsLocked
    }

    /**
     * 开始刷新进度，注意：需在STATE_PLAYING时调用才会开始刷新进度
     */
    override fun startProgress() {
        if (mIsStartProgress) return
        post(mShowProgress)
        mIsStartProgress = true
    }

    /**
     * 停止刷新进度
     */
    override fun stopProgress() {
        if (!mIsStartProgress) return
        removeCallbacks(mShowProgress)
        mIsStartProgress = false
    }

    private fun setProgress(): Int {
        val wrapper = mControlWrapper ?: return 0
        val position = wrapper.getCurrentPosition().toInt()
        val duration = wrapper.getDuration().toInt()
        handleSetProgress(duration, position)
        return position
    }

    /**
     * 设置是否适配刘海屏
     */
    open fun setAdaptCutout(adaptCutout: Boolean) {
        mAdaptCutout = adaptCutout
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        checkCutout()
    }

    /**
     * 检查是否需要适配刘海
     */
    private fun checkCutout() {
        if (!mAdaptCutout) return
        val activity = mActivity
        if (activity != null && mHasCutout == null) {
            val hasCutout = CutoutUtil.allowDisplayToCutout(activity)
            mHasCutout = hasCutout
            if (hasCutout) {
                //竖屏下的状态栏高度可认为是刘海的高度
                mCutoutHeight = PlayerUtils.getStatusBarHeightPortrait(activity).toInt()
            }
        }
        L.d("hasCutout: $mHasCutout cutout height: $mCutoutHeight")
    }

    /**
     * 是否有刘海屏
     */
    override fun hasCutout(): Boolean {
        return mHasCutout == true
    }

    /**
     * 刘海的高度
     */
    override fun getCutoutHeight(): Int {
        return mCutoutHeight
    }

    /**
     * 显示移动网络播放提示
     *
     * @return 返回显示移动网络播放提示的条件，false:不显示, true显示
     * 此处默认根据手机网络类型来决定是否显示，开发者可以重写相关逻辑
     */
    open fun showNetWarning(): Boolean {
        return PlayerUtils.getNetworkType(context) == PlayerUtils.NETWORK_MOBILE
                && !VideoViewManager.instance().playOnMobileNetwork()
    }

    /**
     * 播放和暂停
     */
    protected open fun togglePlay() {
        mControlWrapper?.togglePlay()
    }

    /**
     * 横竖屏切换
     */
    protected open fun toggleFullScreen() {
        mControlWrapper?.toggleFullScreen(mActivity)
    }

    /**
     * 子类中请使用此方法来进入全屏
     *
     * @return 是否成功进入全屏
     */
    protected open fun startFullScreen(): Boolean {
        val activity = mActivity
        if (activity == null || activity.isFinishing) return false
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        mControlWrapper?.startFullScreen()
        return true
    }

    /**
     * 子类中请使用此方法来退出全屏
     *
     * @return 是否成功退出全屏
     */
    protected open fun stopFullScreen(): Boolean {
        val activity = mActivity
        if (activity == null || activity.isFinishing) return false
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        mControlWrapper?.stopFullScreen()
        return true
    }

    /**
     * 改变返回键逻辑，用于activity
     */
    open fun onBackPressed(): Boolean {
        return false
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        val wrapper = mControlWrapper ?: return
        if (wrapper.isPlaying()
            && (mEnableOrientation || wrapper.isFullScreen())
        ) {
            if (hasWindowFocus) {
                postDelayed({ mOrientationHelper.enable() }, 800)
            } else {
                mOrientationHelper.disable()
            }
        }
    }

    /**
     * 是否自动旋转， 默认不自动旋转
     */
    open fun setEnableOrientation(enableOrientation: Boolean) {
        mEnableOrientation = enableOrientation
    }

    @CallSuper
    override fun onOrientationChanged(orientation: Int) {
        val activity = mActivity
        if (activity == null || activity.isFinishing) return

        //记录用户手机上一次放置的位置
        val lastOrientation = mOrientation

        if (orientation == OrientationEventListener.ORIENTATION_UNKNOWN) {
            //手机平放时，检测不到有效的角度
            //重置为原始位置 -1
            mOrientation = -1
            return
        }

        if (orientation > 350 || orientation < 10) {
            val o = activity.requestedOrientation
            //手动切换横竖屏
            if (o == ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE && lastOrientation == 0) return
            if (mOrientation == 0) return
            //0度，用户竖直拿着手机
            mOrientation = 0
            onOrientationPortrait(activity)
        } else if (orientation > 80 && orientation < 100) {

            val o = activity.requestedOrientation
            //手动切换横竖屏
            if (o == ActivityInfo.SCREEN_ORIENTATION_PORTRAIT && lastOrientation == 90) return
            if (mOrientation == 90) return
            //90度，用户右侧横屏拿着手机
            mOrientation = 90
            onOrientationReverseLandscape(activity)
        } else if (orientation > 260 && orientation < 280) {
            val o = activity.requestedOrientation
            //手动切换横竖屏
            if (o == ActivityInfo.SCREEN_ORIENTATION_PORTRAIT && lastOrientation == 270) return
            if (mOrientation == 270) return
            //270度，用户左侧横屏拿着手机
            mOrientation = 270
            onOrientationLandscape(activity)
        }
    }

    /**
     * 竖屏
     */
    protected open fun onOrientationPortrait(activity: Activity) {
        //屏幕锁定的情况
        if (mIsLocked) return
        //没有开启设备方向监听的情况
        if (!mEnableOrientation) return

        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        mControlWrapper?.stopFullScreen()
    }

    /**
     * 横屏
     */
    protected open fun onOrientationLandscape(activity: Activity) {
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        if (mControlWrapper?.isFullScreen() == true) {
            handlePlayerStateChanged(VideoView.PLAYER_FULL_SCREEN)
        } else {
            mControlWrapper?.startFullScreen()
        }
    }

    /**
     * 反向横屏
     */
    protected open fun onOrientationReverseLandscape(activity: Activity) {
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
        if (mControlWrapper?.isFullScreen() == true) {
            handlePlayerStateChanged(VideoView.PLAYER_FULL_SCREEN)
        } else {
            mControlWrapper?.startFullScreen()
        }
    }

    //------------------------ start handle event change ------------------------//

    private fun handleVisibilityChanged(isVisible: Boolean, anim: Animation) {
        if (!mIsLocked) { //没锁住时才向ControlComponent下发此事件
            for ((component, _) in mControlComponents) {
                component.onVisibilityChanged(isVisible, anim)
            }
        }
        onVisibilityChanged(isVisible, anim)
    }

    /**
     * 子类重写此方法监听控制的显示和隐藏
     *
     * @param isVisible 是否可见
     * @param anim      显示/隐藏动画
     */
    protected open fun onVisibilityChanged(isVisible: Boolean, anim: Animation?) {

    }

    private fun handlePlayStateChanged(playState: Int) {
        for ((component, _) in mControlComponents) {
            component.onPlayStateChanged(playState)
        }
        onPlayStateChanged(playState)
    }

    /**
     * 子类重写此方法并在其中更新控制器在不同播放状态下的ui
     */
    @CallSuper
    protected open fun onPlayStateChanged(playState: Int) {
        when (playState) {
            VideoView.STATE_IDLE -> {
                mOrientationHelper.disable()
                mOrientation = 0
                mIsLocked = false
                mShowing = false
                //由于游离组件是独立于控制器存在的，
                //所以在播放器release的时候需要移除
                removeAllDissociateComponents()
            }
            VideoView.STATE_PLAYBACK_COMPLETED -> {
                mIsLocked = false
                mShowing = false
            }
            VideoView.STATE_ERROR -> mShowing = false
        }
    }

    private fun handlePlayerStateChanged(playerState: Int) {
        for ((component, _) in mControlComponents) {
            component.onPlayerStateChanged(playerState)
        }
        onPlayerStateChanged(playerState)
    }

    /**
     * 子类重写此方法并在其中更新控制器在不同播放器状态下的ui
     */
    @CallSuper
    protected open fun onPlayerStateChanged(playerState: Int) {
        when (playerState) {
            VideoView.PLAYER_NORMAL -> {
                if (mEnableOrientation) {
                    mOrientationHelper.enable()
                } else {
                    mOrientationHelper.disable()
                }
                if (hasCutout()) {
                    CutoutUtil.adaptCutoutAboveAndroidP(context, false)
                }
            }
            VideoView.PLAYER_FULL_SCREEN -> {
                //在全屏时强制监听设备方向
                mOrientationHelper.enable()
                if (hasCutout()) {
                    CutoutUtil.adaptCutoutAboveAndroidP(context, true)
                }
            }
            VideoView.PLAYER_TINY_SCREEN -> mOrientationHelper.disable()
        }
    }

    private fun handleSetProgress(duration: Int, position: Int) {
        for ((component, _) in mControlComponents) {
            component.setProgress(duration, position)
        }
        setProgress(duration, position)
    }

    /**
     * 刷新进度回调，子类可在此方法监听进度刷新，然后更新ui
     *
     * @param duration 视频总时长
     * @param position 视频当前时长
     */
    protected open fun setProgress(duration: Int, position: Int) {

    }

    private fun handleLockStateChanged(isLocked: Boolean) {
        for ((component, _) in mControlComponents) {
            component.onLockStateChanged(isLocked)
        }
        onLockStateChanged(isLocked)
    }

    /**
     * 子类可重写此方法监听锁定状态发生改变，然后更新ui
     */
    protected open fun onLockStateChanged(isLocked: Boolean) {

    }

    //------------------------ end handle event change ------------------------//
}
