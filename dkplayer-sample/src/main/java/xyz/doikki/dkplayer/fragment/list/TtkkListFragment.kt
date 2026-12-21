package xyz.doikki.dkplayer.fragment.list

import android.widget.Button
import androidx.appcompat.widget.PopupMenu
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.adapter.TtkkListAdapter
import xyz.doikki.dkplayer.bean.TtkkBean
import xyz.doikki.dkplayer.fragment.BaseFragment
import xyz.doikki.dkplayer.util.DataUtil

open class TtkkListFragment : BaseFragment() {

    private val data: MutableList<TtkkBean> = ArrayList()
    private lateinit var mRecyclerView: RecyclerView
    private lateinit var mAdapter: TtkkListAdapter
    private lateinit var mSwitchImpl: Button

    override fun getLayoutResId(): Int {
        return R.layout.fragment_ttkk_list
    }

    override fun initView() {
        super.initView()
        mRecyclerView = findViewById(R.id.rv_ttkk)
        mRecyclerView.layoutManager = GridLayoutManager(context, 2)
        mAdapter = TtkkListAdapter(data)
        mRecyclerView.adapter = mAdapter
        mSwitchImpl = findViewById(R.id.btn_switch_impl)
        val menu = PopupMenu(requireContext(), mSwitchImpl)
        menu.inflate(R.menu.ttkk_impl_menu)
        menu.setOnMenuItemClickListener { item ->
            mAdapter.setImpl(item.itemId)
            when (item.itemId) {
                R.id.impl_recycler_view -> mSwitchImpl.text = "RecyclerView"
                R.id.impl_vertical_view_pager -> mSwitchImpl.text = "VerticalViewPager"
                R.id.impl_view_pager_2 -> mSwitchImpl.text = "ViewPager2"
            }
            false
        }
        mSwitchImpl.setOnClickListener { menu.show() }

        //默认VerticalViewPager
        mAdapter.setImpl(R.id.impl_vertical_view_pager)
        mSwitchImpl.text = "VerticalViewPager"
    }

    override fun isLazyLoad(): Boolean {
        return true
    }

    override fun initData() {
        super.initData()
        //模拟请求数据
        Thread {
            val activity = activity ?: return@Thread
            val ttkkBeans = DataUtil.getTtkkDataFromAssets(activity)
            data.addAll(ttkkBeans)

            mRecyclerView.post { mAdapter.notifyDataSetChanged() }
        }.start()
    }
}
