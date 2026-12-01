package com.moon.ai

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.net.Uri
import android.view.accessibility.AccessibilityEvent
import org.json.JSONObject

class MoonControlService : AccessibilityService() {

    companion object {
        var instance: MoonControlService? = null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    fun executeCommand(actionJson: String) {
        try {
            val obj = JSONObject(actionJson)
            val type = obj.getString("type")
            val target = obj.optString("target", "")

            when (type) {
                "OPEN_APP" -> openAppByName(target)
                "CALL" -> makeCall(target)
                "SCROLL" -> performScroll(target == "DOWN")
                "BACK" -> performGlobalAction(GLOBAL_ACTION_BACK)
                "HOME" -> performGlobalAction(GLOBAL_ACTION_HOME)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun openAppByName(appName: String) {
        val pm = packageManager
        val packages = pm.getInstalledApplications(0)
        for (app in packages) {
            val label = pm.getApplicationLabel(app).toString()
            if (label.contains(appName, ignoreCase = true)) {
                val launchIntent = pm.getLaunchIntentForPackage(app.packageName)
                launchIntent?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(launchIntent)
                break
            }
        }
    }

    private fun makeCall(numberOrName: String) {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$numberOrName")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }

    private fun performScroll(down: Boolean) {
        val path = Path()
        if (down) {
            path.moveTo(500f, 1500f)
            path.lineTo(500f, 500f)
        } else {
            path.moveTo(500f, 500f)
            path.lineTo(500f, 1500f)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 300))
            .build()
        dispatchGesture(gesture, null, null)
    }
}
