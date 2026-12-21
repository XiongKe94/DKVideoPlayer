package xyz.doikki.dkplayer.widget.component

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.text.TextUtils
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.Animation
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import androidx.core.content.ContextCompat
import xyz.doikki.dkplayer.R
import xyz.doikki.videocontroller.component.VodControlView
import xyz.doikki.videoplayer.player.VideoView
import xyz.doikki.videoplayer.util.L
import xyz.doikki.videoplayer.util.PlayerUtils

open class DefinitionControlView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : VodControlView(context, attrs, defStyleAttr) {

    private val mDefinition: TextView

    private val mPopupWindow: PopupWindow
    private var mRateStr: MutableList<String>? = null
    private val mPopLayout: LinearLayout

    private var mCurIndex = 0

    private var mMultiRateData: LinkedHashMap<String, String>? = null

    private var mOnRateSwitchListener: OnRateSwitchListener? = null

    init {
        mPopupWindow = PopupWindow(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        mPopLayout = LayoutInflater.from(getContext()).inflate(R.layout.layout_rate_pop, this, false) as LinearLayout
        mPopupWindow.contentView = mPopLayout
        mPopupWindow.setBackgroundDrawable(ColorDrawable(0xffffffff.toInt()))
        mPopupWindow.isOutsideTouchable = true
        mPopupWindow.isClippingEnabled = false
        mDefinition = findViewById(R.id.tv_definition)
        mDefinition.setOnClickListener { showRateMenu() }
    }

    private fun showRateMenu() {
        mPopLayout.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
        mPopupWindow.showAsDropDown(
            mDefinition, -((mPopLayout.measuredWidth - mDefinition.measuredWidth) / 2),
            -(mPopLayout.measuredHeight + mDefinition.measuredHeight + PlayerUtils.dp2px(context, 10f))
        )
    }

    override fun getLayoutId(): Int {
        return R.layout.layout_definition_control_view
    }

    override fun onVisibilityChanged(isVisible: Boolean, anim: Animation?) {
        super.onVisibilityChanged(isVisible, anim)
        if (!isVisible) {
            mPopupWindow.dismiss()
        }
    }

    override fun onPlayerStateChanged(playerState: Int) {
        super.onPlayerStateChanged(playerState)
        if (playerState == VideoView.PLAYER_FULL_SCREEN) {
            mDefinition.visibility = VISIBLE
        } else {
            mDefinition.visibility = GONE
            mPopupWindow.dismiss()
        }
    }

    fun setData(multiRateData: LinkedHashMap<String, String>?) {
        mMultiRateData = multiRateData
        if (TextUtils.isEmpty(mDefinition.text)) {
            L.d("multiRate")
            if (multiRateData == null) return
            val rateStr = ArrayList<String>()
            mRateStr = rateStr
            var index = 0
            val iterator = ArrayList(multiRateData.entries).listIterator(multiRateData.size)
            while (iterator.hasPrevious()) {//反向遍历
                val entry = iterator.previous()
                rateStr.add(entry.key)
                val rateItem = LayoutInflater.from(context).inflate(R.layout.layout_rate_item, null) as TextView
                rateItem.text = entry.key
                rateItem.tag = index
                rateItem.setOnClickListener(rateOnClickListener)
                mPopLayout.addView(rateItem)
                index++
            }
            (mPopLayout.getChildAt(index - 1) as TextView).setTextColor(
                ContextCompat.getColor(context, R.color.theme_color)
            )
            mDefinition.text = rateStr[index - 1]
            mCurIndex = index - 1
        }
    }

    private val rateOnClickListener = OnClickListener { v ->
        val index = v.tag as Int
        if (mCurIndex == index) return@OnClickListener
        val rateStr = mRateStr ?: return@OnClickListener
        (mPopLayout.getChildAt(mCurIndex) as TextView).setTextColor(Color.BLACK)
        (mPopLayout.getChildAt(index) as TextView).setTextColor(
            ContextCompat.getColor(context, R.color.theme_color)
        )
        mDefinition.text = rateStr[index]
        switchDefinition(rateStr[index])
        mPopupWindow.dismiss()
        mCurIndex = index
    }

    private fun switchDefinition(s: String) {
        mControlWrapper?.hide()
        mControlWrapper?.stopProgress()
        val url = mMultiRateData?.get(s)
        mOnRateSwitchListener?.onRateChange(url)
    }

    fun interface OnRateSwitchListener {
        fun onRateChange(url: String?)
    }

    fun setOnRateSwitchListener(onRateSwitchListener: OnRateSwitchListener?) {
        mOnRateSwitchListener = onRateSwitchListener
    }
}
