package xyz.doikki.videoplayer.util

import android.annotation.SuppressLint
import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Point
import android.net.ConnectivityManager
import android.telephony.TelephonyManager
import android.util.TypedValue
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.WindowManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 播放器相关工具类
 * Created by Doikki on 2017/4/10.
 */
object PlayerUtils {

    /**
     * 获取状态栏高度
     */
    @SuppressLint("DiscouragedApi", "InternalInsetResource")
    @JvmStatic
    fun getStatusBarHeight(context: Context): Double {
        var statusBarHeight = 0
        //获取status_bar_height资源的ID
        val resourceId = context.resources.getIdentifier("status_bar_height", "dimen", "android")
        if (resourceId > 0) {
            //根据资源ID获取响应的尺寸值
            statusBarHeight = context.resources.getDimensionPixelSize(resourceId)
        }
        return statusBarHeight.toDouble()
    }

    /**
     * 获取竖屏下状态栏高度
     */
    @SuppressLint("DiscouragedApi", "InternalInsetResource")
    @JvmStatic
    fun getStatusBarHeightPortrait(context: Context): Double {
        var statusBarHeight = 0
        //获取status_bar_height_portrait资源的ID
        val resourceId = context.resources.getIdentifier("status_bar_height_portrait", "dimen", "android")
        if (resourceId > 0) {
            //根据资源ID获取响应的尺寸值
            statusBarHeight = context.resources.getDimensionPixelSize(resourceId)
        }
        return statusBarHeight.toDouble()
    }

    /**
     * 获取NavigationBar的高度
     */
    @SuppressLint("DiscouragedApi", "InternalInsetResource")
    @JvmStatic
    fun getNavigationBarHeight(context: Context): Int {
        if (!hasNavigationBar(context)) {
            return 0
        }
        val resources = context.resources
        val resourceId = resources.getIdentifier(
            "navigation_bar_height",
            "dimen", "android"
        )
        //获取NavigationBar的高度
        return resources.getDimensionPixelSize(resourceId)
    }

    /**
     * 是否存在NavigationBar
     */
    @Suppress("DEPRECATION")
    @JvmStatic
    fun hasNavigationBar(context: Context): Boolean {
        val display = getWindowManager(context)?.defaultDisplay
        if (display != null) {
            val size = Point()
            val realSize = Point()
            display.getSize(size)
            display.getRealSize(realSize)
            return realSize.x != size.x || realSize.y != size.y
        } else {
            val menu = ViewConfiguration.get(context).hasPermanentMenuKey()
            val back = KeyCharacterMap.deviceHasKey(KeyEvent.KEYCODE_BACK)
            return !(menu || back)
        }
    }

    /**
     * 获取屏幕宽度
     */
    @JvmStatic
    fun getScreenWidth(context: Context, isIncludeNav: Boolean): Int {
        return if (isIncludeNav) {
            context.resources.displayMetrics.widthPixels + getNavigationBarHeight(context)
        } else {
            context.resources.displayMetrics.widthPixels
        }
    }

    /**
     * 获取屏幕高度
     */
    @JvmStatic
    fun getScreenHeight(context: Context, isIncludeNav: Boolean): Int {
        return if (isIncludeNav) {
            context.resources.displayMetrics.heightPixels + getNavigationBarHeight(context)
        } else {
            context.resources.displayMetrics.heightPixels
        }
    }

    /**
     * 获取Activity
     */
    @JvmStatic
    fun scanForActivity(context: Context?): Activity? {
        if (context == null) return null
        if (context is Activity) {
            return context
        } else if (context is ContextWrapper) {
            return scanForActivity(context.baseContext)
        }
        return null
    }

    /**
     * dp转为px
     */
    @JvmStatic
    fun dp2px(context: Context, dpValue: Float): Int {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dpValue, context.resources.displayMetrics).toInt()
    }

    /**
     * sp转为px
     */
    @JvmStatic
    fun sp2px(context: Context, dpValue: Float): Int {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, dpValue, context.resources.displayMetrics).toInt()
    }

    /**
     * 如果WindowManager还未创建，则创建一个新的WindowManager返回。否则返回当前已创建的WindowManager。
     */
    @JvmStatic
    fun getWindowManager(context: Context): WindowManager? {
        return context.getSystemService(Context.WINDOW_SERVICE) as WindowManager?
    }

    /**
     * 边缘检测
     */
    @JvmStatic
    fun isEdge(context: Context, e: MotionEvent): Boolean {
        val edgeSize = dp2px(context, 40f)
        return e.rawX < edgeSize
                || e.rawX > getScreenWidth(context, true) - edgeSize
                || e.rawY < edgeSize
                || e.rawY > getScreenHeight(context, true) - edgeSize
    }


    const val NO_NETWORK = 0
    const val NETWORK_CLOSED = 1
    const val NETWORK_ETHERNET = 2
    const val NETWORK_WIFI = 3
    const val NETWORK_MOBILE = 4
    const val NETWORK_UNKNOWN = -1

    /**
     * 判断当前网络类型
     */
    @Suppress("DEPRECATION")
    @SuppressLint("MissingPermission")
    @JvmStatic
    fun getNetworkType(context: Context): Int {
        //改为context.getApplicationContext()，防止在Android 6.0上发生内存泄漏
        val connectMgr = context.applicationContext
            .getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager?
            ?: return NO_NETWORK

        val networkInfo = connectMgr.activeNetworkInfo
            ?: // 没有任何网络
            return NO_NETWORK
        if (!networkInfo.isConnected) {
            // 网络断开或关闭
            return NETWORK_CLOSED
        }
        if (networkInfo.type == ConnectivityManager.TYPE_ETHERNET) {
            // 以太网网络
            return NETWORK_ETHERNET
        } else if (networkInfo.type == ConnectivityManager.TYPE_WIFI) {
            // wifi网络，当激活时，默认情况下，所有的数据流量将使用此连接
            return NETWORK_WIFI
        } else if (networkInfo.type == ConnectivityManager.TYPE_MOBILE) {
            // 移动数据连接,不能与连接共存,如果wifi打开，则自动关闭
            when (networkInfo.subtype) {
                // 2G
                TelephonyManager.NETWORK_TYPE_GPRS,
                TelephonyManager.NETWORK_TYPE_EDGE,
                TelephonyManager.NETWORK_TYPE_CDMA,
                TelephonyManager.NETWORK_TYPE_1xRTT,
                TelephonyManager.NETWORK_TYPE_IDEN,
                    // 3G
                TelephonyManager.NETWORK_TYPE_UMTS,
                TelephonyManager.NETWORK_TYPE_EVDO_0,
                TelephonyManager.NETWORK_TYPE_EVDO_A,
                TelephonyManager.NETWORK_TYPE_HSDPA,
                TelephonyManager.NETWORK_TYPE_HSUPA,
                TelephonyManager.NETWORK_TYPE_HSPA,
                TelephonyManager.NETWORK_TYPE_EVDO_B,
                TelephonyManager.NETWORK_TYPE_EHRPD,
                TelephonyManager.NETWORK_TYPE_HSPAP,
                    // 4G
                TelephonyManager.NETWORK_TYPE_LTE,
                    // 5G
                TelephonyManager.NETWORK_TYPE_NR -> return NETWORK_MOBILE
            }
        }
        // 未知网络
        return NETWORK_UNKNOWN
    }

    /**
     * 通过反射获取Application
     *
     */
    @Deprecated("不在使用，后期谷歌可能封掉该接口")
    @SuppressLint("PrivateApi")
    @JvmStatic
    fun getApplication(): Application? {
        try {
            return Class.forName("android.app.ActivityThread")
                .getMethod("currentApplication").invoke(null) as Application?
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    /**
     * 获取当前系统时间
     */
    @JvmStatic
    fun getCurrentSystemTime(): String {
        val simpleDateFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
        val date = Date()
        return simpleDateFormat.format(date)
    }

    /**
     * 格式化时间
     */
    @JvmStatic
    fun stringForTime(timeMs: Int): String {
        val totalSeconds = timeMs / 1000

        val seconds = totalSeconds % 60
        val minutes = (totalSeconds / 60) % 60
        val hours = totalSeconds / 3600

        return if (hours > 0) {
            String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
        }
    }

    /**
     * 获取集合的快照
     */
    @JvmStatic
    fun <T> getSnapshot(other: Collection<T?>): List<T> {
        val result: MutableList<T> = ArrayList(other.size)
        for (item in other) {
            if (item != null) {
                result.add(item)
            }
        }
        return result
    }
}
