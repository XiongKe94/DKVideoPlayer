package xyz.doikki.dkplayer.fragment.main

import android.content.Intent
import android.os.Build
import android.view.View
import android.widget.Toast
import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.activity.pip.AndroidOPiPActivity
import xyz.doikki.dkplayer.activity.pip.PIPActivity
import xyz.doikki.dkplayer.activity.pip.PIPListActivity
import xyz.doikki.dkplayer.activity.pip.TinyScreenActivity
import xyz.doikki.dkplayer.fragment.BaseFragment

open class PipFragment : BaseFragment(), View.OnClickListener {

    override fun getLayoutResId(): Int {
        return R.layout.fragment_pip
    }

    override fun initView() {
        super.initView()
        findViewById<View>(R.id.btn_pip).setOnClickListener(this)
        findViewById<View>(R.id.btn_pip_in_list).setOnClickListener(this)
        findViewById<View>(R.id.btn_pip_android_o).setOnClickListener(this)
        findViewById<View>(R.id.btn_tiny_screen).setOnClickListener(this)
    }

    override fun onClick(v: View) {
        when (v.id) {
            R.id.btn_pip -> startActivity(Intent(activity, PIPActivity::class.java))
            R.id.btn_pip_in_list -> startActivity(Intent(activity, PIPListActivity::class.java))
            R.id.btn_pip_android_o -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startActivity(Intent(activity, AndroidOPiPActivity::class.java))
            } else {
                Toast.makeText(activity, "Android O required.", Toast.LENGTH_SHORT).show()
            }
            R.id.btn_tiny_screen -> startActivity(Intent(activity, TinyScreenActivity::class.java))
        }
    }
}
