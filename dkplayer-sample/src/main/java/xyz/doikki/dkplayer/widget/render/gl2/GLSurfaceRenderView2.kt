package xyz.doikki.dkplayer.widget.render.gl2

import android.content.Context
import android.graphics.Bitmap
import android.opengl.GLSurfaceView
import android.util.AttributeSet
import android.view.View
import xyz.doikki.dkplayer.widget.render.gl2.chooser.GLConfigChooser
import xyz.doikki.dkplayer.widget.render.gl2.contextfactory.GLContextFactory
import xyz.doikki.dkplayer.widget.render.gl2.filter.GlFilter
import xyz.doikki.videoplayer.player.AbstractPlayer
import xyz.doikki.videoplayer.render.IRenderView
import xyz.doikki.videoplayer.render.MeasureHelper

open class GLSurfaceRenderView2 @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : GLSurfaceView(context, attrs), IRenderView {

    private val renderer: GLVideoRenderer

    private val mMeasureHelper = MeasureHelper()

    init {
        setEGLContextFactory(GLContextFactory())
        setEGLConfigChooser(GLConfigChooser())
        renderer = GLVideoRenderer(this)
        setRenderer(renderer)
    }

    override fun attachToPlayer(player: AbstractPlayer) {
        renderer.setPlayer(player)
    }

    override fun setVideoSize(videoWidth: Int, videoHeight: Int) {
        if (videoWidth > 0 && videoHeight > 0) {
            mMeasureHelper.setVideoSize(videoWidth, videoHeight)
            requestLayout()
        }
    }

    override fun setVideoRotation(degree: Int) {
        mMeasureHelper.setVideoRotation(degree)
        rotation = degree.toFloat()
    }

    override fun setScaleType(scaleType: Int) {
        mMeasureHelper.setScreenScale(scaleType)
        requestLayout()
    }

    override fun getView(): View = this

    override fun doScreenShot(): Bitmap? = null

    override fun release() {
    }

    fun setGlFilter(glFilter: GlFilter?) {
        renderer.setGlFilter(glFilter)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val measuredSize = mMeasureHelper.doMeasure(widthMeasureSpec, heightMeasureSpec)
        setMeasuredDimension(measuredSize[0], measuredSize[1])
    }

    override fun onPause() {
        super.onPause()
        renderer.release()
    }
}
