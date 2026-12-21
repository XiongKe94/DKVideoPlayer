package xyz.doikki.dkplayer.widget.render.gl2

import java.io.Serializable

class Resolution(private val width: Int, private val height: Int) : Serializable {

    fun width(): Int = width

    fun height(): Int = height

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || javaClass != other.javaClass) return false
        val that = other as Resolution
        if (height != that.height) return false
        return width == that.width
    }

    override fun hashCode(): Int {
        var result = width
        result = 31 * result + height
        return result
    }
}
