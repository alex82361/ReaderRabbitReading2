package com.example.readerrabbitreading2.game

import android.media.MediaPlayer
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.GridLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.readerrabbitreading2.R

/**
 * Word Play (VP), rebuilt from the original demo (RSC__VPDEMO1.SMK):
 * a fisherman fishes; fish swim by and the player catches the fish whose
 * word is spoken. Audio-only prompt (VPDB speech), 4 fish from the current
 * page of 20 VPDB words, wrong cast replays the prompt, 5 catches finish
 * the page. Data: VPDB.RSC word pages + original per-word audio.
 */
class VpGameActivity : AppCompatActivity() {
    private lateinit var prompt: TextView
    private lateinit var status: TextView
    private lateinit var replayBtn: Button
    private lateinit var grid: GridLayout
    private lateinit var videoView: PlayerView
    private var player: ExoPlayer? = null
    private var mp: MediaPlayer? = null
    private var correct = 0
    private var page = 0
    private var locked = false
    private var promptAudio: String? = null
    private var correctWord = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_play)
        findViewById<TextView>(R.id.title).text = "Word Play (VP)"
        prompt = findViewById(R.id.prompt)
        status = findViewById(R.id.status)
        replayBtn = findViewById(R.id.replay)
        grid = findViewById(R.id.choices)
        videoView = findViewById(R.id.video)
        prompt.text = "🎣 Listen, then catch the fish!"
        playVideo(R.raw.vptrans, after = { playVideo(R.raw.vpdemo1, after = ::nextRound) })
        replayBtn.setOnClickListener { speakRaw(promptAudio) }
    }

    private fun playVideo(res: Int, after: () -> Unit = {}) {
        grid.visibility = View.GONE; replayBtn.visibility = View.GONE
        videoView.visibility = View.VISIBLE
        player = ExoPlayer.Builder(this).build().also { videoView.player = it }
        player?.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_ENDED) {
                    player?.release(); player = null
                    videoView.visibility = View.GONE
                    after()
                }
            }
        })
        player?.setMediaItem(MediaItem.fromUri("android.resource://$packageName/$res"))
        player?.playWhenReady = true; player?.prepare()
    }

    private fun nextRound() {
        locked = false
        val pages = (Rrr2Data.vpWords.size + 19) / 20
        val pageStart = (page % pages) * 20
        val pageWords = Rrr2Data.vpWords.drop(pageStart).take(20)
        val pick = pageWords.shuffled().first()
        promptAudio = Rrr2Data.vpAudio[pick.id]
        correctWord = pick.word
        val choices = (pageWords.filter { it.word != pick.word }.shuffled().take(3) + pick).shuffled()
        status.text = "Catches: $correct / 5   •   Page ${page % pages + 1} of $pages"
        prompt.text = "🎣 Listen! Which fish is it?"
        grid.removeAllViews()
        choices.forEach { w ->
            val b = Button(this).apply {
                text = "🐟 ${w.word}"; isAllCaps = false; textSize = 24f
                setOnClickListener { onChoice(w.word, this) }
            }
            grid.addView(b)
        }
        grid.visibility = View.VISIBLE; replayBtn.visibility = View.VISIBLE
        speakRaw(promptAudio)
    }

    private fun onChoice(word: String, btn: Button) {
        if (locked) return
        if (word == correctWord) {
            locked = true
            try { MediaPlayer.create(this, R.raw.sfx_correct)?.start() } catch (_: Exception) { }
            status.text = "Caught it! $correctWord"
            correct++
            if (correct >= 5) { correct = 0; page++ }
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(::nextRound, 1400)
        } else {
            try { MediaPlayer.create(this, R.raw.sfx_wrong)?.start() } catch (_: Exception) { }
            btn.isEnabled = false; btn.alpha = 0.45f
            status.text = "Missed! Listen once more."
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ speakRaw(promptAudio) }, 500)
        }
    }

    private fun speakRaw(name: String?) {
        if (name.isNullOrEmpty()) return
        try {
            val resId = resources.getIdentifier(name, "raw", packageName)
            if (resId == 0) return
            mp?.release()
            mp = MediaPlayer.create(this, resId)?.also { it.setOnCompletionListener { mp?.release(); mp = null } }
            mp?.start()
        } catch (_: Exception) { }
    }

    override fun onDestroy() {
        player?.release(); player = null
        mp?.release(); mp = null
        super.onDestroy()
    }
}
