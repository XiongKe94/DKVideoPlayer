package xyz.doikki.dkplayer.widget.render.gl2.filter

import android.opengl.GLES20

open class GlVignetteFilter : GlFilter {

    companion object {
        private const val FRAGMENT_SHADER =
            "precision mediump float;" +

                    "varying vec2 vTextureCoord;" +
                    "uniform lowp sampler2D sTexture;" +

                    "uniform lowp vec2 vignetteCenter;" +
                    "uniform highp float vignetteStart;" +
                    "uniform highp float vignetteEnd;" +

                    "void main() {" +
                    "lowp vec3 rgb = texture2D(sTexture, vTextureCoord).rgb;" +
                    "lowp float d = distance(vTextureCoord, vec2(vignetteCenter.x, vignetteCenter.y));" +
                    "lowp float percent = smoothstep(vignetteStart, vignetteEnd, d);" +
                    "gl_FragColor = vec4(mix(rgb.x, 0.0, percent), mix(rgb.y, 0.0, percent), mix(rgb.z, 0.0, percent), 1.0);" +
                    "}"
    }

    private var vignetteCenterX: Float = 0.5f
    private var vignetteCenterY: Float = 0.5f
    private var vignetteStart: Float = 0.2f
    private var vignetteEnd: Float = 0.85f

    constructor() : super(DEFAULT_VERTEX_SHADER, FRAGMENT_SHADER)

    open fun getVignetteStart(): Float {
        return vignetteStart
    }

    open fun setVignetteStart(vignetteStart: Float) {
        this.vignetteStart = vignetteStart
    }

    open fun getVignetteEnd(): Float {
        return vignetteEnd
    }

    open fun setVignetteEnd(vignetteEnd: Float) {
        this.vignetteEnd = vignetteEnd
    }

    //////////////////////////////////////////////////////////////////////////

    public override fun onDraw() {
        GLES20.glUniform2f(getHandle("vignetteCenter"), vignetteCenterX, vignetteCenterY)
        GLES20.glUniform1f(getHandle("vignetteStart"), vignetteStart)
        GLES20.glUniform1f(getHandle("vignetteEnd"), vignetteEnd)
    }
}
