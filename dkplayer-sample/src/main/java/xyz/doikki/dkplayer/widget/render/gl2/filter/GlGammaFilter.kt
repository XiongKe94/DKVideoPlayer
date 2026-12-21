package xyz.doikki.dkplayer.widget.render.gl2.filter

import android.opengl.GLES20

open class GlGammaFilter : GlFilter {

    companion object {
        private const val GAMMA_FRAGMENT_SHADER = "" +
            "precision mediump float;" +
            " varying vec2 vTextureCoord;\n" +
            " \n" +
            " uniform lowp sampler2D sTexture;\n" +
            " uniform lowp float gamma;\n" +
            " \n" +
            " void main()\n" +
            " {\n" +
            "     lowp vec4 textureColor = texture2D(sTexture, vTextureCoord);\n" +
            "     \n" +
            "     gl_FragColor = vec4(pow(textureColor.rgb, vec3(gamma)), textureColor.w);\n" +
            " }"
    }

    constructor() : super(DEFAULT_VERTEX_SHADER, GAMMA_FRAGMENT_SHADER)

    private var gamma: Float = 1.2f

    open fun setGamma(gamma: Float) {
        this.gamma = gamma
    }

    public override fun onDraw() {
        GLES20.glUniform1f(getHandle("gamma"), gamma)
    }
}
