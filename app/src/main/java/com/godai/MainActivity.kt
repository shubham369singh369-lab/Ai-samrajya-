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
import android.util.Base64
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
    private var mode = "General"
    private lateinit var subtitle: TextView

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
        val agentButton = Button(this).apply {
            text = "Agents"
            setOnClickListener { setMode("Agent Team") }
        }
        header.addView(agentButton)
        val reviewButton = Button(this).apply {
            text = "Code Check"
            setOnClickListener { setMode("Code Review") }
        }
        header.addView(reviewButton)
        root.addView(header)
        subtitle = TextView(this).apply {
            text = "AI Samrajya • General mode"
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

    private fun setMode(newMode: String) {
        mode = newMode
        subtitle.text = when (mode) {
            "Agent Team" -> "Agent Team • Plan → Analyze → Draft → Review"
            "Code Review" -> "Code Review • Paste code and send"
            else -> "AI Samrajya • General mode"
        }
        addMessage("GOD AI: $mode mode chalu. Apna task ya code bhejein.")
    }

    private fun systemPrompt(): String {
        val base = "You are GOD AI, a helpful, honest, safe assistant. Reply in the same language as the user, Hindi or English. Never claim to have performed actions you did not perform. Do not claim background activity or independent access to the phone."
        return when (mode) {
            "Agent Team" -> base + " Use a coordinated agent workflow in one response: (1) Planner identifies the goal and constraints, (2) Analyst breaks it into verifiable steps, (3) Builder drafts the solution, (4) Reviewer checks errors, risks and missing details. Clearly label these stages when useful. Do not claim that separate agents ran or that external actions were executed. Ask before irreversible actions."
            "Code Review" -> base + " Act as a careful senior code reviewer. Review the code supplied by the user for correctness, security, bugs, performance and maintainability. Give severity-ranked findings with file/line references only when visible, then a corrected patch or complete replacement when practical. Never claim code was executed or tested unless it actually was."
            else -> base
        }
    }

    private fun runAgentTeam(apiKey: String, task: String): String {
        val stages = listOf(
            "PLANNER" to "Turn the user's task into a concise goal, assumptions, constraints, and a numbered plan. Do not perform external actions.",
            "ANALYST" to "Analyze the task and planner output. Identify missing facts, dependencies, risks, and ways to verify success. Do not invent facts.",
            "BUILDER" to "Create the most useful deliverable for the task using the planner and analyst notes. Be concrete and complete.",
            "REVIEWER" to "Review the draft critically for correctness, safety, omissions, and unsupported claims. Return the improved final answer, mentioning important limitations."
        )
        var context = "USER TASK:\n$task"
        for ((index, stage) in stages.withIndex()) {
            mainHandler.post {
                addMessage("GOD AI: Agent ${index + 1}/4 — ${stage.first} kaam kar raha hai...")
            }
            val instruction = "You are the ${stage.first} specialist in GOD AI's coordinated agent team. ${stage.second} Work only from the task and supplied prior notes. Reply in the user's language. Never claim to have run code, accessed files, or completed actions unless the user provided proof."
            val contents = JSONArray().put(
                JSONObject().put("role", "user").put(
                    "parts", JSONArray().put(JSONObject().put("text", context))
                )
            )
            context = callGeminiStage(apiKey, instruction, contents)
            if (context.startsWith("Connection error:")) return context
        }
        return context
    }

    private fun callGeminiStage(apiKey: String, instruction: String, contents: JSONArray): String {
        var attempt = 0
        while (true) {
            val result = callGeminiRequest(apiKey, instruction, contents)
            val temporary = result.contains("429") || result.contains("503") ||
                result.contains("high demand", ignoreCase = true) ||
                result.contains("UNAVAILABLE", ignoreCase = true) ||
                result.contains("temporarily", ignoreCase = true)
            if (!temporary || attempt >= 2) return result
            Thread.sleep(2000L * (1L shl attempt))
            attempt++
        }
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
        prefs.edit().putString("gemini_key", Base64.encodeToString(combined, Base64.NO_WRAP)).apply()
    }

    private fun readEncryptedKey(): String? {
        val stored = prefs.getString("gemini_key", null) ?: return null
        val bytes = Base64.decode(stored, Base64.DEFAULT)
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
        val selectedMode = mode
        worker.execute {
            val answer = try {
                if (selectedMode == "Agent Team") runAgentTeam(apiKey, prompt)
                else callGemini(apiKey)
            } catch (e: Exception) {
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
        var attempt = 0
        while (true) {
            val result = callGeminiOnce(apiKey)
            val temporary = result.contains("503") || result.contains("429") ||
                result.contains("high demand", ignoreCase = true) ||
                result.contains("UNAVAILABLE", ignoreCase = true) ||
                result.contains("temporarily", ignoreCase = true)
            if (!temporary || attempt >= 2) return result
            Thread.sleep(2000L * (1L shl attempt))
            attempt++
        }
    }

    private fun callGeminiOnce(apiKey: String): String =
        callGeminiRequest(apiKey, systemPrompt(), history)

    private fun callGeminiRequest(apiKey: String, instruction: String, contents: JSONArray): String {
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
                .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", instruction))))
                .put("contents", contents)
                .put("generationConfig", JSONObject().put("temperature", 0.7).put("maxOutputTokens", 2048))
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val response = BufferedReader(InputStreamReader(stream)).use { it.readText() }
            val json = JSONObject(response)
            if (code !in 200..299) {
                val detail = json.optJSONObject("error")?.optString("message") ?: "HTTP $code"
                return "Connection error: HTTP $code — $detail"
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
