package com.moon.ai

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        ActivityCompat.requestPermissions(this, arrayOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.CALL_PHONE,
            Manifest.permission.READ_CONTACTS
        ), 101)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 80, 50, 50)
        }

        val title = TextView(this).apply {
            text = "🌙 Moon AI Assistant (2026 Edition)"
            textSize = 22f
        }

        val apiInput = EditText(this).apply {
            hint = "Gemini API Key இங்கே பேஸ்ட் பண்ணுங்க"
        }

        val startBtn = Button(this).apply {
            text = "Start 'Hey Moon' Service"
            setOnClickListener {
                if (apiInput.text.isNotEmpty()) {
                    MoonBrain.GEMINI_API_KEY = apiInput.text.toString().trim()
                }
                startForegroundService(Intent(this@MainActivity, MoonWakeService::class.java))
                Toast.makeText(this@MainActivity, "Moon AI ஆக்டிவ் ஆகிடுச்சு பாஸ்!", Toast.LENGTH_SHORT).show()
            }
        }

        val accessBtn = Button(this).apply {
            text = "Enable Full Phone Control (Accessibility)"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        layout.addView(title)
        layout.addView(apiInput)
        layout.addView(startBtn)
        layout.addView(accessBtn)
        setContentView(layout)
    }
}
