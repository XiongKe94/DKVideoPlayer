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

package tv.danmaku.ijk.media.player

import android.annotation.TargetApi
import android.content.Context
import android.net.Uri
import android.os.Build
import android.view.Surface
import android.view.SurfaceHolder
import java.io.FileDescriptor
import java.io.IOException
import tv.danmaku.ijk.media.player.misc.IMediaDataSource
import tv.danmaku.ijk.media.player.misc.ITrackInfo

@Suppress("OVERRIDE_DEPRECATION", "DEPRECATION")
open class MediaPlayerProxy(@JvmField protected val mBackEndMediaPlayer: IMediaPlayer) : IMediaPlayer {

    open fun getInternalMediaPlayer(): IMediaPlayer = mBackEndMediaPlayer

    override fun setDisplay(sh: SurfaceHolder?) {
        mBackEndMediaPlayer.setDisplay(sh)
    }

    @TargetApi(Build.VERSION_CODES.ICE_CREAM_SANDWICH)
    override fun setSurface(surface: Surface?) {
        mBackEndMediaPlayer.setSurface(surface)
    }

    @Throws(IOException::class, IllegalArgumentException::class, SecurityException::class, IllegalStateException::class)
    override fun setDataSource(context: Context, uri: Uri) {
        mBackEndMediaPlayer.setDataSource(context, uri)
    }

    @TargetApi(Build.VERSION_CODES.ICE_CREAM_SANDWICH)
    @Throws(IOException::class, IllegalArgumentException::class, SecurityException::class, IllegalStateException::class)
    override fun setDataSource(context: Context, uri: Uri, headers: Map<String, String>?) {
        mBackEndMediaPlayer.setDataSource(context, uri, headers)
    }

    @Throws(IOException::class, IllegalArgumentException::class, IllegalStateException::class)
    override fun setDataSource(fd: FileDescriptor) {
        mBackEndMediaPlayer.setDataSource(fd)
    }

    @Throws(IOException::class, IllegalArgumentException::class, SecurityException::class, IllegalStateException::class)
    override fun setDataSource(path: String) {
        mBackEndMediaPlayer.setDataSource(path)
    }

    override fun setDataSource(mediaDataSource: IMediaDataSource) {
        mBackEndMediaPlayer.setDataSource(mediaDataSource)
    }

    override fun getDataSource(): String? = mBackEndMediaPlayer.getDataSource()

    @Throws(IllegalStateException::class)
    override fun prepareAsync() {
        mBackEndMediaPlayer.prepareAsync()
    }

    @Throws(IllegalStateException::class)
    override fun start() {
        mBackEndMediaPlayer.start()
    }

    @Throws(IllegalStateException::class)
    override fun stop() {
        mBackEndMediaPlayer.stop()
    }

    @Throws(IllegalStateException::class)
    override fun pause() {
        mBackEndMediaPlayer.pause()
    }

    override fun setScreenOnWhilePlaying(screenOn: Boolean) {
        mBackEndMediaPlayer.setScreenOnWhilePlaying(screenOn)
    }

    override fun getVideoWidth(): Int = mBackEndMediaPlayer.getVideoWidth()

    override fun getVideoHeight(): Int = mBackEndMediaPlayer.getVideoHeight()

    override fun isPlaying(): Boolean = mBackEndMediaPlayer.isPlaying()

    @Throws(IllegalStateException::class)
    override fun seekTo(msec: Long) {
        mBackEndMediaPlayer.seekTo(msec)
    }

    override fun getCurrentPosition(): Long = mBackEndMediaPlayer.getCurrentPosition()

    override fun getDuration(): Long = mBackEndMediaPlayer.getDuration()

    override fun release() {
        mBackEndMediaPlayer.release()
    }

    override fun reset() {
        mBackEndMediaPlayer.reset()
    }

    override fun setVolume(leftVolume: Float, rightVolume: Float) {
        mBackEndMediaPlayer.setVolume(leftVolume, rightVolume)
    }

    override fun getAudioSessionId(): Int = mBackEndMediaPlayer.getAudioSessionId()

    override fun getMediaInfo(): MediaInfo? = mBackEndMediaPlayer.getMediaInfo()

    override fun setLogEnabled(enable: Boolean) {
    }

    override fun isPlayable(): Boolean = false

    override fun setOnPreparedListener(listener: IMediaPlayer.OnPreparedListener?) {
        mBackEndMediaPlayer.setOnPreparedListener(listener?.let { finalListener ->
            IMediaPlayer.OnPreparedListener { finalListener.onPrepared(this@MediaPlayerProxy) }
        })
    }

    override fun setOnCompletionListener(listener: IMediaPlayer.OnCompletionListener?) {
        mBackEndMediaPlayer.setOnCompletionListener(listener?.let { finalListener ->
            IMediaPlayer.OnCompletionListener { finalListener.onCompletion(this@MediaPlayerProxy) }
        })
    }

    override fun setOnBufferingUpdateListener(listener: IMediaPlayer.OnBufferingUpdateListener?) {
        mBackEndMediaPlayer.setOnBufferingUpdateListener(listener?.let { finalListener ->
            IMediaPlayer.OnBufferingUpdateListener { _, percent ->
                finalListener.onBufferingUpdate(this@MediaPlayerProxy, percent)
            }
        })
    }

    override fun setOnSeekCompleteListener(listener: IMediaPlayer.OnSeekCompleteListener?) {
        mBackEndMediaPlayer.setOnSeekCompleteListener(listener?.let { finalListener ->
            IMediaPlayer.OnSeekCompleteListener { finalListener.onSeekComplete(this@MediaPlayerProxy) }
        })
    }

    override fun setOnVideoSizeChangedListener(listener: IMediaPlayer.OnVideoSizeChangedListener?) {
        mBackEndMediaPlayer.setOnVideoSizeChangedListener(listener?.let { finalListener ->
            IMediaPlayer.OnVideoSizeChangedListener { _, width, height, sar_num, sar_den ->
                finalListener.onVideoSizeChanged(this@MediaPlayerProxy, width, height, sar_num, sar_den)
            }
        })
    }

    override fun setOnErrorListener(listener: IMediaPlayer.OnErrorListener?) {
        mBackEndMediaPlayer.setOnErrorListener(listener?.let { finalListener ->
            IMediaPlayer.OnErrorListener { _, what, extra ->
                finalListener.onError(this@MediaPlayerProxy, what, extra)
            }
        })
    }

    override fun setOnInfoListener(listener: IMediaPlayer.OnInfoListener?) {
        mBackEndMediaPlayer.setOnInfoListener(listener?.let { finalListener ->
            IMediaPlayer.OnInfoListener { _, what, extra ->
                finalListener.onInfo(this@MediaPlayerProxy, what, extra)
            }
        })
    }

    override fun setOnTimedTextListener(listener: IMediaPlayer.OnTimedTextListener?) {
        mBackEndMediaPlayer.setOnTimedTextListener(listener?.let { finalListener ->
            IMediaPlayer.OnTimedTextListener { _, text ->
                finalListener.onTimedText(this@MediaPlayerProxy, text)
            }
        })
    }

    override fun setAudioStreamType(streamtype: Int) {
        mBackEndMediaPlayer.setAudioStreamType(streamtype)
    }

    override fun setKeepInBackground(keepInBackground: Boolean) {
        mBackEndMediaPlayer.setKeepInBackground(keepInBackground)
    }

    override fun getVideoSarNum(): Int = mBackEndMediaPlayer.getVideoSarNum()

    override fun getVideoSarDen(): Int = mBackEndMediaPlayer.getVideoSarDen()

    override fun setWakeMode(context: Context, mode: Int) {
        mBackEndMediaPlayer.setWakeMode(context, mode)
    }

    override fun getTrackInfo(): Array<out ITrackInfo>? = mBackEndMediaPlayer.getTrackInfo()

    override fun setLooping(looping: Boolean) {
        mBackEndMediaPlayer.setLooping(looping)
    }

    override fun isLooping(): Boolean = mBackEndMediaPlayer.isLooping()
}
