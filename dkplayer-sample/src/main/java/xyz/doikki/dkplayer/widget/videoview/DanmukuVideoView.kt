package xyz.doikki.dkplayer.widget.videoview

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
import android.util.Log
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.core.content.ContextCompat
import master.flame.danmaku.controller.DrawHandler
import master.flame.danmaku.controller.IDanmakuView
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
import xyz.doikki.videoplayer.player.VideoView
import xyz.doikki.videoplayer.util.PlayerUtils

/**
 * 包含弹幕的播放器
 * @deprecated 推荐 [xyz.doikki.dkplayer.widget.component.MyDanmakuView]
 */
@Deprecated("推荐 xyz.doikki.dkplayer.widget.component.MyDanmakuView")
open class DanmukuVideoView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : VideoView(context, attrs, defStyleAttr) {

    private var mDanmakuView: DanmakuView? = null
    private var mContext: DanmakuContext? = null
    private var mParser: BaseDanmakuParser? = null

    override fun initPlayer() {
        super.initPlayer()
        if (mDanmakuView == null) {
            initDanMuView()
        }
        mPlayerContainer?.removeView(mDanmakuView)
        val layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        layoutParams.topMargin = PlayerUtils.getStatusBarHeight(context).toInt()
        mPlayerContainer?.addView(mDanmakuView, layoutParams)
        //将控制器提到最顶层，如果有的话
        mVideoController?.bringToFront()
    }

    override fun startPrepare(reset: Boolean) {
        super.startPrepare(reset)
        val danmakuView = mDanmakuView
        if (danmakuView != null) {
            if (reset) danmakuView.restart()
            danmakuView.prepare(mParser, mContext)
        }
    }

    override fun startInPlaybackState() {
        super.startInPlaybackState()
        val danmakuView = mDanmakuView
        if (danmakuView != null && danmakuView.isPrepared && danmakuView.isPaused) {
            danmakuView.resume()
        }
    }

    override fun pause() {
        super.pause()
        if (isInPlaybackState()) {
            val danmakuView = mDanmakuView
            if (danmakuView != null && danmakuView.isPrepared) {
                danmakuView.pause()
            }
        }
    }

    override fun resume() {
        super.resume()
        val danmakuView = mDanmakuView
        if (danmakuView != null && danmakuView.isPrepared && danmakuView.isPaused) {
            danmakuView.resume()
        }
    }

    override fun release() {
        super.release()
        val danmakuView = mDanmakuView
        if (danmakuView != null) {
            // dont forget release!
            danmakuView.release()
            mDanmakuView = null
        }
    }

    override fun seekTo(pos: Long) {
        super.seekTo(pos)
        if (isInPlaybackState()) {
            mDanmakuView?.seekTo(pos)
        }
    }

    override fun onCompletion() {
        super.onCompletion()
        mDanmakuView?.clearDanmakusOnScreen()
    }

    private fun initDanMuView() {
// 设置最大显示行数
//        HashMap<Integer, Integer> maxLinesPair = new HashMap<>();
//        maxLinesPair.put(BaseDanmaku.TYPE_SCROLL_RL, 5); // 滚动弹幕最大显示5行
        // 设置是否禁止重叠
//        HashMap<Integer, Boolean> overlappingEnablePair = new HashMap<>();
//        overlappingEnablePair.put(BaseDanmaku.TYPE_SCROLL_RL, true);
//        overlappingEnablePair.put(BaseDanmaku.TYPE_FIX_TOP, true);

        val danmakuView = DanmakuView(context)
        mDanmakuView = danmakuView
        val danmakuContext = DanmakuContext.create()
        mContext = danmakuContext
        danmakuContext.setDanmakuStyle(IDisplayer.DANMAKU_STYLE_STROKEN, 3f)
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
        danmakuView.setCallback(object : DrawHandler.Callback {
            override fun updateTimer(timer: DanmakuTimer?) {
            }

            override fun drawingFinished() {

            }

            override fun danmakuShown(danmaku: BaseDanmaku?) {
//                    Log.d("DFM", "danmakuShown(): text=" + danmaku.text);
            }

            override fun prepared() {
                mDanmakuView?.start()
            }
        })
        danmakuView.onDanmakuClickListener = object : IDanmakuView.OnDanmakuClickListener {

            override fun onDanmakuClick(danmakus: IDanmakus): Boolean {
                Log.d("DFM", "onDanmakuClick: danmakus size:" + danmakus.size())
                val latest: BaseDanmaku? = danmakus.last()
                if (null != latest) {
                    Log.d("DFM", "onDanmakuClick: text of latest danmaku:" + latest.text)
                    return true
                }
                return false
            }

            override fun onDanmakuLongClick(danmakus: IDanmakus): Boolean {
                return false
            }

            override fun onViewClick(view: IDanmakuView): Boolean {
                return false
            }
        }
        danmakuView.showFPS(BuildConfig.DEBUG)
        danmakuView.enableDanmakuDrawingCache(true)
    }

    /**
     * 显示弹幕
     */
    fun showDanMu() {
        mDanmakuView?.show()
    }

    /**
     * 隐藏弹幕
     */
    fun hideDanMu() {
        mDanmakuView?.hide()
    }

    /**
     * 发送文字弹幕
     *
     * @param text   弹幕文字
     * @param isSelf 是不是自己发的
     */
    fun addDanmaku(text: String?, isSelf: Boolean) {
        val danmakuView = mDanmakuView ?: return
        val danmakuContext = mContext ?: return
        danmakuContext.setCacheStuffer(SpannedCacheStuffer(), null)
        val danmaku: BaseDanmaku = danmakuContext.mDanmakuFactory.createDanmaku(BaseDanmaku.TYPE_SCROLL_RL)
            ?: return

        danmaku.text = text
        danmaku.priority = 0  // 可能会被各种过滤器过滤并隐藏显示
        danmaku.isLive = false
        danmaku.setTime(danmakuView.currentTime + 1200)
        danmaku.textSize = PlayerUtils.sp2px(context, 12f).toFloat()
        danmaku.textColor = Color.WHITE
        danmaku.textShadowColor = Color.GRAY
        // danmaku.underlineColor = Color.GREEN;
        danmaku.borderColor = if (isSelf) Color.GREEN else Color.TRANSPARENT
        danmakuView.addDanmaku(danmaku)
    }

    /**
     * 发送自定义弹幕
     */
    fun addDanmakuWithDrawable() {
        val danmakuContext = mContext ?: return
        danmakuContext.setCacheStuffer(BackgroundCacheStuffer(), null)
        val danmaku: BaseDanmaku = danmakuContext.mDanmakuFactory.createDanmaku(BaseDanmaku.TYPE_SCROLL_RL)
            ?: return
        val danmakuView = mDanmakuView ?: return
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
        danmaku.setTime(danmakuView.currentTime + 1200)
        danmaku.textSize = PlayerUtils.sp2px(context, 12f).toFloat()
        danmaku.textColor = Color.RED
        danmaku.textShadowColor = Color.WHITE
        // danmaku.underlineColor = Color.GREEN;
//        danmaku.borderColor = Color.GREEN;
        danmakuView.addDanmaku(danmaku)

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
