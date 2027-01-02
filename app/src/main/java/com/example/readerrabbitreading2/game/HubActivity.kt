package com.example.readerrabbitreading2.game
import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.ui.PlayerView
import com.example.readerrabbitreading2.R
import com.example.readerrabbitreading2.VideoHelper
/** Original: MainMenu (mainmenu.smk) + LevelsSet / ScoreKeeper. */
class HubActivity : AppCompatActivity() {
    override fun onCreate(s: Bundle?) {
        super.onCreate(s); setContentView(R.layout.activity_hub)
        VideoHelper.playRaw(findViewById<PlayerView>(R.id.video), R.raw.mainmenu, loop = true)
        fun open(code: String) {
            // WordMine level 1 (drills) now has a dedicated faithful activity.
            val lvl = getSharedPreferences("score", MODE_PRIVATE).getInt("level_$code", 1)
            if (code == "WM") startActivity(Intent(this, WmGameActivity::class.java))
            else if (code == "VP") startActivity(Intent(this, VpGameActivity::class.java))
            else if (code == "AD") startActivity(Intent(this, AdGameActivity::class.java))
            else if (code == "MP") startActivity(Intent(this, MpGameActivity::class.java))
            else startActivity(Intent(this, PlayActivity::class.java).putExtra("CODE", code))
        }
        findViewById<Button>(R.id.btn_wm).setOnClickListener { open("WM") }
        findViewById<Button>(R.id.btn_mp).setOnClickListener { open("MP") }
        findViewById<Button>(R.id.btn_vp).setOnClickListener { open("VP") }
        findViewById<Button>(R.id.btn_ad).setOnClickListener { open("AD") }
        findViewById<Button>(R.id.btn_demos).setOnClickListener {
            startActivity(Intent(this, DemoActivity::class.java)) }
        findViewById<Button>(R.id.btn_exit).setOnClickListener {
            VideoHelper.playRaw(findViewById<PlayerView>(R.id.video), R.raw.mmexit) { finish() } }
        val prefs = getSharedPreferences("score", MODE_PRIVATE)
        updateScore()
    }
    override fun onResume() {
        super.onResume()
        // Resume the looping menu video after returning from a game/demo.
        VideoHelper.resume(findViewById<PlayerView>(R.id.video))
        updateScore()
    }
    override fun onPause() {
        // Stop menu video/audio while a game or demo is in front.
        VideoHelper.pause(findViewById<PlayerView>(R.id.video))
        super.onPause()
    }
    private fun updateScore() {
        val prefs = getSharedPreferences("score", MODE_PRIVATE)
        findViewById<TextView>(R.id.score).text = "Score: ${prefs.getInt("score", 0)}  Levels — WM ${prefs.getInt("level_WM", 1)} · MP ${prefs.getInt("level_MP", 1)} · VP ${prefs.getInt("level_VP", 1)} · AD ${prefs.getInt("level_AD", 1)}"
    }
}
