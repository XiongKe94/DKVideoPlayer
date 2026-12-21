package xyz.doikki.dkplayer.widget.render.gl2.filter

import android.opengl.GLES20

open class GlThreex3TextureSamplingFilter(fragmentShaderSource: String) :
    GlFilter(THREE_X_THREE_TEXTURE_SAMPLING_VERTEX_SHADER, fragmentShaderSource) {

    companion object {
        private const val THREE_X_THREE_TEXTURE_SAMPLING_VERTEX_SHADER =
            "attribute vec4 aPosition;" +
                    "attribute vec4 aTextureCoord;" +

                    "uniform highp float texelWidth;" +
                    "uniform highp float texelHeight;" +

                    "varying highp vec2 textureCoordinate;" +
                    "varying highp vec2 leftTextureCoordinate;" +
                    "varying highp vec2 rightTextureCoordinate;" +

                    "varying highp vec2 topTextureCoordinate;" +
                    "varying highp vec2 topLeftTextureCoordinate;" +
                    "varying highp vec2 topRightTextureCoordinate;" +

                    "varying highp vec2 bottomTextureCoordinate;" +
                    "varying highp vec2 bottomLeftTextureCoordinate;" +
                    "varying highp vec2 bottomRightTextureCoordinate;" +

                    "void main() {" +
                    "gl_Position = aPosition;" +

                    "vec2 widthStep = vec2(texelWidth, 0.0);" +
                    "vec2 heightStep = vec2(0.0, texelHeight);" +
                    "vec2 widthHeightStep = vec2(texelWidth, texelHeight);" +
                    "vec2 widthNegativeHeightStep = vec2(texelWidth, -texelHeight);" +

                    "textureCoordinate = aTextureCoord.xy;" +
                    "leftTextureCoordinate = textureCoordinate - widthStep;" +
                    "rightTextureCoordinate = textureCoordinate + widthStep;" +

                    "topTextureCoordinate = textureCoordinate - heightStep;" +
                    "topLeftTextureCoordinate = textureCoordinate - widthHeightStep;" +
                    "topRightTextureCoordinate = textureCoordinate + widthNegativeHeightStep;" +

                    "bottomTextureCoordinate = textureCoordinate + heightStep;" +
                    "bottomLeftTextureCoordinate = textureCoordinate - widthNegativeHeightStep;" +
                    "bottomRightTextureCoordinate = textureCoordinate + widthHeightStep;" +
                    "}"
    }

    private var texelWidth: Float = 0f
    private var texelHeight: Float = 0f

    open fun getTexelWidth(): Float {
        return texelWidth
    }

    open fun setTexelWidth(texelWidth: Float) {
        this.texelWidth = texelWidth
    }

    open fun getTexelHeight(): Float {
        return texelHeight
    }

    open fun setTexelHeight(texelHeight: Float) {
        this.texelHeight = texelHeight
    }

    override fun setFrameSize(width: Int, height: Int) {
        texelWidth = 1f / width
        texelHeight = 1f / height
    }

    public override fun onDraw() {
        GLES20.glUniform1f(getHandle("texelWidth"), texelWidth)
        GLES20.glUniform1f(getHandle("texelHeight"), texelHeight)
    }
}
