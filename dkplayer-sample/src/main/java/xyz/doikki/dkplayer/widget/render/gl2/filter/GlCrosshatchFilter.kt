package xyz.doikki.dkplayer.widget.render.gl2.filter

import android.opengl.GLES20

open class GlCrosshatchFilter : GlFilter {

    companion object {
        private const val CROSSHATCH_FRAGMENT_SHADER = "" +
            "precision mediump float;" +
            " varying vec2 vTextureCoord;\n" +
            " uniform lowp sampler2D sTexture;\n" +
            "uniform highp float crossHatchSpacing;\n" +
            "uniform highp float lineWidth;\n" +
            "const highp vec3 W = vec3(0.2125, 0.7154, 0.0721);\n" +
            "void main()\n" +
            "{\n" +
            "highp float luminance = dot(texture2D(sTexture, vTextureCoord).rgb, W);\n" +
            "lowp vec4 colorToDisplay = vec4(1.0, 1.0, 1.0, 1.0);\n" +
            "if (luminance < 1.00)\n" +
            "{\n" +
            "if (mod(vTextureCoord.x + vTextureCoord.y, crossHatchSpacing) <= lineWidth)\n" +
            "{\n" +
            "colorToDisplay = vec4(0.0, 0.0, 0.0, 1.0);\n" +
            "}\n" +
            "}\n" +
            "if (luminance < 0.75)\n" +
            "{\n" +
            "if (mod(vTextureCoord.x - vTextureCoord.y, crossHatchSpacing) <= lineWidth)\n" +
            "{\n" +
            "colorToDisplay = vec4(0.0, 0.0, 0.0, 1.0);\n" +
            "}\n" +
            "}\n" +
            "if (luminance < 0.50)\n" +
            "{\n" +
            "if (mod(vTextureCoord.x + vTextureCoord.y - (crossHatchSpacing / 2.0), crossHatchSpacing) <= lineWidth)\n" +
            "{\n" +
            "colorToDisplay = vec4(0.0, 0.0, 0.0, 1.0);\n" +
            "}\n" +
            "}\n" +
            "if (luminance < 0.3)\n" +
            "{\n" +
            "if (mod(vTextureCoord.x - vTextureCoord.y - (crossHatchSpacing / 2.0), crossHatchSpacing) <= lineWidth)\n" +
            "{\n" +
            "colorToDisplay = vec4(0.0, 0.0, 0.0, 1.0);\n" +
            "}\n" +
            "}\n" +
            "gl_FragColor = colorToDisplay;\n" +
            "}\n"
    }

    constructor() : super(DEFAULT_VERTEX_SHADER, CROSSHATCH_FRAGMENT_SHADER)

    private var crossHatchSpacing: Float = 0.03f
    private var lineWidth: Float = 0.003f

    public override fun onDraw() {
        GLES20.glUniform1f(getHandle("crossHatchSpacing"), crossHatchSpacing)
        GLES20.glUniform1f(getHandle("lineWidth"), lineWidth)
    }

    open fun setCrossHatchSpacing(crossHatchSpacing: Float) {
        this.crossHatchSpacing = crossHatchSpacing
    }

    open fun setLineWidth(lineWidth: Float) {
        this.lineWidth = lineWidth
    }

    override fun setFrameSize(width: Int, height: Int) {
        super.setFrameSize(width, height)

        val singlePixelSpacing: Float
        if (width != 0) {
            singlePixelSpacing = 1.0f / width.toFloat()
        } else {
            singlePixelSpacing = 1.0f / 2048.0f
        }
        if (crossHatchSpacing < singlePixelSpacing) {
            this.crossHatchSpacing = singlePixelSpacing
        }

    }
}
