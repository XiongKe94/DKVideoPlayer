package xyz.doikki.videoplayer.compose

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import kotlinx.coroutines.delay
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * 全屏时的系统行为：切到横屏、隐藏状态栏和导航栏、拦截返回键；退出全屏或离开组合时恢复。
 *
 * 这里只处理系统层面的事情，播放器铺满屏幕由调用方的布局负责：
 * 全屏时让 [DKVideoPlayer] 用 `Modifier.fillMaxSize()` 并隐藏页面上的其他内容即可。
 *
 * 注意：Activity 需要在清单里声明
 * `android:configChanges="orientation|screenSize|screenLayout|smallestScreenSize|keyboardHidden"`，
 * 否则横竖屏切换会重建 Activity，`remember` 的播放器状态会丢失。
 *
 * @param onExitFullscreen 用户按返回键时回调，在里面把自己的全屏状态置为 false
 * @param landscape 是否切到横屏；竖屏视频全屏可以传 false
 */
@Composable
fun FullscreenEffect(
    isFullscreen: Boolean,
    onExitFullscreen: () -> Unit,
    landscape: Boolean = true
) {
    BackHandler(enabled = isFullscreen, onBack = onExitFullscreen)

    // 部分旧系统在横竖屏切换后不会重新分发 WindowInsets，页面会一直留着另一个方向的系统栏边距，
    // 这里在方向变化后主动请求一次
    val view = LocalView.current
    val orientation = LocalConfiguration.current.orientation
    LaunchedEffect(orientation) {
        delay(500)
        view.rootView.requestApplyInsets()
    }

    val activity = LocalContext.current.findActivity()
    DisposableEffect(isFullscreen, landscape, activity) {
        if (!isFullscreen || activity == null) return@DisposableEffect onDispose { }

        val window = activity.window
        val originalOrientation = activity.requestedOrientation
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        if (landscape) {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
        insetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController.hide(WindowInsetsCompat.Type.systemBars())

        onDispose {
            insetsController.show(WindowInsetsCompat.Type.systemBars())
            activity.requestedOrientation = originalOrientation
        }
    }
}

internal fun Context.findActivity(): Activity? {
    var context: Context? = this
    while (context is ContextWrapper) {
        if (context is Activity) return context
        context = context.baseContext
    }
    return null
}
