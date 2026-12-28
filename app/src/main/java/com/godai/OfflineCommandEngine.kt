package com.godai

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import java.util.Locale

/**
 * On-device command router. Runs locally; never calls a network or AI API.
 * Android will still show system permission/confirmation UI where required.
 */
object OfflineCommandEngine {
    private fun normalize(value: String): String =
        value.lowercase(Locale.ROOT).trim()
            .replace("ё", "е")
            .replace(Regex("[^\\p{L}\\p{N} ]"), " ")
            .replace(Regex("\\s+"), " ")

    private val apps = mapOf(
        "youtube" to listOf("com.google.android.youtube"),
        "whatsapp" to listOf("com.whatsapp"),
        "chrome" to listOf("com.android.chrome", "com.google.android.chrome"),
        "maps" to listOf("com.google.android.apps.maps"),
        "google maps" to listOf("com.google.android.apps.maps"),
        "camera" to listOf("com.android.camera", "com.google.android.GoogleCamera"),
        "calculator" to listOf("com.google.android.calculator", "com.android.calculator2"),
        "settings" to listOf("com.android.settings"),
        "phone" to listOf("com.google.android.dialer", "com.android.dialer"),
        "messages" to listOf("com.google.android.apps.messaging", "com.android.messaging")
    )

    fun helpText(): String = """
Offline Mobile Control active — no API or internet is used for these commands.

Try:
• open YouTube / WhatsApp / Chrome / Camera / Settings
• Wi-Fi settings / Bluetooth settings / Internet settings
• brightness settings / display settings / sound settings
• volume up / volume down / mute media

Android protects sensitive actions. GOD AI will open the relevant system screen;
it cannot silently bypass permissions, unlock the phone, read private chats,
or control every app without the user's explicit accessibility permission.
    """.trimIndent()

    /** Returns null when this is not a recognized phone command. */
    fun execute(context: Context, command: String): String? {
        val text = normalize(command)
        if (text.isBlank()) return null

        if (text in setOf("help", "help me", "commands", "offline help", "मदद", "कमांड", "क्या कर सकते हो")) {
            return helpText()
        }

        val appAliases = mapOf(
            "youtube" to "youtube", "यूट्यूब" to "youtube",
            "whatsapp" to "whatsapp", "व्हाट्सएप" to "whatsapp",
            "chrome" to "chrome", "क्रोम" to "chrome",
            "maps" to "maps", "google maps" to "google maps", "मैप" to "maps", "मैप्स" to "maps",
            "camera" to "camera", "कैमरा" to "camera",
            "calculator" to "calculator", "कैलकुलेटर" to "calculator",
            "settings" to "settings", "सेटिंग" to "settings", "सेटिंग्स" to "settings",
            "phone" to "phone", "dialer" to "phone", "फोन" to "phone",
            "messages" to "messages", "संदेश" to "messages"
        )
        val openWords = listOf("open ", "launch ", "start ", "खोलो ", "चालू करो ")
        for ((alias, appKey) in appAliases) {
            val matches = text == alias || openWords.any { text == it + alias } ||
                text == "open $appKey" || text == "खोलो $alias"
            if (matches) return launchApp(context, appKey)
        }

        return when {
            text.contains("wifi") || text.contains("wi fi") || text.contains("वाई फाई") ->
                openSettings(context, Settings.ACTION_WIFI_SETTINGS, "Wi-Fi settings")
            text.contains("bluetooth") || text.contains("ब्लूटूथ") ->
                openSettings(context, Settings.ACTION_BLUETOOTH_SETTINGS, "Bluetooth settings")
            text.contains("internet settings") || text.contains("network settings") ||
                text.contains("इंटरनेट सेटिंग") ->
                openSettings(context, if (Build.VERSION.SDK_INT >= 29) "android.settings.panel.action.INTERNET_CONNECTIVITY" else Settings.ACTION_WIRELESS_SETTINGS, "Internet settings")
            text.contains("brightness") || text.contains("display settings") ||
                text.contains("ब्राइटनेस") || text.contains("स्क्रीन सेटिंग") ->
                openSettings(context, Settings.ACTION_DISPLAY_SETTINGS, "Display settings")
            text.contains("sound settings") || text.contains("audio settings") ||
                text.contains("ध्वनि सेटिंग") || text.contains("आवाज सेटिंग") ->
                openSettings(context, Settings.ACTION_SOUND_SETTINGS, "Sound settings")
            text in setOf("volume up", "increase volume", "आवाज बढ़ाओ", "वॉल्यूम बढ़ाओ") -> {
                val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
                "Media volume बढ़ा दिया।"
            }
            text in setOf("volume down", "decrease volume", "आवाज कम करो", "वॉल्यूम कम करो") -> {
                val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
                "Media volume कम कर दिया।"
            }
            text in setOf("mute media", "mute volume", "मीडिया म्यूट करो") -> {
                val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_MUTE, AudioManager.FLAG_SHOW_UI)
                "Media mute command भेज दिया।"
            }
            else -> null
        }
    }

    private fun launchApp(context: Context, appKey: String): String {
        val packages = apps[appKey] ?: return "इस ऐप का launcher अभी उपलब्ध नहीं है।"
        for (packageName in packages) {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return "$appKey खोल रहा हूँ।"
            }
        }
        return "$appKey इस फोन में installed नहीं मिला।"
    }

    private fun openSettings(context: Context, action: String, label: String): String {
        return try {
            val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (intent.resolveActivity(context.packageManager) == null) {
                context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                "$label का direct page उपलब्ध नहीं था; main Settings खोली है।"
            } else {
                context.startActivity(intent)
                "$label खोल दी है। यहाँ बदलाव तुम खुद confirm कर सकते हो।"
            }
        } catch (_: Exception) {
            "Android ने $label खोलने की अनुमति नहीं दी। इसे Settings से manually खोलो।"
        }
    }
}
