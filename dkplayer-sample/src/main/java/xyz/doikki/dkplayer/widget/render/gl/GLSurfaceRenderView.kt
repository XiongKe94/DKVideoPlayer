/*
 * Copyright (C) 2020 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package xyz.doikki.dkplayer.widget.render.gl

import android.content.Context
import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.os.Handler
import android.os.Looper
import android.view.Surface
import android.view.View
import com.google.android.exoplayer2.util.GlUtil
import xyz.doikki.videoplayer.player.AbstractPlayer
import xyz.doikki.videoplayer.render.IRenderView
import xyz.doikki.videoplayer.render.MeasureHelper
import java.util.concurrent.atomic.AtomicBoolean
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLContext
import javax.microedition.khronos.egl.EGLDisplay
import javax.microedition.khronos.egl.EGLSurface
import javax.microedition.khronos.opengles.GL10

/**
 * [GLSurfaceView] that creates a GL context (optionally for protected content) and passes
 * video frames to a [VideoProcessor] for drawing to the view.
 *
 * This view must be created programmatically, as it is necessary to specify whether a context
 * supporting protected content should be created at construction time.
 * 参考：https://github.com/google/ExoPlayer/tree/release-v2/demos/gl
 * 请尽量理解此demo的含义，关键代码在 [VideoRenderer] 的 onDrawFrame 方法，有问题问Google，不要来找我
 * OpenGL相关资料：
 * https://developer.android.com/guide/topics/graphics/opengl?hl=zh-cn
 * https://github.com/google/grafika
 */
class GLSurfaceRenderView(context: Context) : GLSurfaceView(context), IRenderView {

    private val mMeasureHelper = MeasureHelper()

    private var player: AbstractPlayer? = null

    private val mainHandler = Handler(Looper.getMainLooper())

    private var surfaceTexture: SurfaceTexture? = null
    private var surface: Surface? = null

    override fun attachToPlayer(player: AbstractPlayer) {
        this.player = player
        setVideoRenderer(BitmapOverlayVideoProcessor(context), false)
    }

    override fun setVideoSize(videoWidth: Int, videoHeight: Int) {
        if (videoWidth > 0 && videoHeight > 0) {
            mMeasureHelper.setVideoSize(videoWidth, videoHeight)
            requestLayout()
        }
    }

    override fun setVideoRotation(degree: Int) {
        mMeasureHelper.setVideoRotation(degree)
        rotation = degree.toFloat()
    }

    override fun setScaleType(scaleType: Int) {
        mMeasureHelper.setScreenScale(scaleType)
        requestLayout()
    }

    override fun getView(): View = this

    override fun doScreenShot(): Bitmap? = null

    override fun release() {
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val measuredSize = mMeasureHelper.doMeasure(widthMeasureSpec, heightMeasureSpec)
        setMeasuredDimension(measuredSize[0], measuredSize[1])
    }

    /**
     * Processes video frames, provided via a GL texture.
     */
    interface VideoProcessor {
        /**
         * Performs any required GL initialization.
         */
        fun initialize()

        /**
         * Sets the size of the output surface in pixels.
         */
        fun setSurfaceSize(width: Int, height: Int)

        /**
         * Draws using GL operations.
         *
         * @param frameTexture    The ID of a GL texture containing a video frame.
         * @param transformMatrix The 4 * 4 transform matrix to be applied to the texture.
         */
        fun draw(frameTexture: Int, transformMatrix: FloatArray)

        /**
         * Releases any resources associated with this [VideoProcessor].
         */
        fun release()
    }

    /**
     * @param processor            Processor that draws to the view.
     * @param requireSecureContext Whether a GL context supporting protected content should be
     *                             created, if supported by the device.
     */
    fun setVideoRenderer(processor: VideoProcessor, requireSecureContext: Boolean) {
        setEGLContextClientVersion(2)
        setEGLConfigChooser(
            /* redSize= */ 8,
            /* greenSize= */ 8,
            /* blueSize= */ 8,
            /* alphaSize= */ 8,
            /* depthSize= */ 0,
            /* stencilSize= */ 0
        )
        setEGLContextFactory(object : EGLContextFactory {
            override fun createContext(egl: EGL10, display: EGLDisplay, eglConfig: EGLConfig): EGLContext {
                val glAttributes = if (requireSecureContext) {
                    intArrayOf(
                        EGL14.EGL_CONTEXT_CLIENT_VERSION,
                        2,
                        EGL_PROTECTED_CONTENT_EXT,
                        EGL14.EGL_TRUE,
                        EGL14.EGL_NONE
                    )
                } else {
                    intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
                }
                return egl.eglCreateContext(
                    display, eglConfig, /* share_context= */ EGL10.EGL_NO_CONTEXT, glAttributes
                )
            }

            override fun destroyContext(egl: EGL10, display: EGLDisplay, context: EGLContext) {
                egl.eglDestroyContext(display, context)
            }
        })
        setEGLWindowSurfaceFactory(object : EGLWindowSurfaceFactory {
            override fun createWindowSurface(
                egl: EGL10, display: EGLDisplay, config: EGLConfig, nativeWindow: Any?
            ): EGLSurface {
                val attribsList = if (requireSecureContext) {
                    intArrayOf(EGL_PROTECTED_CONTENT_EXT, EGL14.EGL_TRUE, EGL10.EGL_NONE)
                } else {
                    intArrayOf(EGL10.EGL_NONE)
                }
                return egl.eglCreateWindowSurface(display, config, nativeWindow, attribsList)
            }

            override fun destroySurface(egl: EGL10, display: EGLDisplay, surface: EGLSurface) {
                egl.eglDestroySurface(display, surface)
            }
        })
        setRenderer(VideoRenderer(processor))
        renderMode = RENDERMODE_WHEN_DIRTY
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        // Post to make sure we occur in order with any onSurfaceTextureAvailable calls.
        mainHandler.post {
            if (surface != null) {
                player?.setSurface(null)
                releaseSurface(surfaceTexture, surface)
                surfaceTexture = null
                surface = null
            }
        }
    }

    private fun onSurfaceTextureAvailable(surfaceTexture: SurfaceTexture) {
        mainHandler.post {
            val oldSurfaceTexture = this.surfaceTexture
            val oldSurface = this.surface
            this.surfaceTexture = surfaceTexture
            val newSurface = Surface(surfaceTexture)
            this.surface = newSurface
            releaseSurface(oldSurfaceTexture, oldSurface)
            player?.setSurface(newSurface)
        }
    }

    private inner class VideoRenderer(private val videoProcessor: VideoProcessor?) : Renderer {

        private val frameAvailable = AtomicBoolean()
        private val transformMatrix = FloatArray(16)

        private var texture = 0
        private var surfaceTexture: SurfaceTexture? = null

        private var initialized = false
        private var width = -1
        private var height = -1

        @Synchronized
        override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
            texture = try {
                GlUtil.createExternalTexture()
            } catch (e: GlUtil.GlException) {
                throw RuntimeException("Failed to create external texture", e)
            }
            val st = SurfaceTexture(texture)
            st.setOnFrameAvailableListener {
                frameAvailable.set(true)
                requestRender()
            }
            surfaceTexture = st
            onSurfaceTextureAvailable(st)
        }

        override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
            GLES20.glViewport(0, 0, width, height)
            initialized = false
            this.width = width
            this.height = height
        }

        override fun onDrawFrame(gl: GL10?) {
            val processor = videoProcessor ?: return

            if (!initialized) {
                processor.initialize()
                initialized = true
            }

            if (width != -1 && height != -1) {
                processor.setSurfaceSize(width, height)
                width = -1
                height = -1
            }

            val st = surfaceTexture
            if (frameAvailable.compareAndSet(true, false) && st != null) {
                st.updateTexImage()
                st.getTransformMatrix(transformMatrix)
            }

            processor.draw(texture, transformMatrix)
        }
    }

    companion object {
        private const val EGL_PROTECTED_CONTENT_EXT = 0x32C0

        private fun releaseSurface(oldSurfaceTexture: SurfaceTexture?, oldSurface: Surface?) {
            oldSurfaceTexture?.release()
            oldSurface?.release()
        }
    }
}
