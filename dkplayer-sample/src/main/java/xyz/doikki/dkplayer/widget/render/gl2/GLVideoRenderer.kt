package xyz.doikki.dkplayer.widget.render.gl2

import android.graphics.SurfaceTexture
import android.opengl.GLES20
import android.opengl.GLES20.GL_COLOR_BUFFER_BIT
import android.opengl.GLES20.GL_LINEAR
import android.opengl.GLES20.GL_MAX_TEXTURE_SIZE
import android.opengl.GLES20.GL_NEAREST
import android.opengl.GLES20.GL_TEXTURE_2D
import android.opengl.GLES20.glViewport
import android.opengl.Matrix
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Surface
import xyz.doikki.dkplayer.widget.render.gl2.filter.GlFilter
import xyz.doikki.dkplayer.widget.render.gl2.filter.GlLookUpTableFilter
import xyz.doikki.dkplayer.widget.render.gl2.filter.GlPreviewFilter
import xyz.doikki.videoplayer.player.AbstractPlayer
import javax.microedition.khronos.egl.EGLConfig

internal class GLVideoRenderer(private val glPreview: GLSurfaceRenderView2) :
    GLFrameBufferObjectRenderer(), SurfaceTexture.OnFrameAvailableListener {

    companion object {
        private val TAG: String = GLVideoRenderer::class.java.simpleName
    }

    private var previewTexture: GLSurfaceTexture? = null
    private var updateSurface = false

    private var texName = 0

    private val MVPMatrix = FloatArray(16)
    private val ProjMatrix = FloatArray(16)
    private val MMatrix = FloatArray(16)
    private val VMatrix = FloatArray(16)
    private val STMatrix = FloatArray(16)

    private lateinit var filterFramebufferObject: GLFramebufferObject
    private lateinit var previewFilter: GlPreviewFilter

    private var glFilter: GlFilter? = null
    private var isNewFilter = false

    private var aspectRatio = 1f

    private var player: AbstractPlayer? = null

    init {
        Matrix.setIdentityM(STMatrix, 0)
    }

    fun setGlFilter(filter: GlFilter?) {
        glPreview.queueEvent {
            glFilter?.let {
                it.release()
                if (it is GlLookUpTableFilter) {
                    it.releaseLutBitmap()
                }
            }
            glFilter = filter
            isNewFilter = true
            glPreview.requestRender()
        }
    }

    override fun onSurfaceCreated(config: EGLConfig?) {
        GLES20.glClearColor(0.0f, 0.0f, 0.0f, 1.0f)

        val args = IntArray(1)

        GLES20.glGenTextures(args.size, args, 0)
        texName = args[0]

        val texture = GLSurfaceTexture(texName)
        texture.setOnFrameAvailableListener(this)
        previewTexture = texture

        GLES20.glBindTexture(texture.getTextureTarget(), texName)
        // GL_TEXTURE_EXTERNAL_OES
        EglUtil.setupSampler(texture.getTextureTarget(), GL_LINEAR, GL_NEAREST)
        GLES20.glBindTexture(GL_TEXTURE_2D, 0)

        filterFramebufferObject = GLFramebufferObject()
        // GL_TEXTURE_EXTERNAL_OES
        previewFilter = GlPreviewFilter(texture.getTextureTarget())
        previewFilter.setup()
        Handler(Looper.getMainLooper()).post {
            val surface = Surface(texture.getSurfaceTexture())
            player?.setSurface(surface)
        }

        Matrix.setLookAtM(
            VMatrix, 0,
            0.0f, 0.0f, 5.0f,
            0.0f, 0.0f, 0.0f,
            0.0f, 1.0f, 0.0f
        )

        synchronized(this) {
            updateSurface = false
        }

        if (glFilter != null) {
            isNewFilter = true
        }

        GLES20.glGetIntegerv(GL_MAX_TEXTURE_SIZE, args, 0)
    }

    override fun onSurfaceChanged(width: Int, height: Int) {
        Log.d(TAG, "onSurfaceChanged width = $width  height = $height")
        filterFramebufferObject.setup(width, height)
        previewFilter.setFrameSize(width, height)
        glFilter?.setFrameSize(width, height)

        aspectRatio = width.toFloat() / height
        Matrix.frustumM(ProjMatrix, 0, -aspectRatio, aspectRatio, -1f, 1f, 5f, 7f)
        Matrix.setIdentityM(MMatrix, 0)
    }

    override fun onDrawFrame(fbo: GLFramebufferObject) {
        synchronized(this) {
            if (updateSurface) {
                previewTexture?.updateTexImage()
                previewTexture?.getTransformMatrix(STMatrix)
                updateSurface = false
            }
        }

        val filter = glFilter
        if (isNewFilter) {
            if (filter != null) {
                filter.setup()
                filter.setFrameSize(fbo.getWidth(), fbo.getHeight())
            }
            isNewFilter = false
        }

        if (filter != null) {
            filterFramebufferObject.enable()
            glViewport(0, 0, filterFramebufferObject.getWidth(), filterFramebufferObject.getHeight())
        }

        GLES20.glClear(GL_COLOR_BUFFER_BIT)

        Matrix.multiplyMM(MVPMatrix, 0, VMatrix, 0, MMatrix, 0)
        Matrix.multiplyMM(MVPMatrix, 0, ProjMatrix, 0, MVPMatrix, 0)

        previewFilter.draw(texName, MVPMatrix, STMatrix, aspectRatio)

        if (filter != null) {
            fbo.enable()
            GLES20.glClear(GL_COLOR_BUFFER_BIT)
            filter.draw(filterFramebufferObject.getTexName(), fbo)
        }
    }

    @Synchronized
    override fun onFrameAvailable(previewTexture: SurfaceTexture) {
        updateSurface = true
        glPreview.requestRender()
    }

    fun setPlayer(player: AbstractPlayer?) {
        this.player = player
    }

    fun release() {
        glFilter?.release()
        previewTexture?.release()
    }
}
