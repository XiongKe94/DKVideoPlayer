package xyz.doikki.dkplayer.widget.render.gl

import android.content.Context
import xyz.doikki.videoplayer.render.IRenderView
import xyz.doikki.videoplayer.render.RenderViewFactory

open class GLSurfaceRenderViewFactory : RenderViewFactory() {

    companion object {
        @JvmStatic
        fun create(): GLSurfaceRenderViewFactory {
            return GLSurfaceRenderViewFactory()
        }
    }

    override fun createRenderView(context: Context): IRenderView {
        return GLSurfaceRenderView(context)
    }
}
