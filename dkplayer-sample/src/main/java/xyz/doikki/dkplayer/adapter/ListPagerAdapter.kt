package xyz.doikki.dkplayer.adapter

import androidx.collection.SparseArrayCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.FragmentStatePagerAdapter
import xyz.doikki.dkplayer.fragment.list.ListViewFragment
import xyz.doikki.dkplayer.fragment.list.RecyclerViewAutoPlayFragment
import xyz.doikki.dkplayer.fragment.list.RecyclerViewFragment
import xyz.doikki.dkplayer.fragment.list.RecyclerViewPortraitFragment
import xyz.doikki.dkplayer.fragment.list.SeamlessPlayFragment
import xyz.doikki.dkplayer.fragment.list.TtkkListFragment

/**
 * List主页适配器
 * Created by Doikki on 2018/1/3.
 */
class ListPagerAdapter(fm: FragmentManager, private val mTitles: List<String>) :
    FragmentStatePagerAdapter(fm, FragmentStatePagerAdapter.BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT) {

    private val mFragments = SparseArrayCompat<Fragment>()

    override fun getItem(position: Int): Fragment {
        var fragment = mFragments.get(position)
        if (fragment == null) {
            fragment = when (position) {
                1 -> RecyclerViewFragment()
                2 -> RecyclerViewAutoPlayFragment()
                3 -> TtkkListFragment()
                4 -> SeamlessPlayFragment()
                5 -> RecyclerViewPortraitFragment()
                else -> ListViewFragment()
            }
            mFragments.put(position, fragment)
        }
        return fragment
    }

    override fun getCount(): Int {
        return mTitles.size
    }

    override fun getPageTitle(position: Int): CharSequence? {
        return mTitles[position]
    }
}
