package com.example.readerrabbitreading2
import android.net.Uri
import android.util.Log
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import java.util.WeakHashMap

/**
 * All SMK-derived movies play through Media3 ExoPlayer (VideoView silently
 * failed on some devices). One ExoPlayer per PlayerView, replaced on replay.
 */
object VideoHelper {
    private val players = WeakHashMap<PlayerView, ExoPlayer>()

    fun playRaw(view: PlayerView, resId: Int, loop: Boolean = false, onEnd: (() -> Unit)? = null) {
        release(view)
        val player = ExoPlayer.Builder(view.context).build()
        players[view] = player
        view.player = player
        view.useController = false
        player.setMediaItem(MediaItem.fromUri(Uri.parse("android.resource://${view.context.packageName}/$resId")))
        player.repeatMode = if (loop) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) Log.d("RRR2", "video ready resId=$resId dur=${player.duration}ms")
                if (state == Player.STATE_ENDED && !loop) {
                    Log.d("RRR2", "video complete resId=$resId")
                    onEnd?.invoke()
                }
            }
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                Log.w("RRR2", "video error resId=$resId: ${error.message}")
                if (!loop) onEnd?.invoke()
            }
        })
        player.playWhenReady = true
        player.prepare()
        Log.d("RRR2", "video start requested resId=$resId loop=$loop")
    }

    fun pause(view: PlayerView) { players[view]?.pause() }
    fun resume(view: PlayerView) { players[view]?.play() }
    fun release(view: PlayerView) {
        players.remove(view)?.let { runCatching { it.stop(); it.release() } }
        if (view.player != null) view.player = null
    }

    fun raw(name: String): Int = when (name) {
        "opening" -> R.raw.opening; "mainmenu" -> R.raw.mainmenu; "closing" -> R.raw.closing
        "mmexit" -> R.raw.mmexit
        else -> runCatching { R.raw::class.java.getField(name).getInt(null) }
            .getOrElse { throw IllegalArgumentException("Unknown raw video: $name") }
    }
}
