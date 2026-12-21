package xyz.doikki.dkplayer.widget.render.gl2.filter

open class GlInvertFilter : GlFilter {

    companion object {
        private const val FRAGMENT_SHADER =
            "precision mediump float;" +
                    "varying vec2 vTextureCoord;" +
                    "uniform lowp sampler2D sTexture;" +
                    "void main() {" +
                    "lowp vec4 color = texture2D(sTexture, vTextureCoord);" +
                    "gl_FragColor = vec4((1.0 - color.rgb), color.w);" +
                    "}"
    }

    constructor() : super(DEFAULT_VERTEX_SHADER, FRAGMENT_SHADER)
}
