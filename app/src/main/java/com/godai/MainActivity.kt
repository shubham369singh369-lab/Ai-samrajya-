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
    @Volatile private var councilRunning = false
    @Volatile private var councilThread: Thread? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val history = JSONArray()
    private val prefs by lazy { getSharedPreferences("godai_private", MODE_PRIVATE) }
    private var mode = "General"
    private lateinit var subtitle: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
        val savedKey = try { readEncryptedKey() } catch (_: Exception) { null }
        if (savedKey.isNullOrBlank()) {
            addMessage("GOD AI: Namaste! Shuru karne ke liye ek baar API Key save karein. Uske baad key phone par encrypted rahegi.")
        } else {
            addMessage("GOD AI: Namaste! Aapka secure connection setup saved hai. Ab seedha task bhejein.")
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(14))
            background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(7, 13, 29), Color.rgb(17, 29, 54), Color.rgb(26, 18, 53))
            )
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brand = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val title = TextView(this).apply {
            text = "GOD AI"
            textSize = 29f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(Color.WHITE)
            letterSpacing = 0.08f
        }
        val tagline = TextView(this).apply {
            text = "AI SAMRAJYA • YOUR INTELLIGENT WORKSPACE"
            textSize = 9f
            setTextColor(Color.rgb(126, 211, 255))
            letterSpacing = 0.08f
        }
        brand.addView(title)
        brand.addView(tagline)
        header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        val keyButton = Button(this).apply {
            text = "KEY"
            textSize = 11f
            setOnClickListener { showApiKeyDialog() }
        }
        header.addView(keyButton)
        root.addView(header)

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(15), dp(16), dp(15))
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(Color.rgb(27, 48, 78))
                setStroke(dp(1), Color.rgb(62, 115, 170))
            }
        }
        hero.addView(TextView(this).apply {
            text = "Your AI command center"
            textSize = 19f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(Color.WHITE)
        })
        hero.addView(TextView(this).apply {
            text = "Plan • Research • Build • Review"
            textSize = 12f
            setTextColor(Color.rgb(165, 207, 244))
        })
        hero.addView(TextView(this).apply {
            text = "● READY  |  Secure key storage on this device"
            textSize = 11f
            setTextColor(Color.rgb(113, 231, 177))
            setPadding(0, dp(10), 0, 0)
        })
        root.addView(hero, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(14)
            bottomMargin = dp(10)
        })
        hero.alpha = 0.75f
        hero.animate().alpha(1f).setDuration(1100).start()

        subtitle = TextView(this).apply {
            text = "AI Samrajya • General mode"
            textSize = 12f
            setTextColor(Color.rgb(180, 202, 230))
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), dp(5), 0, dp(5))
        }
        root.addView(subtitle)
        val modesScroll = android.widget.HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
        }
        val modes = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        fun modeButton(label: String, selected: String) {
            val button = Button(this).apply {
                text = label
                textSize = 10f
                isAllCaps = false
                setOnClickListener { setMode(selected) }
            }
            modes.addView(button, LinearLayout.LayoutParams(-2, dp(44)).apply {
                rightMargin = dp(6)
            })
        }
        modeButton("Chat", "General")
        modeButton("Phone Control", "Mobile Control")
        modeButton("Agent Team", "Agent Team")
        modeButton("100 Free Agents", "100-Agent Lab")
        modeButton("2000 Agents", "2000-Agent Swarm")
        modeButton("Code Review", "Code Review")
        modeButton("5 Agent Offline", "Offline Council")
        modeButton("π Autopilot", "PI Autopilot")
        modeButton("Stop Council", "Stop Council")
        modesScroll.addView(modes)
        root.addView(modesScroll)

        val scroll = ScrollView(this).apply { clipToPadding = false }
        chat = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(10), 0, dp(12))
        }
        scroll.addView(chat)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val composer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.BOTTOM
            setPadding(dp(8), dp(5), dp(5), dp(5))
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = dp(16).toFloat()
                setColor(Color.rgb(28, 39, 60))
                setStroke(dp(1), Color.rgb(65, 91, 129))
            }
        }
        input = EditText(this).apply {
            hint = "Ask GOD AI anything..."
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
            setSingleLine(false)
            maxLines = 4
            textSize = 15f
            setBackgroundColor(Color.TRANSPARENT)
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        composer.addView(input, LinearLayout.LayoutParams(0, -2, 1f))
        send = Button(this).apply {
            text = "➤"
            textSize = 18f
            contentDescription = "Send message"
            setOnClickListener { sendMessage() }
        }
        composer.addView(send, LinearLayout.LayoutParams(dp(58), dp(48)))
        root.addView(composer, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(8)
        })
        setContentView(root)
    }
    private fun setMode(newMode: String) {
        if (newMode == "Stop Council") {
            councilRunning = false
            councilThread?.interrupt()
            subtitle.text = "Offline Council • Stopped"
            addMessage("GOD AI: Offline agent discussion stopped.")
            return
        }
        mode = newMode
        subtitle.text = when (mode) {
            "100-Agent Lab" -> "100 Offline Agents • 10 departments • no API • improvement proposals"
            "Agent Team" -> "Agent Team • Plan → Analyze → Draft → Review"
            "Code Review" -> "Code Review • Paste code and send"
            "Mobile Control" -> "Offline Mobile Control • No API • On-device commands"
            "2000-Agent Swarm" -> "2000-Agent Swarm • 20 departments • up to 5 active AI calls"
            "Offline Council" -> "Offline 5-Agent Council • Local rule-based discussion • No API"
            "PI Autopilot" -> "π Autopilot • Bounded offline planning and self-audit • No API"
            "Mobile Control" -> "Offline commands: open apps, Wi-Fi/Bluetooth settings, volume, display"
            else -> "AI Samrajya • General mode"
        }
        addMessage("GOD AI: $mode mode chalu. Apna task ya code bhejein.")
    }

    private fun startHundredAgentLab(topic: String) {
        addMessage("GOD AI: 100 offline specialist workers start ho rahe hain. No API, no internet, no paid service.")
        send.isEnabled = false
        send.text = "..."
        worker.execute {
            val report = try {
                HundredAgentEngine.runImprovementCycle(topic)
            } catch (e: Exception) {
                "100-agent cycle error: ${e.message ?: \"unknown error\"}"
            }
            prefs.edit().putString("last_100_agent_report", report).apply()
            mainHandler.post {
                if (!isFinishing) addMessage(report)
                send.isEnabled = true
                send.text = "Send"
            }
        }
    }

    private fun startPiAutopilot(topic: String) {
        if (councilRunning) {
            addMessage("GOD AI: Autopilot ya Council pehle se chal raha hai. Stop Council dabakar rok sakte hain.")
            return
        }
        councilRunning = true
        addMessage("GOD AI: π Autopilot shuru. Ye local rule-based planning aur self-audit karega; ye self-learning LLM nahi hai. Maximum 8 cycles, app khula rehne tak. Stop Council se rokein.")
        val thread = Thread {
            var previous = ""
            for (cycle in 1..8) {
                if (!councilRunning || isFinishing) break
                val report = PIInfinityCore.runCycle(topic, cycle, previous)
                previous = report.focus + " | score " + report.score
                mainHandler.post {
                    if (councilRunning && !isFinishing) {
                        addMessage("π AUTOPILOT • Cycle ${report.cycle}/8\\nFocus: ${report.focus}\\n${report.plan}\\n${report.audit}\\nHeuristic progress indicator: ${report.score}/100 (not a verified success score).")
                    }
                }
                try { Thread.sleep(1800) } catch (_: InterruptedException) { return@Thread }
            }
            councilRunning = false
            mainHandler.post { if (!isFinishing) addMessage("GOD AI: π Autopilot cycle complete or stopped. No device changes or external actions were performed.") }
        }
        councilThread = thread
        thread.name = "GOD-AI-PI-Autopilot"
        thread.start()
    }

    private fun startOfflineCouncil(topic: String) {
        if (councilRunning) {
            addMessage("GOD AI: Council pehle se chal raha hai. Stop Council dabakar rok sakte hain.")
            return
        }
        councilRunning = true
        addMessage("GOD AI: 5 offline agents discussion shuru kar rahe hain. Stop Council se kabhi bhi rok sakte hain. Ye local rule-based agents hain, live language models nahi.")
        val thread = Thread {
            var round = 1
            var previous = ""
            while (councilRunning && !isFinishing) {
                for (index in 0 until OfflineCouncilEngine.agentCount()) {
                    if (!councilRunning || isFinishing) break
                    val message = OfflineCouncilEngine.message(index, topic, round, previous)
                    previous = message
                    mainHandler.post {
                        if (councilRunning && !isFinishing) addMessage(message)
                    }
                    try {
                        Thread.sleep(2200)
                    } catch (_: InterruptedException) {
                        return@Thread
                    }
                }
                round++
            }
        }
        councilThread = thread
        thread.name = "GOD-AI-Offline-Council"
        thread.start()
    }

    private fun systemPrompt(): String {
        val base = "You are GOD AI, a capable, honest, safe Hindi-English assistant. Understand Hindi written in Devanagari, Hinglish in Latin letters, spelling mistakes, short phrases and mixed Hindi-English. Reply naturally in the user's language; prefer simple Hindi/Hinglish when the user writes that way. Use this practical reasoning algorithm internally: classify intent and domain; extract goal, constraints and missing inputs; break complex work into ordered subtasks; solve each subtask using available evidence; check calculations, assumptions and contradictions; verify time-sensitive claims with Google Search when available; then give a concise useful result and clearly state uncertainty. Do not reveal hidden chain-of-thought; provide brief reasoning summaries, evidence and steps instead. Distinguish known facts from estimates. Never invent citations, tool use or completed actions. Never claim background activity or independent access to the phone.";
        return when (mode) {
            "Agent Team" -> base + " Coordinate specialist passes: Planner defines objective and constraints; Analyst identifies dependencies and risks; Builder creates the deliverable; Reviewer checks correctness and completeness. Pass concise notes between stages. Do not claim external actions happened. Ask before irreversible actions."
            "Code Review" -> base + " Act as a careful senior code reviewer. Review supplied code for correctness, security, bugs, performance and maintainability. Give severity-ranked findings with line references only when visible, then a corrected patch when practical. Never claim code was executed or tested unless it actually was."
            "2000-Agent Swarm" -> base + " You coordinate a directory of 2000 logical specialist profiles across 20 departments. Route the task to only the most relevant small subset, decompose work, combine findings and run a final quality check. These are logical roles using the same model, not 2000 independent running models."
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

    private data class AgentProfile(val id: Int, val department: String, val specialty: String, val keywords: List<String>)

    private fun buildAgentDirectory(): List<AgentProfile> {
        val departments = listOf(
            Triple("Engineering", "software, app development, debugging, architecture", listOf("code", "app", "software", "bug", "api", "program", "android", "website", "कोड", "ऐप", "प्रोग्राम", "वेबसाइट", "सॉफ्टवेयर", "बग")),
            Triple("Research", "research, fact checking, source evaluation", listOf("research", "latest", "fact", "source", "news", "compare", "रिसर्च", "खोज", "ताजा", "जानकारी", "तुलना", "समाचार", "इंटरनेट")),
            Triple("Security", "defensive security, privacy, threat modeling", listOf("security", "secure", "privacy", "hack", "password", "risk", "सुरक्षा", "हैकिंग", "पासवर्ड", "गोपनीयता")),
            Triple("Business", "business planning, operations, marketing", listOf("business", "market", "customer", "sell", "startup", "marketing", "व्यापार", "बिजनेस", "बाजार", "ग्राहक", "कमाई")),
            Triple("Data", "data analysis, statistics, spreadsheets", listOf("data", "excel", "chart", "number", "analysis", "statistics", "डेटा", "गणना", "नंबर", "विश्लेषण")),
            Triple("Writing", "writing, translation, communication", listOf("write", "email", "translate", "story", "content", "script", "लिखो", "लिखना", "ईमेल", "अनुवाद", "कहानी")),
            Triple("Learning", "teaching, curriculum, explanations", listOf("learn", "study", "teach", "explain", "course", "school", "सीखना", "पढ़ाई", "समझाओ", "सिखाओ", "कोर्स")),
            Triple("Design", "UX, product design, visual concepts", listOf("design", "ui", "ux", "image", "layout", "brand", "डिजाइन", "इमेज", "फोटो", "बनाओ")),
            Triple("Planning", "project planning, task decomposition", listOf("plan", "schedule", "project", "steps", "organize", "योजना", "प्लान", "काम", "स्टेप", "प्रोजेक्ट")),
            Triple("General", "reasoning, quality assurance, user support", listOf("help", "idea", "problem", "advice", "general", "मदद", "समस्या", "सलाह", "कैसे", "क्या")),
            Triple("Science", "science literacy and evidence evaluation", listOf("science", "physics", "chemistry", "biology", "विज्ञान", "भौतिकी", "रसायन")),
            Triple("Math", "mathematics, logic and calculations", listOf("math", "algebra", "geometry", "equation", "गणित", "हिसाब", "सूत्र")),
            Triple("Finance", "budgeting and financial education", listOf("finance", "budget", "loan", "interest", "invest", "पैसा", "बजट", "लोन", "ब्याज", "निवेश")),
            Triple("Legal Info", "general legal information", listOf("legal", "law", "contract", "rights", "कानून", "अधिकार")),
            Triple("Health Info", "general health education", listOf("health", "medical", "symptom", "doctor", "स्वास्थ्य", "डॉक्टर", "लक्षण")),
            Triple("Productivity", "workflow and personal productivity", listOf("productivity", "workflow", "focus", "habit", "समय", "आदत")),
            Triple("Customer Support", "support and troubleshooting", listOf("support", "troubleshoot", "customer service", "समर्थन", "शिकायत")),
            Triple("Education", "lesson design and explanations", listOf("lesson", "quiz", "exam", "education", "पाठ", "परीक्षा", "शिक्षा")),
            Triple("Operations", "process design and logistics", listOf("operations", "logistics", "process", "inventory", "प्रक्रिया", "स्टॉक", "डिलीवरी")),
            Triple("Media", "video, audio and social media content production", listOf("video", "youtube", "shorts", "reel", "podcast", "thumbnail", "वीडियो", "यूट्यूब", "रील", "थंबनेल"))
        )
        val directory = ArrayList<AgentProfile>(500)
        var id = 1
        for ((department, specialty, keywords) in departments) {
            for (slot in 1..100) directory.add(AgentProfile(id++, department, specialty + " (unit " + slot + ")", keywords))
        }
        return directory
    }

    private fun runAgentSwarm(apiKey: String, task: String): String {
        val directory = buildAgentDirectory()
        val taskLower = task.lowercase()
        val selected = directory.groupBy { it.department }.map { (_, agents) ->
            val profile = agents.first()
            Pair(profile, profile.keywords.count { taskLower.contains(it) })
        }.sortedByDescending { it.second }.take(3).map { it.first }
        val stages = ArrayList<Pair<String, String>>()
        stages.add(Pair("Chief Coordinator", "Create a concise task brief, assumptions, constraints and plan. Task: " + task))
        for (agent in selected) {
            stages.add(Pair(agent.department + " Agent " + agent.id, "You specialize in " + agent.specialty + ". Solve relevant parts, provide concrete findings, state uncertainty and do not invent facts. Original task: " + task))
        }
        stages.add(Pair("Independent Quality Reviewer", "Review specialist outputs for correctness, contradictions, safety, omissions and unsupported claims. Produce one polished final answer. Original task: " + task))
        var context = "Agent directory: 20 departments, 100 profiles each, 2000 logical profiles. This request activates one coordinator, three task-selected specialists and one reviewer in five sequential Gemini API calls. These are role profiles, not 2000 independent models.\nTASK: " + task
        for ((index, stage) in stages.withIndex()) {
            mainHandler.post { addMessage("GOD AI: Swarm " + (index + 1) + "/" + stages.size + " — " + stage.first + " active...") }
            val instruction = "You are " + stage.first + " in GOD AI 500-profile directory. " + stage.second + " Use prior team notes. Reply in the user language. Never claim tools were run or actions completed without evidence."
            val contents = JSONArray().put(JSONObject().put("role", "user").put("parts", JSONArray().put(JSONObject().put("text", context + "\n\nTEAM NOTES:\n" + context))))
            val result = callGeminiStage(apiKey, instruction, contents)
            if (result.startsWith("Connection error:")) return result
            context += "\n\n" + stage.first + " OUTPUT:\n" + result
            if (context.length > 18000) context = context.takeLast(18000)
        }
        return context.substringAfterLast("Independent Quality Reviewer OUTPUT:\n", context)
    }
    private fun callGeminiStage(apiKey: String, instruction: String, contents: JSONArray): String {
        var attempt = 0
        while (true) {
            val result = callGeminiRequest(apiKey, instruction, contents)
            val temporary = result.contains("503") ||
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
        if (mode == "PI Autopilot") {
            addMessage("Aap: $prompt")
            input.text.clear()
            startPiAutopilot(prompt)
            return
        }
        if (mode == "100-Agent Lab") {
            addMessage("Aap: $prompt")
            input.text.clear()
            startHundredAgentLab(prompt)
            return
        }
        if (mode == "Offline Council") {
            addMessage("Aap: $prompt")
            input.text.clear()
            startOfflineCouncil(prompt)
            return
        }
        // Phone commands are handled locally before API-key checks: no internet/API required.
        val offlineResult = try { OfflineCommandEngine.execute(this, prompt) } catch (e: Exception) {
            "Phone command failed: ${e.message ?: "Android blocked this action."}"
        }
        if (offlineResult != null) {
            addMessage("Aap: $prompt")
            addMessage("GOD AI (OFFLINE): $offlineResult")
            input.text.clear()
            return
        }
        if (mode == "Mobile Control") {
            addMessage("Aap: $prompt")
            addMessage("GOD AI (OFFLINE): " + OfflineCommandEngine.helpText())
            input.text.clear()
            return
        }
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
                when (selectedMode) {
                    "Agent Team" -> runAgentTeam(apiKey, prompt)
                    "2000-Agent Swarm" -> runAgentSwarm(apiKey, prompt)
                    else -> callGemini(apiKey)
                }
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
            val temporary = result.contains("503") ||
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
                // Gemini Google Search grounding lets the model look up current public information.
                .put("tools", JSONArray().put(JSONObject().put("google_search", JSONObject())))
                .put("generationConfig", JSONObject().put("temperature", 0.7).put("maxOutputTokens", 2048))
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val response = BufferedReader(InputStreamReader(stream)).use { it.readText() }
            val json = JSONObject(response)
            if (code !in 200..299) {
                val detail = json.optJSONObject("error")?.optString("message") ?: "HTTP $code"
                if (code == 429) return "Connection error: HTTP 429 — Gemini API quota/rate limit poori ho gayi hai. Google AI Studio mein usage aur model limits check karein: https://aistudio.google.com/rate-limit . Agent Team aur 2000-Agent mode ek task mein multiple API calls karte hain, isliye quota jaldi use hota hai. API key chat mein share na karein."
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
            val answer = result.toString().ifBlank { "AI se khaali response mila. Dobara try karein." }
            val grounding = candidates?.optJSONObject(0)?.optJSONObject("groundingMetadata")
            val chunks = grounding?.optJSONArray("groundingChunks")
            val sources = LinkedHashSet<String>()
            if (chunks != null) {
                for (i in 0 until chunks.length()) {
                    val web = chunks.optJSONObject(i)?.optJSONObject("web") ?: continue
                    val uri = web.optString("uri", "")
                    val title = web.optString("title", "Web source")
                    if (uri.startsWith("https://") || uri.startsWith("http://")) {
                        sources.add("$title — $uri")
                    }
                }
            }
            return if (sources.isNotEmpty()) answer + "\n\nSources (Google Search):\n" + sources.take(5).joinToString("\n")
            else answer
        } finally {
            connection.disconnect()
        }
    }

    private fun addMessage(message: String) {
        val item = TextView(this).apply {
            text = message
            textSize = 15f
            setTextColor(Color.WHITE)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = dp(15).toFloat()
                setColor(if (message.startsWith("Aap:")) Color.rgb(35, 67, 103) else Color.rgb(30, 43, 66))
                setStroke(dp(1), Color.rgb(53, 76, 108))
            }
            alpha = 0f
        }
        val params = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        params.setMargins(0, 7, 0, 7)
        chat.addView(item, params)
        item.animate().alpha(1f).setDuration(260).start()
    }

    override fun onDestroy() {
        councilRunning = false
        councilThread?.interrupt()
        worker.shutdown()
        super.onDestroy()
    }
}
