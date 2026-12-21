package xyz.doikki.dkplayer.widget.render.gl2.filter

import android.opengl.GLES20

open class GlVibranceFilter : GlFilter {

    companion object {
        private const val VIBRANCE_FRAGMENT_SHADER = "" +
            "precision mediump float;" +
            " varying vec2 vTextureCoord;\n" +
            "\n" +
            " uniform lowp sampler2D sTexture;\n" +
            " uniform lowp float vibrance;\n" +
            "\n" +
            "void main() {\n" +
            "    lowp vec4 color = texture2D(sTexture, vTextureCoord);\n" +
            "    lowp float average = (color.r + color.g + color.b) / 3.0;\n" +
            "    lowp float mx = max(color.r, max(color.g, color.b));\n" +
            "    lowp float amt = (mx - average) * (-vibrance * 3.0);\n" +
            "    color.rgb = mix(color.rgb, vec3(mx), amt);\n" +
            "    gl_FragColor = color;\n" +
            "}"
    }

    constructor() : super(DEFAULT_VERTEX_SHADER, VIBRANCE_FRAGMENT_SHADER)

    private var vibrance: Float = 0f

    open fun setVibrance(vibrance: Float) {
        this.vibrance = vibrance
    }

    public override fun onDraw() {
        GLES20.glUniform1f(getHandle("vibrance"), vibrance)
    }
}
