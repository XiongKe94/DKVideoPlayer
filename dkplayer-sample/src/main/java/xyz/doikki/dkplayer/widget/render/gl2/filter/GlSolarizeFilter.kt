package xyz.doikki.dkplayer.widget.render.gl2.filter

import android.opengl.GLES20

open class GlSolarizeFilter : GlFilter {

    companion object {
        private const val SOLATIZE_FRAGMENT_SHADER = "" +
            "precision mediump float;" +
            " varying vec2 vTextureCoord;\n" +
            "\n" +
            " uniform lowp sampler2D sTexture;\n" +
            " uniform highp float threshold;\n" +
            "\n" +
            " const highp vec3 W = vec3(0.2125, 0.7154, 0.0721);\n" +
            "\n" +
            "void main()\n" +
            "{\n" +
            "    highp vec4 textureColor = texture2D(sTexture, vTextureCoord);\n" +
            "    highp float luminance = dot(textureColor.rgb, W);\n" +
            "    highp float thresholdResult = step(luminance, threshold);\n" +
            "    highp vec3 finalColor = abs(thresholdResult - textureColor.rgb);\n" +
            "    \n" +
            "    gl_FragColor = vec4(finalColor, textureColor.w);\n" +
            "}"
    }

    constructor() : super(DEFAULT_VERTEX_SHADER, SOLATIZE_FRAGMENT_SHADER)

    private var threshold: Float = 0.5f

    open fun setThreshold(threshold: Float) {
        this.threshold = threshold
    }

    public override fun onDraw() {
        GLES20.glUniform1f(getHandle("threshold"), threshold)
    }
}
