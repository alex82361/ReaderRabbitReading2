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
 * Animal Days (AD), rebuilt from the original demo (RSC__ADDEMO1.SMK):
 * animal characters each carry a name; a name is spoken and the player
 * taps the animal with that name. Audio-only prompt (ADDB speech), names
 * rotate through ADDB gender groups (boys, girls, other). Data: ADDB.RSC
 * names + original per-name audio. Animal art lives in the AD*.RSC
 * sprite files; cards carry the animal + its name until art is decoded.
 */
class AdGameActivity : AppCompatActivity() {
    private val animals = listOf("🐱 Cat", "🐶 Dog", "🦢 Goose", "🦔 Gopher", "🦡 Mole", "🦝 Skunk")
    private lateinit var prompt: TextView
    private lateinit var status: TextView
    private lateinit var replayBtn: Button
    private lateinit var grid: GridLayout
    private lateinit var videoView: PlayerView
    private var player: ExoPlayer? = null
    private var mp: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var correct = 0
    private var roundNo = 0
    private var locked = false
    private var promptAudio: String? = null
    private var correctName = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_play)
        findViewById<TextView>(R.id.title).text = "Animal Days (AD)"
        prompt = findViewById(R.id.prompt)
        status = findViewById(R.id.status)
        replayBtn = findViewById(R.id.replay)
        grid = findViewById(R.id.choices)
        videoView = findViewById(R.id.video)
        prompt.text = "🔊 Listen for the name!"
        playVideo(R.raw.adtrans, after = { playVideo(R.raw.addemo1, after = ::nextRound) })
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
        locked = false; roundNo++
        val gender = listOf(1, 2, 0)[(roundNo - 1) % 3]
        val pool = Rrr2Data.names.filter { it.gender == gender }.ifEmpty { Rrr2Data.names }
        val pick = pool.shuffled().first()
        promptAudio = Rrr2Data.adAudio[pick.id]
        correctName = pick.name
        val distractors = pool.filter { it.name != pick.name }.shuffled().take(3)
        val cards = (distractors + pick).shuffled()
        status.text = "Correct: $correct / 5"
        prompt.text = "🔊 Which animal has the name you hear?"
        grid.removeAllViews()
        cards.forEach { entry ->
            val animal = animals.shuffled().first()
            val b = Button(this).apply {
                text = "$animal"; isAllCaps = false; textSize = 22f
                setOnClickListener { onChoice(entry.name == correctName, this) }
            }
            grid.addView(b)
        }
        grid.visibility = View.VISIBLE; replayBtn.visibility = View.VISIBLE
        speakRaw(promptAudio)
    }

    private fun onChoice(isCorrect: Boolean, btn: Button) {
        if (locked) return
        if (isCorrect) {
            locked = true
            try { MediaPlayer.create(this, R.raw.sfx_correct)?.start() } catch (_: Exception) { }
            status.text = "Yes! That's $correctName!"
            speakRaw(promptAudio)
            correct++
            handler.postDelayed(::nextRound, 1400)
        } else {
            try { MediaPlayer.create(this, R.raw.sfx_wrong)?.start() } catch (_: Exception) { }
            btn.isEnabled = false; btn.alpha = 0.45f
            status.text = "Try again — listen once more."
            handler.postDelayed({ speakRaw(promptAudio) }, 500)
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
