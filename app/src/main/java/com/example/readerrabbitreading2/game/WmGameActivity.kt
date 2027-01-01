package com.example.readerrabbitreading2.game

import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.GridLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.readerrabbitreading2.R

/**
 * WordMine level 1 ("drills"), rebuilt to the original interaction:
 * audio-only prompt (the original never prints the prompt word), pick the
 * word's partner from 4 choices drawn from the entry's original WMDB pool,
 * partner spoken on a hit, a miss replays the prompt. Data: WMDB.RSC pairs
 * + original per-word WAVs via Rrr2Data.
 */
class WmGameActivity : AppCompatActivity() {
    private lateinit var title: TextView
    private lateinit var prompt: TextView
    private lateinit var status: TextView
    private lateinit var replayBtn: Button
    private lateinit var grid: GridLayout
    private lateinit var videoView: PlayerView
    private var player: ExoPlayer? = null
    private var mp: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())

    private val entries = Rrr2Data.wmEntries.filter { it.level == 1 }
    private var used = mutableSetOf<Int>()
    private var correct = 0
    private var promptId = -1
    private var partnerId = -1
    private var locked = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_play)
        title = findViewById(R.id.title)
        prompt = findViewById(R.id.prompt)
        status = findViewById(R.id.status)
        replayBtn = findViewById(R.id.replay)
        grid = findViewById(R.id.choices)
        videoView = findViewById(R.id.video)
        title.text = "WordMine"
        prompt.text = "🔊 Listen for the word!"

        if (entries.isEmpty()) {
            Toast.makeText(this, "No WordMine drills found", Toast.LENGTH_LONG).show()
            finish(); return
        }
        playVideo(R.raw.wmtrans, after = { playVideo(R.raw.wmdemo1, after = ::nextRound) })
        replayBtn.setOnClickListener { speakPrompt() }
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
        player?.playWhenReady = true
        player?.prepare()
    }

    private fun nextRound() {
        locked = false
        val pool = entries.filter { it.idx !in used }
        val pick = pool.ifEmpty { entries }.random()
        used += pick.idx
        promptId = pick.prompt; partnerId = pick.target
        prompt.text = "🔊 Listen!"
        status.text = "Find the partner of the word you hear."
        val distractors = pick.pool.filter { it.first != pick.target }.shuffled().take(3)
        val choices = (distractors + (pick.target to pick.targetWord)).shuffled()
        grid.removeAllViews()
        choices.forEach { (cid, word) ->
            val b = Button(this).apply {
                text = word
                isAllCaps = false
                textSize = 24f
                setOnClickListener { onChoice(cid, this) }
            }
            grid.addView(b)
        }
        grid.visibility = View.VISIBLE
        replayBtn.visibility = View.VISIBLE
        speakPrompt()
    }

    private fun wordFor(id: Int): String =
        entries.firstOrNull { it.prompt == id }?.promptWord
            ?: entries.firstOrNull { it.target == id }?.targetWord ?: "#$id"

    private fun onChoice(cid: Int, btn: Button) {
        if (locked) return
        if (cid == partnerId) {
            locked = true
            playSfx(R.raw.sfx_correct)
            status.text = "Yes! ${wordFor(promptId)} — ${wordFor(partnerId)}!"
            speakRaw(Rrr2Data.wmAudio[promptId])
            handler.postDelayed({ speakRaw(Rrr2Data.wmAudio[partnerId]) }, 900)
            correct++
            if (correct >= 5) {
                handler.postDelayed({ playVideo(R.raw.lvltr1) { finish() } }, 1600)
            } else {
                handler.postDelayed(::nextRound, 1600)
            }
        } else {
            playSfx(R.raw.sfx_wrong)
            btn.isEnabled = false
            btn.alpha = 0.45f
            status.text = "Try again — listen once more."
            handler.postDelayed(::speakPrompt, 500)
        }
    }

    private fun speakPrompt() {
        if (promptId >= 0) speakRaw(Rrr2Data.wmAudio[promptId])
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

    private fun playSfx(res: Int) {
        try { MediaPlayer.create(this, res)?.start() } catch (_: Exception) { }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        player?.release(); player = null
        mp?.release(); mp = null
        super.onDestroy()
    }
}
