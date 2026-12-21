package xyz.doikki.dkplayer.widget.render.gl2.filter

import android.opengl.GLES20

/**
 * Changes the contrast of the image.
 * contrast value ranges from 0.0 to 4.0, with 1.0 as the normal level
 */
open class GlContrastFilter : GlFilter {

    companion object {
        private const val CONTRAST_FRAGMENT_SHADER = "" +
            "precision mediump float;" +
            " varying vec2 vTextureCoord;\n" +
            " \n" +
            " uniform lowp sampler2D sTexture;\n" +
            " uniform lowp float contrast;\n" +
            " \n" +
            " void main()\n" +
            " {\n" +
            "     lowp vec4 textureColor = texture2D(sTexture, vTextureCoord);\n" +
            "     \n" +
            "     gl_FragColor = vec4(((textureColor.rgb - vec3(0.5)) * contrast + vec3(0.5)), textureColor.w);\n" +
            " }"
    }

    constructor() : super(DEFAULT_VERTEX_SHADER, CONTRAST_FRAGMENT_SHADER)

    private var contrast: Float = 1.2f

    open fun setContrast(contrast: Float) {
        this.contrast = contrast
    }

    public override fun onDraw() {
        GLES20.glUniform1f(getHandle("contrast"), contrast)
    }
}
