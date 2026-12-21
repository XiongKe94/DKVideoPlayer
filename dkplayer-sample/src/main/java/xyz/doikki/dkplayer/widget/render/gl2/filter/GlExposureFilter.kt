package xyz.doikki.dkplayer.widget.render.gl2.filter

import android.opengl.GLES20

/**
 * exposure: The adjusted exposure (-10.0 - 10.0, with 0.0 as the default)
 */
open class GlExposureFilter : GlFilter {

    companion object {
        private const val EXPOSURE_FRAGMENT_SHADER = "" +
            "precision mediump float;" +
            " varying vec2 vTextureCoord;\n" +
            " \n" +
            " uniform lowp sampler2D sTexture;\n" +
            " uniform highp float exposure;\n" +
            " \n" +
            " void main()\n" +
            " {\n" +
            "     highp vec4 textureColor = texture2D(sTexture, vTextureCoord);\n" +
            "     \n" +
            "     gl_FragColor = vec4(textureColor.rgb * pow(2.0, exposure), textureColor.w);\n" +
            " } "
    }

    constructor() : super(DEFAULT_VERTEX_SHADER, EXPOSURE_FRAGMENT_SHADER)

    private var exposure: Float = 1f

    open fun setExposure(exposure: Float) {
        this.exposure = exposure
    }

    public override fun onDraw() {
        GLES20.glUniform1f(getHandle("exposure"), exposure)
    }
}
