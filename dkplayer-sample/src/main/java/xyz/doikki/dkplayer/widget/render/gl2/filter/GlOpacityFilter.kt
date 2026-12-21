package xyz.doikki.dkplayer.widget.render.gl2.filter

import android.opengl.GLES20

/**
 * Adjusts the alpha channel of the incoming image
 * opacity: The value to multiply the incoming alpha channel for each pixel by (0.0 - 1.0, with 1.0 as the default)
 */
open class GlOpacityFilter : GlFilter {

    companion object {
        private const val OPACITY_FRAGMENT_SHADER = "" +
            "precision mediump float;" +
            " varying highp vec2 vTextureCoord;\n" +
            "  \n" +
            " uniform lowp sampler2D sTexture;\n" +
            " uniform lowp float opacity;\n" +
            "  \n" +
            "  void main()\n" +
            "  {\n" +
            "      lowp vec4 textureColor = texture2D(sTexture, vTextureCoord);\n" +
            "      \n" +
            "      gl_FragColor = vec4(textureColor.rgb, textureColor.a * opacity);\n" +
            "  }\n"
    }

    constructor() : super(DEFAULT_VERTEX_SHADER, OPACITY_FRAGMENT_SHADER)

    private var opacity: Float = 1f

    open fun setOpacity(opacity: Float) {
        this.opacity = opacity
    }

    public override fun onDraw() {
        GLES20.glUniform1f(getHandle("opacity"), opacity)
    }
}
