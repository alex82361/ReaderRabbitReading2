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
 * WordMine levels 1-4, rebuilt to the original interaction:
 * audio-only prompt (the original never prints the prompt word), pick from
 * 4 choices, the answer spoken on a hit, a miss replays the prompt.
 *  L1 drills: speak word, find its partner (WMDB pool).
 *  L2 phonics: speak assembled word (onset+ending), pick the ending.
 *  L3 families: speak a family word, tap it.
 *  L4 reverse drills: speak the partner, find the first word.
 * Data: WMDB.RSC pairs/pools + original per-word WAVs via Rrr2Data.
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

    private var level = 1
    private var correct = 0
    private var locked = false
    private var promptAudio: String? = null
    private var correctKey = ""
    private var revealText = ""
    private val wmWordId: Map<String, Int> by lazy {
        val m = LinkedHashMap<String, Int>()
        for (e in Rrr2Data.wmEntries) {
            m.putIfAbsent(e.promptWord, e.prompt); m.putIfAbsent(e.targetWord, e.target)
            for ((id, w) in e.pool) m.putIfAbsent(w, id)
        }
        m
    }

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
        level = getSharedPreferences("score", MODE_PRIVATE).getInt("level_WM", 1).coerceIn(1, 4)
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
        prompt.text = "🔊 Listen!"
        val choices: List<Pair<String, String>> = when (level) {
            2 -> {
                val (onset, endings) = Rrr2Data.phonics.entries.shuffled().first()
                val pick = endings.shuffled().first()
                promptAudio = Rrr2Data.wmAudio[pick.first]
                correctKey = pick.second
                revealText = onset + pick.second
                status.text = "Pick the ending that makes the word you hear."
                val distractors = endings.filter { it.second != pick.second }.shuffled().take(3)
                (distractors + pick).shuffled().map { it.second to onset + it.second }
            }
            3 -> {
                val (_, words) = Rrr2Data.families.entries.shuffled().first()
                val pick = words.shuffled().first()
                promptAudio = wmWordId[pick]?.let { Rrr2Data.wmAudio[it] }
                correctKey = pick
                revealText = pick
                status.text = "Tap the word you hear."
                val set = words.shuffled().take(3).toMutableSet()
                set.add(pick)
                set.shuffled().map { it to it }
            }
            else -> { // 1 and 4 (reverse)
                val reverse = level >= 4
                val pool = Rrr2Data.wmEntries.filter { it.level == level }.ifEmpty {
                    Rrr2Data.wmEntries.filter { it.level == 1 }
                }
                if (pool.isEmpty()) { Toast.makeText(this, "No WordMine drills", Toast.LENGTH_LONG).show(); finish(); return }
                val e = pool.shuffled().first()
                val givenId = if (reverse) e.target else e.prompt
                val wantWord = if (reverse) e.promptWord else e.targetWord
                promptAudio = Rrr2Data.wmAudio[givenId]
                correctKey = wantWord
                revealText = if (reverse) "$wantWord — ${e.targetWord}" else "${e.promptWord} — $wantWord"
                status.text = if (reverse) "Find the first word of the pair you hear."
                              else "Find the partner of the word you hear."
                val distractors = e.pool.filter { it.second != wantWord }.shuffled().take(3)
                (distractors + (0 to wantWord)).shuffled().map { it.second to it.second }
            }
        }
        grid.removeAllViews()
        choices.forEach { (key, label) ->
            val b = Button(this).apply {
                text = label; isAllCaps = false; textSize = 24f
                setOnClickListener { onChoice(key, this) }
            }
            grid.addView(b)
        }
        grid.visibility = View.VISIBLE
        replayBtn.visibility = View.VISIBLE
        speakPrompt()
    }

    private fun onChoice(key: String, btn: Button) {
        if (locked) return
        if (key == correctKey) {
            locked = true
            playSfx(R.raw.sfx_correct)
            status.text = "Yes! $revealText"
            speakRaw(promptAudio)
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

    private fun speakPrompt() { speakRaw(promptAudio) }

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
