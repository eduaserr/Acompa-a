package es.acompanha.core.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VoiceRecognizer @Inject constructor(
    @ApplicationContext private val context: Context,
) : RecognitionListener {
    private var recognizer: SpeechRecognizer? = null
    private var callback: ((Result) -> Unit)? = null

    sealed interface Result {
        data class Transcript(val text: String) : Result
        data class Error(val message: String) : Result
        data object ReadyForSpeech : Result
        data object Ended : Result
    }

    fun isAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    fun start(callback: (Result) -> Unit) {
        this.callback = callback
        if (!isAvailable()) {
            callback(Result.Error("El reconocimiento de voz no está disponible en este dispositivo."))
            return
        }
        stop()
        recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(this@VoiceRecognizer)
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.forLanguageTag("es-ES").toLanguageTag())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            startListening(intent)
        }
    }

    fun stop() {
        recognizer?.cancel()
        recognizer?.destroy()
        recognizer = null
    }

    override fun onReadyForSpeech(params: Bundle?) = callback?.invoke(Result.ReadyForSpeech).let { Unit }
    override fun onBeginningOfSpeech() = Unit
    override fun onRmsChanged(rmsdB: Float) = Unit
    override fun onBufferReceived(buffer: ByteArray?) = Unit
    override fun onEndOfSpeech() = callback?.invoke(Result.Ended).let { Unit }
    override fun onPartialResults(partialResults: Bundle?) = Unit
    override fun onEvent(eventType: Int, params: Bundle?) = Unit
    override fun onError(error: Int) {
        val message = when (error) {
            SpeechRecognizer.ERROR_AUDIO -> "No pude capturar audio."
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Hace falta permiso para usar el micrófono."
            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "No hay conexión disponible para este reconocimiento."
            SpeechRecognizer.ERROR_NO_MATCH -> "No entendí la frase."
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No se detectó ninguna voz."
            else -> "El reconocimiento de voz falló."
        }
        callback?.invoke(Result.Error(message))
    }

    override fun onResults(results: Bundle?) {
        val transcript = results
            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            ?.firstOrNull()
        if (transcript.isNullOrBlank()) {
            callback?.invoke(Result.Error("No se recibió texto reconocido."))
        } else {
            callback?.invoke(Result.Transcript(transcript))
        }
    }
}

@Singleton
class VoiceSpeaker @Inject constructor(
    @ApplicationContext private val context: Context,
) : TextToSpeech.OnInitListener {
    private var textToSpeech: TextToSpeech? = null
    private var ready = false

    init {
        textToSpeech = TextToSpeech(context, this)
    }

    override fun onInit(status: Int) {
        ready = status == TextToSpeech.SUCCESS
        if (ready) {
            textToSpeech?.language = Locale.forLanguageTag("es-ES")
            textToSpeech?.setSpeechRate(0.9f)
        }
    }

    fun speak(text: String) {
        if (!ready) return
        textToSpeech?.stop()
        textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "acompanha_voice")
    }

    fun stop() {
        textToSpeech?.stop()
    }
}
