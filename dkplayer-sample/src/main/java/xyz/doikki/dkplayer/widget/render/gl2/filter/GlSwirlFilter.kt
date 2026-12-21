package xyz.doikki.dkplayer.widget.render.gl2.filter

import android.graphics.PointF
import android.opengl.GLES20

open class GlSwirlFilter : GlFilter {

    companion object {
        private const val SWIRL_FRAGMENT_SHADER = "" +
            "precision mediump float;" +
            " varying vec2 vTextureCoord;\n" +
            "\n" +
            " uniform lowp sampler2D sTexture;\n" +
            "\n" +
            "uniform highp vec2 center;\n" +
            "uniform highp float radius;\n" +
            "uniform highp float angle;\n" +
            "\n" +
            "void main()\n" +
            "{\n" +
            "highp vec2 textureCoordinateToUse = vTextureCoord;\n" +
            "highp float dist = distance(center, vTextureCoord);\n" +
            "if (dist < radius)\n" +
            "{\n" +
            "textureCoordinateToUse -= center;\n" +
            "highp float percent = (radius - dist) / radius;\n" +
            "highp float theta = percent * percent * angle * 8.0;\n" +
            "highp float s = sin(theta);\n" +
            "highp float c = cos(theta);\n" +
            "textureCoordinateToUse = vec2(dot(textureCoordinateToUse, vec2(c, -s)), dot(textureCoordinateToUse, vec2(s, c)));\n" +
            "textureCoordinateToUse += center;\n" +
            "}\n" +
            "\n" +
            "gl_FragColor = texture2D(sTexture, textureCoordinateToUse );\n" +
            "\n" +
            "}\n"
    }

    constructor() : super(DEFAULT_VERTEX_SHADER, SWIRL_FRAGMENT_SHADER)

    private var angle: Float = 1.0f
    private var radius: Float = 0.5f
    private var center: PointF = PointF(0.5f, 0.5f)

    open fun setAngle(angle: Float) {
        this.angle = angle
    }

    open fun setRadius(radius: Float) {
        this.radius = radius
    }

    open fun setCenter(center: PointF) {
        this.center = center
    }

    public override fun onDraw() {
        GLES20.glUniform2f(getHandle("center"), center.x, center.y)
        GLES20.glUniform1f(getHandle("radius"), radius)
        GLES20.glUniform1f(getHandle("angle"), angle)
    }
}
