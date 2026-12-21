package xyz.doikki.dkplayer.widget.render.gl2.filter

import android.opengl.GLES20

/**
 * brightness value ranges from -1.0 to 1.0, with 0.0 as the normal level
 */
open class GlBrightnessFilter : GlFilter {

    companion object {
        private const val BRIGHTNESS_FRAGMENT_SHADER = "" +
            "precision mediump float;" +
            " varying vec2 vTextureCoord;\n" +
            " \n" +
            " uniform lowp sampler2D sTexture;\n" +
            " uniform lowp float brightness;\n" +
            " \n" +
            " void main()\n" +
            " {\n" +
            "     lowp vec4 textureColor = texture2D(sTexture, vTextureCoord);\n" +
            "     \n" +
            "     gl_FragColor = vec4((textureColor.rgb + vec3(brightness)), textureColor.w);\n" +
            " }"
    }

    constructor() : super(DEFAULT_VERTEX_SHADER, BRIGHTNESS_FRAGMENT_SHADER)

    private var brightness: Float = 0f

    open fun setBrightness(brightness: Float) {
        this.brightness = brightness
    }

    public override fun onDraw() {
        GLES20.glUniform1f(getHandle("brightness"), brightness)
    }
}
