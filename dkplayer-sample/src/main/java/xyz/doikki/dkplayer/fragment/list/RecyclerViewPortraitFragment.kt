package xyz.doikki.dkplayer.fragment.list

import xyz.doikki.dkplayer.util.Utils
import xyz.doikki.dkplayer.widget.controller.PortraitWhenFullScreenController
import xyz.doikki.videocontroller.component.CompleteView
import xyz.doikki.videocontroller.component.ErrorView
import xyz.doikki.videocontroller.component.GestureView
import xyz.doikki.videocontroller.component.TitleView
import xyz.doikki.videoplayer.player.BaseVideoView
import xyz.doikki.videoplayer.player.VideoView

/**
 * 全屏后手动横屏，并不完美，仅做参考
 */
open class RecyclerViewPortraitFragment : RecyclerViewAutoPlayFragment() {

    override fun initVideoView() {
        mVideoView = VideoView(requireActivity())
        mVideoView.setOnStateChangeListener(object : BaseVideoView.SimpleOnStateChangeListener() {
            override fun onPlayStateChanged(playState: Int) {
                if (playState == BaseVideoView.STATE_IDLE) {
                    Utils.removeViewFormParent(mVideoView)
                    mLastPos = mCurPos
                    mCurPos = -1
                }
            }
        })
        mController = PortraitWhenFullScreenController(requireActivity())
        mErrorView = ErrorView(requireActivity())
        mController.addControlComponent(mErrorView)
        mCompleteView = CompleteView(requireActivity())
        mController.addControlComponent(mCompleteView)
        mTitleView = TitleView(requireActivity())
        mController.addControlComponent(mTitleView)
        mController.addControlComponent(GestureView(requireActivity()))
        mController.setEnableOrientation(true)
        mVideoView.setVideoController(mController)
    }

    override fun onItemChildClick(position: Int) {
        mVideoView.startFullScreen()
        super.onItemChildClick(position)
    }
}
