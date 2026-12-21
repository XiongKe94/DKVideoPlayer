package tv.danmaku.ijk.media.player.ffmpeg

class FFmpegApi {
    companion object {
        @JvmStatic
        external fun av_base64_encode(`in`: ByteArray?): String?
    }
}
