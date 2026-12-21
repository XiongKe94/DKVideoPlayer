package xyz.doikki.dkplayer.widget.render.gl2

import android.opengl.GLES20
import android.opengl.GLES20.GL_COLOR_BUFFER_BIT
import android.opengl.GLES20.GL_DEPTH_BUFFER_BIT
import android.opengl.GLES20.GL_FRAMEBUFFER
import android.opengl.GLSurfaceView
import xyz.doikki.dkplayer.widget.render.gl2.filter.GlFilter
import java.util.LinkedList
import java.util.Queue
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

internal abstract class GLFrameBufferObjectRenderer : GLSurfaceView.Renderer {

    private lateinit var framebufferObject: GLFramebufferObject
    private lateinit var normalShader: GlFilter

    private val runOnDraw: Queue<Runnable> = LinkedList()

    final override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        framebufferObject = GLFramebufferObject()
        normalShader = GlFilter()
        normalShader.setup()
        onSurfaceCreated(config)
    }

    final override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        framebufferObject.setup(width, height)
        normalShader.setFrameSize(width, height)
        onSurfaceChanged(width, height)
    }

    final override fun onDrawFrame(gl: GL10?) {
        synchronized(runOnDraw) {
            while (!runOnDraw.isEmpty()) {
                runOnDraw.poll()?.run()
            }
        }
        framebufferObject.enable()
        GLES20.glViewport(0, 0, framebufferObject.getWidth(), framebufferObject.getHeight())

        onDrawFrame(framebufferObject)

        GLES20.glBindFramebuffer(GL_FRAMEBUFFER, 0)
        GLES20.glViewport(0, 0, framebufferObject.getWidth(), framebufferObject.getHeight())

        GLES20.glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT)
        normalShader.draw(framebufferObject.getTexName(), null)
    }

    abstract fun onSurfaceCreated(config: EGLConfig?)

    abstract fun onSurfaceChanged(width: Int, height: Int)

    abstract fun onDrawFrame(fbo: GLFramebufferObject)
}
