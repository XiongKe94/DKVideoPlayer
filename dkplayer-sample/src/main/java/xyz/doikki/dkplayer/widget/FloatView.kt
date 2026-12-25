package xyz.doikki.dkplayer.widget

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.FrameLayout
import xyz.doikki.dkplayer.R
import xyz.doikki.videoplayer.util.PlayerUtils
import kotlin.math.abs

/**
 * 悬浮窗控件（解决滑动冲突）
 * Created by Doikki on 2017/6/8.
 */
@SuppressLint("ViewConstructor")
open class FloatView(
    context: Context,
    x: Int,
    y: Int,
    private val animated: Boolean = true
) : FrameLayout(context) {

    private var mWindowManager: WindowManager? = null
    private lateinit var mParams: WindowManager.LayoutParams

    private var mDownRawX = 0
    private var mDownRawY = 0//手指按下时相对于屏幕的坐标
    private var mDownX = x
    private var mDownY = y//手指按下时相对于悬浮窗的坐标

    init {
        init()
    }

    private fun init() {
        setBackgroundResource(R.drawable.shape_float_window_background)
        val padding = PlayerUtils.dp2px(context, 1f)
        setPadding(padding, padding, padding, padding)
        initWindow()
    }

    private fun initWindow() {
        mWindowManager = PlayerUtils.getWindowManager(context.applicationContext)
        mParams = WindowManager.LayoutParams()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            mParams.type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            mParams.type = WindowManager.LayoutParams.TYPE_SYSTEM_ALERT
        }
        // 设置图片格式，效果为背景透明
        mParams.format = PixelFormat.TRANSLUCENT
        mParams.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        if (animated) mParams.windowAnimations = R.style.FloatWindowAnimation
        mParams.gravity = Gravity.START or Gravity.TOP // 调整悬浮窗口至右下角
        // 设置悬浮窗口长宽数据
        val width = PlayerUtils.dp2px(context, 250f)
        mParams.width = width
        mParams.height = width * 9 / 16
        mParams.x = mDownX
        mParams.y = mDownY
    }

    /**
     * 添加至窗口
     */
    fun addToWindow(): Boolean {
        val wm = mWindowManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            if (!isAttachedToWindow) {
                wm.addView(this, mParams)
                true
            } else {
                false
            }
        } else {
            try {
                if (parent == null) {
                    wm.addView(this, mParams)
                }
                true
            } catch (e: Exception) {
                false
            }
        }
    }

    /**
     * 从窗口移除
     */
    fun removeFromWindow(): Boolean {
        val wm = mWindowManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            if (isAttachedToWindow) {
                wm.removeViewImmediate(this)
                true
            } else {
                false
            }
        } else {
            try {
                if (parent != null) {
                    wm.removeViewImmediate(this)
                }
                true
            } catch (e: Exception) {
                false
            }
        }
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        var intercepted = false
        when (ev.action) {
            MotionEvent.ACTION_DOWN -> {
                intercepted = false
                mDownRawX = ev.rawX.toInt()
                mDownRawY = ev.rawY.toInt()
                mDownX = ev.x.toInt()
                mDownY = (ev.y + PlayerUtils.getStatusBarHeight(context)).toInt()
            }
            MotionEvent.ACTION_MOVE -> {
                val absDeltaX = abs(ev.rawX - mDownRawX)
                val absDeltaY = abs(ev.rawY - mDownRawY)
                intercepted = absDeltaX > ViewConfiguration.get(context).scaledTouchSlop ||
                        absDeltaY > ViewConfiguration.get(context).scaledTouchSlop
            }
        }
        return intercepted
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_MOVE -> {
                val x = event.rawX.toInt()
                val y = event.rawY.toInt()
                mParams.x = x - mDownX
                mParams.y = y - mDownY
                mWindowManager?.updateViewLayout(this, mParams)
            }
        }
        return super.onTouchEvent(event)
    }
}
