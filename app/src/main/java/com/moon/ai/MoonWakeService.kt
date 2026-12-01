package com.moon.ai

import ai.picovoice.porcupine.PorcupineManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Bundle
import android.os.IBinder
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

    private var porcupineManager: PorcupineManager? = null
    private lateinit var tts: TextToSpeech
    private lateinit var speechRecognizer: SpeechRecognizer

    // Picovoice Console-ல் இலவசமாக கிடைக்கும் AccessKey
    private val PICOVOICE_KEY = "YOUR_PICOVOICE_ACCESS_KEY"

    override fun onCreate() {
        super.onCreate()
        startForegroundNotification()
        tts = TextToSpeech(this, this)
        setupSpeechRecognizer()
        initWakeWord()
    }

    private fun startForegroundNotification() {
        val channelId = "moon_ai_channel"
        val channel = NotificationChannel(channelId, "Moon AI Active", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)

        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Moon AI Listening...")
            .setContentText("'Hey Moon' என்று சொல்லுங்கள்")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .build()
        startForeground(1, notification)
    }

    private fun initWakeWord() {
        try {
            // "Hey Moon" custom .ppn file-ஐ assets ஃபோல்டரில் வைத்தால் அது வேலை செய்யும்
            porcupineManager = PorcupineManager.Builder()
                .setAccessKey(PICOVOICE_KEY)
                .setKeywordPath("hey_moon.ppn")
                .setSensitivity(0.7f)
                .build(applicationContext) {
                    onWakeWordDetected()
                }
            porcupineManager?.start()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun onWakeWordDetected() {
        speak("சொல்லு பாஸ், என்ன பண்ணனும்?")
        android.os.Handler(mainLooper).postDelayed({
            startListeningUserCommand()
        }, 1500)
    }

    private fun setupSpeechRecognizer() {
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        speechRecognizer.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                val spokenText = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!spokenText.isNullOrEmpty()) {
                    processWithMoon(spokenText)
                }
            }
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
    }

    private fun startListeningUserCommand() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ta-IN")
        }
        speechRecognizer.startListening(intent)
    }

    private fun processWithMoon(text: String) {
        CoroutineScope(Dispatchers.Main).launch {
            val reply = MoonBrain.askMoon(text)
            val actionRegex = Regex("\\[ACTION:(.*?)\\]")
            val match = actionRegex.find(reply)

            val cleanReply = reply.replace(actionRegex, "").trim()
            speak(cleanReply)

            match?.groupValues?.get(1)?.let { jsonCmd ->
                MoonControlService.instance?.executeCommand(jsonCmd)
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts.language = Locale("ta", "IN")
            // இயல்பான பெண் குரலுக்கான Pitch & Speed Tuning
            tts.setPitch(1.12f)
            tts.setSpeechRate(1.02f)
            val femaleVoice = tts.voices?.firstOrNull { 
                it.locale.language == "ta" && it.name.contains("female", ignoreCase = true) 
            }
            if (femaleVoice != null) tts.voice = femaleVoice
        }
    }

    private fun speak(text: String) {
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "MOON_TTS")
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
