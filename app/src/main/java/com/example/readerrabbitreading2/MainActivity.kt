package com.example.readerrabbitreading2
import android.content.Intent
import android.os.Bundle
import android.widget.VideoView
import androidx.appcompat.app.AppCompatActivity
import com.example.readerrabbitreading2.game.HubActivity
/** Original: Opening (opening.smk). Tap / video end -> MainMenu. */
class MainActivity : AppCompatActivity() {
    override fun onCreate(s: Bundle?) {
        super.onCreate(s); setContentView(R.layout.activity_main)
        val vv = findViewById<VideoView>(R.id.video)
        VideoHelper.playRaw(vv, R.raw.opening) { goHub() }
        vv.setOnClickListener { goHub() }
    }
    private fun goHub() { startActivity(Intent(this, HubActivity::class.java)); finish() }
}
