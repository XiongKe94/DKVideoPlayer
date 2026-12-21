package xyz.doikki.dkplayer.widget.render.gl2.filter

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.opengl.GLES20
import android.opengl.GLUtils
import xyz.doikki.dkplayer.widget.render.gl2.Resolution

abstract class GlOverlayFilter : GlFilter(DEFAULT_VERTEX_SHADER, FRAGMENT_SHADER) {

    companion object {
        private const val FRAGMENT_SHADER =
            "precision mediump float;\n" +
                    "varying vec2 vTextureCoord;\n" +
                    "uniform lowp sampler2D sTexture;\n" +
                    "uniform lowp sampler2D oTexture;\n" +
                    "void main() {\n" +
                    "   lowp vec4 textureColor = texture2D(sTexture, vTextureCoord);\n" +
                    "   lowp vec4 textureColor2 = texture2D(oTexture, vTextureCoord);\n" +
                    "   \n" +
                    "   gl_FragColor = mix(textureColor, textureColor2, textureColor2.a);\n" +
                    "}\n"


        @JvmStatic
        fun releaseBitmap(bitmap: Bitmap?) {
            if (bitmap != null && !bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
    }

    private val textures = IntArray(1)

    private var bitmap: Bitmap? = null

    @JvmField
    protected var inputResolution = Resolution(1280, 720)

    open fun setResolution(resolution: Resolution) {
        this.inputResolution = resolution
    }

    override fun setFrameSize(width: Int, height: Int) {
        super.setFrameSize(width, height)
        setResolution(Resolution(width, height))
    }

    private fun createBitmap(): Bitmap {
        releaseBitmap(bitmap)
        return Bitmap.createBitmap(inputResolution.width(), inputResolution.height(), Bitmap.Config.ARGB_8888)
            .also { bitmap = it }
    }

    override fun setup() {
        super.setup() // 1
        GLES20.glGenTextures(1, textures, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures[0])
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        createBitmap()
    }

    public override fun onDraw() {
        var bmp = bitmap ?: createBitmap()
        if (bmp.width != inputResolution.width() || bmp.height != inputResolution.height()) {
            bmp = createBitmap()
        }
        bmp.eraseColor(Color.argb(0, 0, 0, 0))
        val bitmapCanvas = Canvas(bmp)
        // 与 Java 版一致：缩放中心使用整数除法
        bitmapCanvas.scale(1f, -1f, (bitmapCanvas.width / 2).toFloat(), (bitmapCanvas.height / 2).toFloat())
        drawCanvas(bitmapCanvas)

        val offsetDepthMapTextureUniform = getHandle("oTexture") // 3

        GLES20.glActiveTexture(GLES20.GL_TEXTURE3)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures[0])

        if (!bmp.isRecycled) {
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, bmp, 0)
        }
        GLES20.glUniform1i(offsetDepthMapTextureUniform, 3)
    }

    protected abstract fun drawCanvas(canvas: Canvas)
}
