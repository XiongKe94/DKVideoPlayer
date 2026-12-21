package xyz.doikki.dkplayer.widget.render.gl2.filter

import android.graphics.Bitmap
import android.graphics.Canvas

open class GlWatermarkFilter @JvmOverloads constructor(
    private val bitmap: Bitmap?,
    private val position: Position = Position.LEFT_TOP
) : GlOverlayFilter() {

    override fun drawCanvas(canvas: Canvas) {
        val bmp = bitmap ?: return
        if (bmp.isRecycled) return
        when (position) {
            Position.LEFT_TOP -> canvas.drawBitmap(bmp, 0f, 0f, null)
            Position.LEFT_BOTTOM -> canvas.drawBitmap(bmp, 0f, (canvas.height - bmp.height).toFloat(), null)
            Position.RIGHT_TOP -> canvas.drawBitmap(bmp, (canvas.width - bmp.width).toFloat(), 0f, null)
            Position.RIGHT_BOTTOM -> canvas.drawBitmap(bmp, (canvas.width - bmp.width).toFloat(), (canvas.height - bmp.height).toFloat(), null)
        }
    }

    enum class Position {
        LEFT_TOP,
        LEFT_BOTTOM,
        RIGHT_TOP,
        RIGHT_BOTTOM
    }
}
