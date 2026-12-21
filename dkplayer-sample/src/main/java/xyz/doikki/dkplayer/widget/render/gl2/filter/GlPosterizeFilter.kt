package xyz.doikki.dkplayer.widget.render.gl2.filter

import android.opengl.GLES20

open class GlPosterizeFilter : GlFilter {

    companion object {
        private const val POSTERIZE_FRAGMENT_SHADER = "" +
            "precision mediump float;" +
            " varying vec2 vTextureCoord;\n" +
            "\n" +
            "uniform lowp sampler2D sTexture;\n" +
            "uniform highp float colorLevels;\n" +
            "\n" +
            "void main()\n" +
            "{\n" +
            "   highp vec4 textureColor = texture2D(sTexture, vTextureCoord);\n" +
            "   \n" +
            "   gl_FragColor = floor((textureColor * colorLevels) + vec4(0.5)) / colorLevels;\n" +
            "}"
    }

    constructor() : super(DEFAULT_VERTEX_SHADER, POSTERIZE_FRAGMENT_SHADER)

    private var colorLevels: Int = 10

    open fun setColorLevels(colorLevels: Int) {
        if (colorLevels < 0) {
            this.colorLevels = 0
        } else if (colorLevels > 256) {
            this.colorLevels = 256
        } else {
            this.colorLevels = colorLevels
        }
    }

    public override fun onDraw() {
        GLES20.glUniform1f(getHandle("colorLevels"), colorLevels.toFloat())
    }
}
