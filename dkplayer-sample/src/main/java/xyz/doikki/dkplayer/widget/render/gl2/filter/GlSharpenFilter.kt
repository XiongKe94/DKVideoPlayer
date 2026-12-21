package xyz.doikki.dkplayer.widget.render.gl2.filter

import android.opengl.GLES20

open class GlSharpenFilter : GlFilter {

    companion object {
        private const val VERTEX_SHADER =
            "attribute vec4 aPosition;" +
                    "attribute vec4 aTextureCoord;" +

                    "uniform float imageWidthFactor;" +
                    "uniform float imageHeightFactor;" +
                    "uniform float sharpness;" +

                    "varying highp vec2 textureCoordinate;" +
                    "varying highp vec2 leftTextureCoordinate;" +
                    "varying highp vec2 rightTextureCoordinate;" +
                    "varying highp vec2 topTextureCoordinate;" +
                    "varying highp vec2 bottomTextureCoordinate;" +

                    "varying float centerMultiplier;" +
                    "varying float edgeMultiplier;" +

                    "void main() {" +
                    "gl_Position = aPosition;" +

                    "mediump vec2 widthStep = vec2(imageWidthFactor, 0.0);" +
                    "mediump vec2 heightStep = vec2(0.0, imageHeightFactor);" +

                    "textureCoordinate       = aTextureCoord.xy;" +
                    "leftTextureCoordinate   = textureCoordinate - widthStep;" +
                    "rightTextureCoordinate  = textureCoordinate + widthStep;" +
                    "topTextureCoordinate    = textureCoordinate + heightStep;" +
                    "bottomTextureCoordinate = textureCoordinate - heightStep;" +

                    "centerMultiplier = 1.0 + 4.0 * sharpness;" +
                    "edgeMultiplier = sharpness;" +
                    "}"

        private const val FRAGMENT_SHADER =
            "precision highp float;" +

                    "uniform lowp sampler2D sTexture;" +

                    "varying highp vec2 textureCoordinate;" +
                    "varying highp vec2 leftTextureCoordinate;" +
                    "varying highp vec2 rightTextureCoordinate;" +
                    "varying highp vec2 topTextureCoordinate;" +
                    "varying highp vec2 bottomTextureCoordinate;" +

                    "varying float centerMultiplier;" +
                    "varying float edgeMultiplier;" +

                    "void main() {" +
                    "mediump vec3 textureColor       = texture2D(sTexture, textureCoordinate).rgb;" +
                    "mediump vec3 leftTextureColor   = texture2D(sTexture, leftTextureCoordinate).rgb;" +
                    "mediump vec3 rightTextureColor  = texture2D(sTexture, rightTextureCoordinate).rgb;" +
                    "mediump vec3 topTextureColor    = texture2D(sTexture, topTextureCoordinate).rgb;" +
                    "mediump vec3 bottomTextureColor = texture2D(sTexture, bottomTextureCoordinate).rgb;" +

                    "gl_FragColor = vec4((textureColor * centerMultiplier - (leftTextureColor * edgeMultiplier + rightTextureColor * edgeMultiplier + topTextureColor * edgeMultiplier + bottomTextureColor * edgeMultiplier)), texture2D(sTexture, bottomTextureCoordinate).w);" +
                    "}"
    }

    private var imageWidthFactor: Float = 0.004f
    private var imageHeightFactor: Float = 0.004f
    private var sharpness: Float = 1.0f

    constructor() : super(VERTEX_SHADER, FRAGMENT_SHADER)

    open fun getSharpness(): Float {
        return sharpness
    }

    open fun setSharpness(sharpness: Float) {
        this.sharpness = sharpness
    }

    override fun setFrameSize(width: Int, height: Int) {
        imageWidthFactor = 1f / width
        imageHeightFactor = 1f / height
    }

    public override fun onDraw() {
        GLES20.glUniform1f(getHandle("imageWidthFactor"), imageWidthFactor)
        GLES20.glUniform1f(getHandle("imageHeightFactor"), imageHeightFactor)
        GLES20.glUniform1f(getHandle("sharpness"), sharpness)
    }
}
