package com.godai

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.graphics.Color
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import java.util.Base64
import java.util.concurrent.Executors
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class MainActivity : Activity() {
    private lateinit var chat: LinearLayout
    private lateinit var input: EditText
    private lateinit var send: Button
    private val worker = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val history = JSONArray()
    private val prefs by lazy { getSharedPreferences("godai_private", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
        addMessage("GOD AI: Namaste! Gemini AI connect karne ke liye pehle API Key button dabakar apni key save karein. Key chat mein share na karein.")
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 22, 18, 16)
            setBackgroundColor(Color.rgb(12, 18, 32))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = TextView(this).apply {
            text = "GOD AI"
            textSize = 26f
            setTextColor(Color.WHITE)
        }
        header.addView(title, LinearLayout.LayoutParams(0, -2, 1f))
        val keyButton = Button(this).apply {
            text = "API Key"
            setOnClickListener { showApiKeyDialog() }
        }
        header.addView(keyButton)
        root.addView(header)
        val subtitle = TextView(this).apply {
            text = "AI Samrajya • Gemini connection"
            textSize = 13f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }
        root.addView(subtitle)
        val scroll = ScrollView(this)
        chat = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(4, 16, 4, 12)
        }
        scroll.addView(chat)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        input = EditText(this).apply {
            hint = "Apna sawal likhein..."
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            setSingleLine(false)
            maxLines = 3
        }
        row.addView(input, LinearLayout.LayoutParams(0, -2, 1f))
        send = Button(this).apply {
            text = "Send"
            setOnClickListener { sendMessage() }
        }
        row.addView(send)
        root.addView(row)
        setContentView(root)
    }

    private fun showApiKeyDialog() {
        val field = EditText(this).apply {
            hint = "Google AI Studio API Key"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setTextColor(Color.BLACK)
        }
        AlertDialog.Builder(this)
            .setTitle("Gemini API Key")
            .setMessage("Key sirf apne phone par enter karein. Chat ya kisi ko share na karein.")
            .setView(field)
            .setPositiveButton("Save") { _, _ ->
                val key = field.text.toString().trim()
                if (key.isNotEmpty()) {
                    try {
                        saveEncryptedKey(key)
                        addMessage("GOD AI: API Key phone par encrypted form mein save ho gayi. Ab sawal pooch sakte hain.")
                    } catch (e: Exception) {
                        addMessage("GOD AI: Key save nahi hui: ${e.message ?: "unknown error"}")
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = ks.getKey("GOD_AI_AES_KEY", null) as? SecretKey
        if (existing != null) return existing
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                "GOD_AI_AES_KEY",
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    private fun saveEncryptedKey(value: String) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        val combined = cipher.iv + encrypted
        prefs.edit().putString("gemini_key", Base64.getEncoder().encodeToString(combined)).apply()
    }

    private fun readEncryptedKey(): String? {
        val stored = prefs.getString("gemini_key", null) ?: return null
        val bytes = Base64.getDecoder().decode(stored)
        val iv = bytes.copyOfRange(0, 12)
        val encrypted = bytes.copyOfRange(12, bytes.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(encrypted), Charsets.UTF_8)
    }

    private fun sendMessage() {
        val prompt = input.text.toString().trim()
        if (prompt.isEmpty()) return
        val apiKey = try { readEncryptedKey() } catch (_: Exception) { null }
        if (apiKey.isNullOrBlank()) {
            addMessage("GOD AI: Pehle API Key button se Gemini key save karein.")
            showApiKeyDialog()
            return
        }
        addMessage("Aap: $prompt")
        input.text.clear()
        send.isEnabled = false
        send.text = "..."
        history.put(JSONObject().put("role", "user").put("parts", JSONArray().put(JSONObject().put("text", prompt))))
        worker.execute {
            val answer = try {
                callGemini(apiKey)
            } catch (e: Exception) {
                history.remove(history.length() - 1)
                "Connection error: ${e.message ?: "Please try again."}"
            }
            mainHandler.post {
                addMessage("GOD AI: $answer")
                if (answer.startsWith("Connection error:")) {
                    history.remove(history.length() - 1)
                } else {
                    history.put(JSONObject().put("role", "model").put("parts", JSONArray().put(JSONObject().put("text", answer))))
                }
                send.isEnabled = true
                send.text = "Send"
            }
        }
    }

    private fun callGemini(apiKey: String): String {
        val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20000
            readTimeout = 60000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("x-goog-api-key", apiKey)
        }
        try {
            val body = JSONObject()
                .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", "You are GOD AI, a helpful, honest, safe assistant. Reply in the same language as the user, Hindi or English. Never claim to have performed actions you did not perform."))))
                .put("contents", history)
                .put("generationConfig", JSONObject().put("temperature", 0.7).put("maxOutputTokens", 2048))
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val response = BufferedReader(InputStreamReader(stream)).use { it.readText() }
            val json = JSONObject(response)
            if (code !in 200..299) {
                val detail = json.optJSONObject("error")?.optString("message") ?: "HTTP $code"
                return "Connection error: $detail"
            }
            val candidates = json.optJSONArray("candidates")
            val parts = candidates?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
            val result = StringBuilder()
            if (parts != null) {
                for (i in 0 until parts.length()) {
                    result.append(parts.optJSONObject(i)?.optString("text") ?: "")
                }
            }
            return result.toString().ifBlank { "AI se khaali response mila. Dobara try karein." }
        } finally {
            connection.disconnect()
        }
    }

    private fun addMessage(message: String) {
        val item = TextView(this).apply {
            text = message
            textSize = 16f
            setTextColor(Color.WHITE)
            setPadding(14, 12, 14, 12)
            setBackgroundColor(Color.rgb(30, 42, 62))
        }
        val params = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        params.setMargins(0, 7, 0, 7)
        chat.addView(item, params)
    }

    override fun onDestroy() {
        worker.shutdown()
        super.onDestroy()
    }
}
