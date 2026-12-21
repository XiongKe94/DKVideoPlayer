package xyz.doikki.dkplayer.widget.render.gl2.filter

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.opengl.GLES20
import xyz.doikki.dkplayer.widget.render.gl2.EglUtil

open class GlLookUpTableFilter(bitmap: Bitmap?) : GlFilter(DEFAULT_VERTEX_SHADER, FRAGMENT_SHADER) {

    companion object {
        private const val FRAGMENT_SHADER = "precision mediump float;" +
                "uniform mediump sampler2D lutTexture; \n" +
                "uniform lowp sampler2D sTexture; \n" +
                "varying highp vec2 vTextureCoord; \n" +
                "vec4 sampleAs3DTexture(vec3 uv) {\n" +
                "    float width = 16.;\n" +
                "    float sliceSize = 1.0 / width;\n" +
                "    float slicePixelSize = sliceSize / width;\n" +
                "    float sliceInnerSize = slicePixelSize * (width - 1.0);\n" +
                "    float zSlice0 = min(floor(uv.z * width), width - 1.0);\n" +
                "    float zSlice1 = min(zSlice0 + 1.0, width - 1.0);\n" +
                "    float xOffset = slicePixelSize * 0.5 + uv.x * sliceInnerSize;\n" +
                "    float s0 = xOffset + (zSlice0 * sliceSize);\n" +
                "    float s1 = xOffset + (zSlice1 * sliceSize);\n" +
                "    vec4 slice0Color = texture2D(lutTexture, vec2(s0, uv.y));\n" +
                "    vec4 slice1Color = texture2D(lutTexture, vec2(s1, uv.y));\n" +
                "    float zOffset = mod(uv.z * width, 1.0);\n" +
                "    vec4 result = mix(slice0Color, slice1Color, zOffset);\n" +
                "    return result;\n" +
                "}\n" +
                "void main() {\n" +
                "   vec4 pixel = texture2D(sTexture, vTextureCoord);\n" +
                "   vec4 gradedPixel = sampleAs3DTexture(pixel.rgb);\n" +
                "   gradedPixel.a = pixel.a;\n" +
                "   pixel = gradedPixel;\n" +
                "   gl_FragColor = pixel;\n " +
                "}"
    }

    constructor(resources: Resources, fxID: Int) : this(BitmapFactory.decodeResource(resources, fxID))

    private var hTex: Int = EglUtil.NO_TEXTURE

    private var lutTexture: Bitmap? = bitmap

    public override fun onDraw() {
        val offsetDepthMapTextureUniform = getHandle("lutTexture")
        GLES20.glActiveTexture(GLES20.GL_TEXTURE3)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, hTex)
        GLES20.glUniform1i(offsetDepthMapTextureUniform, 3)
    }

    override fun setup() {
        super.setup()
        loadTexture()
    }

    private fun loadTexture() {
        if (hTex == EglUtil.NO_TEXTURE) {
            lutTexture?.let { hTex = EglUtil.loadTexture(it, EglUtil.NO_TEXTURE, false) }
        }
    }

    fun releaseLutBitmap() {
        lutTexture?.let {
            if (!it.isRecycled) {
                it.recycle()
                lutTexture = null
            }
        }
    }

    fun reset() {
        hTex = EglUtil.NO_TEXTURE
        lutTexture?.let { hTex = EglUtil.loadTexture(it, EglUtil.NO_TEXTURE, false) }
    }
}
