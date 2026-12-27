
package com.example.readerrabbitreading2.game
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.readerrabbitreading2.R
import com.example.readerrabbitreading2.VideoHelper
import java.util.Locale
class PlayActivity : AppCompatActivity(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var sfxPlayer: MediaPlayer? = null
    private lateinit var words: List<String>
    private var target = 0; private var correct = 0; private var score = 0
    override fun onCreate(s: Bundle?) {
        super.onCreate(s); setContentView(R.layout.activity_play)
        val code = intent.getStringExtra("CODE") ?: "WM"
        gameName = when (code) {
            "AD" -> "Animals"; "VP" -> "Fish"; "MP" -> "Match Patch"; else -> "WordMine"
        }
        instructions = when (code) {
            "AD" -> "Tap the animal you hear named. Get five right to finish the level."
            "VP" -> "Tap the word that matches the fish story. Get five right to finish the level."
            "MP" -> "Match the patch word you hear. Tap the right one. Get five right to finish the level."
            else -> "Find the treasure word in the mine. Tap the word you hear. Get five right to finish the level."
        }
        val level = getSharedPreferences("score", MODE_PRIVATE).getInt("level", 1)
        words = when (code) {
            "AD" -> listOf("dog", "goose", "mole", "skunk", "cat", "gopher")
            "VP" -> listOf("fish", "net", "water", "boat", "wave", "shell")
            "MP" -> listOf("apple", "carrot", "corn", "pumpkin", "patch", "bean")
            else -> listOf("gem", "ruby", "gold", "mine", "lamp", "cart")
        }
        findViewById<TextView>(R.id.title).text = "$gameName ($code) - Level $level"
        tts = TextToSpeech(this, this)
        // Play the game's intro video (with audio) first; rounds start when it finishes.
        val vv = findViewById<VideoView>(R.id.video)
        vv.setOnErrorListener { _, _, _ -> videoDone = true; maybeStart(); true }
        VideoHelper.playRaw(vv, VideoHelper.raw("${code.lowercase()}trans")) {
            videoDone = true; maybeStart()
        }
    }
    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.US
            tts?.setSpeechRate(0.9f)
            tts?.setPitch(1.0f)
        }
        // Start either way: the visual "Find:" prompt works even without a voice.
        ttsReady = true; maybeStart()
    }
    private fun maybeStart() {
        if (videoDone && ttsReady && !gameStarted) { gameStarted = true; nextRound() }
    }
    private fun playSfx(resId: Int) {
        try {
            sfxPlayer?.release()
            sfxPlayer = MediaPlayer.create(this, resId)?.also { it.start() }
        } catch (e: Exception) { /* audio is best-effort; the visual feedback still works */ }
    }
    private var ttsReady = false
    private var videoDone = false
    private var gameStarted = false
    private var introSpoken = false
    private lateinit var gameName: String
    private lateinit var instructions: String
    override fun onDestroy() { sfxPlayer?.release(); tts?.shutdown(); super.onDestroy() }
    private fun nextRound() {
        target = words.indices.random()
        findViewById<TextView>(R.id.prompt).text = "Find: ${words[target]}"
        if (!introSpoken) {
            introSpoken = true
            tts?.speak("$gameName. $instructions Find the ${words[target]}!",
                TextToSpeech.QUEUE_FLUSH, null, "intro")
        } else {
            tts?.speak("Find the ${words[target]}!", TextToSpeech.QUEUE_FLUSH, null, "w")
        }
        val choices = words.shuffled().distinct().take(4).toMutableList()
        if (!choices.contains(words[target])) choices[0] = words[target]
        val grid = findViewById<LinearLayout>(R.id.choices); grid.removeAllViews()
        choices.shuffled().forEach { word ->
            val b = Button(this).apply { text = word.replaceFirstChar { it.uppercase() } }
            b.setOnClickListener {
                if (word == words[target]) { correct++; score += 10
                    playSfx(R.raw.sfx_correct)
                    tts?.speak("Correct! ${words[target]}", TextToSpeech.QUEUE_ADD, null, "c")
                    findViewById<TextView>(R.id.status).text = "Correct! $correct / 5"
                    // Delay the next round / finish so the queued "Correct!" is not
                    // wiped out by the QUEUE_FLUSH in nextRound()/finishLevel().
                    // Lock the grid meanwhile so a double-tap cannot double-count.
                    grid.isEnabled = false
                    for (i in 0 until grid.childCount) grid.getChildAt(i).isEnabled = false
                    Handler(Looper.getMainLooper()).postDelayed({
                        if (correct >= 5) finishLevel() else nextRound()
                    }, 1100)
                } else {
                    playSfx(R.raw.sfx_wrong)
                    tts?.speak("Try again", TextToSpeech.QUEUE_FLUSH, null, "x")
                    findViewById<TextView>(R.id.status).text = "Try again!"
                }
            }; grid.addView(b)
        }
    }
    private fun finishLevel() {
        val prefs = getSharedPreferences("score", MODE_PRIVATE)
        val completedLevel = prefs.getInt("level", 1)
        prefs.edit().putInt("score", prefs.getInt("score", 0) + score)
            .putInt("level", minOf(4, completedLevel + 1)).apply()
        findViewById<LinearLayout>(R.id.choices).removeAllViews()
        findViewById<TextView>(R.id.prompt).text = "Level complete!"
        findViewById<TextView>(R.id.status).text = "Level complete! 5 / 5"
        tts?.speak("Level complete!", TextToSpeech.QUEUE_FLUSH, null, "done")
        val vv = findViewById<VideoView>(R.id.video)
        vv.setOnErrorListener { _, _, _ -> finish(); true }
        // Final level (4) plays the closing credits; earlier levels play their
        // own level-transition video (lvltr1..3), then back to the hub.
        val video = if (completedLevel >= 4) VideoHelper.raw("closing")
                    else VideoHelper.raw("lvltr$completedLevel")
        VideoHelper.playRaw(vv, video) { finish() }
    }
    override fun onPause() {
        // Pause the intro video so its audio does not play under another screen.
        if (!gameStarted) VideoHelper.pause(findViewById<VideoView>(R.id.video))
        super.onPause()
    }
    override fun onResume() {
        super.onResume()
        if (!gameStarted) VideoHelper.resume(findViewById<VideoView>(R.id.video))
    }
}
