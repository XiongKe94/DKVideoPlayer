package xyz.doikki.dkplayer.widget.controller

import android.content.Context
import android.util.AttributeSet
import xyz.doikki.dkplayer.widget.component.DebugInfoView
import xyz.doikki.videoplayer.controller.BaseVideoController

/**
 * yydd
 * Created by Doikki on 2018/1/6.
 */
open class TtkkController @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : BaseVideoController(context, attrs, defStyleAttr) {

    init {
        //显示调试信息
        addControlComponent(DebugInfoView(context))
    }

    override fun getLayoutId(): Int {
        return 0
    }

    override fun showNetWarning(): Boolean {
        //不显示移动网络播放警告
        return false
    }
}
