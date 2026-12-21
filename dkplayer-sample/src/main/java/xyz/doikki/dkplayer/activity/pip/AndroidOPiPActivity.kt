package xyz.doikki.dkplayer.activity.pip

import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.util.Rational
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.annotation.DrawableRes
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import xyz.doikki.dkplayer.R
import xyz.doikki.dkplayer.util.DataUtil
import xyz.doikki.videocontroller.StandardVideoController
import xyz.doikki.videoplayer.player.BaseVideoView
import xyz.doikki.videoplayer.player.VideoView

/**
 * Android O PiP demo
 * Created by Doikki on 2018/4/24.
 */
@RequiresApi(api = Build.VERSION_CODES.O)
class AndroidOPiPActivity : AppCompatActivity() {
    companion object {
        /**
         * Intent action for media controls from Picture-in-Picture mode.
         */
        private const val ACTION_MEDIA_CONTROL = "media_control"

        /**
         * Intent extra for media controls from Picture-in-Picture mode.
         */
        private const val EXTRA_CONTROL_TYPE = "control_type"

        /**
         * The request code for play action PendingIntent.
         */
        private const val REQUEST_PLAY = 1

        /**
         * The request code for pause action PendingIntent.
         */
        private const val REQUEST_PAUSE = 2

        /**
         * The request code for replay action PendingIntent.
         */
        private const val REQUEST_REPLAY = 3

        /**
         * The intent extra value for play action.
         */
        private const val CONTROL_TYPE_PLAY = 1

        /**
         * The intent extra value for pause action.
         */
        private const val CONTROL_TYPE_PAUSE = 2

        /**
         * The intent extra value for replay action.
         */
        private const val CONTROL_TYPE_REPLAY = 3
    }

    /**
     * The arguments to be used for Picture-in-Picture mode.
     */
    private val mPictureInPictureParamsBuilder = PictureInPictureParams.Builder()

    /**
     * A [BroadcastReceiver] to receive action item events from Picture-in-Picture mode.
     */
    private var mReceiver: BroadcastReceiver? = null

    private lateinit var mVideoView: VideoView
    private lateinit var mController: StandardVideoController
    private var mWidthPixels = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pip_android_o)
        mVideoView = findViewById(R.id.player)
        mWidthPixels = resources.displayMetrics.widthPixels
        mVideoView.layoutParams = LinearLayout.LayoutParams(mWidthPixels, mWidthPixels * 9 / 16 + 1)

        mVideoView.setUrl(DataUtil.SAMPLE_URL)
        mController = StandardVideoController(this)
        mController.addDefaultControlComponent(getString(R.string.str_pip_android_o), false)
        mVideoView.setVideoController(mController)
        mVideoView.start()
        mVideoView.addOnStateChangeListener(object : BaseVideoView.SimpleOnStateChangeListener() {
            override fun onPlayStateChanged(playState: Int) {
                when (playState) {
                    BaseVideoView.STATE_PAUSED -> updatePictureInPictureActions(
                        R.drawable.dkplayer_ic_action_play_arrow, "播放", CONTROL_TYPE_PLAY, REQUEST_PLAY
                    )
                    BaseVideoView.STATE_PLAYING -> updatePictureInPictureActions(
                        R.drawable.dkplayer_ic_action_pause, "暂停", CONTROL_TYPE_PAUSE, REQUEST_PAUSE
                    )
                    BaseVideoView.STATE_PLAYBACK_COMPLETED -> updatePictureInPictureActions(
                        R.drawable.dkplayer_ic_action_replay, "重新播放", CONTROL_TYPE_REPLAY, REQUEST_REPLAY
                    )
                }
            }
        })
    }

    /**
     * Update the state of pause/resume action item in Picture-in-Picture mode.
     *
     * @param iconId      The icon to be used.
     * @param title       The title text.
     * @param controlType The type of the action. either [CONTROL_TYPE_PLAY] or [CONTROL_TYPE_PAUSE].
     * @param requestCode The request code for the [PendingIntent].
     */
    fun updatePictureInPictureActions(
        @DrawableRes iconId: Int, title: String, controlType: Int, requestCode: Int
    ) {
        val actions = ArrayList<RemoteAction>()

        // This is the PendingIntent that is invoked when a user clicks on the action item.
        // You need to use distinct request codes for play and pause, or the PendingIntent won't
        // be properly updated.
        val intent = PendingIntent.getBroadcast(
            this@AndroidOPiPActivity,
            requestCode,
            Intent(ACTION_MEDIA_CONTROL).putExtra(EXTRA_CONTROL_TYPE, controlType),
            0
        )
        val icon = Icon.createWithResource(this@AndroidOPiPActivity, iconId)
        actions.add(RemoteAction(icon, title, title, intent))

        mPictureInPictureParamsBuilder.setActions(actions)

        // This is how you can update action items (or aspect ratio) for Picture-in-Picture mode.
        // Note this call can happen even when the app is not in PiP mode. In that case, the
        // arguments will be used for at the next call of #enterPictureInPictureMode.
        setPictureInPictureParams(mPictureInPictureParamsBuilder.build())
    }

    fun startFloatWindow(view: View?) {
        val aspectRatio = Rational(16, 9)
        mPictureInPictureParamsBuilder.setAspectRatio(aspectRatio).build()
        enterPictureInPictureMode(mPictureInPictureParamsBuilder.build())
    }

    override fun onStart() {
        super.onStart()
        mVideoView.start()
    }

    override fun onStop() {
        super.onStop()
        mVideoView.release()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (mVideoView.onBackPressed()) return
        super.onBackPressed()
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        Log.d("pip", "onPictureInPictureModeChanged: $isInPictureInPictureMode")
        if (isInPictureInPictureMode) {
            mVideoView.setVideoController(null)
            mVideoView.layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            // Starts receiving events from action items in PiP mode.
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    if (intent == null || ACTION_MEDIA_CONTROL != intent.action) {
                        return
                    }

                    // This is where we are called mBack from Picture-in-Picture action
                    // items.
                    val controlType = intent.getIntExtra(EXTRA_CONTROL_TYPE, 0)
                    when (controlType) {
                        CONTROL_TYPE_PLAY -> mVideoView.start()
                        CONTROL_TYPE_PAUSE -> mVideoView.pause()
                        CONTROL_TYPE_REPLAY -> mVideoView.replay(true)
                    }
                }
            }
            mReceiver = receiver
            registerReceiver(receiver, IntentFilter(ACTION_MEDIA_CONTROL))
        } else {
            // We are out of PiP mode. We can stop receiving events from it.
            mReceiver?.let { unregisterReceiver(it) }
            mReceiver = null
            Log.d("pip", "onPictureInPictureModeChanged: $mVideoView")
            mVideoView.layoutParams = LinearLayout.LayoutParams(
                mWidthPixels,
                mWidthPixels * 9 / 16 + 1
            )
            mVideoView.setVideoController(mController)
            mVideoView.requestLayout()
        }
    }
}
