package com.alisephania.ihearyou.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import java.util.Locale

/**
 * Listens for ONE spoken phrase using Android's built-in speech recognizer
 * and reports either the phrases it heard or a simple, user-friendly error.
 *
 * - Must be created and used on the main (UI) thread.
 * - Call [destroy] when the screen closes to release the microphone and recognizer.
 */
class SpeechListener(
    context: Context,
    private val onReadyToHear: () -> Unit,
    private val onPhrasesHeard: (heardPhrases: List<String>) -> Unit,
    private val onListeningFailed: (error: ListeningError) -> Unit
) {
    private val appContext = context.applicationContext

    // True between startListening() and the final result/error; prevents overlapping sessions.
    private var isListening = false

    private val recognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) = onReadyToHear()

        override fun onResults(results: Bundle?) {
            if (!isListening) return // ignore late or duplicate events
            isListening = false

            val heardPhrases = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                .orEmpty()

            if (heardPhrases.isEmpty()) {
                onListeningFailed(ListeningError.NOTHING_HEARD)
            } else {
                onPhrasesHeard(heardPhrases)
            }
        }

        override fun onError(errorCode: Int) {
            if (!isListening) return // some devices send a stray error after results
            isListening = false
            onListeningFailed(mapToListeningError(errorCode))
        }

        // Required by the interface but not needed by this app.
        override fun onBeginningOfSpeech() = Unit
        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() = Unit
        override fun onPartialResults(partialResults: Bundle?) = Unit
        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    // Describes WHAT we want recognised: free speech, in English, a few ranked guesses.
    private val recognitionIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.US.toLanguageTag())
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, MAX_CANDIDATE_PHRASES)
        putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
    }

    // Null when the phone has no speech recognition service (e.g. no Google services).
    private val speechRecognizer: SpeechRecognizer? =
        if (SpeechRecognizer.isRecognitionAvailable(appContext)) {
            SpeechRecognizer.createSpeechRecognizer(appContext).apply {
                setRecognitionListener(recognitionListener)
            }
        } else {
            null
        }

    /** Starts one listening session. Ignored if a session is already running. */
    fun startListening() {
        val recognizer = speechRecognizer ?: run {
            onListeningFailed(ListeningError.RECOGNIZER_UNAVAILABLE)
            return
        }
        if (isListening) return

        isListening = true
        recognizer.startListening(recognitionIntent)
    }

    /** Stops the current session without delivering a result (e.g. while the app is speaking). */
    fun cancel() {
        isListening = false
        speechRecognizer?.cancel()
    }

    /** Releases the recognizer. The object must not be used afterwards. */
    fun destroy() {
        cancel()
        speechRecognizer?.destroy()
    }

    private fun mapToListeningError(errorCode: Int): ListeningError = when (errorCode) {
        SpeechRecognizer.ERROR_NO_MATCH,
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> ListeningError.NOTHING_HEARD

        SpeechRecognizer.ERROR_NETWORK,
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
        SpeechRecognizer.ERROR_SERVER -> ListeningError.NO_INTERNET

        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> ListeningError.NO_PERMISSION
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> ListeningError.RECOGNIZER_BUSY
        else -> ListeningError.OTHER
    }

    private companion object {
        const val MAX_CANDIDATE_PHRASES = 5
    }
}

/** The few failure cases the user interface needs to tell apart. */
enum class ListeningError {
    NOTHING_HEARD,
    NO_INTERNET,
    NO_PERMISSION,
    RECOGNIZER_BUSY,
    RECOGNIZER_UNAVAILABLE,
    OTHER
}