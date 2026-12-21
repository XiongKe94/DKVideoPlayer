package xyz.doikki.dkplayer.widget.render.gl2.filter

import android.opengl.GLES20

open class GlPixelationFilter : GlFilter {

    companion object {
        private const val PIXELATION_FRAGMENT_SHADER = "" +
            "precision highp float;\n" +

            "varying highp vec2 vTextureCoord;\n" +

            "uniform float imageWidthFactor;\n" +
            "uniform float imageHeightFactor;\n" +
            "uniform lowp sampler2D sTexture;\n" +
            "uniform float pixel;\n" +

            "void main()\n" +
            "{\n" +
            "  vec2 uv  = vTextureCoord.xy;\n" +
            "  float dx = pixel * imageWidthFactor;\n" +
            "  float dy = pixel * imageHeightFactor;\n" +
            "  vec2 coord = vec2(dx * floor(uv.x / dx), dy * floor(uv.y / dy));\n" +
            "  vec3 tc = texture2D(sTexture, coord).xyz;\n" +
            "  gl_FragColor = vec4(tc, 1.0);\n" +
            "}"
    }

    constructor() : super(DEFAULT_VERTEX_SHADER, PIXELATION_FRAGMENT_SHADER)

    private var pixel: Float = 1f
    private var imageWidthFactor: Float = 1f / 720
    private var imageHeightFactor: Float = 1f / 720

    override fun setFrameSize(width: Int, height: Int) {
        super.setFrameSize(width, height)
        imageWidthFactor = 1f / width
        imageHeightFactor = 1f / height
    }

    public override fun onDraw() {
        GLES20.glUniform1f(getHandle("pixel"), pixel)
        GLES20.glUniform1f(getHandle("imageWidthFactor"), imageWidthFactor)
        GLES20.glUniform1f(getHandle("imageHeightFactor"), imageHeightFactor)
    }
}
