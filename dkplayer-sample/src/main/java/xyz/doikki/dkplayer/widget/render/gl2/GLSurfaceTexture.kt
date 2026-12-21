package xyz.doikki.dkplayer.widget.render.gl2

import android.graphics.SurfaceTexture
import xyz.doikki.dkplayer.widget.render.gl2.filter.GlPreviewFilter

internal class GLSurfaceTexture(texName: Int) : SurfaceTexture.OnFrameAvailableListener {

    private val surfaceTexture: SurfaceTexture = SurfaceTexture(texName)
    private var onFrameAvailableListener: SurfaceTexture.OnFrameAvailableListener? = null

    init {
        surfaceTexture.setOnFrameAvailableListener(this)
    }

    fun setOnFrameAvailableListener(l: SurfaceTexture.OnFrameAvailableListener?) {
        onFrameAvailableListener = l
    }

    fun getTextureTarget(): Int = GlPreviewFilter.GL_TEXTURE_EXTERNAL_OES

    fun updateTexImage() {
        surfaceTexture.updateTexImage()
    }

    fun getTransformMatrix(mtx: FloatArray) {
        surfaceTexture.getTransformMatrix(mtx)
    }

    fun getSurfaceTexture(): SurfaceTexture = surfaceTexture

    override fun onFrameAvailable(surfaceTexture: SurfaceTexture) {
        onFrameAvailableListener?.onFrameAvailable(this.surfaceTexture)
    }

    fun release() {
        surfaceTexture.release()
    }
}
