package xyz.doikki.dkplayer.widget.render.gl2.filter

import android.opengl.GLES20

open class GlBulgeDistortionFilter : GlFilter {

    companion object {
        private const val FRAGMENT_SHADER =
            "precision mediump float;" +

                    "varying highp vec2 vTextureCoord;" +
                    "uniform lowp sampler2D sTexture;" +

                    "uniform highp vec2 center;" +
                    "uniform highp float radius;" +
                    "uniform highp float scale;" +

                    "void main() {" +
                    "highp vec2 textureCoordinateToUse = vTextureCoord;" +
                    "highp float dist = distance(center, vTextureCoord);" +
                    "textureCoordinateToUse -= center;" +
                    "if (dist < radius) {" +
                    "highp float percent = 1.0 - ((radius - dist) / radius) * scale;" +
                    "percent = percent * percent;" +
                    "textureCoordinateToUse = textureCoordinateToUse * percent;" +
                    "}" +
                    "textureCoordinateToUse += center;" +

                    "gl_FragColor = texture2D(sTexture, textureCoordinateToUse);" +
                    "}"
    }

    private var centerX: Float = 0.5f
    private var centerY: Float = 0.5f
    private var radius: Float = 0.25f
    private var scale: Float = 0.5f

    constructor() : super(DEFAULT_VERTEX_SHADER, FRAGMENT_SHADER)

    open fun getCenterX(): Float {
        return centerX
    }

    open fun setCenterX(centerX: Float) {
        this.centerX = centerX
    }

    open fun getCenterY(): Float {
        return centerY
    }

    open fun setCenterY(centerY: Float) {
        this.centerY = centerY
    }

    open fun getRadius(): Float {
        return radius
    }

    open fun setRadius(radius: Float) {
        this.radius = radius
    }

    open fun getScale(): Float {
        return scale
    }

    open fun setScale(scale: Float) {
        this.scale = scale
    }

    //////////////////////////////////////////////////////////////////////////

    public override fun onDraw() {
        GLES20.glUniform2f(getHandle("center"), centerX, centerY)
        GLES20.glUniform1f(getHandle("radius"), radius)
        GLES20.glUniform1f(getHandle("scale"), scale)
    }
}
