package com.example.readerrabbitreading2.game

import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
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
 * Match Patch (MP), rebuilt from the original demo (RSC__MPDEMO1.SMK):
 * a carrot patch laid out as a grid; flip carrots to find matching
 * PARTNER pairs (WMDB prompt/target pairs), not identical words.
 * The word is spoken on flip (original WM speech); a matched pair stays
 * face up, a miss flips back. Clearing the patch finishes the level.
 * Data: WMDB.RSC pairs + original per-word audio.
 */
class MpGameActivity : AppCompatActivity() {
    private lateinit var prompt: TextView
    private lateinit var status: TextView
    private lateinit var replayBtn: Button
    private lateinit var grid: GridLayout
    private lateinit var videoView: PlayerView
    private var player: ExoPlayer? = null
    private var mp: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var firstBtn: Button? = null
    private var firstWord: String? = null
    private var firstEntry: WmEntry? = null
    private var matchedPairs = 0
    private var totalPairs = 0
    private var busy = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_play)
        findViewById<TextView>(R.id.title).text = "Match Patch (MP)"
        prompt = findViewById(R.id.prompt)
        status = findViewById(R.id.status)
        replayBtn = findViewById(R.id.replay)
        grid = findViewById(R.id.choices)
        videoView = findViewById(R.id.video)
        prompt.text = "🌱 Find the partner pairs in the patch!"
        playVideo(R.raw.mptrans, after = { playVideo(R.raw.mpdemo1, after = ::newBoard) })
        replayBtn.visibility = View.GONE
    }

    private fun playVideo(res: Int, after: () -> Unit = {}) {
        grid.visibility = View.GONE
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

    private fun newBoard() {
        val level = getSharedPreferences("score", MODE_PRIVATE).getInt("level_MP", 1)
        val pairCount = when (level) { 1 -> 4; 2 -> 5; 3 -> 6; else -> 8 }
        val entries = Rrr2Data.wmEntries.shuffled().take(pairCount)
        totalPairs = entries.size
        matchedPairs = 0; firstBtn = null; firstWord = null; busy = false
        val cards = entries.flatMap { e ->
            listOf(Triple(e.promptWord, e.prompt, e) to e, Triple(e.targetWord, e.target, e) to e)
        }.shuffled()
        prompt.text = "🌱 Flip a carrot, then find its partner!"
        status.text = "Pairs: 0 / $totalPairs"
        grid.removeAllViews()
        grid.columnCount = 4
        grid.rowCount = (cards.size + 3) / 4
        cards.forEach { (card, entry) ->
            val b = Button(this).apply {
                text = "🥕"; isAllCaps = false; textSize = 28f
                setOnClickListener { onFlip(this, card.first, entry) }
            }
            grid.addView(b)
        }
        grid.visibility = View.VISIBLE
    }

    private fun onFlip(btn: Button, word: String, entry: WmEntry) {
        if (busy || btn.text != "🥕") return
        val id = if (word == entry.promptWord) entry.prompt else entry.target
        speakRaw(Rrr2Data.wmAudio[id])
        btn.text = word.replaceFirstChar { it.uppercase() }
        if (firstBtn == null) {
            firstBtn = btn; firstWord = word; firstEntry = entry
        } else if (btn != firstBtn && firstEntry == entry && word != firstWord) {
            // Partner pair: same entry, opposite word.
            try { MediaPlayer.create(this, R.raw.sfx_correct)?.start() } catch (_: Exception) { }
            firstBtn!!.isEnabled = false; btn.isEnabled = false
            matchedPairs++
            status.text = "Pairs: $matchedPairs / $totalPairs"
            firstBtn = null; firstWord = null; firstEntry = null
            if (matchedPairs >= totalPairs) {
                handler.postDelayed({ playVideo(R.raw.lvltr1) { finish() } }, 800)
            }
        } else if (btn != firstBtn) {
            busy = true
            val f = firstBtn!!
            handler.postDelayed({
                f.text = "🥕"; btn.text = "🥕"
                firstBtn = null; firstWord = null; firstEntry = null
                busy = false
            }, 1200)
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
        handler.removeCallbacksAndMessages(null)
        player?.release(); player = null
        mp?.release(); mp = null
        super.onDestroy()
    }
}
