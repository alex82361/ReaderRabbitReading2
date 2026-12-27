package com.example.readerrabbitreading2
import android.content.Intent
import android.os.Bundle
import android.view.MotionEvent
import android.widget.VideoView
import androidx.appcompat.app.AppCompatActivity
import com.example.readerrabbitreading2.game.HubActivity
/** Original: Opening (opening.smk). Tap / video end -> MainMenu. */
class MainActivity : AppCompatActivity() {
    private var hubStarted = false
    override fun onCreate(s: Bundle?) {
        super.onCreate(s); setContentView(R.layout.activity_main)
        val vv = findViewById<VideoView>(R.id.video)
        VideoHelper.playRaw(vv, R.raw.opening) { goHub() }
        // VideoView consumes touches for its (absent) controller, so an
        // OnClickListener alone never fires on some devices. Tap = skip.
        vv.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_UP) goHub()
            true
        }
    }
    override fun onPause() {
        VideoHelper.pause(findViewById<VideoView>(R.id.video))
        super.onPause()
    }
    private fun goHub() {
        // Tap and video-completion can both fire; launch the hub only once.
        if (hubStarted) return; hubStarted = true
        startActivity(Intent(this, HubActivity::class.java)); finish()
    }
}
