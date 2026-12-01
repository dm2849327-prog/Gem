package com.moon.ai

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Locale

class MoonWakeService : Service(), TextToSpeech.OnInitListener {

    private lateinit var tts: TextToSpeech
    private var speechRecognizer: SpeechRecognizer? = null
    private var isCommandMode = false
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onCreate() {
        super.onCreate()
        startForegroundNotification()
        tts = TextToSpeech(this, this)
        initRecognizer()
        startWakeWordLoop()
    }

    private fun startForegroundNotification() {
        val channelId = "moon_ai_channel"
        val channel = NotificationChannel(
            channelId,
            "Moon AI Background Service",
            NotificationManager.IMPORTANCE_LOW
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)

        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Moon AI Ready 🌙")
            .setContentText("'Hey Moon' nu sollunga...")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .build()
        startForeground(1, notification)
    }

    private fun initRecognizer() {
        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val heardText = matches?.firstOrNull()?.trim().orEmpty()

                    if (!isCommandMode) {
                        // Wake word check ("hey moon", "ஹே மூன்", "moon")
                        val normalized = heardText.lowercase(Locale.ROOT)
                        if (normalized.contains("hey moon") ||
                            normalized.contains("hi moon") ||
                            normalized.contains("moon") ||
                            heardText.contains("மூன்")
                        ) {
                            triggerMoonGreeting()
                            return
                        }
                        restartWakeLoop()
                    } else {
                        // User command mode
                        isCommandMode = false
                        if (heardText.isNotEmpty()) {
                            processUserCommand(heardText)
                        } else {
                            speak("Edhuvume kekala boss, thirumba sollunga.")
                            restartWakeLoop()
                        }
                    }
                }

                override fun onError(error: Int) {
                    isCommandMode = false
                    restartWakeLoop()
                }

                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }
    }

    private fun startWakeWordLoop() {
        isCommandMode = false
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        try {
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            initRecognizer()
            restartWakeLoop()
        }
    }

    private fun restartWakeLoop() {
        mainHandler.removeCallbacksAndMessages(null)
        mainHandler.postDelayed({
            if (!isCommandMode) {
                startWakeWordLoop()
            }
        }, 500)
    }

    private fun triggerMoonGreeting() {
        isCommandMode = true
        speak("Sollu boss, enna pannanum?")
        mainHandler.postDelayed({
            listenForCommand()
        }, 1600)
    }

    private fun listenForCommand() {
        isCommandMode = true
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ta-IN")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        try {
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            isCommandMode = false
            restartWakeLoop()
        }
    }

    private fun processUserCommand(commandText: String) {
        CoroutineScope(Dispatchers.Main).launch {
            val reply = MoonBrain.askMoon(commandText)
            val actionRegex = Regex("\\[ACTION:(.*?)\\]")
            val match = actionRegex.find(reply)

            val cleanReply = reply.replace(actionRegex, "").trim()
            speak(cleanReply)

            match?.groupValues?.get(1)?.let { jsonCmd ->
                MoonControlService.instance?.executeCommand(jsonCmd)
            }

            mainHandler.postDelayed({
                restartWakeLoop()
            }, 2500)
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts.language = Locale("ta", "IN")
            tts.setPitch(1.15f)
            tts.setSpeechRate(1.02f)

            val femaleVoice = tts.voices?.firstOrNull { voice ->
                voice.locale.language == "ta" &&
                    (voice.name.contains("female", ignoreCase = true) ||
                        voice.name.contains("tdd", ignoreCase = true) ||
                        voice.name.contains("network", ignoreCase = true))
            }
            if (femaleVoice != null) {
                tts.voice = femaleVoice
            }
        }
    }

    private fun speak(text: String) {
        if (text.isNotBlank()) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "MOON_TTS_ID")
        }
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        speechRecognizer?.destroy()
        tts.stop()
        tts.shutdown()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
