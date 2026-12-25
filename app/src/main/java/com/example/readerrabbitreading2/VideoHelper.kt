package com.example.readerrabbitreading2
import android.widget.VideoView
import android.net.Uri
object VideoHelper {
    fun playRaw(vv: VideoView, resId: Int, loop: Boolean = false, onEnd: (() -> Unit)? = null) {
        vv.setVideoURI(Uri.parse("android.resource://com.example.readerrabbitreading2/$resId"))
        vv.setOnCompletionListener { if (loop) vv.start() else onEnd?.invoke() }
        vv.start()
    }
    fun raw(name: String): Int = when (name) {
        "opening" -> R.raw.opening; "mainmenu" -> R.raw.mainmenu; "closing" -> R.raw.closing
        "mmexit" -> R.raw.mmexit; "mv107a" -> R.raw.mv107a
        else -> runCatching { R.raw::class.java.getField(name).getInt(null) }.getOrDefault(R.raw.opening)
    }
}
