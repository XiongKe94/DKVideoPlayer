package xyz.doikki.dkplayer.widget.controller

import android.content.Context
import android.util.AttributeSet
import xyz.doikki.dkplayer.widget.component.PipControlView
import xyz.doikki.videocontroller.component.CompleteView
import xyz.doikki.videocontroller.component.ErrorView
import xyz.doikki.videoplayer.controller.GestureVideoController

/**
 * 悬浮播放控制器
 * Created by Doikki on 2017/6/1.
 */
open class FloatController @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : GestureVideoController(context, attrs) {

    override fun getLayoutId(): Int {
        return 0
    }

    override fun initView() {
        super.initView()
        addControlComponent(CompleteView(context))
        addControlComponent(ErrorView(context))
        addControlComponent(PipControlView(context))
    }
}
