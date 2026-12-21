package xyz.doikki.dkplayer.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.IdRes
import androidx.fragment.app.Fragment
import xyz.doikki.videoplayer.player.VideoViewManager
import xyz.doikki.videoplayer.util.L

/**
 * 可以懒加载的Fragment，使用androidx fragment的方式实现，区别传统方式
 */
abstract class BaseFragment : Fragment() {

    private var mRootView: View? = null

    private var mIsInitData = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        if (mRootView == null) {
            mRootView = inflater.inflate(getLayoutResId(), container, false)
            initView()
        }
        return mRootView
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        if (!isLazyLoad()) {
            fetchData()
        }
    }

    override fun onResume() {
        super.onResume()
        fetchData()
        val simpleName = javaClass.simpleName
        L.d("BaseFragment $simpleName onResume")
    }

    override fun onPause() {
        super.onPause()
        val simpleName = javaClass.simpleName
        L.d("BaseFragment $simpleName onPause")
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        val simpleName = javaClass.simpleName
        L.d("BaseFragment $simpleName onHiddenChanged $hidden")
    }

    private fun fetchData() {
        if (mIsInitData)
            return
        initData()
        mIsInitData = true
    }

    fun <T : View> findViewById(@IdRes id: Int): T {
        val rootView = mRootView ?: throw IllegalStateException("root view not created")
        return rootView.findViewById(id)
    }

    protected abstract fun getLayoutResId(): Int

    protected open fun initView() {
    }

    protected open fun initData() {
    }

    /**
     * 是否懒加载
     */
    protected open fun isLazyLoad(): Boolean {
        return false
    }

    /**
     * 子类可通过此方法直接拿到VideoViewManager
     */
    protected open fun getVideoViewManager(): VideoViewManager {
        return VideoViewManager.instance()
    }
}
