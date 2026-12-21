package xyz.doikki.videoplayer.ijk

import android.content.Context
import xyz.doikki.videoplayer.player.PlayerFactory

open class IjkPlayerFactory : PlayerFactory<IjkPlayer>() {

    companion object {
        @JvmStatic
        fun create(): IjkPlayerFactory = IjkPlayerFactory()
    }

    override fun createPlayer(context: Context): IjkPlayer = IjkPlayer(context)
}
