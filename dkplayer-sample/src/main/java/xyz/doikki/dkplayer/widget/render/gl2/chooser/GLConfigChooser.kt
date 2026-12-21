package xyz.doikki.dkplayer.widget.render.gl2.chooser

import android.opengl.GLSurfaceView
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGL10.EGL_ALPHA_SIZE
import javax.microedition.khronos.egl.EGL10.EGL_BLUE_SIZE
import javax.microedition.khronos.egl.EGL10.EGL_DEPTH_SIZE
import javax.microedition.khronos.egl.EGL10.EGL_GREEN_SIZE
import javax.microedition.khronos.egl.EGL10.EGL_NONE
import javax.microedition.khronos.egl.EGL10.EGL_RED_SIZE
import javax.microedition.khronos.egl.EGL10.EGL_RENDERABLE_TYPE
import javax.microedition.khronos.egl.EGL10.EGL_STENCIL_SIZE
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLDisplay

open class GLConfigChooser(
    private val redSize: Int,
    private val greenSize: Int,
    private val blueSize: Int,
    private val alphaSize: Int,
    private val depthSize: Int,
    private val stencilSize: Int,
    version: Int
) : GLSurfaceView.EGLConfigChooser {

    companion object {
        private const val EGL_CONTEXT_CLIENT_VERSION = 2
        private const val EGL_OPENGL_ES2_BIT = 4
    }

    private val configSpec: IntArray = filterConfigSpec(
        intArrayOf(
            EGL_RED_SIZE, redSize,
            EGL_GREEN_SIZE, greenSize,
            EGL_BLUE_SIZE, blueSize,
            EGL_ALPHA_SIZE, alphaSize,
            EGL_DEPTH_SIZE, depthSize,
            EGL_STENCIL_SIZE, stencilSize,
            EGL_NONE
        ), version
    )

    // minSdk 23，始终使用 RGB888
    constructor() : this(8, 8, 8, 0, 0, 0, EGL_CONTEXT_CLIENT_VERSION)

    private fun filterConfigSpec(configSpec: IntArray, version: Int): IntArray {
        if (version != 2) {
            return configSpec
        }

        val len = configSpec.size
        val newConfigSpec = IntArray(len + 2)
        System.arraycopy(configSpec, 0, newConfigSpec, 0, len - 1)
        newConfigSpec[len - 1] = EGL_RENDERABLE_TYPE
        newConfigSpec[len] = EGL_OPENGL_ES2_BIT
        newConfigSpec[len + 1] = EGL_NONE
        return newConfigSpec
    }

    //////////////////////////////////////////////////////////////////////////

    override fun chooseConfig(egl: EGL10, display: EGLDisplay): EGLConfig {
        val numConfig = IntArray(1)
        if (!egl.eglChooseConfig(display, configSpec, null, 0, numConfig)) {
            throw IllegalArgumentException("eglChooseConfig failed")
        }
        val configSize = numConfig[0]
        if (configSize <= 0) {
            throw IllegalArgumentException("No configs match configSpec")
        }

        val configs = arrayOfNulls<EGLConfig>(configSize)
        if (!egl.eglChooseConfig(display, configSpec, configs, configSize, numConfig)) {
            throw IllegalArgumentException("eglChooseConfig#2 failed")
        }
        return chooseConfig(egl, display, configs)
            ?: throw IllegalArgumentException("No config chosen")
    }

    private fun chooseConfig(egl: EGL10, display: EGLDisplay, configs: Array<EGLConfig?>): EGLConfig? {
        for (config in configs) {
            if (config == null) continue
            val d = findConfigAttrib(egl, display, config, EGL_DEPTH_SIZE, 0)
            val s = findConfigAttrib(egl, display, config, EGL_STENCIL_SIZE, 0)
            if (d >= depthSize && s >= stencilSize) {
                val r = findConfigAttrib(egl, display, config, EGL_RED_SIZE, 0)
                val g = findConfigAttrib(egl, display, config, EGL_GREEN_SIZE, 0)
                val b = findConfigAttrib(egl, display, config, EGL_BLUE_SIZE, 0)
                val a = findConfigAttrib(egl, display, config, EGL_ALPHA_SIZE, 0)
                if (r == redSize && g == greenSize && b == blueSize && a == alphaSize) {
                    return config
                }
            }
        }
        return null
    }

    private fun findConfigAttrib(egl: EGL10, display: EGLDisplay, config: EGLConfig, attribute: Int, defaultValue: Int): Int {
        val value = IntArray(1)
        if (egl.eglGetConfigAttrib(display, config, attribute, value)) {
            return value[0]
        }
        return defaultValue
    }
}
