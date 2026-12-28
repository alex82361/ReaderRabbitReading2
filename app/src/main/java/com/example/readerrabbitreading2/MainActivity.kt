package com.example.readerrabbitreading2
import android.content.Intent
import android.os.Bundle
import android.view.MotionEvent
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.ui.PlayerView
import com.example.readerrabbitreading2.game.HubActivity
/** Original: Opening (opening.smk). Tap / video end -> MainMenu. */
class MainActivity : AppCompatActivity() {
    private var hubStarted = false
    override fun onCreate(s: Bundle?) {
        super.onCreate(s); setContentView(R.layout.activity_main)
        val pv = findViewById<PlayerView>(R.id.video)
        VideoHelper.playRaw(pv, R.raw.opening) { goHub() }
        // Tap = skip the opening.
        pv.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_UP) goHub()
            true
        }
    }
    override fun onPause() {
        VideoHelper.pause(findViewById<PlayerView>(R.id.video))
        super.onPause()
    }
    override fun onDestroy() {
        VideoHelper.release(findViewById<PlayerView>(R.id.video))
        super.onDestroy()
    }
    private fun goHub() {
        // Tap and video-completion can both fire; launch the hub only once.
        if (hubStarted) return; hubStarted = true
        startActivity(Intent(this, HubActivity::class.java)); finish()
    }
}
