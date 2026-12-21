/*
 * Copyright (C) 2015 Bilibili
 * Copyright (C) 2015 Zhang Rui <bbcallen@gmail.com>
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package tv.danmaku.ijk.media.player.misc

import android.annotation.TargetApi
import android.media.MediaPlayer
import android.os.Build

class AndroidTrackInfo private constructor(private val mTrackInfo: MediaPlayer.TrackInfo?) : ITrackInfo {

    companion object {
        @JvmStatic
        fun fromMediaPlayer(mp: MediaPlayer): Array<AndroidTrackInfo>? {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN)
                return fromTrackInfo(mp.trackInfo)

            return null
        }

        private fun fromTrackInfo(trackInfos: Array<MediaPlayer.TrackInfo?>?): Array<AndroidTrackInfo>? {
            if (trackInfos == null)
                return null

            return Array(trackInfos.size) { AndroidTrackInfo(trackInfos[it]) }
        }
    }

    @TargetApi(Build.VERSION_CODES.KITKAT)
    override fun getFormat(): IMediaFormat? {
        val trackInfo = mTrackInfo ?: return null

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.KITKAT)
            return null

        val mediaFormat = trackInfo.format ?: return null
        return AndroidMediaFormat(mediaFormat)
    }

    @TargetApi(Build.VERSION_CODES.JELLY_BEAN)
    override fun getLanguage(): String? {
        val trackInfo = mTrackInfo ?: return "und"
        return trackInfo.language
    }

    @TargetApi(Build.VERSION_CODES.JELLY_BEAN)
    override fun getTrackType(): Int {
        val trackInfo = mTrackInfo ?: return ITrackInfo.MEDIA_TRACK_TYPE_UNKNOWN
        return trackInfo.trackType
    }

    @TargetApi(Build.VERSION_CODES.JELLY_BEAN)
    override fun toString(): String = "${javaClass.simpleName}{$mTrackInfo}"

    @TargetApi(Build.VERSION_CODES.JELLY_BEAN)
    override fun getInfoInline(): String = mTrackInfo.toString()
}
