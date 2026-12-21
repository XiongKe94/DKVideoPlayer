package tv.danmaku.ijk.media.player

import android.annotation.TargetApi
import android.media.MediaCodecInfo
import android.media.MediaCodecInfo.CodecProfileLevel
import android.os.Build
import android.util.Log
import java.util.Locale
import java.util.TreeMap

class IjkMediaCodecInfo {
    companion object {
        private const val TAG = "IjkMediaCodecInfo"

        const val RANK_MAX = 1000
        const val RANK_TESTED = 800
        const val RANK_ACCEPTABLE = 700
        const val RANK_LAST_CHANCE = 600
        const val RANK_SECURE = 300
        const val RANK_SOFTWARE = 200
        const val RANK_NON_STANDARD = 100
        const val RANK_NO_SENSE = 0

        private var sKnownCodecList: MutableMap<String, Int>? = null

        private fun getKnownCodecList(): Map<String, Int> = synchronized(IjkMediaCodecInfo::class.java) {
            sKnownCodecList?.let { return it }

            val list = TreeMap<String, Int>(String.CASE_INSENSITIVE_ORDER)
            sKnownCodecList = list

            // ----- Nvidia -----
            // Tegra3
            // Nexus 7 (2012)
            // Tegra K1
            // Nexus 9
            list["OMX.Nvidia.h264.decode"] = RANK_TESTED
            list["OMX.Nvidia.h264.decode.secure"] = RANK_SECURE

            // ----- Intel -----
            // Atom Z3735
            // Teclast X98 Air
            list["OMX.Intel.hw_vd.h264"] = RANK_TESTED + 1
            // Atom Z2560
            // Dell Venue 7 3730
            list["OMX.Intel.VideoDecoder.AVC"] = RANK_TESTED

            // ----- Qualcomm -----
            // MSM8260
            // Xiaomi MI 1S
            list["OMX.qcom.video.decoder.avc"] = RANK_TESTED
            list["OMX.ittiam.video.decoder.avc"] = RANK_NO_SENSE

            // ----- Samsung -----
            // Exynos 3110
            // Nexus S
            list["OMX.SEC.avc.dec"] = RANK_TESTED
            list["OMX.SEC.AVC.Decoder"] = RANK_TESTED - 1
            // OMX.SEC.avcdec doesn't reorder output pictures on GT-9100
            list["OMX.SEC.avcdec"] = RANK_TESTED - 2
            list["OMX.SEC.avc.sw.dec"] = RANK_SOFTWARE
            // Exynos 5 ?
            list["OMX.Exynos.avc.dec"] = RANK_TESTED
            list["OMX.Exynos.AVC.Decoder"] = RANK_TESTED - 1

            // ------ Huawei hisilicon ------
            // Kirin 910, Mali 450 MP
            // Huawei HONOR 3C (H30-L01)
            list["OMX.k3.video.decoder.avc"] = RANK_TESTED
            // Kirin 920, Mali T624
            // Huawei HONOR 6
            list["OMX.IMG.MSVDX.Decoder.AVC"] = RANK_TESTED

            // ----- TI -----
            // TI OMAP4460
            // Galaxy Nexus
            list["OMX.TI.DUCATI1.VIDEO.DECODER"] = RANK_TESTED

            // ------ RockChip ------
            // Youku TVBox
            list["OMX.rk.video_decoder.avc"] = RANK_TESTED

            // ------ AMLogic -----
            // MiBox1, 1s, 2
            list["OMX.amlogic.avc.decoder.awesome"] = RANK_TESTED

            // ------ Marvell ------
            // Lenovo A788t
            list["OMX.MARVELL.VIDEO.HW.CODA7542DECODER"] = RANK_TESTED
            list["OMX.MARVELL.VIDEO.H264DECODER"] = RANK_SOFTWARE

            // ----- TODO: need test -----
            list.remove("OMX.Action.Video.Decoder")
            list.remove("OMX.allwinner.video.decoder.avc")
            list.remove("OMX.BRCM.vc4.decoder.avc")
            list.remove("OMX.brcm.video.h264.hw.decoder")
            list.remove("OMX.brcm.video.h264.decoder")
            list.remove("OMX.cosmo.video.decoder.avc")
            list.remove("OMX.duos.h264.decoder")
            list.remove("OMX.hantro.81x0.video.decoder")
            list.remove("OMX.hantro.G1.video.decoder")
            list.remove("OMX.hisi.video.decoder")
            list.remove("OMX.LG.decoder.video.avc")
            list.remove("OMX.MS.AVC.Decoder")
            list.remove("OMX.RENESAS.VIDEO.DECODER.H264")
            list.remove("OMX.RTK.video.decoder")
            list.remove("OMX.sprd.h264.decoder")
            list.remove("OMX.ST.VFM.H264Dec")
            list.remove("OMX.vpu.video_decoder.avc")
            list.remove("OMX.WMT.decoder.avc")

            // Really ?
            list.remove("OMX.bluestacks.hw.decoder")

            // ---------------
            // Useless codec
            // ----- google -----
            list["OMX.google.h264.decoder"] = RANK_SOFTWARE
            list["OMX.google.h264.lc.decoder"] = RANK_SOFTWARE
            // ----- huawei k920 -----
            list["OMX.k3.ffmpeg.decoder"] = RANK_SOFTWARE
            list["OMX.ffmpeg.video.decoder"] = RANK_SOFTWARE
            // ----- unknown -----
            list["OMX.sprd.soft.h264.decoder"] = RANK_SOFTWARE

            list
        }

        @JvmStatic
        @TargetApi(Build.VERSION_CODES.JELLY_BEAN)
        fun setupCandidate(codecInfo: MediaCodecInfo?, mimeType: String?): IjkMediaCodecInfo? {
            if (codecInfo == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.JELLY_BEAN)
                return null

            val codecName: String? = codecInfo.name
            if (codecName.isNullOrEmpty())
                return null

            val name = codecName.lowercase(Locale.US)
            val rank = when {
                !name.startsWith("omx.") -> RANK_NON_STANDARD
                name.startsWith("omx.pv") -> RANK_SOFTWARE
                name.startsWith("omx.google.") -> RANK_SOFTWARE
                name.startsWith("omx.ffmpeg.") -> RANK_SOFTWARE
                name.startsWith("omx.k3.ffmpeg.") -> RANK_SOFTWARE
                name.startsWith("omx.avcodec.") -> RANK_SOFTWARE
                // unknown codec in qualcomm SoC
                name.startsWith("omx.ittiam.") -> RANK_NO_SENSE
                name.startsWith("omx.mtk.") -> {
                    // 1. MTK only works on 4.3 and above
                    // 2. MTK works on MIUI 6 (4.2.1)
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.JELLY_BEAN_MR2)
                        RANK_NO_SENSE
                    else
                        RANK_TESTED
                }
                else -> getKnownCodecList()[name] ?: try {
                    val cap: MediaCodecInfo.CodecCapabilities? = codecInfo.getCapabilitiesForType(mimeType)
                    if (cap != null)
                        RANK_ACCEPTABLE
                    else
                        RANK_LAST_CHANCE
                } catch (e: Throwable) {
                    RANK_LAST_CHANCE
                }
            }

            return IjkMediaCodecInfo().apply {
                mCodecInfo = codecInfo
                mRank = rank
                mMimeType = mimeType
            }
        }

        @JvmStatic
        fun getProfileLevelName(profile: Int, level: Int): String =
            String.format(
                Locale.US, " %s Profile Level %s (%d,%d)",
                getProfileName(profile), getLevelName(level), profile, level
            )

        @JvmStatic
        fun getProfileName(profile: Int): String = when (profile) {
            CodecProfileLevel.AVCProfileBaseline -> "Baseline"
            CodecProfileLevel.AVCProfileMain -> "Main"
            CodecProfileLevel.AVCProfileExtended -> "Extends"
            CodecProfileLevel.AVCProfileHigh -> "High"
            CodecProfileLevel.AVCProfileHigh10 -> "High10"
            CodecProfileLevel.AVCProfileHigh422 -> "High422"
            CodecProfileLevel.AVCProfileHigh444 -> "High444"
            else -> "Unknown"
        }

        @JvmStatic
        fun getLevelName(level: Int): String = when (level) {
            CodecProfileLevel.AVCLevel1 -> "1"
            CodecProfileLevel.AVCLevel1b -> "1b"
            CodecProfileLevel.AVCLevel11 -> "11"
            CodecProfileLevel.AVCLevel12 -> "12"
            CodecProfileLevel.AVCLevel13 -> "13"
            CodecProfileLevel.AVCLevel2 -> "2"
            CodecProfileLevel.AVCLevel21 -> "21"
            CodecProfileLevel.AVCLevel22 -> "22"
            CodecProfileLevel.AVCLevel3 -> "3"
            CodecProfileLevel.AVCLevel31 -> "31"
            CodecProfileLevel.AVCLevel32 -> "32"
            CodecProfileLevel.AVCLevel4 -> "4"
            CodecProfileLevel.AVCLevel41 -> "41"
            CodecProfileLevel.AVCLevel42 -> "42"
            CodecProfileLevel.AVCLevel5 -> "5"
            CodecProfileLevel.AVCLevel51 -> "51"
            65536 -> "52" // CodecProfileLevel.AVCLevel52:
            else -> "0"
        }
    }

    @JvmField
    var mCodecInfo: MediaCodecInfo? = null

    @JvmField
    var mRank: Int = 0

    @JvmField
    var mMimeType: String? = null

    @TargetApi(Build.VERSION_CODES.JELLY_BEAN)
    fun dumpProfileLevels(mimeType: String?) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.JELLY_BEAN)
            return

        try {
            val caps = mCodecInfo!!.getCapabilitiesForType(mimeType)
            var maxProfile = 0
            var maxLevel = 0
            val profileLevels: Array<CodecProfileLevel?>? = caps?.profileLevels
            if (profileLevels != null) {
                for (profileLevel in profileLevels) {
                    if (profileLevel == null)
                        continue

                    maxProfile = maxOf(maxProfile, profileLevel.profile)
                    maxLevel = maxOf(maxLevel, profileLevel.level)
                }
            }

            Log.i(TAG, String.format(Locale.US, "%s", getProfileLevelName(maxProfile, maxLevel)))
        } catch (e: Throwable) {
            Log.i(TAG, "profile-level: exception")
        }
    }
}
