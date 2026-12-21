package xyz.doikki.dkplayer.activity

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.media.MediaCodecList
import android.os.Build
import android.util.TypedValue
import android.view.View
import android.widget.ScrollView
import android.widget.TextView
import xyz.doikki.videoplayer.player.VideoView
import xyz.doikki.videoplayer.util.PlayerUtils
import java.io.BufferedReader
import java.io.FileReader
import java.io.IOException

/**
 * CPU信息
 */
class CpuInfoActivity : BaseActivity<VideoView>() {

    companion object {
        @JvmStatic
        fun start(context: Context) {
            context.startActivity(Intent(context, CpuInfoActivity::class.java))
        }
    }

    private var mCpuInfo: TextView? = null

    override fun getContentView(): View? {
        val scrollView = ScrollView(this)
        scrollView.setPadding(PlayerUtils.dp2px(this, 20f), 0, 0, 0)
        val cpuInfo = TextView(this)
        cpuInfo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        cpuInfo.setTextColor(Color.BLACK)
        scrollView.addView(cpuInfo)
        mCpuInfo = cpuInfo
        return scrollView
    }

    @Suppress("DEPRECATION")
    override fun initView() {
        super.initView()
        val sb = StringBuilder()
        sb.append("\n\n")

        sb.append("===================\n")
        sb.append(Build.MANUFACTURER).append(" ").append(Build.MODEL).append("\n")
        sb.append("===================\n\n")

        sb.append("===== CPU =====\n\n")

        try {
            val fr = FileReader("/proc/cpuinfo")
            val br = BufferedReader(fr)
            var str: String? = br.readLine()
            while (str != null) {
                sb.append(str).append("\n")
                str = br.readLine()
            }
            br.close()
        } catch (e: IOException) {
            //ignore
        }

        sb.append("\n")

        sb.append("===== ABI =====\n\n")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            val abis = Build.SUPPORTED_ABIS
            for (i in abis.indices) {
                sb.append("CPU ABI").append(i).append(":").append(abis[i]).append("\n")
            }
        }

        sb.append("\n")
        sb.append("===== Codecs =====\n\n")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
            val numCodecs = MediaCodecList.getCodecCount()
            for (i in 0 until numCodecs) {
                val codecInfo = MediaCodecList.getCodecInfoAt(i)
                val types = codecInfo.supportedTypes
                for (type in types) {
                    sb.append(type).append("\n")
                    sb.append(codecInfo.name).append("\n\n")
                }
            }
        }

        mCpuInfo?.text = sb.toString()
    }
}
