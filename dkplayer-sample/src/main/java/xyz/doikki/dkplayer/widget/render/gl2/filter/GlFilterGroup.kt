package xyz.doikki.dkplayer.widget.render.gl2.filter

import android.opengl.GLES20
import android.opengl.GLES20.GL_COLOR_BUFFER_BIT
import android.opengl.GLES20.GL_FRAMEBUFFER
import android.util.Pair
import xyz.doikki.dkplayer.widget.render.gl2.GLFramebufferObject

open class GlFilterGroup(private val filters: Collection<GlFilter>?) : GlFilter() {

    private val list = ArrayList<Pair<GlFilter?, GLFramebufferObject?>>()

    constructor(vararg glFilters: GlFilter) : this(glFilters.toList())

    private var prevTexName = 0

    override fun setup() {
        super.setup()

        if (filters != null) {
            val max = filters.size
            var count = 0

            for (shader in filters) {
                shader.setup()
                val fbo: GLFramebufferObject? = if (count + 1 < max) GLFramebufferObject() else null
                list.add(Pair.create(shader, fbo))
                count++
            }
        }
    }

    override fun release() {
        for (pair in list) {
            pair.first?.release()
            pair.second?.release()
        }
        list.clear()
        super.release()
    }

    override fun setFrameSize(width: Int, height: Int) {
        super.setFrameSize(width, height)

        for (pair in list) {
            pair.first?.setFrameSize(width, height)
            pair.second?.setup(width, height)
        }
    }

    override fun draw(texName: Int, fbo: GLFramebufferObject?) {
        prevTexName = texName
        for (pair in list) {
            val filter = pair.first
            val target = pair.second
            if (target != null) {
                if (filter != null) {
                    target.enable()
                    GLES20.glClear(GL_COLOR_BUFFER_BIT)

                    filter.draw(prevTexName, target)
                }
                prevTexName = target.getTexName()
            } else {
                if (fbo != null) {
                    fbo.enable()
                } else {
                    GLES20.glBindFramebuffer(GL_FRAMEBUFFER, 0)
                }
                filter?.draw(prevTexName, fbo)
            }
        }
    }
}
