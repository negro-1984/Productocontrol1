package com.productcontrol.admin

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.Locale

/**
 * Reconocimiento de voz estrictamente local. No utiliza servicios de Internet.
 * Requiere Android 12+ y un modelo de español sin conexión instalado.
 */
class OfflineSpanishVoice(
    private val activity: Activity,
    private val onText: (String) -> Unit,
    private val onStatus: (String) -> Unit
) {
    private var recognizer: SpeechRecognizer? = null

    fun start() {
        if (ContextCompat.checkSelfPermission(activity, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                activity, arrayOf(Manifest.permission.RECORD_AUDIO), 7401
            )
            onStatus("Autoriza el micrófono y vuelve a pulsar el botón de voz.")
            return
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            onStatus("El reconocimiento local integrado requiere Android 12 o superior.")
            return
        }
        if (!SpeechRecognizer.isOnDeviceRecognitionAvailable(activity)) {
            onStatus("Este teléfono no tiene reconocimiento de voz local disponible. Instala un paquete de español sin conexión compatible.")
            return
        }
        try {
            recognizer?.destroy()
            recognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(activity)
            recognizer?.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: android.os.Bundle?) {
                    onStatus("Escuchando en español, sin Internet…")
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { onStatus("Procesando voz en el teléfono…") }
                override fun onError(error: Int) {
                    onStatus("No se pudo reconocer la voz sin conexión (código $error). Puedes intentarlo otra vez o escribir los datos.")
                }
                override fun onResults(results: android.os.Bundle?) {
                    val phrase = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (phrase.isNullOrBlank()) onStatus("No se reconoció ninguna frase.")
                    else { onText(phrase); onStatus("Texto reconocido. Revisa y confirma antes de guardar.") }
                }
                override fun onPartialResults(partialResults: android.os.Bundle?) {}
                override fun onEvent(eventType: Int, params: android.os.Bundle?) {}
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "es-ES")
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
            recognizer?.startListening(intent)
        } catch (e: Exception) {
            onStatus("No se pudo iniciar el reconocimiento local: ${e.message}")
        }
    }

    fun destroy() {
        recognizer?.destroy()
        recognizer = null
    }
}
