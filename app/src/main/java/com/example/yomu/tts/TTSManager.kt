package com.example.yomu.tts

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.BreakIterator
import java.util.Locale

/**
 * A robust Text-To-Speech orchestrator that plays chapter text sentence-by-sentence while
 * persisting progress so we can resume exactly where the user left off.
 *
 * The manager is _stateless_ from the point of view of UI (all state is private or persisted)
 * and exposes only high-level callbacks so the [ReaderViewModel] can decide what to do next
 * (e.g. auto-advance to the next chapter).
 */
class TTSManager(
    private val context: Context,
    private val prefsName: String = "tts_progress_prefs"
) : TextToSpeech.OnInitListener {

    private val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    private var tts: TextToSpeech? = null
    private var engineReady = false

    // Current playback session
    private var sentences: List<String> = emptyList()
    private var chapterId: String = ""
    private var currentSentenceIdx = 0

    private var onSentenceIndexChanged: ((Int) -> Unit)? = null
    private var onChapterCompleted: (() -> Unit)? = null

    private var speechRate = 1.0f
    private var speechPitch = 1.0f

    fun setRate(rate: Float) {
        speechRate = rate
        tts?.setSpeechRate(rate)
    }

    fun setPitch(pitch: Float) {
        speechPitch = pitch
        tts?.setPitch(pitch)
    }

    /**
     * Start reading the given [text] from [startSentenceIdx].
     *
     * @param chapterId – unique ID so we can persist progress per chapter.
     */
    fun playChapter(
        chapterId: String,
        text: String,
        startSentenceIdx: Int = 0,
        onSentenceIndexChanged: (Int) -> Unit = {},
        onChapterCompleted: () -> Unit = {}
    ): Int {
        // Lazy init TTS engine if needed.
        if (tts == null) {
            tts = TextToSpeech(context, this)
        }

        this.chapterId = chapterId
        this.sentences = splitIntoSentences(text)
        this.currentSentenceIdx = startSentenceIdx.coerceIn(0, sentences.lastIndex + 1)
        this.onSentenceIndexChanged = onSentenceIndexChanged
        this.onChapterCompleted = onChapterCompleted

        if (engineReady) {
            speakCurrentSentence(flush = true)
        }

        return sentences.size
    }

    fun pause() {
        tts?.stop()
        // progress already persisted in onDone of previous sentence
    }

    fun resume() {
        if (engineReady && sentences.isNotEmpty()) {
            speakCurrentSentence(flush = true)
        }
    }

    fun stop() {
        tts?.stop()
        // Keep the persisted index so user can resume later.
    }

    fun shutdown() {
        tts?.shutdown()
        tts = null
        engineReady = false
    }

    //------------------------------------------------------------------
    //  TextToSpeech.OnInitListener
    //------------------------------------------------------------------

    override fun onInit(status: Int) {
        engineReady = status == TextToSpeech.SUCCESS
        if (engineReady) {
            // Configure engine defaults
            tts?.language = Locale.getDefault()
            tts?.setSpeechRate(speechRate)
            tts?.setPitch(speechPitch)
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    // no-op
                }

                override fun onDone(utteranceId: String?) {
                    // Move to next sentence on the main thread for safety.
                    CoroutineScope(Dispatchers.Main).launch {
                        advanceSentence()
                    }
                }

                override fun onError(utteranceId: String?) {
                    // Treat errors as completion to avoid infinite loops.
                    onDone(utteranceId)
                }
            })
            if (sentences.isNotEmpty()) {
                // If playChapter was called before engine was ready we can start now.
                speakCurrentSentence(flush = true)
            }
        }
    }

    //------------------------------------------------------------------
    //  Internal helpers
    //------------------------------------------------------------------

    private fun speakCurrentSentence(flush: Boolean) {
        if (currentSentenceIdx >= sentences.size) {
            // Chapter finished!
            onChapterCompleted?.invoke()
            return
        }
        val sentence = sentences[currentSentenceIdx].trim()
        if (sentence.isEmpty()) {
            advanceSentence()
            return
        }

        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "utt_${chapterId}_${currentSentenceIdx}")
        }
        val queueMode = if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        tts?.speak(sentence, queueMode, params, "utt_${chapterId}_${currentSentenceIdx}")
    }

    private fun advanceSentence() {
        currentSentenceIdx++
        persistProgress()
        onSentenceIndexChanged?.invoke(currentSentenceIdx)
        speakCurrentSentence(flush = false)
    }

    private fun persistProgress() {
        prefs.edit().putInt(progressKey(chapterId), currentSentenceIdx).apply()
    }

    fun savedProgress(chapterId: String): Int = prefs.getInt(progressKey(chapterId), 0)

    fun clearProgress(chapterId: String) {
        prefs.edit().remove(progressKey(chapterId)).apply()
    }

    private fun progressKey(chapterId: String) = "tts_progress_$chapterId"

    private fun splitIntoSentences(text: String): List<String> {
        val iterator = BreakIterator.getSentenceInstance(Locale.getDefault())
        iterator.setText(text)
        val sentences = mutableListOf<String>()
        var start = iterator.first()
        var end = iterator.next()
        while (end != BreakIterator.DONE) {
            val sentence = text.substring(start, end).trim()
            if (sentence.isNotEmpty()) sentences.add(sentence)
            start = end
            end = iterator.next()
        }
        return sentences
    }
} 