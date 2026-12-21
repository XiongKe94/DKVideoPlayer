package xyz.doikki.dkplayer.widget.render.gl2.filter

import android.opengl.GLES20

open class GlLuminanceThresholdFilter : GlFilter {

    companion object {
        private const val LUMINANCE_THRESHOLD_FRAGMENT_SHADER = "" +
            "precision mediump float;" +
            "varying highp vec2 vTextureCoord;\n" +
            "\n" +
            "uniform lowp sampler2D sTexture;\n" +
            "uniform highp float threshold;\n" +
            "\n" +
            "const highp vec3 W = vec3(0.2125, 0.7154, 0.0721);\n" +
            "\n" +
            "void main()\n" +
            "{\n" +
            "    highp vec4 textureColor = texture2D(sTexture, vTextureCoord);\n" +
            "    highp float luminance = dot(textureColor.rgb, W);\n" +
            "    highp float thresholdResult = step(threshold, luminance);\n" +
            "    \n" +
            "    gl_FragColor = vec4(vec3(thresholdResult), textureColor.w);\n" +
            "}"
    }

    constructor() : super(DEFAULT_VERTEX_SHADER, LUMINANCE_THRESHOLD_FRAGMENT_SHADER)

    private var threshold: Float = 0.5f

    open fun setThreshold(threshold: Float) {
        this.threshold = threshold
    }

    public override fun onDraw() {
        GLES20.glUniform1f(getHandle("threshold"), threshold)
    }
}
