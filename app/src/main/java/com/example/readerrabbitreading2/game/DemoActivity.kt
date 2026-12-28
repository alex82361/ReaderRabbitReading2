package com.example.readerrabbitreading2.game
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.ui.PlayerView
import com.example.readerrabbitreading2.R
import com.example.readerrabbitreading2.VideoHelper
/** Original demo playback: <prefix>trans.smk then <prefix>demoN.smk (N=1..4). */
class DemoActivity : AppCompatActivity() {
    private var queue: MutableList<Int> = mutableListOf()
    override fun onCreate(s: Bundle?) {
        super.onCreate(s); setContentView(R.layout.activity_demo)
        val pv = findViewById<PlayerView>(R.id.video)
        val prefixes = listOf("wm", "mp", "vp", "ad")
        val grid = findViewById<LinearLayout>(R.id.demos)
        for ((pi, p) in prefixes.withIndex()) {
            for (n in 1..4) {
                val b = Button(this).apply { text = "${p.uppercase()} Demo $n" }
                b.setOnClickListener {
                    queue = mutableListOf(VideoHelper.raw("${p}trans"), VideoHelper.raw("${p}demo$n"))
                    playNext(pv)
                }; grid.addView(b)
            }
        }
    }
    override fun onPause() {
        VideoHelper.pause(findViewById<PlayerView>(R.id.video))
        super.onPause()
    }
    override fun onResume() {
        super.onResume()
        VideoHelper.resume(findViewById<PlayerView>(R.id.video))
    }
    private fun playNext(pv: PlayerView) {
        if (queue.isEmpty()) { finish(); return }
        VideoHelper.playRaw(pv, queue.removeAt(0)) { playNext(pv) }
    }
}
