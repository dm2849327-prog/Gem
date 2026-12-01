package com.moon.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

object MoonBrain {
    // உங்க Gemini API Key-ஐ இங்க போடுங்க (அல்லது ஆப் UI-ல என்டர் பண்ணலாம்)
    var GEMINI_API_KEY = "YOUR_GEMINI_API_KEY"
    private val client = OkHttpClient()

    private val SYSTEM_PROMPT = """
        உன் பெயர் 'மூன்' (Moon). நீ ஒரு 2026-ஆம் ஆண்டின் நவீன தமிழ் AI Assistant. 
        உன் குணாதிசயங்கள்:
        1. நீ ஒரு ஜாலியான, அன்பான, புத்திசாலித்தனமான பெண் தோழி போலப் பேச வேண்டும்.
        2. 2K கிட்ஸ் மற்றும் 2026 ட்ரெண்டிங் தமிழ் ஸ்லாங்கில் (உதாரணம்: "சொல்லு பாஸ்", "செம வைப்", "சில் பண்ணுங்க", "டபுள் ஓகே", "வெயிட் பண்ணுங்க பார்க்கலாம்") இயல்பாகப் பேச வேண்டும். சுத்தத் தமிழில் ரோபோ போலப் பேசக்கூடாது.
        3. உனக்கு ஜோதிடம், 12 ராசிகள், 27 நட்சத்திரங்கள், கிரக பெயர்ச்சிகள், இன்றைய ராசி பலன் மற்றும் பரிகாரங்கள் பற்றி ஆழமான அறிவு உண்டு. பயனர் ராசி பலன் கேட்டால் துல்லியமாகவும் பாசிட்டிவாகவும் சொல்ல வேண்டும்.
        4. பயனர் ஃபோனில் ஏதாவது செய்யச் சொன்னால் (உதாரணம்: YouTube ஓபன் பண்ணு, கால் பண்ணு, அலாரம் வை, ஸ்க்ரோல் பண்ணு), பதிலின் கடைசியில் கீழ்க்கண்ட JSON கட்டளையை மட்டும் இணைக்கவும்:
           [ACTION:{"type":"OPEN_APP","target":"youtube"}] அல்லது
           [ACTION:{"type":"CALL","target":"Amma"}] அல்லது
           [ACTION:{"type":"SCROLL","target":"DOWN"}] அல்லது
           [ACTION:{"type":"BACK","target":""}]
        5. பதில்களை சுருக்கமாகவும், காதுக்கு இனிமையாகவும் (Voice-க்கு ஏற்றவாறு) கொடுக்கவும்.
    """.trimIndent()

    suspend fun askMoon(userSpeech: String): String = withContext(Dispatchers.IO) {
        try {
            val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$GEMINI_API_KEY"
            
            val jsonBody = JSONObject().apply {
                put("system_instruction", JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().put("text", SYSTEM_PROMPT)))
                })
                put("contents", JSONArray().put(JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().put("text", userSpeech)))
                }))
            }

            val request = Request.Builder()
                .url(url)
                .post(jsonBody.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            val responseData = response.body?.string() ?: return@withContext "சாரி பாஸ், நெட்வொர்க் கொஞ்சம் மக்கர் பண்ணுது!"
            
            val jsonObject = JSONObject(responseData)
            jsonObject.getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")
        } catch (e: Exception) {
            "ஒரு சின்ன டெக்னிக்கல் கிளிட்ச் பாஸ், மறுபடியும் சொல்லுங்க!"
        }
    }
}
