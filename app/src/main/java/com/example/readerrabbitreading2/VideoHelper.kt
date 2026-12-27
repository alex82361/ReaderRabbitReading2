package com.example.readerrabbitreading2
import android.util.Log
import android.widget.VideoView
import android.net.Uri
object VideoHelper {
    fun playRaw(vv: VideoView, resId: Int, loop: Boolean = false, onEnd: (() -> Unit)? = null) {
        var ended = false
        val endOnce: () -> Unit = {
            if (!ended) { ended = true; onEnd?.invoke() }
        }
        vv.setVideoURI(Uri.parse("android.resource://com.example.readerrabbitreading2/$resId"))
        vv.setOnCompletionListener { if (loop) vv.start() else endOnce() }
        vv.setOnErrorListener { _, what, extra ->
            Log.w("VideoHelper", "VideoView error what=$what extra=$extra resId=$resId")
            if (!loop) endOnce()
            true
        }
        vv.start()
    }
    /** Pause playback (call from onPause so menu/game audio does not play underneath another screen). */
    fun pause(vv: VideoView) { runCatching { vv.pause() } }
    /** Resume a paused VideoView (call from onResume). Harmless if nothing was loaded. */
    fun resume(vv: VideoView) { runCatching { vv.start() } }
    fun raw(name: String): Int = when (name) {
        "opening" -> R.raw.opening; "mainmenu" -> R.raw.mainmenu; "closing" -> R.raw.closing
        "mmexit" -> R.raw.mmexit
        else -> runCatching { R.raw::class.java.getField(name).getInt(null) }
            .getOrElse { throw IllegalArgumentException("Unknown raw video: $name") }
    }
}
