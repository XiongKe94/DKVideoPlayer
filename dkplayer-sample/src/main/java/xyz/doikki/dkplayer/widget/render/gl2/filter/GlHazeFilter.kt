package xyz.doikki.dkplayer.widget.render.gl2.filter

import android.opengl.GLES20

open class GlHazeFilter : GlFilter {

    companion object {
        private const val FRAGMENT_SHADER =
            "precision mediump float;" +
                    "varying highp vec2 vTextureCoord;" +
                    "uniform lowp sampler2D sTexture;" +
                    "uniform lowp float distance;" +
                    "uniform highp float slope;" +

                    "void main() {" +
                    "highp vec4 color = vec4(1.0);" +

                    "highp float  d = vTextureCoord.y * slope  +  distance;" +

                    "highp vec4 c = texture2D(sTexture, vTextureCoord);" +
                    "c = (c - d * color) / (1.0 -d);" +
                    "gl_FragColor = c;" +    // consider using premultiply(c)
                    "}"
    }

    private var distance: Float = 0.2f
    private var slope: Float = 0.0f

    constructor() : super(DEFAULT_VERTEX_SHADER, FRAGMENT_SHADER)

    open fun getDistance(): Float {
        return distance
    }

    open fun setDistance(distance: Float) {
        this.distance = distance
    }

    open fun getSlope(): Float {
        return slope
    }

    open fun setSlope(slope: Float) {
        this.slope = slope
    }

    public override fun onDraw() {
        GLES20.glUniform1f(getHandle("distance"), distance)
        GLES20.glUniform1f(getHandle("slope"), slope)
    }
}
