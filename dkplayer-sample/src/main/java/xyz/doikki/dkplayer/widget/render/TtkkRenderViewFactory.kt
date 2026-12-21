package xyz.doikki.dkplayer.widget.render

import android.content.Context
import xyz.doikki.videoplayer.render.IRenderView
import xyz.doikki.videoplayer.render.RenderViewFactory
import xyz.doikki.videoplayer.render.TextureRenderView

open class TtkkRenderViewFactory : RenderViewFactory() {

    companion object {
        @JvmStatic
        fun create(): TtkkRenderViewFactory {
            return TtkkRenderViewFactory()
        }
    }

    override fun createRenderView(context: Context): IRenderView {
        return TtkkRenderView(TextureRenderView(context))
    }
}
