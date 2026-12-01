package com.alisephania.ihearyou.voice

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale
import java.util.UUID

/**
 * Speaks short replies to the user with Android's built-in Text-to-Speech engine.
 *
 * - The engine starts up in the background; [onReadyChanged] reports when it can be used.
 * - [speak] can notify the caller when the sentence has finished being spoken.
 * - Call [shutdown] when the screen closes to release the engine.
 */
class VoiceResponder(
    context: Context,
    private val onReadyChanged: (isReady: Boolean) -> Unit
) {
    // Callbacks from the speech engine arrive on a background thread;
    // this handler moves our work back onto the main (UI) thread.
    private val mainThreadHandler = Handler(Looper.getMainLooper())

    // Remembers "what to do when this sentence finishes", keyed by a unique utterance ID.
    private val pendingCompletionCallbacks = mutableMapOf<String, () -> Unit>()

    private var isEngineReady = false

    private val textToSpeech: TextToSpeech =
        TextToSpeech(context.applicationContext) { initStatus ->
            isEngineReady = initStatus == TextToSpeech.SUCCESS && configureLanguage()
            if (!isEngineReady) Log.e(TAG, "Text-to-Speech failed to start (status=$initStatus)")
            onReadyChanged(isEngineReady)
        }

    init {
        textToSpeech.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String) = Unit

            override fun onDone(utteranceId: String) = runCompletionCallback(utteranceId)

            override fun onStop(utteranceId: String, interrupted: Boolean) =
                runCompletionCallback(utteranceId)

            override fun onError(utteranceId: String, errorCode: Int) =
                runCompletionCallback(utteranceId)

            @Deprecated("Required by the abstract class; the two-argument onError is used instead.")
            override fun onError(utteranceId: String) = runCompletionCallback(utteranceId)
        })
    }

    /**
     * Speaks [message] aloud, replacing anything currently being spoken.
     * [onFinished] runs on the main thread when speaking ends, fails, or is interrupted.
     */
    fun speak(message: String, onFinished: () -> Unit = {}) {
        if (!isEngineReady) {
            Log.w(TAG, "speak() called before the engine was ready; skipping.")
            onFinished()
            return
        }

        val utteranceId = UUID.randomUUID().toString()
        pendingCompletionCallbacks[utteranceId] = onFinished

        val speakResult = textToSpeech.speak(message, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        if (speakResult == TextToSpeech.ERROR) {
            pendingCompletionCallbacks.remove(utteranceId)
            onFinished()
        }
    }

    /** Stops speaking and releases the engine. The object must not be used afterwards. */
    fun shutdown() {
        isEngineReady = false
        mainThreadHandler.removeCallbacksAndMessages(null)
        pendingCompletionCallbacks.clear()
        textToSpeech.stop()
        textToSpeech.shutdown()
    }

    /** Selects English; returns false if the phone has no usable English voice. */
    private fun configureLanguage(): Boolean {
        val languageResult = textToSpeech.setLanguage(Locale.US)
        return languageResult != TextToSpeech.LANG_MISSING_DATA &&
                languageResult != TextToSpeech.LANG_NOT_SUPPORTED
    }

    private fun runCompletionCallback(utteranceId: String) {
        mainThreadHandler.post {
            pendingCompletionCallbacks.remove(utteranceId)?.invoke()
        }
    }

    private companion object {
        const val TAG = "VoiceResponder"
    }
}