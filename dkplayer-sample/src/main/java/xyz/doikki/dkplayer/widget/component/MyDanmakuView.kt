package xyz.doikki.dkplayer.widget.component

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.TextPaint
import android.util.AttributeSet
import android.view.View
import android.view.animation.Animation
import androidx.core.content.ContextCompat
import master.flame.danmaku.controller.DrawHandler
import master.flame.danmaku.danmaku.model.BaseDanmaku
import master.flame.danmaku.danmaku.model.DanmakuTimer
import master.flame.danmaku.danmaku.model.IDanmakus
import master.flame.danmaku.danmaku.model.IDisplayer
import master.flame.danmaku.danmaku.model.android.DanmakuContext
import master.flame.danmaku.danmaku.model.android.Danmakus
import master.flame.danmaku.danmaku.model.android.SpannedCacheStuffer
import master.flame.danmaku.danmaku.parser.BaseDanmakuParser
import master.flame.danmaku.ui.widget.DanmakuView
import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.widget.CenteredImageSpan
import xyz.doikki.videoplayer.BuildConfig
import xyz.doikki.videoplayer.controller.ControlWrapper
import xyz.doikki.videoplayer.controller.IControlComponent
import xyz.doikki.videoplayer.player.VideoView
import xyz.doikki.videoplayer.util.PlayerUtils

open class MyDanmakuView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : DanmakuView(context, attrs, defStyleAttr), IControlComponent {

    private val mContext: DanmakuContext
    private val mParser: BaseDanmakuParser

    init {
        // 设置最大显示行数
//        HashMap<Integer, Integer> maxLinesPair = new HashMap<>();
//        maxLinesPair.put(BaseDanmaku.TYPE_SCROLL_RL, 5); // 滚动弹幕最大显示5行
        // 设置是否禁止重叠
//        HashMap<Integer, Boolean> overlappingEnablePair = new HashMap<>();
//        overlappingEnablePair.put(BaseDanmaku.TYPE_SCROLL_RL, true);
//        overlappingEnablePair.put(BaseDanmaku.TYPE_FIX_TOP, true);

        mContext = DanmakuContext.create()
        mContext.setDanmakuStyle(IDisplayer.DANMAKU_STYLE_STROKEN, 3f)
            .setDuplicateMergingEnabled(false)
            .setScrollSpeedFactor(1.2f)
            .setScaleTextSize(1.2f)
//                .setCacheStuffer(new SpannedCacheStuffer(), null) // 图文混排使用SpannedCacheStuffer
//                .setCacheStuffer(new BackgroundCacheStuffer(), null)  // 绘制背景使用BackgroundCacheStuffer
            .setMaximumLines(null)
            .preventOverlapping(null).setDanmakuMargin(40)
        mParser = object : BaseDanmakuParser() {
            override fun parse(): IDanmakus {
                return Danmakus()
            }
        }
        setCallback(object : DrawHandler.Callback {
            override fun prepared() {
                start()
            }

            override fun updateTimer(timer: DanmakuTimer?) {

            }

            override fun danmakuShown(danmaku: BaseDanmaku?) {

            }

            override fun drawingFinished() {

            }
        })
        showFPS(BuildConfig.DEBUG)
        enableDanmakuDrawingCache(true)
    }

    override fun attach(controlWrapper: ControlWrapper) {
    }

    override fun getView(): View? {
        return this
    }

    override fun onVisibilityChanged(isVisible: Boolean, anim: Animation?) {

    }

    override fun onPlayStateChanged(playState: Int) {
        when (playState) {
            VideoView.STATE_IDLE -> release()
            VideoView.STATE_PREPARING -> {
                if (isPrepared) {
                    restart()
                }
                prepare(mParser, mContext)
            }
            VideoView.STATE_PLAYING -> if (isPrepared && isPaused) {
                resume()
            }
            VideoView.STATE_PAUSED -> if (isPrepared) {
                pause()
            }
            VideoView.STATE_PLAYBACK_COMPLETED -> {
                clear()
                clearDanmakusOnScreen()
            }
        }
    }

    override fun onPlayerStateChanged(playerState: Int) {

    }

    override fun setProgress(duration: Int, position: Int) {

    }

    override fun onLockStateChanged(isLocked: Boolean) {

    }

    /**
     * 发送文字弹幕
     *
     * @param text   弹幕文字
     * @param isSelf 是不是自己发的
     */
    fun addDanmaku(text: String?, isSelf: Boolean) {
        mContext.setCacheStuffer(SpannedCacheStuffer(), null)
        val danmaku: BaseDanmaku = mContext.mDanmakuFactory.createDanmaku(BaseDanmaku.TYPE_SCROLL_RL)
            ?: return

        danmaku.text = text
        danmaku.priority = 0  // 可能会被各种过滤器过滤并隐藏显示
        danmaku.isLive = false
        danmaku.setTime(getCurrentTime() + 1200)
        danmaku.textSize = PlayerUtils.sp2px(context, 12f).toFloat()
        danmaku.textColor = Color.WHITE
        danmaku.textShadowColor = Color.GRAY
        // danmaku.underlineColor = Color.GREEN;
        danmaku.borderColor = if (isSelf) Color.GREEN else Color.TRANSPARENT
        addDanmaku(danmaku)
    }

    /**
     * 发送自定义弹幕
     */
    fun addDanmakuWithDrawable() {
        mContext.setCacheStuffer(BackgroundCacheStuffer(), null)
        val danmaku: BaseDanmaku = mContext.mDanmakuFactory.createDanmaku(BaseDanmaku.TYPE_SCROLL_RL)
            ?: return
        // for(int i=0;i<100;i++){
        // }
        val drawable = ContextCompat.getDrawable(context, R.mipmap.ic_launcher_round) ?: return
        val size = PlayerUtils.dp2px(context, 20f)
        drawable.setBounds(0, 0, size, size)

//        danmaku.text = "这是一条弹幕";
        danmaku.text = createSpannable(drawable)
//        danmaku.padding = 5;
        danmaku.priority = 0  // 可能会被各种过滤器过滤并隐藏显示
        danmaku.isLive = false
        danmaku.setTime(getCurrentTime() + 1200)
        danmaku.textSize = PlayerUtils.sp2px(context, 12f).toFloat()
        danmaku.textColor = Color.RED
        danmaku.textShadowColor = Color.WHITE
        // danmaku.underlineColor = Color.GREEN;
//        danmaku.borderColor = Color.GREEN;
        addDanmaku(danmaku)

    }

    private fun createSpannable(drawable: Drawable): SpannableStringBuilder {
        val text = "bitmap"
        val spannableStringBuilder = SpannableStringBuilder(text)
        val span = CenteredImageSpan(drawable)//ImageSpan.ALIGN_BOTTOM);
        spannableStringBuilder.setSpan(span, 0, text.length, Spannable.SPAN_INCLUSIVE_EXCLUSIVE)
        spannableStringBuilder.append(" 这是一条自定义弹幕~")
        return spannableStringBuilder
    }

    /**
     * 绘制背景(自定义弹幕样式)
     */
    private inner class BackgroundCacheStuffer : SpannedCacheStuffer() {


        // 通过扩展SimpleTextCacheStuffer或SpannedCacheStuffer个性化你的弹幕样式
        val paint = Paint()

        override fun measure(danmaku: BaseDanmaku, paint: TextPaint, fromWorkerThread: Boolean) {
//            danmaku.padding = 5;  // 在背景绘制模式下增加padding
            super.measure(danmaku, paint, fromWorkerThread)
        }

        override fun drawBackground(danmaku: BaseDanmaku, canvas: Canvas, left: Float, top: Float) {
            paint.isAntiAlias = true
            paint.color = Color.parseColor("#65777777")//黑色 普通
            val radius = PlayerUtils.dp2px(context, 10f)
            canvas.drawRoundRect(
                RectF(left, top, left + danmaku.paintWidth, top + danmaku.paintHeight),
                radius.toFloat(), radius.toFloat(), paint
            )
        }

        override fun drawStroke(
            danmaku: BaseDanmaku,
            lineText: String?,
            canvas: Canvas,
            left: Float,
            top: Float,
            paint: Paint
        ) {
            // 禁用描边绘制
        }
    }
}
