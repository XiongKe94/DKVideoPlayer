package xyz.doikki.dkplayer.widget

import android.content.Context
import android.content.res.Resources
import android.database.DataSetObserver
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.os.Parcel
import android.os.Parcelable
import android.os.SystemClock
import android.util.AttributeSet
import android.util.Log
import android.view.FocusFinder
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.SoundEffectConstants
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.ViewParent
import android.view.accessibility.AccessibilityEvent
import android.view.animation.Interpolator
import android.widget.Scroller
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.core.view.accessibility.AccessibilityRecordCompat
import androidx.core.widget.EdgeEffectCompat
import androidx.viewpager.widget.PagerAdapter
import androidx.viewpager.widget.ViewPager
import java.util.Collections
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Created by castorflex on 12/29/13.
 * Just a copy of the original ViewPager modified to support vertical Scrolling
 */
@Suppress("DEPRECATION", "KotlinConstantConditions", "unused", "MemberVisibilityCanBePrivate")
open class VerticalViewPager @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : ViewGroup(context, attrs) {

    companion object {
        private const val TAG = "ViewPager"
        private const val DEBUG = false

        private const val USE_CACHE = false

        private const val DEFAULT_OFFSCREEN_PAGES = 1
        private const val MAX_SETTLE_DURATION = 600 // ms
        private const val MIN_DISTANCE_FOR_FLING = 25 // dips

        private const val DEFAULT_GUTTER_SIZE = 16 // dips

        private const val MIN_FLING_VELOCITY = 400 // dips

        private val LAYOUT_ATTRS = intArrayOf(
            android.R.attr.layout_gravity
        )

        private val COMPARATOR = Comparator<ItemInfo> { lhs, rhs -> lhs.position - rhs.position }

        private val sInterpolator = Interpolator { input ->
            val t = input - 1.0f
            t * t * t * t * t + 1.0f
        }

        /**
         * Sentinel value for no current active pointer.
         * Used by [.mActivePointerId].
         */
        private const val INVALID_POINTER = -1

        // If the pager is at least this close to its final position, complete the scroll
        // on touch down and let the user interact with the content inside instead of
        // "catching" the flinging pager.
        private const val CLOSE_ENOUGH = 2 // dp

        private const val DRAW_ORDER_DEFAULT = 0
        private const val DRAW_ORDER_FORWARD = 1
        private const val DRAW_ORDER_REVERSE = 2
        private val sPositionComparator = ViewPositionComparator()

        /**
         * Indicates that the pager is in an idle, settled state. The current page
         * is fully in view and no animation is in progress.
         */
        const val SCROLL_STATE_IDLE = 0

        /**
         * Indicates that the pager is currently being dragged by the user.
         */
        const val SCROLL_STATE_DRAGGING = 1

        /**
         * Indicates that the pager is in the process of settling to a final position.
         */
        const val SCROLL_STATE_SETTLING = 2
    }

    private val TYPE_VIEW_SCROLLED = 4096

    /**
     * Used to track what the expected number of items in the adapter should be.
     * If the app changes this when we don't expect it, we'll throw a big obnoxious exception.
     */
    private var mExpectedAdapterCount = 0

    class ItemInfo {
        lateinit var `object`: Any

        @JvmField
        var position = 0

        @JvmField
        var scrolling = false

        @JvmField
        var heightFactor = 0f

        @JvmField
        var offset = 0f
    }

    private val mItems = ArrayList<ItemInfo>()
    private val mTempItem = ItemInfo()

    private val mTempRect = Rect()

    private var mAdapter: PagerAdapter? = null
    private var mCurItem = 0   // Index of currently displayed page.
    private var mRestoredCurItem = -1
    private var mRestoredAdapterState: Parcelable? = null
    private var mRestoredClassLoader: ClassLoader? = null
    private lateinit var mScroller: Scroller
    private var mObserver: PagerObserver? = null

    private var mPageMargin = 0
    private var mMarginDrawable: Drawable? = null
    private var mLeftPageBounds = 0
    private var mRightPageBounds = 0

    // Offsets of the first and last items, if known.
    // Set during population, used to determine if we are at the beginning
    // or end of the pager data set during touch scrolling.
    private var mFirstOffset = -Float.MAX_VALUE
    private var mLastOffset = Float.MAX_VALUE

    private var mChildWidthMeasureSpec = 0
    private var mChildHeightMeasureSpec = 0
    private var mInLayout = false

    private var mScrollingCacheEnabled = false

    private var mPopulatePending = false
    private var mOffscreenPageLimit = DEFAULT_OFFSCREEN_PAGES

    private var mIsBeingDragged = false
    private var mIsUnableToDrag = false
    private var mIgnoreGutter = false
    private var mDefaultGutterSize = 0
    private var mGutterSize = 0
    private var mTouchSlop = 0

    /**
     * Position of the last motion event.
     */
    private var mLastMotionX = 0f
    private var mLastMotionY = 0f
    private var mInitialMotionX = 0f
    private var mInitialMotionY = 0f

    /**
     * ID of the active pointer. This is used to retain consistency during
     * drags/flings if multiple pointers are used.
     */
    private var mActivePointerId = INVALID_POINTER

    /**
     * Determines speed during touch scrolling
     */
    private var mVelocityTracker: VelocityTracker? = null
    private var mMinimumVelocity = 0
    private var mMaximumVelocity = 0
    private var mFlingDistance = 0
    private var mCloseEnough = 0

    private var mFakeDragging = false
    private var mFakeDragBeginTime: Long = 0

    private lateinit var mTopEdge: EdgeEffectCompat
    private lateinit var mBottomEdge: EdgeEffectCompat

    private var mFirstLayout = true
    private var mNeedCalculatePageOffsets = false
    private var mCalledSuper = false
    private var mDecorChildCount = 0

    private var mOnPageChangeListener: ViewPager.OnPageChangeListener? = null
    private var mInternalPageChangeListener: ViewPager.OnPageChangeListener? = null
    private var mAdapterChangeListener: OnAdapterChangeListener? = null
    private var mPageTransformer: ViewPager.PageTransformer? = null

    private var mDrawingOrder = 0
    private var mDrawingOrderedChildren: ArrayList<View>? = null

    private val mEndScrollRunnable = Runnable {
        setScrollState(SCROLL_STATE_IDLE)
        populate()
    }

    private var mScrollState = SCROLL_STATE_IDLE

    /**
     * Used internally to monitor when adapters are switched.
     */
    fun interface OnAdapterChangeListener {
        fun onAdapterChanged(oldAdapter: PagerAdapter?, newAdapter: PagerAdapter?)
    }

    /**
     * Used internally to tag special types of child views that should be added as
     * pager decorations by default.
     */
    interface Decor

    init {
        initViewPager()
    }

    open fun initViewPager() {
        setWillNotDraw(false)
        descendantFocusability = FOCUS_AFTER_DESCENDANTS
        setFocusable(true)
        val context = context
        mScroller = Scroller(context, sInterpolator)
        val configuration = ViewConfiguration.get(context)
        val density = context.resources.displayMetrics.density

        mTouchSlop = configuration.scaledPagingTouchSlop
        mMinimumVelocity = (MIN_FLING_VELOCITY * density).toInt()
        mMaximumVelocity = configuration.scaledMaximumFlingVelocity
        mTopEdge = EdgeEffectCompat(context)
        mBottomEdge = EdgeEffectCompat(context)

        mFlingDistance = (MIN_DISTANCE_FOR_FLING * density).toInt()
        mCloseEnough = (CLOSE_ENOUGH * density).toInt()
        mDefaultGutterSize = (DEFAULT_GUTTER_SIZE * density).toInt()

        ViewCompat.setAccessibilityDelegate(this, MyAccessibilityDelegate())

        if (importantForAccessibility == View.IMPORTANT_FOR_ACCESSIBILITY_AUTO) {
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
        }
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(mEndScrollRunnable)
        super.onDetachedFromWindow()
    }

    private fun setScrollState(newState: Int) {
        if (mScrollState == newState) {
            return
        }

        mScrollState = newState
        if (mPageTransformer != null) {
            // PageTransformers can do complex things that benefit from hardware layers.
            enableLayers(newState != SCROLL_STATE_IDLE)
        }
        mOnPageChangeListener?.onPageScrollStateChanged(newState)
    }

    /**
     * Set a PagerAdapter that will supply views for this pager as needed.
     *
     * @param adapter Adapter to use
     */
    open fun setAdapter(adapter: PagerAdapter?) {
        val currentAdapter = mAdapter
        if (currentAdapter != null) {
            mObserver?.let { currentAdapter.unregisterDataSetObserver(it) }
            currentAdapter.startUpdate(this)
            for (i in 0 until mItems.size) {
                val ii = mItems[i]
                currentAdapter.destroyItem(this, ii.position, ii.`object`)
            }
            currentAdapter.finishUpdate(this)
            mItems.clear()
            removeNonDecorViews()
            mCurItem = 0
            scrollTo(0, 0)
        }

        val oldAdapter = mAdapter
        mAdapter = adapter
        mExpectedAdapterCount = 0

        if (adapter != null) {
            val observer = mObserver ?: PagerObserver().also { mObserver = it }
            adapter.registerDataSetObserver(observer)
            mPopulatePending = false
            val wasFirstLayout = mFirstLayout
            mFirstLayout = true
            mExpectedAdapterCount = adapter.count
            if (mRestoredCurItem >= 0) {
                adapter.restoreState(mRestoredAdapterState, mRestoredClassLoader)
                setCurrentItemInternal(mRestoredCurItem, false, true)
                mRestoredCurItem = -1
                mRestoredAdapterState = null
                mRestoredClassLoader = null
            } else if (!wasFirstLayout) {
                populate()
            } else {
                requestLayout()
            }
        }

        if (oldAdapter !== adapter) {
            mAdapterChangeListener?.onAdapterChanged(oldAdapter, adapter)
        }
    }

    private fun removeNonDecorViews() {
        var i = 0
        while (i < childCount) {
            val child = getChildAt(i)
            val lp = child.layoutParams as LayoutParams
            if (!lp.isDecor) {
                removeViewAt(i)
                i--
            }
            i++
        }
    }

    /**
     * Retrieve the current adapter supplying pages.
     *
     * @return The currently registered PagerAdapter
     */
    open fun getAdapter(): PagerAdapter? {
        return mAdapter
    }

    open fun setOnAdapterChangeListener(listener: OnAdapterChangeListener?) {
        mAdapterChangeListener = listener
    }

//    private int getClientWidth() {
//        return getMeasuredWidth() - getPaddingLeft() - getPaddingRight();
//    }

    private fun getClientHeight(): Int {
        return measuredHeight - paddingTop - paddingBottom
    }


    /**
     * Set the currently selected page. If the ViewPager has already been through its first
     * layout with its current adapter there will be a smooth animated transition between
     * the current item and the specified item.
     *
     * @param item Item index to select
     */
    open fun setCurrentItem(item: Int) {
        mPopulatePending = false
        setCurrentItemInternal(item, !mFirstLayout, false)
    }

    /**
     * Set the currently selected page.
     *
     * @param item         Item index to select
     * @param smoothScroll True to smoothly scroll to the new item, false to transition immediately
     */
    open fun setCurrentItem(item: Int, smoothScroll: Boolean) {
        mPopulatePending = false
        setCurrentItemInternal(item, smoothScroll, false)
    }

    open fun getCurrentItem(): Int {
        return mCurItem
    }

    open fun setCurrentItemInternal(item: Int, smoothScroll: Boolean, always: Boolean) {
        setCurrentItemInternal(item, smoothScroll, always, 0)
    }

    open fun setCurrentItemInternal(item: Int, smoothScroll: Boolean, always: Boolean, velocity: Int) {
        var targetItem = item
        val adapter = mAdapter
        if (adapter == null || adapter.count <= 0) {
            setScrollingCacheEnabled(false)
            return
        }
        if (!always && mCurItem == targetItem && mItems.size != 0) {
            setScrollingCacheEnabled(false)
            return
        }

        if (targetItem < 0) {
            targetItem = 0
        } else if (targetItem >= adapter.count) {
            targetItem = adapter.count - 1
        }
        val pageLimit = mOffscreenPageLimit
        if (targetItem > (mCurItem + pageLimit) || targetItem < (mCurItem - pageLimit)) {
            // We are doing a jump by more than one page.  To avoid
            // glitches, we want to keep all current pages in the view
            // until the scroll ends.
            for (i in 0 until mItems.size) {
                mItems[i].scrolling = true
            }
        }
        val dispatchSelected = mCurItem != targetItem

        if (mFirstLayout) {
            // We don't have any idea how big we are yet and shouldn't have any pages either.
            // Just set things up and let the pending layout handle things.
            mCurItem = targetItem
            if (dispatchSelected) {
                mOnPageChangeListener?.onPageSelected(targetItem)
            }
            if (dispatchSelected) {
                mInternalPageChangeListener?.onPageSelected(targetItem)
            }
            requestLayout()
        } else {
            populate(targetItem)
            scrollToItem(targetItem, smoothScroll, velocity, dispatchSelected)
        }
    }

    private fun scrollToItem(
        item: Int, smoothScroll: Boolean, velocity: Int,
        dispatchSelected: Boolean
    ) {
        val curInfo = infoForPosition(item)
        var destY = 0
        if (curInfo != null) {
            val height = getClientHeight()
            destY = (height * max(
                mFirstOffset,
                min(curInfo.offset, mLastOffset)
            )).toInt()
        }
        if (smoothScroll) {
            smoothScrollTo(0, destY, velocity)
            if (dispatchSelected) {
                mOnPageChangeListener?.onPageSelected(item)
            }
            if (dispatchSelected) {
                mInternalPageChangeListener?.onPageSelected(item)
            }
        } else {
            if (dispatchSelected) {
                mOnPageChangeListener?.onPageSelected(item)
            }
            if (dispatchSelected) {
                mInternalPageChangeListener?.onPageSelected(item)
            }
            completeScroll(false)
            scrollTo(0, destY)
            pageScrolled(destY)
        }
    }

    /**
     * Set a listener that will be invoked whenever the page changes or is incrementally
     * scrolled. See [ViewPager.OnPageChangeListener].
     *
     * @param listener Listener to set
     */
    open fun setOnPageChangeListener(listener: ViewPager.OnPageChangeListener?) {
        mOnPageChangeListener = listener
    }

    /**
     * Set a [ViewPager.PageTransformer] that will be called for each attached page whenever
     * the scroll position is changed. This allows the application to apply custom property
     * transformations to each page, overriding the default sliding look and feel.
     *
     *
     * *Note:* Prior to Android 3.0 the property animation APIs did not exist.
     * As a result, setting a PageTransformer prior to Android 3.0 (API 11) will have no effect.
     *
     * @param reverseDrawingOrder true if the supplied PageTransformer requires page views
     * to be drawn from last to first instead of first to last.
     * @param transformer         PageTransformer that will modify each page's animation properties
     */
    open fun setPageTransformer(reverseDrawingOrder: Boolean, transformer: ViewPager.PageTransformer?) {
        if (Build.VERSION.SDK_INT >= 11) {
            val hasTransformer = transformer != null
            val needsPopulate = hasTransformer != (mPageTransformer != null)
            mPageTransformer = transformer
            setChildrenDrawingOrderEnabledCompat(hasTransformer)
            mDrawingOrder = if (hasTransformer) {
                if (reverseDrawingOrder) DRAW_ORDER_REVERSE else DRAW_ORDER_FORWARD
            } else {
                DRAW_ORDER_DEFAULT
            }
            if (needsPopulate) populate()
        }
    }

    open fun setChildrenDrawingOrderEnabledCompat(enable: Boolean) {
        if (Build.VERSION.SDK_INT >= 7) {
            // 原实现通过反射调用 ViewGroup#setChildrenDrawingOrderEnabled，子类可直接调用
            try {
                isChildrenDrawingOrderEnabled = enable
            } catch (e: Exception) {
                Log.e(TAG, "Error changing children drawing order", e)
            }
        }
    }

    override fun getChildDrawingOrder(childCount: Int, i: Int): Int {
        val index = if (mDrawingOrder == DRAW_ORDER_REVERSE) childCount - 1 - i else i
        val children = mDrawingOrderedChildren ?: return i
        val result = (children[index].layoutParams as LayoutParams).childIndex
        return result
    }

    /**
     * Set a separate OnPageChangeListener for internal use by the support library.
     *
     * @param listener Listener to set
     * @return The old listener that was set, if any.
     */
    open fun setInternalPageChangeListener(listener: ViewPager.OnPageChangeListener?): ViewPager.OnPageChangeListener? {
        val oldListener = mInternalPageChangeListener
        mInternalPageChangeListener = listener
        return oldListener
    }

    /**
     * Returns the number of pages that will be retained to either side of the
     * current page in the view hierarchy in an idle state. Defaults to 1.
     *
     * @return How many pages will be kept offscreen on either side
     * @see .setOffscreenPageLimit
     */
    open fun getOffscreenPageLimit(): Int {
        return mOffscreenPageLimit
    }

    /**
     * Set the number of pages that should be retained to either side of the
     * current page in the view hierarchy in an idle state. Pages beyond this
     * limit will be recreated from the adapter when needed.
     *
     *
     * This is offered as an optimization. If you know in advance the number
     * of pages you will need to support or have lazy-loading mechanisms in place
     * on your pages, tweaking this setting can have benefits in perceived smoothness
     * of paging animations and interaction. If you have a small number of pages (3-4)
     * that you can keep active all at once, less time will be spent in layout for
     * newly created view subtrees as the user pages back and forth.
     *
     *
     * You should keep this limit low, especially if your pages have complex layouts.
     * This setting defaults to 1.
     *
     * @param limit How many pages will be kept offscreen in an idle state.
     */
    open fun setOffscreenPageLimit(limit: Int) {
        var newLimit = limit
        if (newLimit < DEFAULT_OFFSCREEN_PAGES) {
            Log.w(
                TAG, "Requested offscreen page limit " + newLimit + " too small; defaulting to " +
                        DEFAULT_OFFSCREEN_PAGES
            )
            newLimit = DEFAULT_OFFSCREEN_PAGES
        }
        if (newLimit != mOffscreenPageLimit) {
            mOffscreenPageLimit = newLimit
            populate()
        }
    }

    /**
     * Set the margin between pages.
     *
     * @param marginPixels Distance between adjacent pages in pixels
     * @see .getPageMargin
     * @see .setPageMarginDrawable
     * @see .setPageMarginDrawable
     */
    open fun setPageMargin(marginPixels: Int) {
        val oldMargin = mPageMargin
        mPageMargin = marginPixels

        val height = getHeight()
        recomputeScrollPosition(height, height, marginPixels, oldMargin)

        requestLayout()
    }

    /**
     * Return the margin between pages.
     *
     * @return The size of the margin in pixels
     */
    open fun getPageMargin(): Int {
        return mPageMargin
    }

    /**
     * Set a drawable that will be used to fill the margin between pages.
     *
     * @param d Drawable to display between pages
     */
    open fun setPageMarginDrawable(d: Drawable?) {
        mMarginDrawable = d
        if (d != null) refreshDrawableState()
        setWillNotDraw(d == null)
        invalidate()
    }

    /**
     * Set a drawable that will be used to fill the margin between pages.
     *
     * @param resId Resource ID of a drawable to display between pages
     */
    open fun setPageMarginDrawable(resId: Int) {
        setPageMarginDrawable(context.resources.getDrawable(resId))
    }

    override fun verifyDrawable(who: Drawable): Boolean {
        return super.verifyDrawable(who) || who === mMarginDrawable
    }

    override fun drawableStateChanged() {
        super.drawableStateChanged()
        val d = mMarginDrawable
        if (d != null && d.isStateful) {
            d.setState(drawableState)
        }
    }

    // We want the duration of the page snap animation to be influenced by the distance that
    // the screen has to travel, however, we don't want this duration to be effected in a
    // purely linear fashion. Instead, we use this method to moderate the effect that the distance
    // of travel has on the overall snap duration.
    open fun distanceInfluenceForSnapDuration(f: Float): Float {
        var value = f
        value -= 0.5f // center the values about 0.
        value = (value * (0.3f * Math.PI / 2.0f)).toFloat()
        return sin(value.toDouble()).toFloat()
    }

    /**
     * Like [View.scrollBy], but scroll smoothly instead of immediately.
     *
     * @param x the number of pixels to scroll by on the X axis
     * @param y the number of pixels to scroll by on the Y axis
     */
    open fun smoothScrollTo(x: Int, y: Int) {
        smoothScrollTo(x, y, 0)
    }

    /**
     * Like [View.scrollBy], but scroll smoothly instead of immediately.
     *
     * @param x        the number of pixels to scroll by on the X axis
     * @param y        the number of pixels to scroll by on the Y axis
     * @param velocity the velocity associated with a fling, if applicable. (0 otherwise)
     */
    open fun smoothScrollTo(x: Int, y: Int, velocity: Int) {
        if (childCount == 0) {
            // Nothing to do.
            setScrollingCacheEnabled(false)
            return
        }
        val sx = scrollX
        val sy = scrollY
        val dx = x - sx
        val dy = y - sy
        if (dx == 0 && dy == 0) {
            completeScroll(false)
            populate()
            setScrollState(SCROLL_STATE_IDLE)
            return
        }

        setScrollingCacheEnabled(true)
        setScrollState(SCROLL_STATE_SETTLING)

        val height = getClientHeight()
        val halfHeight = height / 2
        val distanceRatio = min(1f, 1.0f * abs(dx) / height)
        val distance = halfHeight + halfHeight *
                distanceInfluenceForSnapDuration(distanceRatio)

        var duration: Int
        val absVelocity = abs(velocity)
        if (absVelocity > 0) {
            duration = 4 * Math.round(1000 * abs(distance / absVelocity))
        } else {
            val pageHeight = height * (mAdapter?.getPageWidth(mCurItem) ?: 1f)
            val pageDelta = abs(dx).toFloat() / (pageHeight + mPageMargin)
            duration = ((pageDelta + 1) * 100).toInt()
        }
        duration = min(duration, MAX_SETTLE_DURATION)

        mScroller.startScroll(sx, sy, dx, dy, duration)
        postInvalidateOnAnimation()
    }

    open fun addNewItem(position: Int, index: Int): ItemInfo {
        val ii = ItemInfo()
        ii.position = position
        val adapter = mAdapter
        if (adapter != null) {
            ii.`object` = adapter.instantiateItem(this, position)
            ii.heightFactor = adapter.getPageWidth(position)
        }
        if (index < 0 || index >= mItems.size) {
            mItems.add(ii)
        } else {
            mItems.add(index, ii)
        }
        return ii
    }

    open fun dataSetChanged() {
        // This method only gets called if our observer is attached, so mAdapter is non-null.
        val adapter = mAdapter ?: return

        val adapterCount = adapter.count
        mExpectedAdapterCount = adapterCount
        var needPopulate = mItems.size < mOffscreenPageLimit * 2 + 1 &&
                mItems.size < adapterCount
        var newCurrItem = mCurItem

        var isUpdating = false
        var i = 0
        while (i < mItems.size) {
            val ii = mItems[i]
            val newPos = adapter.getItemPosition(ii.`object`)

            if (newPos == PagerAdapter.POSITION_UNCHANGED) {
                i++
                continue
            }

            if (newPos == PagerAdapter.POSITION_NONE) {
                mItems.removeAt(i)
                i--

                if (!isUpdating) {
                    adapter.startUpdate(this)
                    isUpdating = true
                }

                adapter.destroyItem(this, ii.position, ii.`object`)
                needPopulate = true

                if (mCurItem == ii.position) {
                    // Keep the current item in the valid range
                    newCurrItem = max(0, min(mCurItem, adapterCount - 1))
                    needPopulate = true
                }
                i++
                continue
            }

            if (ii.position != newPos) {
                if (ii.position == mCurItem) {
                    // Our current item changed position. Follow it.
                    newCurrItem = newPos
                }

                ii.position = newPos
                needPopulate = true
            }
            i++
        }

        if (isUpdating) {
            adapter.finishUpdate(this)
        }

        Collections.sort(mItems, COMPARATOR)

        if (needPopulate) {
            // Reset our known page widths; populate will recompute them.
            val childCount = childCount
            for (j in 0 until childCount) {
                val child = getChildAt(j)
                val lp = child.layoutParams as LayoutParams
                if (!lp.isDecor) {
                    lp.heightFactor = 0f
                }
            }

            setCurrentItemInternal(newCurrItem, false, true)
            requestLayout()
        }
    }

    open fun populate() {
        populate(mCurItem)
    }

    open fun populate(newCurrentItem: Int) {
        var oldCurInfo: ItemInfo? = null
        var focusDirection = View.FOCUS_FORWARD
        if (mCurItem != newCurrentItem) {
            focusDirection = if (mCurItem < newCurrentItem) View.FOCUS_DOWN else View.FOCUS_UP
            oldCurInfo = infoForPosition(mCurItem)
            mCurItem = newCurrentItem
        }

        val adapter = mAdapter
        if (adapter == null) {
            sortChildDrawingOrder()
            return
        }

        // Bail now if we are waiting to populate.  This is to hold off
        // on creating views from the time the user releases their finger to
        // fling to a new position until we have finished the scroll to
        // that position, avoiding glitches from happening at that point.
        if (mPopulatePending) {
            if (DEBUG) Log.i(TAG, "populate is pending, skipping for now...")
            sortChildDrawingOrder()
            return
        }

        // Also, don't populate until we are attached to a window.  This is to
        // avoid trying to populate before we have restored our view hierarchy
        // state and conflicting with what is restored.
        if (windowToken == null) {
            return
        }

        adapter.startUpdate(this)

        val pageLimit = mOffscreenPageLimit
        val startPos = max(0, mCurItem - pageLimit)
        val N = adapter.count
        val endPos = min(N - 1, mCurItem + pageLimit)

        if (N != mExpectedAdapterCount) {
            val resName: String = try {
                resources.getResourceName(id)
            } catch (e: Resources.NotFoundException) {
                Integer.toHexString(id)
            }
            throw IllegalStateException(
                "The application's PagerAdapter changed the adapter's" +
                        " contents without calling PagerAdapter#notifyDataSetChanged!" +
                        " Expected adapter item count: " + mExpectedAdapterCount + ", found: " + N +
                        " Pager id: " + resName +
                        " Pager class: " + javaClass +
                        " Problematic adapter: " + adapter.javaClass
            )
        }

        // Locate the currently focused item or add it if needed.
        var curIndex = 0
        var curItem: ItemInfo? = null
        while (curIndex < mItems.size) {
            val ii = mItems[curIndex]
            if (ii.position >= mCurItem) {
                if (ii.position == mCurItem) curItem = ii
                break
            }
            curIndex++
        }

        if (curItem == null && N > 0) {
            curItem = addNewItem(mCurItem, curIndex)
        }

        // Fill 3x the available width or up to the number of offscreen
        // pages requested to either side, whichever is larger.
        // If we have no current item we have no work to do.
        if (curItem != null) {
            var extraHeightTop = 0f
            var itemIndex = curIndex - 1
            var ii: ItemInfo? = if (itemIndex >= 0) mItems[itemIndex] else null
            val clientHeight = getClientHeight()
            val topHeightNeeded = if (clientHeight <= 0) 0f else
                2f - curItem.heightFactor + paddingLeft.toFloat() / clientHeight.toFloat()
            for (pos in mCurItem - 1 downTo 0) {
                if (extraHeightTop >= topHeightNeeded && pos < startPos) {
                    if (ii == null) {
                        break
                    }
                    if (pos == ii.position && !ii.scrolling) {
                        mItems.removeAt(itemIndex)
                        adapter.destroyItem(this, pos, ii.`object`)
                        if (DEBUG) {
                            Log.i(
                                TAG, "populate() - destroyItem() with pos: " + pos +
                                        " view: " + (ii.`object` as View)
                            )
                        }
                        itemIndex--
                        curIndex--
                        ii = if (itemIndex >= 0) mItems[itemIndex] else null
                    }
                } else if (ii != null && pos == ii.position) {
                    extraHeightTop += ii.heightFactor
                    itemIndex--
                    ii = if (itemIndex >= 0) mItems[itemIndex] else null
                } else {
                    val newItem = addNewItem(pos, itemIndex + 1)
                    extraHeightTop += newItem.heightFactor
                    curIndex++
                    ii = if (itemIndex >= 0) mItems[itemIndex] else null
                }
            }

            var extraHeightBottom = curItem.heightFactor
            itemIndex = curIndex + 1
            if (extraHeightBottom < 2f) {
                ii = if (itemIndex < mItems.size) mItems[itemIndex] else null
                val bottomHeightNeeded = if (clientHeight <= 0) 0f else
                    paddingRight.toFloat() / clientHeight.toFloat() + 2f
                for (pos in mCurItem + 1 until N) {
                    if (extraHeightBottom >= bottomHeightNeeded && pos > endPos) {
                        if (ii == null) {
                            break
                        }
                        if (pos == ii.position && !ii.scrolling) {
                            mItems.removeAt(itemIndex)
                            adapter.destroyItem(this, pos, ii.`object`)
                            if (DEBUG) {
                                Log.i(
                                    TAG, "populate() - destroyItem() with pos: " + pos +
                                            " view: " + (ii.`object` as View)
                                )
                            }
                            ii = if (itemIndex < mItems.size) mItems[itemIndex] else null
                        }
                    } else if (ii != null && pos == ii.position) {
                        extraHeightBottom += ii.heightFactor
                        itemIndex++
                        ii = if (itemIndex < mItems.size) mItems[itemIndex] else null
                    } else {
                        val newItem = addNewItem(pos, itemIndex)
                        itemIndex++
                        extraHeightBottom += newItem.heightFactor
                        ii = if (itemIndex < mItems.size) mItems[itemIndex] else null
                    }
                }
            }

            calculatePageOffsets(curItem, curIndex, oldCurInfo)
        }

        if (DEBUG) {
            Log.i(TAG, "Current page list:")
            for (i in 0 until mItems.size) {
                Log.i(TAG, "#" + i + ": page " + mItems[i].position)
            }
        }

        // 原实现在 curItem 为 null 时会传入 null，PagerAdapter 要求非空，故仅在非空时调用
        if (curItem != null) {
            adapter.setPrimaryItem(this, mCurItem, curItem.`object`)
        }

        adapter.finishUpdate(this)

        // Check width measurement of current pages and drawing sort order.
        // Update LayoutParams as needed.
        val childCount = childCount
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            val lp = child.layoutParams as LayoutParams
            lp.childIndex = i
            if (!lp.isDecor && lp.heightFactor == 0f) {
                // 0 means requery the adapter for this, it doesn't have a valid width.
                val ii = infoForChild(child)
                if (ii != null) {
                    lp.heightFactor = ii.heightFactor
                    lp.position = ii.position
                }
            }
        }
        sortChildDrawingOrder()

        if (hasFocus()) {
            val currentFocused = findFocus()
            var ii = if (currentFocused != null) infoForAnyChild(currentFocused) else null
            if (ii == null || ii.position != mCurItem) {
                var i = 0
                while (i < getChildCount()) {
                    val child = getChildAt(i)
                    ii = infoForChild(child)
                    if (ii != null && ii.position == mCurItem) {
                        if (child.requestFocus(focusDirection)) {
                            break
                        }
                    }
                    i++
                }
            }
        }
    }

    private fun sortChildDrawingOrder() {
        if (mDrawingOrder != DRAW_ORDER_DEFAULT) {
            var children = mDrawingOrderedChildren
            if (children == null) {
                children = ArrayList()
                mDrawingOrderedChildren = children
            } else {
                children.clear()
            }
            val childCount = childCount
            for (i in 0 until childCount) {
                val child = getChildAt(i)
                children.add(child)
            }
            Collections.sort(children, sPositionComparator)
        }
    }

    private fun calculatePageOffsets(curItem: ItemInfo, curIndex: Int, oldCurInfo: ItemInfo?) {
        val adapter = mAdapter ?: return
        val N = adapter.count
        val height = getClientHeight()
        val marginOffset = if (height > 0) mPageMargin.toFloat() / height else 0f
        // Fix up offsets for later layout.
        if (oldCurInfo != null) {
            val oldCurPosition = oldCurInfo.position
            // Base offsets off of oldCurInfo.
            if (oldCurPosition < curItem.position) {
                var itemIndex = 0
                var ii: ItemInfo
                var offset = oldCurInfo.offset + oldCurInfo.heightFactor + marginOffset
                var pos = oldCurPosition + 1
                while (pos <= curItem.position && itemIndex < mItems.size) {
                    ii = mItems[itemIndex]
                    while (pos > ii.position && itemIndex < mItems.size - 1) {
                        itemIndex++
                        ii = mItems[itemIndex]
                    }
                    while (pos < ii.position) {
                        // We don't have an item populated for this,
                        // ask the adapter for an offset.
                        offset += adapter.getPageWidth(pos) + marginOffset
                        pos++
                    }
                    ii.offset = offset
                    offset += ii.heightFactor + marginOffset
                    pos++
                }
            } else if (oldCurPosition > curItem.position) {
                var itemIndex = mItems.size - 1
                var ii: ItemInfo
                var offset = oldCurInfo.offset
                var pos = oldCurPosition - 1
                while (pos >= curItem.position && itemIndex >= 0) {
                    ii = mItems[itemIndex]
                    while (pos < ii.position && itemIndex > 0) {
                        itemIndex--
                        ii = mItems[itemIndex]
                    }
                    while (pos > ii.position) {
                        // We don't have an item populated for this,
                        // ask the adapter for an offset.
                        offset -= adapter.getPageWidth(pos) + marginOffset
                        pos--
                    }
                    offset -= ii.heightFactor + marginOffset
                    ii.offset = offset
                    pos--
                }
            }
        }

        // Base all offsets off of curItem.
        val itemCount = mItems.size
        var offset = curItem.offset
        var pos = curItem.position - 1
        mFirstOffset = if (curItem.position == 0) curItem.offset else -Float.MAX_VALUE
        mLastOffset = if (curItem.position == N - 1)
            curItem.offset + curItem.heightFactor - 1 else Float.MAX_VALUE
        // Previous pages
        var i = curIndex - 1
        while (i >= 0) {
            val ii = mItems[i]
            while (pos > ii.position) {
                offset -= adapter.getPageWidth(pos--) + marginOffset
            }
            offset -= ii.heightFactor + marginOffset
            ii.offset = offset
            if (ii.position == 0) mFirstOffset = offset
            i--
            pos--
        }
        offset = curItem.offset + curItem.heightFactor + marginOffset
        pos = curItem.position + 1
        // Next pages
        i = curIndex + 1
        while (i < itemCount) {
            val ii = mItems[i]
            while (pos < ii.position) {
                offset += adapter.getPageWidth(pos++) + marginOffset
            }
            if (ii.position == N - 1) {
                mLastOffset = offset + ii.heightFactor - 1
            }
            ii.offset = offset
            offset += ii.heightFactor + marginOffset
            i++
            pos++
        }

        mNeedCalculatePageOffsets = false
    }

    /**
     * This is the persistent state that is saved by ViewPager.  Only needed
     * if you are creating a sublass of ViewPager that must save its own
     * state, in which case it should implement a subclass of this which
     * contains that state.
     */
    open class SavedState : View.BaseSavedState {
        companion object {
            @JvmField
            val CREATOR: Parcelable.Creator<SavedState> = object : Parcelable.ClassLoaderCreator<SavedState> {
                override fun createFromParcel(source: Parcel, loader: ClassLoader?): SavedState {
                    return SavedState(source, loader)
                }

                override fun createFromParcel(source: Parcel): SavedState {
                    return SavedState(source, null)
                }

                override fun newArray(size: Int): Array<SavedState?> {
                    return arrayOfNulls(size)
                }
            }
        }

        @JvmField
        var position = 0

        @JvmField
        var adapterState: Parcelable? = null

        @JvmField
        var loader: ClassLoader? = null

        constructor(superState: Parcelable?) : super(superState)

        override fun writeToParcel(out: Parcel, flags: Int) {
            super.writeToParcel(out, flags)
            out.writeInt(position)
            out.writeParcelable(adapterState, flags)
        }

        override fun toString(): String {
            return ("FragmentPager.SavedState{"
                    + Integer.toHexString(System.identityHashCode(this))
                    + " position=" + position + "}")
        }

        constructor(parcel: Parcel, loader: ClassLoader?) : super(parcel) {
            val classLoader = loader ?: javaClass.classLoader
            position = parcel.readInt()
            adapterState = parcel.readParcelable(classLoader)
            this.loader = classLoader
        }
    }

    override fun onSaveInstanceState(): Parcelable? {
        val superState = super.onSaveInstanceState()
        val ss = SavedState(superState)
        ss.position = mCurItem
        val adapter = mAdapter
        if (adapter != null) {
            ss.adapterState = adapter.saveState()
        }
        return ss
    }

    override fun onRestoreInstanceState(state: Parcelable?) {
        if (state !is SavedState) {
            super.onRestoreInstanceState(state)
            return
        }

        super.onRestoreInstanceState(state.superState)

        val adapter = mAdapter
        if (adapter != null) {
            adapter.restoreState(state.adapterState, state.loader)
            setCurrentItemInternal(state.position, false, true)
        } else {
            mRestoredCurItem = state.position
            mRestoredAdapterState = state.adapterState
            mRestoredClassLoader = state.loader
        }
    }

    override fun addView(child: View, index: Int, params: ViewGroup.LayoutParams) {
        var p = params
        if (!checkLayoutParams(p)) {
            p = generateLayoutParams(p)
        }
        val lp = p as LayoutParams
        lp.isDecor = lp.isDecor or (child is Decor)
        if (mInLayout) {
            if (lp.isDecor) {
                throw IllegalStateException("Cannot add pager decor view during layout")
            }
            lp.needsMeasure = true
            addViewInLayout(child, index, p)
        } else {
            super.addView(child, index, p)
        }

        if (USE_CACHE) {
            if (child.visibility != GONE) {
                child.isDrawingCacheEnabled = mScrollingCacheEnabled
            } else {
                child.isDrawingCacheEnabled = false
            }
        }
    }

    override fun removeView(view: View) {
        if (mInLayout) {
            removeViewInLayout(view)
        } else {
            super.removeView(view)
        }
    }

    open fun infoForChild(child: View): ItemInfo? {
        val adapter = mAdapter ?: return null
        for (i in 0 until mItems.size) {
            val ii = mItems[i]
            if (adapter.isViewFromObject(child, ii.`object`)) {
                return ii
            }
        }
        return null
    }

    open fun infoForAnyChild(child: View): ItemInfo? {
        var c = child
        var parent: ViewParent? = c.parent
        while (parent !== this) {
            if (parent == null || parent !is View) {
                return null
            }
            c = parent
            parent = c.parent
        }
        return infoForChild(c)
    }

    open fun infoForPosition(position: Int): ItemInfo? {
        for (i in 0 until mItems.size) {
            val ii = mItems[i]
            if (ii.position == position) {
                return ii
            }
        }
        return null
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        mFirstLayout = true
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        // For simple implementation, our internal size is always 0.
        // We depend on the container to specify the layout size of
        // our view.  We can't really know what it is since we will be
        // adding and removing different arbitrary views and do not
        // want the layout to change as this happens.
        setMeasuredDimension(
            getDefaultSize(0, widthMeasureSpec),
            getDefaultSize(0, heightMeasureSpec)
        )

        val measuredHeight = measuredHeight
        val maxGutterSize = measuredHeight / 10
        mGutterSize = min(maxGutterSize, mDefaultGutterSize)

        // Children are just made to fill our space.
        var childWidthSize = measuredWidth - paddingLeft - paddingRight
        var childHeightSize = measuredHeight - paddingTop - paddingBottom

        /*
         * Make sure all children have been properly measured. Decor views first.
         * Right now we cheat and make this less complicated by assuming decor
         * views won't intersect. We will pin to edges based on gravity.
         */
        var size = childCount
        for (i in 0 until size) {
            val child = getChildAt(i)
            if (child.visibility != GONE) {
                val lp = child.layoutParams as LayoutParams?
                if (lp != null && lp.isDecor) {
                    val hgrav = lp.gravity and Gravity.HORIZONTAL_GRAVITY_MASK
                    val vgrav = lp.gravity and Gravity.VERTICAL_GRAVITY_MASK
                    var widthMode = View.MeasureSpec.AT_MOST
                    var heightMode = View.MeasureSpec.AT_MOST
                    val consumeVertical = vgrav == Gravity.TOP || vgrav == Gravity.BOTTOM
                    val consumeHorizontal = hgrav == Gravity.LEFT || hgrav == Gravity.RIGHT

                    if (consumeVertical) {
                        widthMode = View.MeasureSpec.EXACTLY
                    } else if (consumeHorizontal) {
                        heightMode = View.MeasureSpec.EXACTLY
                    }

                    var widthSize = childWidthSize
                    var heightSize = childHeightSize
                    if (lp.width != ViewGroup.LayoutParams.WRAP_CONTENT) {
                        widthMode = View.MeasureSpec.EXACTLY
                        if (lp.width != ViewGroup.LayoutParams.MATCH_PARENT) {
                            widthSize = lp.width
                        }
                    }
                    if (lp.height != ViewGroup.LayoutParams.WRAP_CONTENT) {
                        heightMode = View.MeasureSpec.EXACTLY
                        if (lp.height != ViewGroup.LayoutParams.MATCH_PARENT) {
                            heightSize = lp.height
                        }
                    }
                    val widthSpec = View.MeasureSpec.makeMeasureSpec(widthSize, widthMode)
                    val heightSpec = View.MeasureSpec.makeMeasureSpec(heightSize, heightMode)
                    child.measure(widthSpec, heightSpec)

                    if (consumeVertical) {
                        childHeightSize -= child.measuredHeight
                    } else if (consumeHorizontal) {
                        childWidthSize -= child.measuredWidth
                    }
                }
            }
        }

        mChildWidthMeasureSpec = View.MeasureSpec.makeMeasureSpec(childWidthSize, View.MeasureSpec.EXACTLY)
        mChildHeightMeasureSpec = View.MeasureSpec.makeMeasureSpec(childHeightSize, View.MeasureSpec.EXACTLY)

        // Make sure we have created all fragments that we need to have shown.
        mInLayout = true
        populate()
        mInLayout = false

        // Page views next.
        size = childCount
        for (i in 0 until size) {
            val child = getChildAt(i)
            if (child.visibility != GONE) {
                if (DEBUG) Log.v(
                    TAG, "Measuring #" + i + " " + child
                            + ": " + mChildWidthMeasureSpec
                )

                val lp = child.layoutParams as LayoutParams?
                // 原实现为 (lp != null || !lp.isDecor)，等价于 lp != null
                if (lp != null) {
                    val heightSpec = View.MeasureSpec.makeMeasureSpec(
                        (childHeightSize * lp.heightFactor).toInt(), View.MeasureSpec.EXACTLY
                    )
                    child.measure(mChildWidthMeasureSpec, heightSpec)
                }
            }
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)

        // Make sure scroll position is set correctly.
        if (h != oldh) {
            recomputeScrollPosition(h, oldh, mPageMargin, mPageMargin)
        }
    }

    private fun recomputeScrollPosition(height: Int, oldHeight: Int, margin: Int, oldMargin: Int) {
        if (oldHeight > 0 && mItems.isNotEmpty()) {
            val heightWithMargin = height - paddingTop - paddingBottom + margin
            val oldHeightWithMargin = (oldHeight - paddingTop - paddingBottom
                    + oldMargin)
            val ypos = scrollY
            val pageOffset = ypos.toFloat() / oldHeightWithMargin
            val newOffsetPixels = (pageOffset * heightWithMargin).toInt()

            scrollTo(scrollX, newOffsetPixels)
            if (!mScroller.isFinished) {
                // We now return to your regularly scheduled scroll, already in progress.
                val newDuration = mScroller.duration - mScroller.timePassed()
                val targetInfo = infoForPosition(mCurItem)
                mScroller.startScroll(
                    0, newOffsetPixels,
                    0, ((targetInfo?.offset ?: 0f) * height).toInt(), newDuration
                )
            }
        } else {
            val ii = infoForPosition(mCurItem)
            val scrollOffset = if (ii != null) min(ii.offset, mLastOffset) else 0f
            val scrollPos = (scrollOffset *
                    (height - paddingTop - paddingBottom)).toInt()
            if (scrollPos != scrollY) {
                completeScroll(false)
                scrollTo(scrollX, scrollPos)
            }
        }
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val count = childCount
        val width = r - l
        val height = b - t
        var paddingLeft = getPaddingLeft()
        var paddingTop = getPaddingTop()
        var paddingRight = getPaddingRight()
        var paddingBottom = getPaddingBottom()
        val scrollY = getScrollY()

        var decorCount = 0

        // First pass - decor views. We need to do this in two passes so that
        // we have the proper offsets for non-decor views later.
        for (i in 0 until count) {
            val child = getChildAt(i)
            if (child.visibility != GONE) {
                val lp = child.layoutParams as LayoutParams
                var childLeft: Int
                var childTop: Int
                if (lp.isDecor) {
                    val hgrav = lp.gravity and Gravity.HORIZONTAL_GRAVITY_MASK
                    val vgrav = lp.gravity and Gravity.VERTICAL_GRAVITY_MASK
                    when (hgrav) {
                        Gravity.LEFT -> {
                            childLeft = paddingLeft
                            paddingLeft += child.measuredWidth
                        }
                        Gravity.CENTER_HORIZONTAL -> childLeft = max(
                            (width - child.measuredWidth) / 2,
                            paddingLeft
                        )
                        Gravity.RIGHT -> {
                            childLeft = width - paddingRight - child.measuredWidth
                            paddingRight += child.measuredWidth
                        }
                        else -> childLeft = paddingLeft
                    }
                    when (vgrav) {
                        Gravity.TOP -> {
                            childTop = paddingTop
                            paddingTop += child.measuredHeight
                        }
                        Gravity.CENTER_VERTICAL -> childTop = max(
                            (height - child.measuredHeight) / 2,
                            paddingTop
                        )
                        Gravity.BOTTOM -> {
                            childTop = height - paddingBottom - child.measuredHeight
                            paddingBottom += child.measuredHeight
                        }
                        else -> childTop = paddingTop
                    }
                    childTop += scrollY
                    child.layout(
                        childLeft, childTop,
                        childLeft + child.measuredWidth,
                        childTop + child.measuredHeight
                    )
                    decorCount++
                }
            }
        }

        val childHeight = height - paddingTop - paddingBottom
        // Page views. Do this once we have the right padding offsets from above.
        for (i in 0 until count) {
            val child = getChildAt(i)
            if (child.visibility != GONE) {
                val lp = child.layoutParams as LayoutParams
                val ii: ItemInfo? = if (!lp.isDecor) infoForChild(child) else null
                if (!lp.isDecor && ii != null) {
                    val toff = (childHeight * ii.offset).toInt()
                    val childLeft = paddingLeft
                    val childTop = paddingTop + toff
                    if (lp.needsMeasure) {
                        // This was added during layout and needs measurement.
                        // Do it now that we know what we're working with.
                        lp.needsMeasure = false
                        val widthSpec = View.MeasureSpec.makeMeasureSpec(
                            (width - paddingLeft - paddingRight),
                            View.MeasureSpec.EXACTLY
                        )
                        val heightSpec = View.MeasureSpec.makeMeasureSpec(
                            (childHeight * lp.heightFactor).toInt(),
                            View.MeasureSpec.EXACTLY
                        )
                        child.measure(widthSpec, heightSpec)
                    }
                    if (DEBUG) Log.v(
                        TAG, "Positioning #" + i + " " + child + " f=" + ii.`object`
                                + ":" + childLeft + "," + childTop + " " + child.measuredWidth
                                + "x" + child.measuredHeight
                    )
                    child.layout(
                        childLeft, childTop,
                        childLeft + child.measuredWidth,
                        childTop + child.measuredHeight
                    )
                }
            }
        }
        mLeftPageBounds = paddingLeft
        mRightPageBounds = width - paddingRight
        mDecorChildCount = decorCount

        if (mFirstLayout) {
            scrollToItem(mCurItem, false, 0, false)
        }
        mFirstLayout = false
    }

    override fun computeScroll() {
        if (!mScroller.isFinished && mScroller.computeScrollOffset()) {
            val oldX = scrollX
            val oldY = scrollY
            val x = mScroller.currX
            val y = mScroller.currY

            if (oldX != x || oldY != y) {
                scrollTo(x, y)
                if (!pageScrolled(y)) {
                    mScroller.abortAnimation()
                    scrollTo(x, 0)
                }
            }

            // Keep on drawing until the animation has finished.
            postInvalidateOnAnimation()
            return
        }

        // Done with scroll, clean up state.
        completeScroll(true)
    }

    private fun pageScrolled(ypos: Int): Boolean {
        if (mItems.size == 0) {
            mCalledSuper = false
            onPageScrolled(0, 0f, 0)
            check(mCalledSuper) { "onPageScrolled did not call superclass implementation" }
            return false
        }
        val ii = infoForCurrentScrollPosition() ?: return false
        val height = getClientHeight()
        val heightWithMargin = height + mPageMargin
        val marginOffset = mPageMargin.toFloat() / height
        val currentPage = ii.position
        val pageOffset = ((ypos.toFloat() / height) - ii.offset) /
                (ii.heightFactor + marginOffset)
        val offsetPixels = (pageOffset * heightWithMargin).toInt()

        mCalledSuper = false
        onPageScrolled(currentPage, pageOffset, offsetPixels)
        check(mCalledSuper) { "onPageScrolled did not call superclass implementation" }
        return true
    }

    /**
     * This method will be invoked when the current page is scrolled, either as part
     * of a programmatically initiated smooth scroll or a user initiated touch scroll.
     * If you override this method you must call through to the superclass implementation
     * (e.g. super.onPageScrolled(position, offset, offsetPixels)) before onPageScrolled
     * returns.
     *
     * @param position     Position index of the first page currently being displayed.
     * Page position+1 will be visible if positionOffset is nonzero.
     * @param offset       Value from [0, 1) indicating the offset from the page at position.
     * @param offsetPixels Value in pixels indicating the offset from position.
     */
    protected open fun onPageScrolled(position: Int, offset: Float, offsetPixels: Int) {
        // Offset any decor views if needed - keep them on-screen at all times.
        if (mDecorChildCount > 0) {
            val scrollY = scrollY
            var paddingTop = paddingTop
            var paddingBottom = paddingBottom
            val height = getHeight()
            val childCount = childCount
            for (i in 0 until childCount) {
                val child = getChildAt(i)
                val lp = child.layoutParams as LayoutParams
                if (!lp.isDecor) continue

                val vgrav = lp.gravity and Gravity.VERTICAL_GRAVITY_MASK
                var childTop: Int
                when (vgrav) {
                    Gravity.TOP -> {
                        childTop = paddingTop
                        paddingTop += child.height
                    }
                    Gravity.CENTER_VERTICAL -> childTop = max(
                        (height - child.measuredHeight) / 2,
                        paddingTop
                    )
                    Gravity.BOTTOM -> {
                        childTop = height - paddingBottom - child.measuredHeight
                        paddingBottom += child.measuredHeight
                    }
                    else -> childTop = paddingTop
                }
                childTop += scrollY

                val childOffset = childTop - child.top
                if (childOffset != 0) {
                    child.offsetTopAndBottom(childOffset)
                }
            }
        }

        mOnPageChangeListener?.onPageScrolled(position, offset, offsetPixels)
        mInternalPageChangeListener?.onPageScrolled(position, offset, offsetPixels)

        val transformer = mPageTransformer
        if (transformer != null) {
            val scrollY = scrollY
            val childCount = childCount
            for (i in 0 until childCount) {
                val child = getChildAt(i)
                val lp = child.layoutParams as LayoutParams

                if (lp.isDecor) continue

                val transformPos = (child.top - scrollY).toFloat() / getClientHeight()
                transformer.transformPage(child, transformPos)
            }
        }

        mCalledSuper = true
    }

    private fun completeScroll(postEvents: Boolean) {
        var needPopulate = mScrollState == SCROLL_STATE_SETTLING
        if (needPopulate) {
            // Done with scroll, no longer want to cache view drawing.
            setScrollingCacheEnabled(false)
            mScroller.abortAnimation()
            val oldX = scrollX
            val oldY = scrollY
            val x = mScroller.currX
            val y = mScroller.currY
            if (oldX != x || oldY != y) {
                scrollTo(x, y)
            }
        }
        mPopulatePending = false
        for (i in 0 until mItems.size) {
            val ii = mItems[i]
            if (ii.scrolling) {
                needPopulate = true
                ii.scrolling = false
            }
        }
        if (needPopulate) {
            if (postEvents) {
                postOnAnimation(mEndScrollRunnable)
            } else {
                mEndScrollRunnable.run()
            }
        }
    }

    private fun isGutterDrag(y: Float, dy: Float): Boolean {
        return (y < mGutterSize && dy > 0) || (y > height - mGutterSize && dy < 0)
    }

    private fun enableLayers(enable: Boolean) {
        val childCount = childCount
        for (i in 0 until childCount) {
            val layerType = if (enable)
                View.LAYER_TYPE_HARDWARE else View.LAYER_TYPE_NONE
            getChildAt(i).setLayerType(layerType, null)
        }
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        /*
         * This method JUST determines whether we want to intercept the motion.
         * If we return true, onMotionEvent will be called and we do the actual
         * scrolling there.
         */

        val action = ev.action and MotionEvent.ACTION_MASK

        // Always take care of the touch gesture being complete.
        if (action == MotionEvent.ACTION_CANCEL || action == MotionEvent.ACTION_UP) {
            // Release the drag.
            if (DEBUG) Log.v(TAG, "Intercept done!")
            mIsBeingDragged = false
            mIsUnableToDrag = false
            mActivePointerId = INVALID_POINTER
            mVelocityTracker?.recycle()
            mVelocityTracker = null
            return false
        }

        // Nothing more to do here if we have decided whether or not we
        // are dragging.
        if (action != MotionEvent.ACTION_DOWN) {
            if (mIsBeingDragged) {
                if (DEBUG) Log.v(TAG, "Intercept returning true!")
                return true
            }
            if (mIsUnableToDrag) {
                if (DEBUG) Log.v(TAG, "Intercept returning false!")
                return false
            }
        }

        when (action) {
            MotionEvent.ACTION_MOVE -> {
                /*
                 * mIsBeingDragged == false, otherwise the shortcut would have caught it. Check
                 * whether the user has moved far enough from his original down touch.
                 */

                /*
                 * Locally do absolute value. mLastMotionY is set to the y value
                 * of the down event.
                 */
                val activePointerId = mActivePointerId
                // If we don't have a valid id, the touch down wasn't on content.
                if (activePointerId != INVALID_POINTER) {
                    val pointerIndex = ev.findPointerIndex(activePointerId)
                    val y = ev.getY(pointerIndex)
                    val dy = y - mLastMotionY
                    val yDiff = abs(dy)
                    val x = ev.getX(pointerIndex)
                    val xDiff = abs(x - mInitialMotionX)
                    if (DEBUG) Log.v(TAG, "Moved x to $x,$y diff=$xDiff,$yDiff")

                    if (dy != 0f && !isGutterDrag(mLastMotionY, dy) &&
                        canScroll(this, false, dy.toInt(), x.toInt(), y.toInt())
                    ) {
                        // Nested view has scrollable area under this point. Let it be handled there.
                        mLastMotionX = x
                        mLastMotionY = y
                        mIsUnableToDrag = true
                        return false
                    }
                    if (yDiff > mTouchSlop && yDiff * 0.5f > xDiff) {
                        if (DEBUG) Log.v(TAG, "Starting drag!")
                        mIsBeingDragged = true
                        requestParentDisallowInterceptTouchEvent(true)
                        setScrollState(SCROLL_STATE_DRAGGING)
                        mLastMotionY = if (dy > 0) mInitialMotionY + mTouchSlop else
                            mInitialMotionY - mTouchSlop
                        mLastMotionX = x
                        setScrollingCacheEnabled(true)
                    } else if (xDiff > mTouchSlop) {
                        // The finger has moved enough in the vertical
                        // direction to be counted as a drag...  abort
                        // any attempt to drag horizontally, to work correctly
                        // with children that have scrolling containers.
                        if (DEBUG) Log.v(TAG, "Starting unable to drag!")
                        mIsUnableToDrag = true
                    }
                    if (mIsBeingDragged) {
                        // Scroll to follow the motion event
                        if (performDrag(y)) {
                            postInvalidateOnAnimation()
                        }
                    }
                }
            }

            MotionEvent.ACTION_DOWN -> {
                /*
                 * Remember location of down touch.
                 * ACTION_DOWN always refers to pointer index 0.
                 */
                mInitialMotionX = ev.x
                mLastMotionX = mInitialMotionX
                mInitialMotionY = ev.y
                mLastMotionY = mInitialMotionY
                mActivePointerId = ev.getPointerId(0)
                mIsUnableToDrag = false

                mScroller.computeScrollOffset()
                if (mScrollState == SCROLL_STATE_SETTLING &&
                    abs(mScroller.finalY - mScroller.currY) > mCloseEnough
                ) {
                    // Let the user 'catch' the pager as it animates.
                    mScroller.abortAnimation()
                    mPopulatePending = false
                    populate()
                    mIsBeingDragged = true
                    requestParentDisallowInterceptTouchEvent(true)
                    setScrollState(SCROLL_STATE_DRAGGING)
                } else {
                    completeScroll(false)
                    mIsBeingDragged = false
                }

                if (DEBUG) Log.v(
                    TAG, "Down at " + mLastMotionX + "," + mLastMotionY
                            + " mIsBeingDragged=" + mIsBeingDragged
                            + "mIsUnableToDrag=" + mIsUnableToDrag
                )
            }

            MotionEvent.ACTION_POINTER_UP -> onSecondaryPointerUp(ev)
        }

        val velocityTracker = mVelocityTracker ?: VelocityTracker.obtain().also { mVelocityTracker = it }
        velocityTracker.addMovement(ev)

        /*
         * The only time we want to intercept motion events is if we are in the
         * drag mode.
         */
        return mIsBeingDragged
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        if (mFakeDragging) {
            // A fake drag is in progress already, ignore this real one
            // but still eat the touch events.
            // (It is likely that the user is multi-touching the screen.)
            return true
        }

        if (ev.action == MotionEvent.ACTION_DOWN && ev.edgeFlags != 0) {
            // Don't handle edge touches immediately -- they may actually belong to one of our
            // descendants.
            return false
        }

        val adapter = mAdapter
        if (adapter == null || adapter.count == 0) {
            // Nothing to present or scroll; nothing to touch.
            return false
        }

        val tracker = mVelocityTracker ?: VelocityTracker.obtain().also { mVelocityTracker = it }
        tracker.addMovement(ev)

        val action = ev.action
        var needsInvalidate = false

        when (action and MotionEvent.ACTION_MASK) {
            MotionEvent.ACTION_DOWN -> {
                mScroller.abortAnimation()
                mPopulatePending = false
                populate()

                // Remember where the motion event started
                mInitialMotionX = ev.x
                mLastMotionX = mInitialMotionX
                mInitialMotionY = ev.y
                mLastMotionY = mInitialMotionY
                mActivePointerId = ev.getPointerId(0)
            }
            MotionEvent.ACTION_MOVE -> {
                if (!mIsBeingDragged) {
                    val pointerIndex = ev.findPointerIndex(mActivePointerId)
                    val y = ev.getY(pointerIndex)
                    val yDiff = abs(y - mLastMotionY)
                    val x = ev.getX(pointerIndex)
                    val xDiff = abs(x - mLastMotionX)
                    if (DEBUG)
                        Log.v(TAG, "Moved x to $x,$y diff=$xDiff,$yDiff")
                    if (yDiff > mTouchSlop && yDiff > xDiff) {
                        if (DEBUG) Log.v(TAG, "Starting drag!")
                        mIsBeingDragged = true
                        requestParentDisallowInterceptTouchEvent(true)
                        mLastMotionY = if (y - mInitialMotionY > 0) mInitialMotionY + mTouchSlop else
                            mInitialMotionY - mTouchSlop
                        mLastMotionX = x
                        setScrollState(SCROLL_STATE_DRAGGING)
                        setScrollingCacheEnabled(true)

                        // Disallow Parent Intercept, just in case
                        val parent = parent
                        parent?.requestDisallowInterceptTouchEvent(true)
                    }
                }
                // Not else! Note that mIsBeingDragged can be set above.
                if (mIsBeingDragged) {
                    // Scroll to follow the motion event
                    val activePointerIndex = ev.findPointerIndex(mActivePointerId)
                    val y = ev.getY(activePointerIndex)
                    needsInvalidate = needsInvalidate or performDrag(y)
                }
            }
            MotionEvent.ACTION_UP -> if (mIsBeingDragged) {
                val velocityTracker = tracker
                velocityTracker.computeCurrentVelocity(1000, mMaximumVelocity.toFloat())
                val initialVelocity = velocityTracker.getYVelocity(mActivePointerId).toInt()
                mPopulatePending = true
                val height = getClientHeight()
                val scrollY = scrollY
                val ii = infoForCurrentScrollPosition()
                if (ii != null) {
                    val currentPage = ii.position
                    val pageOffset = ((scrollY.toFloat() / height) - ii.offset) / ii.heightFactor
                    val activePointerIndex = ev.findPointerIndex(mActivePointerId)
                    val y = ev.getY(activePointerIndex)
                    val totalDelta = (y - mInitialMotionY).toInt()
                    val nextPage = determineTargetPage(
                        currentPage, pageOffset, initialVelocity,
                        totalDelta
                    )
                    setCurrentItemInternal(nextPage, true, true, initialVelocity)
                }

                mActivePointerId = INVALID_POINTER
                endDrag()
                needsInvalidate = mTopEdge.onRelease() or mBottomEdge.onRelease()
            }
            MotionEvent.ACTION_CANCEL -> if (mIsBeingDragged) {
                scrollToItem(mCurItem, true, 0, false)
                mActivePointerId = INVALID_POINTER
                endDrag()
                needsInvalidate = mTopEdge.onRelease() or mBottomEdge.onRelease()
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                val index = ev.actionIndex
                val y = ev.getY(index)
                mLastMotionY = y
                mActivePointerId = ev.getPointerId(index)
            }
            MotionEvent.ACTION_POINTER_UP -> {
                onSecondaryPointerUp(ev)
                mLastMotionY = ev.getY(ev.findPointerIndex(mActivePointerId))
            }
        }
        if (needsInvalidate) {
            postInvalidateOnAnimation()
        }
        return true
    }

    private fun requestParentDisallowInterceptTouchEvent(disallowIntercept: Boolean) {
        val parent = parent
        parent?.requestDisallowInterceptTouchEvent(disallowIntercept)
    }

    private fun performDrag(y: Float): Boolean {
        var needsInvalidate = false

        val deltaY = mLastMotionY - y
        mLastMotionY = y

        val oldScrollY = scrollY.toFloat()
        var scrollY = oldScrollY + deltaY
        val height = getClientHeight()

        var topBound = height * mFirstOffset
        var bottomBound = height * mLastOffset
        var topAbsolute = true
        var bottomAbsolute = true

        val firstItem = mItems[0]
        val lastItem = mItems[mItems.size - 1]
        if (firstItem.position != 0) {
            topAbsolute = false
            topBound = firstItem.offset * height
        }
        if (lastItem.position != (mAdapter?.count ?: 0) - 1) {
            bottomAbsolute = false
            bottomBound = lastItem.offset * height
        }

        if (scrollY < topBound) {
            if (topAbsolute) {
                val over = topBound - scrollY
                needsInvalidate = mTopEdge.onPull(abs(over) / height)
            }
            scrollY = topBound
        } else if (scrollY > bottomBound) {
            if (bottomAbsolute) {
                val over = scrollY - bottomBound
                needsInvalidate = mBottomEdge.onPull(abs(over) / height)
            }
            scrollY = bottomBound
        }
        // Don't lose the rounded component
        mLastMotionX += scrollY - scrollY.toInt()
        scrollTo(scrollX, scrollY.toInt())
        pageScrolled(scrollY.toInt())

        return needsInvalidate
    }

    /**
     * @return Info about the page at the current scroll position.
     * This can be synthetic for a missing middle page; the 'object' field can be null.
     */
    private fun infoForCurrentScrollPosition(): ItemInfo? {
        val height = getClientHeight()
        val scrollOffset = if (height > 0) scrollY.toFloat() / height else 0f
        val marginOffset = if (height > 0) mPageMargin.toFloat() / height else 0f
        var lastPos = -1
        var lastOffset = 0f
        var lastHeight = 0f
        var first = true

        var lastItem: ItemInfo? = null
        var i = 0
        while (i < mItems.size) {
            var ii = mItems[i]
            val offset: Float
            if (!first && ii.position != lastPos + 1) {
                // Create a synthetic item for a missing page.
                ii = mTempItem
                ii.offset = lastOffset + lastHeight + marginOffset
                ii.position = lastPos + 1
                ii.heightFactor = mAdapter?.getPageWidth(ii.position) ?: 1f
                i--
            }
            offset = ii.offset

            val topBound = offset
            val bottomBound = offset + ii.heightFactor + marginOffset
            if (first || scrollOffset >= topBound) {
                if (scrollOffset < bottomBound || i == mItems.size - 1) {
                    return ii
                }
            } else {
                return lastItem
            }
            first = false
            lastPos = ii.position
            lastOffset = offset
            lastHeight = ii.heightFactor
            lastItem = ii
            i++
        }

        return lastItem
    }

    private fun determineTargetPage(currentPage: Int, pageOffset: Float, velocity: Int, deltaY: Int): Int {
        var targetPage: Int
        if (abs(deltaY) > mFlingDistance && abs(velocity) > mMinimumVelocity) {
            targetPage = if (velocity > 0) currentPage else currentPage + 1
        } else {
            val truncator = if (currentPage >= mCurItem) 0.4f else 0.6f
            targetPage = (currentPage + pageOffset + truncator).toInt()
        }

        if (mItems.size > 0) {
            val firstItem = mItems[0]
            val lastItem = mItems[mItems.size - 1]

            // Only let the user target pages we have items for
            targetPage = max(firstItem.position, min(targetPage, lastItem.position))
        }

        return targetPage
    }

    override fun draw(canvas: Canvas) {
        super.draw(canvas)
        var needsInvalidate = false

        val overScrollMode = getOverScrollMode()
        val adapter = mAdapter
        if (overScrollMode == View.OVER_SCROLL_ALWAYS ||
            (overScrollMode == View.OVER_SCROLL_IF_CONTENT_SCROLLS &&
                    adapter != null && adapter.count > 1)
        ) {
            if (!mTopEdge.isFinished) {
                val restoreCount = canvas.save()
                val height = getHeight()
                val width = getWidth() - paddingLeft - paddingRight

                canvas.translate(paddingLeft.toFloat(), mFirstOffset * height)
                mTopEdge.setSize(width, height)
                needsInvalidate = needsInvalidate or mTopEdge.draw(canvas)
                canvas.restoreToCount(restoreCount)
            }
            if (!mBottomEdge.isFinished) {
                val restoreCount = canvas.save()
                val height = getHeight()
                val width = getWidth() - paddingLeft - paddingRight

                canvas.rotate(180f)
                canvas.translate((-width - paddingLeft).toFloat(), -(mLastOffset + 1) * height)
                mBottomEdge.setSize(width, height)
                needsInvalidate = needsInvalidate or mBottomEdge.draw(canvas)
                canvas.restoreToCount(restoreCount)
            }
        } else {
            mTopEdge.finish()
            mBottomEdge.finish()
        }

        if (needsInvalidate) {
            // Keep animating
            postInvalidateOnAnimation()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // Draw the margin drawable between pages if needed.
        val marginDrawable = mMarginDrawable
        val adapter = mAdapter
        if (mPageMargin > 0 && marginDrawable != null && mItems.size > 0 && adapter != null) {
            val scrollY = scrollY
            val height = getHeight()

            val marginOffset = mPageMargin.toFloat() / height
            var itemIndex = 0
            var ii = mItems[0]
            var offset = ii.offset
            val itemCount = mItems.size
            val firstPos = ii.position
            val lastPos = mItems[itemCount - 1].position
            for (pos in firstPos until lastPos) {
                while (pos > ii.position && itemIndex < itemCount) {
                    ii = mItems[++itemIndex]
                }

                val drawAt: Float
                if (pos == ii.position) {
                    drawAt = (ii.offset + ii.heightFactor) * height
                    offset = ii.offset + ii.heightFactor + marginOffset
                } else {
                    val heightFactor = adapter.getPageWidth(pos)
                    drawAt = (offset + heightFactor) * height
                    offset += heightFactor + marginOffset
                }

                if (drawAt + mPageMargin > scrollY) {
                    marginDrawable.setBounds(
                        mLeftPageBounds, drawAt.toInt(),
                        mRightPageBounds, (drawAt + mPageMargin + 0.5f).toInt()
                    )
                    marginDrawable.draw(canvas)
                }

                if (drawAt > scrollY + height) {
                    break // No more visible, no sense in continuing
                }
            }
        }
    }

    /**
     * Start a fake drag of the pager.
     *
     *
     * A fake drag can be useful if you want to synchronize the motion of the ViewPager
     * with the touch scrolling of another view, while still letting the ViewPager
     * control the snapping motion and fling behavior. (e.g. parallax-scrolling tabs.)
     * Call [.fakeDragBy] to simulate the actual drag motion. Call
     * [.endFakeDrag] to complete the fake drag and fling as necessary.
     *
     *
     * During a fake drag the ViewPager will ignore all touch events. If a real drag
     * is already in progress, this method will return false.
     *
     * @return true if the fake drag began successfully, false if it could not be started.
     * @see .fakeDragBy
     * @see .endFakeDrag
     */
    open fun beginFakeDrag(): Boolean {
        if (mIsBeingDragged) {
            return false
        }
        mFakeDragging = true
        setScrollState(SCROLL_STATE_DRAGGING)
        mLastMotionY = 0f
        mInitialMotionY = mLastMotionY
        var velocityTracker = mVelocityTracker
        if (velocityTracker == null) {
            velocityTracker = VelocityTracker.obtain()
            mVelocityTracker = velocityTracker
        } else {
            velocityTracker.clear()
        }
        val time = SystemClock.uptimeMillis()
        val ev = MotionEvent.obtain(time, time, MotionEvent.ACTION_DOWN, 0f, 0f, 0)
        velocityTracker.addMovement(ev)
        ev.recycle()
        mFakeDragBeginTime = time
        return true
    }

    /**
     * End a fake drag of the pager.
     *
     * @see .beginFakeDrag
     * @see .fakeDragBy
     */
    open fun endFakeDrag() {
        check(mFakeDragging) { "No fake drag in progress. Call beginFakeDrag first." }

        val velocityTracker = mVelocityTracker
        var initialVelocity = 0
        if (velocityTracker != null) {
            velocityTracker.computeCurrentVelocity(1000, mMaximumVelocity.toFloat())
            initialVelocity = velocityTracker.getYVelocity(mActivePointerId).toInt()
        }
        mPopulatePending = true
        val height = getClientHeight()
        val scrollY = scrollY
        val ii = infoForCurrentScrollPosition()
        if (ii != null) {
            val currentPage = ii.position
            val pageOffset = ((scrollY.toFloat() / height) - ii.offset) / ii.heightFactor
            val totalDelta = (mLastMotionY - mInitialMotionY).toInt()
            val nextPage = determineTargetPage(
                currentPage, pageOffset, initialVelocity,
                totalDelta
            )
            setCurrentItemInternal(nextPage, true, true, initialVelocity)
        }
        endDrag()

        mFakeDragging = false
    }

    /**
     * Fake drag by an offset in pixels. You must have called [.beginFakeDrag] first.
     *
     * @param yOffset Offset in pixels to drag by.
     * @see .beginFakeDrag
     * @see .endFakeDrag
     */
    open fun fakeDragBy(yOffset: Float) {
        check(mFakeDragging) { "No fake drag in progress. Call beginFakeDrag first." }

        mLastMotionY += yOffset

        val oldScrollY = scrollY.toFloat()
        var scrollY = oldScrollY - yOffset
        val height = getClientHeight()

        var topBound = height * mFirstOffset
        var bottomBound = height * mLastOffset

        val firstItem = mItems[0]
        val lastItem = mItems[mItems.size - 1]
        if (firstItem.position != 0) {
            topBound = firstItem.offset * height
        }
        if (lastItem.position != (mAdapter?.count ?: 0) - 1) {
            bottomBound = lastItem.offset * height
        }

        if (scrollY < topBound) {
            scrollY = topBound
        } else if (scrollY > bottomBound) {
            scrollY = bottomBound
        }
        // Don't lose the rounded component
        mLastMotionY += scrollY - scrollY.toInt()
        scrollTo(scrollX, scrollY.toInt())
        pageScrolled(scrollY.toInt())

        // Synthesize an event for the VelocityTracker.
        val time = SystemClock.uptimeMillis()
        val ev = MotionEvent.obtain(
            mFakeDragBeginTime, time, MotionEvent.ACTION_MOVE,
            0f, mLastMotionY, 0
        )
        mVelocityTracker?.addMovement(ev)
        ev.recycle()
    }

    /**
     * Returns true if a fake drag is in progress.
     *
     * @return true if currently in a fake drag, false otherwise.
     * @see .beginFakeDrag
     * @see .fakeDragBy
     * @see .endFakeDrag
     */
    open fun isFakeDragging(): Boolean {
        return mFakeDragging
    }

    private fun onSecondaryPointerUp(ev: MotionEvent) {
        val pointerIndex = ev.actionIndex
        val pointerId = ev.getPointerId(pointerIndex)
        if (pointerId == mActivePointerId) {
            // This was our active pointer going up. Choose a new
            // active pointer and adjust accordingly.
            val newPointerIndex = if (pointerIndex == 0) 1 else 0
            mLastMotionY = ev.getY(newPointerIndex)
            mActivePointerId = ev.getPointerId(newPointerIndex)
            mVelocityTracker?.clear()
        }
    }

    private fun endDrag() {
        mIsBeingDragged = false
        mIsUnableToDrag = false

        mVelocityTracker?.recycle()
        mVelocityTracker = null
    }

    private fun setScrollingCacheEnabled(enabled: Boolean) {
        if (mScrollingCacheEnabled != enabled) {
            mScrollingCacheEnabled = enabled
            if (USE_CACHE) {
                val size = childCount
                for (i in 0 until size) {
                    val child = getChildAt(i)
                    if (child.visibility != GONE) {
                        child.isDrawingCacheEnabled = enabled
                    }
                }
            }
        }
    }

    open fun internalCanScrollVertically(direction: Int): Boolean {
        if (mAdapter == null) {
            return false
        }

        val height = getClientHeight()
        val scrollY = scrollY
        return if (direction < 0) {
            (scrollY > (height * mFirstOffset).toInt())
        } else if (direction > 0) {
            (scrollY < (height * mLastOffset).toInt())
        } else {
            false
        }
    }

    /**
     * Tests scrollability within child views of v given a delta of dx.
     *
     * @param v      View to test for horizontal scrollability
     * @param checkV Whether the view v passed should itself be checked for scrollability (true),
     * or just its children (false).
     * @param dy     Delta scrolled in pixels
     * @param x      X coordinate of the active touch point
     * @param y      Y coordinate of the active touch point
     * @return true if child views of v can be scrolled by delta of dx.
     */
    protected open fun canScroll(v: View, checkV: Boolean, dy: Int, x: Int, y: Int): Boolean {
        if (v is ViewGroup) {
            val scrollX = v.scrollX
            val scrollY = v.scrollY
            val count = v.childCount
            // Count backwards - let topmost views consume scroll distance first.
            for (i in count - 1 downTo 0) {
                // TODO: Add versioned support here for transformed views.
                // This will not work for transformed views in Honeycomb+
                val child = v.getChildAt(i)
                if (y + scrollY >= child.top && y + scrollY < child.bottom &&
                    x + scrollX >= child.left && x + scrollX < child.right &&
                    canScroll(
                        child, true, dy, x + scrollX - child.left,
                        y + scrollY - child.top
                    )
                ) {
                    return true
                }
            }
        }

        return checkV && v.canScrollVertically(-dy)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        // Let the focused view and/or our descendants get the key first
        return super.dispatchKeyEvent(event) || executeKeyEvent(event)
    }

    /**
     * You can call this function yourself to have the scroll view perform
     * scrolling from a key event, just as if the event had been dispatched to
     * it by the view hierarchy.
     *
     * @param event The key event to execute.
     * @return Return true if the event was handled, else false.
     */
    open fun executeKeyEvent(event: KeyEvent): Boolean {
        var handled = false
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_DPAD_LEFT -> handled = arrowScroll(FOCUS_LEFT)
                KeyEvent.KEYCODE_DPAD_RIGHT -> handled = arrowScroll(FOCUS_RIGHT)
                KeyEvent.KEYCODE_TAB -> if (Build.VERSION.SDK_INT >= 11) {
                    if (event.hasNoModifiers()) {
                        handled = this.arrowScroll(2)
                    } else if (event.hasModifiers(1)) {
                        handled = this.arrowScroll(1)
                    }
                }
            }
        }
        return handled
    }

    open fun arrowScroll(direction: Int): Boolean {
        var currentFocused: View? = findFocus()
        if (currentFocused === this) {
            currentFocused = null
        } else if (currentFocused != null) {
            var isChild = false
            var parent: ViewParent? = currentFocused.parent
            while (parent is ViewGroup) {
                if (parent === this) {
                    isChild = true
                    break
                }
                parent = parent.parent
            }
            if (!isChild) {
                // This would cause the focus search down below to fail in fun ways.
                val sb = StringBuilder()
                sb.append(currentFocused.javaClass.simpleName)
                var p: ViewParent? = currentFocused.parent
                while (p is ViewGroup) {
                    sb.append(" => ").append(p.javaClass.simpleName)
                    p = p.parent
                }
                Log.e(
                    TAG, "arrowScroll tried to find focus based on non-child " +
                            "current focused view " + sb.toString()
                )
                currentFocused = null
            }
        }

        var handled = false

        val nextFocused = FocusFinder.getInstance().findNextFocus(
            this, currentFocused,
            direction
        )
        if (nextFocused != null && nextFocused !== currentFocused) {
            if (direction == View.FOCUS_UP) {
                // If there is nothing to the left, or this is causing us to
                // jump to the right, then what we really want to do is page left.
                val nextTop = getChildRectInPagerCoordinates(mTempRect, nextFocused).top
                val currTop = getChildRectInPagerCoordinates(mTempRect, currentFocused).top
                handled = if (currentFocused != null && nextTop >= currTop) {
                    pageUp()
                } else {
                    nextFocused.requestFocus()
                }
            } else if (direction == View.FOCUS_DOWN) {
                // If there is nothing to the right, or this is causing us to
                // jump to the left, then what we really want to do is page right.
                val nextDown = getChildRectInPagerCoordinates(mTempRect, nextFocused).bottom
                val currDown = getChildRectInPagerCoordinates(mTempRect, currentFocused).bottom
                handled = if (currentFocused != null && nextDown <= currDown) {
                    pageDown()
                } else {
                    nextFocused.requestFocus()
                }
            }
        } else if (direction == FOCUS_UP || direction == FOCUS_BACKWARD) {
            // Trying to move left and nothing there; try to page.
            handled = pageUp()
        } else if (direction == FOCUS_DOWN || direction == FOCUS_FORWARD) {
            // Trying to move right and nothing there; try to page.
            handled = pageDown()
        }
        if (handled) {
            playSoundEffect(SoundEffectConstants.getContantForFocusDirection(direction))
        }
        return handled
    }

    private fun getChildRectInPagerCoordinates(outRect: Rect?, child: View?): Rect {
        val rect = outRect ?: Rect()
        if (child == null) {
            rect.set(0, 0, 0, 0)
            return rect
        }
        rect.left = child.left
        rect.right = child.right
        rect.top = child.top
        rect.bottom = child.bottom

        var parent = child.parent
        while (parent is ViewGroup && parent !== this) {
            val group = parent
            rect.left += group.left
            rect.right += group.right
            rect.top += group.top
            rect.bottom += group.bottom

            parent = group.parent
        }
        return rect
    }

    open fun pageUp(): Boolean {
        if (mCurItem > 0) {
            setCurrentItem(mCurItem - 1, true)
            return true
        }
        return false
    }

    open fun pageDown(): Boolean {
        val adapter = mAdapter
        if (adapter != null && mCurItem < (adapter.count - 1)) {
            setCurrentItem(mCurItem + 1, true)
            return true
        }
        return false
    }

    /**
     * We only want the current page that is being shown to be focusable.
     */
    override fun addFocusables(views: ArrayList<View>, direction: Int, focusableMode: Int) {
        val focusableCount = views.size

        val descendantFocusability = descendantFocusability

        if (descendantFocusability != FOCUS_BLOCK_DESCENDANTS) {
            for (i in 0 until childCount) {
                val child = getChildAt(i)
                if (child.visibility == VISIBLE) {
                    val ii = infoForChild(child)
                    if (ii != null && ii.position == mCurItem) {
                        child.addFocusables(views, direction, focusableMode)
                    }
                }
            }
        }

        // we add ourselves (if focusable) in all cases except for when we are
        // FOCUS_AFTER_DESCENDANTS and there are some descendants focusable.  this is
        // to avoid the focus search finding layouts when a more precise search
        // among the focusable children would be more interesting.
        if (descendantFocusability != FOCUS_AFTER_DESCENDANTS ||
            // No focusable descendants
            (focusableCount == views.size)
        ) {
            // Note that we can't call the superclass here, because it will
            // add all views in.  So we need to do the same thing View does.
            if (!isFocusable) {
                return
            }
            if ((focusableMode and FOCUSABLES_TOUCH_MODE) == FOCUSABLES_TOUCH_MODE &&
                isInTouchMode && !isFocusableInTouchMode
            ) {
                return
            }
            views.add(this)
        }
    }

    /**
     * We only want the current page that is being shown to be touchable.
     */
    override fun addTouchables(views: ArrayList<View>) {
        // Note that we don't call super.addTouchables(), which means that
        // we don't call View.addTouchables().  This is okay because a ViewPager
        // is itself not touchable.
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child.visibility == VISIBLE) {
                val ii = infoForChild(child)
                if (ii != null && ii.position == mCurItem) {
                    child.addTouchables(views)
                }
            }
        }
    }

    /**
     * We only want the current page that is being shown to be focusable.
     */
    override fun onRequestFocusInDescendants(
        direction: Int,
        previouslyFocusedRect: Rect?
    ): Boolean {
        val index: Int
        val increment: Int
        val end: Int
        val count = childCount
        if ((direction and FOCUS_FORWARD) != 0) {
            index = 0
            increment = 1
            end = count
        } else {
            index = count - 1
            increment = -1
            end = -1
        }
        var i = index
        while (i != end) {
            val child = getChildAt(i)
            if (child.visibility == VISIBLE) {
                val ii = infoForChild(child)
                if (ii != null && ii.position == mCurItem) {
                    if (child.requestFocus(direction, previouslyFocusedRect)) {
                        return true
                    }
                }
            }
            i += increment
        }
        return false
    }

    override fun dispatchPopulateAccessibilityEvent(event: AccessibilityEvent): Boolean {
        // Dispatch scroll events from this ViewPager.
        if (event.eventType == TYPE_VIEW_SCROLLED) {
            return super.dispatchPopulateAccessibilityEvent(event)
        }

        // Dispatch all other accessibility events from the current page.
        val childCount = childCount
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child.visibility == VISIBLE) {
                val ii = infoForChild(child)
                if (ii != null && ii.position == mCurItem &&
                    child.dispatchPopulateAccessibilityEvent(event)
                ) {
                    return true
                }
            }
        }

        return false
    }

    override fun generateDefaultLayoutParams(): ViewGroup.LayoutParams {
        return LayoutParams()
    }

    override fun generateLayoutParams(p: ViewGroup.LayoutParams): ViewGroup.LayoutParams {
        return generateDefaultLayoutParams()
    }

    override fun checkLayoutParams(p: ViewGroup.LayoutParams?): Boolean {
        return p is LayoutParams && super.checkLayoutParams(p)
    }

    override fun generateLayoutParams(attrs: AttributeSet): ViewGroup.LayoutParams {
        return LayoutParams(context, attrs)
    }

    internal inner class MyAccessibilityDelegate : AccessibilityDelegateCompat() {

        override fun onInitializeAccessibilityEvent(host: View, event: AccessibilityEvent) {
            super.onInitializeAccessibilityEvent(host, event)
            event.className = ViewPager::class.java.name
            val recordCompat = AccessibilityRecordCompat.obtain()
            recordCompat.setScrollable(canScroll())
            val adapter = mAdapter
            if (event.eventType == TYPE_VIEW_SCROLLED && adapter != null) {
                recordCompat.setItemCount(adapter.count)
                recordCompat.setFromIndex(mCurItem)
                recordCompat.setToIndex(mCurItem)
            }
        }

        override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfoCompat) {
            super.onInitializeAccessibilityNodeInfo(host, info)
            info.className = ViewPager::class.java.name
            info.isScrollable = canScroll()
            if (internalCanScrollVertically(1)) {
                info.addAction(AccessibilityNodeInfoCompat.ACTION_SCROLL_FORWARD)
            }
            if (internalCanScrollVertically(-1)) {
                info.addAction(AccessibilityNodeInfoCompat.ACTION_SCROLL_BACKWARD)
            }
        }

        override fun performAccessibilityAction(host: View, action: Int, args: Bundle?): Boolean {
            if (super.performAccessibilityAction(host, action, args)) {
                return true
            }
            when (action) {
                AccessibilityNodeInfoCompat.ACTION_SCROLL_FORWARD -> {
                    if (internalCanScrollVertically(1)) {
                        setCurrentItem(mCurItem + 1)
                        return true
                    }
                    return false
                }
                AccessibilityNodeInfoCompat.ACTION_SCROLL_BACKWARD -> {
                    if (internalCanScrollVertically(-1)) {
                        setCurrentItem(mCurItem - 1)
                        return true
                    }
                    return false
                }
            }
            return false
        }

        private fun canScroll(): Boolean {
            val adapter = mAdapter
            return (adapter != null) && (adapter.count > 1)
        }
    }

    private inner class PagerObserver : DataSetObserver() {
        override fun onChanged() {
            dataSetChanged()
        }

        override fun onInvalidated() {
            dataSetChanged()
        }
    }

    /**
     * Layout parameters that should be supplied for views added to a
     * ViewPager.
     */
    open class LayoutParams : ViewGroup.LayoutParams {
        /**
         * true if this view is a decoration on the pager itself and not
         * a view supplied by the adapter.
         */
        @JvmField
        var isDecor = false

        /**
         * Gravity setting for use on decor views only:
         * Where to position the view page within the overall ViewPager
         * container; constants are defined in [android.view.Gravity].
         */
        @JvmField
        var gravity = 0

        /**
         * Width as a 0-1 multiplier of the measured pager width
         */
        @JvmField
        var heightFactor = 0f

        /**
         * true if this view was added during layout and needs to be measured
         * before being positioned.
         */
        @JvmField
        var needsMeasure = false

        /**
         * Adapter position this view is for if !isDecor
         */
        @JvmField
        var position = 0

        /**
         * Current child index within the ViewPager that this view occupies
         */
        @JvmField
        var childIndex = 0

        constructor() : super(MATCH_PARENT, MATCH_PARENT)

        constructor(context: Context, attrs: AttributeSet?) : super(context, attrs) {
            val a = context.obtainStyledAttributes(attrs, LAYOUT_ATTRS)
            gravity = a.getInteger(0, Gravity.TOP)
            a.recycle()
        }
    }

    internal class ViewPositionComparator : Comparator<View> {
        override fun compare(lhs: View, rhs: View): Int {
            val llp = lhs.layoutParams as LayoutParams
            val rlp = rhs.layoutParams as LayoutParams
            if (llp.isDecor != rlp.isDecor) {
                return if (llp.isDecor) 1 else -1
            }
            return llp.position - rlp.position
        }
    }
}
