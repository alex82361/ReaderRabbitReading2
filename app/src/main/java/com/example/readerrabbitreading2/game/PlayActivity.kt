
package com.example.readerrabbitreading2.game
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.util.Log
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.ui.PlayerView
import com.example.readerrabbitreading2.R
import com.example.readerrabbitreading2.VideoHelper
import java.util.Locale
import kotlin.math.abs

/**
 * Data-driven port of the four original games, using the real WMDB/ADDB/VPDB
 * data and the original recorded speech (WAV index == DB id).
 *  WM: prompt word -> pick its partner word (levels cycle: drills, phonics, families, reverse drills)
 *  VP: fish cards, listen and tap the word heard (VPDB word pages)
 *  AD: name cards, listen and tap the name heard (ADDB names, gender groups)
 *  MP: memory match of word pairs (WM word pool, spoken on flip)
 * Five correct (or a completed MP board) finishes the level, as in the original.
 */
class PlayActivity : AppCompatActivity(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var audioPlayer: MediaPlayer? = null
    private var code = "WM"
    private var level = 1
    private var correct = 0
    private var score = 0
    private var roundNo = 0
    private var firstFlip: Button? = null
    private var firstWord: String? = null
    private var matchedPairs = 0
    private var busy = false
    private var currentAudio: (() -> Unit)? = null
    private var videoPlaying = false
    private fun levelKey() = "level_$code"
    private fun loadLevel() = getSharedPreferences("score", MODE_PRIVATE).getInt(levelKey(), 1)
    private fun saveLevel(v: Int) = getSharedPreferences("score", MODE_PRIVATE)
        .edit().putInt(levelKey(), v).apply()

    // word -> WM speech id, built from every WM entry prompt/target/pool word
    private val wmWordId: Map<String, Int> by lazy {
        val m = LinkedHashMap<String, Int>()
        for (e in Rrr2Data.wmEntries) {
            m.putIfAbsent(e.promptWord, e.prompt); m.putIfAbsent(e.targetWord, e.target)
            for ((id, w) in e.pool) m.putIfAbsent(w, id)
        }
        m
    }

    override fun onCreate(s: Bundle?) {
        super.onCreate(s); setContentView(R.layout.activity_play)
        code = intent.getStringExtra("CODE") ?: "WM"
        level = loadLevel()
        findViewById<TextView>(R.id.title).text =
            "${gameName()} ($code) - Level $level"
        // Backdrop art: a frame from the game's own original demo movie.
        val artRes = when (code) {
            "WM" -> R.drawable.art_wm; "MP" -> R.drawable.art_mp
            "VP" -> R.drawable.art_vp; else -> R.drawable.art_ad
        }
        findViewById<ImageView>(R.id.poster).setImageResource(artRes)
        tts = TextToSpeech(this, this)
        val pv = findViewById<PlayerView>(R.id.video)
        videoPlaying = true
        VideoHelper.playRaw(pv, VideoHelper.raw("${code.lowercase()}trans")) {
            videoPlaying = false
            playDemo()
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.US; tts?.setSpeechRate(0.9f); tts?.setPitch(1.0f)
        }
        ttsReady = true; maybeStart()
    }

    /** Original demo movie for this level: original narration + animation.
     *  Replaces the synthetic TTS instructions. Falls back to starting the
     *  game silently if the demo resource is unavailable. */
    private fun playDemo() {
        val pv = findViewById<PlayerView>(R.id.video)
        val demoName = "${code.lowercase()}demo${level.coerceIn(1, 4)}"
        val resId = runCatching { VideoHelper.raw(demoName) }.getOrDefault(0)
        if (resId == 0) { demoDone = true; maybeStart(); return }
        videoPlaying = true
        VideoHelper.playRaw(pv, resId) {
            videoPlaying = false
            pv.visibility = View.GONE
            demoDone = true
            maybeStart()
        }
    }

    private fun maybeStart() {
        if (demoDone && ttsReady && !gameStarted) {
            gameStarted = true
            // The demo movie already gave the original voice + instructions,
            // so start the first round directly with the original speech.
            if (code == "MP") startMemoryGame() else nextRound()
        }
    }

    /** Card look for choice / memory buttons over the original artwork. */
    private fun styleCard(b: Button) {
        b.setBackgroundResource(R.drawable.choice_card)
        b.setTextColor(android.graphics.Color.BLACK)
        b.textSize = 24f
        b.minHeight = (96 * resources.displayMetrics.density).toInt()
        b.setPadding(16, 24, 16, 24)
    }

    private fun gameName() = when (code) {
        "AD" -> "Animal Days"; "VP" -> "Word Play"; "MP" -> "Match Patch"; else -> "WordMine"
    }
    /** Play original recorded speech by DB id; fall back to TTS. */
    private fun speakAudio(prefix: String, id: Int, fallbackText: String) {
        val map = when (prefix) {
            "wm" -> Rrr2Data.wmAudio; "ad" -> Rrr2Data.adAudio; else -> Rrr2Data.vpAudio
        }
        val file = map[id]
        if (file != null) {
            val name = file.substringBeforeLast('.')
            val resId = resources.getIdentifier(name, "raw", packageName)
            if (resId != 0) {
                try {
                    audioPlayer?.release()
                    audioPlayer = MediaPlayer.create(this, resId)?.also {
                        Log.d("RRR2", "playing original $file")
                        it.start()
                    }
                    return
                } catch (e: Exception) { Log.w("RRR2", "audio failed $file", e) }
            } else Log.w("RRR2", "no raw resource for $name")
        }
        speak(fallbackText)
    }
    private fun speak(text: String, onDone: (() -> Unit)? = null) {
        val tts = tts ?: return
        val params = Bundle().apply { putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "rr") }
        if (onDone != null) {
            tts.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) { runOnUiThread { onDone.invoke() } }
                override fun onError(utteranceId: String?) { runOnUiThread { onDone.invoke() } }
            })
        }
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, "rr")
    }
    private fun playSfx(resId: Int) {
        try {
            audioPlayer?.release()
            audioPlayer = MediaPlayer.create(this, resId)?.also { it.start() }
        } catch (e: Exception) { }
    }

    private fun nextRound() {
        roundNo++
        when (code) {
            "VP" -> roundVp()
            "AD" -> roundAd()
            else -> roundWm()
        }
    }

    private fun roundWm() {
        when (level) {
            2 -> { // phonics: pick the word (onset+ending) that is spoken
                val (onset, endings) = Rrr2Data.phonics.entries.shuffled().first()
                val pick = endings.shuffled().first()
                val word = onset + pick.second
                var choices = endings.shuffled().take(3).toMutableList()
                if (choices.any { it.second == pick.second }) choices = endings.filter { it.second != pick.second }.shuffled().take(3).toMutableList()
                choices.add(pick); choices.shuffle()
                showPrompt("🔊 Listen!", choices.map { it.second to (onset + it.second) },
                    correctText = word, audio = { speak(word) }) { _, _ -> }
            }
            3 -> { // word families: speak one word from the family, tap it
                val (onset, words) = Rrr2Data.families.entries.shuffled().first()
                val pick = words.shuffled().first()
                val choices = (words.shuffled().take(3).toMutableList()).also { if (!it.contains(pick)) it.add(pick) }.shuffled()
                showPrompt("🔊 Listen!", choices.map { it to it }, correctText = pick,
                    audio = { wmWordId[pick]?.let { speakAudio("wm", it, pick) } ?: speak(pick) }) { _, _ -> }
            }
            else -> { // drills; level 4 is the reverse direction (speak target, expect prompt)
                val e = Rrr2Data.wmEntries.shuffled().first()
                val reverse = level >= 4
                val givenId = if (reverse) e.target else e.prompt
                val givenWord = if (reverse) e.targetWord else e.promptWord
                val wantId = if (reverse) e.prompt else e.target
                val wantWord = if (reverse) e.promptWord else e.targetWord
                val distractors = e.pool.filter { it.second != wantWord }.shuffled().take(3).toMutableList()
                distractors.add(wantId to wantWord); distractors.shuffle()
                showPrompt("Find the partner of: $givenWord", distractors.map { it.second to it.second },
                    correctText = wantWord, audio = { speakAudio("wm", givenId, givenWord) }) { _, _ -> }
            }
        }
    }

    private fun roundVp() {
        val pageStart = (vpPageStart())
        val page = Rrr2Data.vpWords.drop(pageStart).take(20)
        val pick = page.shuffled().first()
        var choices = page.shuffled().take(3).toMutableList()
        if (choices.any { it.word == pick.word }) choices = page.filter { it.word != pick.word }.shuffled().take(3).toMutableList()
        choices.add(pick); choices.shuffle()
        showPrompt("🔊 Listen!", choices.map { it.word to it.word }, correctText = pick.word,
            audio = { speakAudio("vp", pick.id, pick.word) }) { _, _ -> }
    }
    private fun vpPageStart(): Int = ((roundNo - 1) % (Rrr2Data.vpWords.size / 20 + 1)) * 20

    private fun roundAd() {
        // Rotate through gender groups (1 = boys, 2 = girls, 0 = other) as in ADDB.
        val gender = listOf(1, 2, 0)[(roundNo - 1) % 3]
        val pool = Rrr2Data.names.filter { it.gender == gender }
        val pick = pool.shuffled().first()
        var choices = pool.shuffled().take(3).toMutableList()
        if (choices.any { it.name == pick.name }) choices = pool.filter { it.name != pick.name }.shuffled().take(3).toMutableList()
        choices.add(pick); choices.shuffle()
        showPrompt("🔊 Listen!", choices.map { it.name to it.name }, correctText = pick.name,
            audio = { speakAudio("ad", pick.id, pick.name) }) { _, _ -> }
    }

    private fun showPrompt(label: String, options: List<Pair<String, String>>,
                           correctText: String, audio: () -> Unit, unused: (String, String) -> Unit) {
        findViewById<TextView>(R.id.prompt).text = label
        val statusView = findViewById<TextView>(R.id.status)
        statusView.text = "Correct: $correct / 5"
        currentAudio = audio
        findViewById<Button>(R.id.replay).apply {
            visibility = View.VISIBLE
            setOnClickListener { if (!busy) currentAudio?.invoke() }
        }
        audio()
        val grid = findViewById<GridLayout>(R.id.choices); grid.removeAllViews()
        options.forEach { (display, value) ->
            val b = Button(this).apply {
                text = display.replaceFirstChar { it.uppercase() }
                styleCard(this)
                setOnClickListener {
                    if (busy) return@setOnClickListener
                    if (value == correctText) {
                        busy = true; correct++; score += 10
                        pop(this)
                        playSfx(R.raw.sfx_correct)
                        speak("Correct! $correctText")
                        statusView.text = "Correct! $correct / 5"
                        Handler(Looper.getMainLooper()).postDelayed({
                            busy = false
                            if (correct >= 5) finishLevel() else nextRound()
                        }, 1800)
                    } else {
                        shake(this); playSfx(R.raw.sfx_wrong)
                        speak("Try again")
                        statusView.text = "Try again!"
                    }
                }
            }
            grid.addView(b)
        }
    }

    private fun startMemoryGame() {
        val pairCount = when (level) { 1 -> 4; 2 -> 5; 3 -> 6; else -> 8 }
        val words = Rrr2Data.wmEntries.flatMap { listOf(it.promptWord, it.targetWord) }.distinct().shuffled().take(pairCount)
        val cards = (words + words).shuffled()
        val grid = findViewById<GridLayout>(R.id.choices); grid.removeAllViews()
        grid.rowCount = (words.size + 3) / 4; grid.columnCount = 4
        findViewById<TextView>(R.id.prompt).text = "Match the word pairs!"
        findViewById<TextView>(R.id.status).text = "Pairs: 0 / ${words.size}"
        val statusView = findViewById<TextView>(R.id.status)
        findViewById<Button>(R.id.replay).visibility = View.GONE
        cards.forEach { word ->
            val b = Button(this).apply {
                text = "?"
                styleCard(this)
                setOnClickListener {
                    if (text != "?" || busy) return@setOnClickListener
                    busy = true
                    flip(this) { text = word.replaceFirstChar { it.uppercase() } }
                    wmWordId[word]?.let { speakAudio("wm", it, word) } ?: speak(word)
                    if (firstFlip == null) { firstFlip = this; firstWord = word }
                    else if (this != firstFlip) {
                        val f = firstFlip!!; val fw = firstWord!!
                        if (fw == word) {
                            matchedPairs++
                            f.isEnabled = false; isEnabled = false
                            playSfx(R.raw.sfx_correct)
                            statusView.text = "Pairs: $matchedPairs / ${words.size}"
                            firstFlip = null; firstWord = null
                            if (matchedPairs >= words.size) finishLevel()
                        } else {
                            busy = true
                            Handler(Looper.getMainLooper()).postDelayed({
                                flip(f) { f.text = "?" }; flip(this) { text = "?" }
                                firstFlip = null; firstWord = null
                            }, 1200)
                        }
                    }
                }
            }
            grid.addView(b)
        }
    }

    /** Card flip: shrink X, swap face at midpoint, grow back. Input unlocks
     *  only once the card is fully back up. */
    private fun flip(v: View, onMid: () -> Unit) {
        val shrink = ObjectAnimator.ofFloat(v, View.SCALE_X, 1f, 0f).apply { duration = 160 }
        val grow = ObjectAnimator.ofFloat(v, View.SCALE_X, 0f, 1f).apply { duration = 160 }
        grow.addListener(object : android.animation.AnimatorListenerAdapter() {
            override fun onAnimationEnd(a: android.animation.Animator) { busy = false }
        })
        shrink.addListener(object : android.animation.AnimatorListenerAdapter() {
            override fun onAnimationEnd(a: android.animation.Animator) {
                onMid(); grow.start()
            }
        })
        shrink.start()
    }
    private fun pop(v: View) {
        val a = ObjectAnimator.ofFloat(v, View.SCALE_X, 1f, 1.15f, 1f)
        a.duration = 250; a.interpolator = AccelerateDecelerateInterpolator(); a.start()
        val b = ObjectAnimator.ofFloat(v, View.SCALE_Y, 1f, 1.15f, 1f)
        b.duration = 250; b.interpolator = AccelerateDecelerateInterpolator(); b.start()
    }
    private fun shake(v: View) {
        val anim = ValueAnimator.ofInt(0, 10, 0, -10, 0)
        anim.addUpdateListener { v.translationX = (it.animatedValue as Int).toFloat() }
        anim.duration = 300; anim.start()
    }

    private fun finishLevel() {
        val completedLevel = level
        val prefs = getSharedPreferences("score", MODE_PRIVATE)
        prefs.edit().putInt("score", prefs.getInt("score", 0) + score).apply()
        saveLevel(minOf(4, completedLevel + 1))
        findViewById<GridLayout>(R.id.choices).removeAllViews()
        findViewById<TextView>(R.id.prompt).text = "Level complete!"
        findViewById<TextView>(R.id.status).text = "Level complete! 5 / 5"
        speak("Level complete!")
        findViewById<Button>(R.id.replay).visibility = View.GONE
        val pv = findViewById<PlayerView>(R.id.video)
        pv.visibility = View.VISIBLE
        val video = if (completedLevel >= 4) VideoHelper.raw("closing") else VideoHelper.raw("lvltr$completedLevel")
        videoPlaying = true
        VideoHelper.playRaw(pv, video) { videoPlaying = false; finish() }
    }

    override fun onPause() {
        if (videoPlaying) VideoHelper.pause(findViewById<PlayerView>(R.id.video))
        super.onPause()
    }
    override fun onResume() {
        super.onResume()
        if (videoPlaying) VideoHelper.resume(findViewById<PlayerView>(R.id.video))
    }
    override fun onDestroy() { audioPlayer?.release(); tts?.shutdown(); super.onDestroy() }

    private var ttsReady = false
    private var demoDone = false
    private var gameStarted = false
}
