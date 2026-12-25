package xyz.doikki.videoplayer.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/**
 * 一条从右往左滚动的弹幕。
 *
 * @param strokeColor 文字描边，有 [backgroundColor] 时不描边
 * @param borderColor 外框，一般用来标出自己发的
 * @param backgroundColor 圆角背景
 * @param icon 文字前面的小图，高度和文字一样
 */
@Immutable
class DanmakuItem(
    val text: String,
    val textColor: Color = Color.White,
    val strokeColor: Color = Color.Black,
    val borderColor: Color = Color.Unspecified,
    val backgroundColor: Color = Color.Unspecified,
    val icon: ImageBitmap? = null
)

/**
 * 弹幕的状态持有者，配合 [DanmakuLayer] 显示。不持有 View，可以放进 ViewModel，全屏切换时弹幕不会丢。
 *
 * 弹幕随发随显，没有时间轴；所有方法都必须在主线程调用。
 *
 * @param scrollDurationMs 一条弹幕从右边进来到左边完全出去的时间，越长的弹幕走得越快
 * @param lineSpacing 行间距
 * @param strokeWidth 描边宽度，0 表示不描边
 */
@Stable
class DanmakuState(
    val textSize: TextUnit = 14.sp,
    val scrollDurationMs: Int = 4500,
    val lineSpacing: Dp = 8.dp,
    val strokeWidth: Dp = 1.dp
) {

    private companion object {
        /** 没有 [DanmakuLayer] 在显示时最多攒这么多条，免得无限增长 */
        const val MAX_PENDING = 300
    }

    /** 隐藏期间弹幕照常滚动，只是不画 */
    var isVisible: Boolean by mutableStateOf(true)

    /** 滚动速度倍率，随时可以改，屏幕上的弹幕不会跳 */
    var speed: Float by mutableFloatStateOf(1f)

    /** 整个弹幕层的不透明度，0 到 1 */
    var alpha: Float by mutableFloatStateOf(1f)

    /** 弹幕占播放器高度的比例，从顶部算起，0 到 1 */
    var displayArea: Float by mutableFloatStateOf(1f)

    /** 最多显示几行，和 [displayArea] 一起生效，取小的 */
    var maxLines: Int by mutableIntStateOf(Int.MAX_VALUE)

    /** 所有行都排满时：true 叠到最空的一行上，false 丢弃 */
    var allowOverlap: Boolean by mutableStateOf(true)

    private var timeNanos by mutableLongStateOf(0L)

    /** 暂停时增删弹幕也要重画，靠它触发 */
    private var version by mutableIntStateOf(0)

    private val pending = ArrayDeque<DanmakuItem>()
    private val active = ArrayList<Entry>()

    /** 每一行最后进来的那条 */
    private val rowTails = ArrayList<Entry?>()
    private var rowHeight = 0f

    fun add(item: DanmakuItem) {
        if (pending.size >= MAX_PENDING) pending.removeFirst()
        pending.addLast(item)
        version++
    }

    /** 清掉屏幕上的和还没显示的 */
    fun clear() {
        pending.clear()
        active.clear()
        rowTails.clear()
        version++
    }

    internal fun advance(deltaNanos: Long) {
        timeNanos += (deltaNanos * speed).toLong()
    }

    internal fun draw(scope: DrawScope, measurer: TextMeasurer) {
        version
        val now = timeNanos
        val duration = scrollDurationMs * 1_000_000L
        with(scope) {
            val viewWidth = size.width
            active.removeAll { now - it.startNanos >= duration }
            while (pending.isNotEmpty()) {
                place(scope = this, measurer = measurer, item = pending.removeFirst(), now = now, duration = duration)
            }
            if (!isVisible) return

            val rowPitch = rowHeight + lineSpacing.toPx()
            val stroke = if (strokeWidth > 0.dp) Stroke(width = strokeWidth.toPx(), join = StrokeJoin.Round) else null
            val borderStroke = Stroke(width = 1.dp.toPx())
            val iconGap = 4.dp.toPx()
            for (entry in active) {
                val item = entry.item
                val height = entry.layout.size.height.toFloat()
                translate(left = entry.left(now, duration, viewWidth), top = entry.row * rowPitch) {
                    val boxSize = Size(entry.width, height)
                    if (item.backgroundColor.isSpecified) {
                        drawRoundRect(color = item.backgroundColor, size = boxSize, cornerRadius = CornerRadius(height / 2))
                    }
                    if (item.borderColor.isSpecified) {
                        drawRect(color = item.borderColor, size = boxSize, style = borderStroke)
                    }
                    var textLeft = entry.padding
                    if (item.icon != null) {
                        drawImage(
                            image = item.icon,
                            dstOffset = IntOffset(entry.padding.roundToInt(), 0),
                            dstSize = IntSize(entry.layout.size.height, entry.layout.size.height)
                        )
                        textLeft += height + iconGap
                    }
                    val topLeft = Offset(textLeft, 0f)
                    if (stroke != null && item.strokeColor.isSpecified && !item.backgroundColor.isSpecified) {
                        drawText(
                            textLayoutResult = entry.layout,
                            color = item.strokeColor,
                            topLeft = topLeft,
                            drawStyle = stroke
                        )
                    }
                    drawText(textLayoutResult = entry.layout, color = item.textColor, topLeft = topLeft)
                }
            }
        }
    }

    private fun place(scope: DrawScope, measurer: TextMeasurer, item: DanmakuItem, now: Long, duration: Long) {
        with(scope) {
            val layout = measurer.measure(
                text = item.text,
                style = TextStyle(fontSize = textSize),
                softWrap = false,
                maxLines = 1,
                density = this,
                layoutDirection = layoutDirection
            )
            val height = layout.size.height.toFloat()
            if (height > rowHeight) rowHeight = height
            val padding = if (item.backgroundColor.isSpecified || item.borderColor.isSpecified) 8.dp.toPx() else 0f
            val iconWidth = if (item.icon != null) height + 4.dp.toPx() else 0f
            val width = padding * 2 + iconWidth + layout.size.width

            val spacing = lineSpacing.toPx()
            val areaHeight = size.height * displayArea.coerceIn(0f, 1f)
            val rowCount = ((areaHeight + spacing) / (rowHeight + spacing)).toInt().coerceIn(1, maxLines.coerceAtLeast(1))
            val row = pickRow(
                width = width,
                now = now,
                duration = duration,
                viewWidth = size.width,
                rowCount = rowCount,
                gap = 12.dp.toPx()
            )
            if (row < 0) return
            val entry = Entry(item = item, layout = layout, width = width, padding = padding, startNanos = now, row = row)
            active.add(entry)
            rowTails[row] = entry
        }
    }

    /** 找一行放新弹幕，没有地方且不允许重叠时返回 -1 */
    private fun pickRow(width: Float, now: Long, duration: Long, viewWidth: Float, rowCount: Int, gap: Float): Int {
        while (rowTails.size < rowCount) rowTails.add(null)
        // 新弹幕的头走到左边缘的时刻；前一条那时还没走完的话会被追上
        val headArrival = now + (duration * (viewWidth / (viewWidth + width))).toLong()
        var emptiestRow = -1
        var emptiestRight = Float.MAX_VALUE
        for (row in 0 until rowCount) {
            val tail = rowTails[row]
            if (tail == null || now - tail.startNanos >= duration) return row
            val tailRight = tail.left(now, duration, viewWidth) + tail.width
            if (tailRight + gap <= viewWidth && headArrival >= tail.startNanos + duration) return row
            if (tailRight < emptiestRight) {
                emptiestRight = tailRight
                emptiestRow = row
            }
        }
        return if (allowOverlap) emptiestRow else -1
    }

    private class Entry(
        val item: DanmakuItem,
        val layout: TextLayoutResult,
        val width: Float,
        val padding: Float,
        val startNanos: Long,
        val row: Int
    ) {
        fun left(now: Long, duration: Long, viewWidth: Float): Float =
            viewWidth - (viewWidth + width) * ((now - startNanos).toFloat() / duration)
    }
}

@Composable
fun rememberDanmakuState(): DanmakuState = remember { DanmakuState() }
