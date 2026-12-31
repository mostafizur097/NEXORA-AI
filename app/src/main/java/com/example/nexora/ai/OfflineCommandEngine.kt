package com.example.nexora.ai

import com.example.nexora.data.ContactAliasEntity
import com.example.nexora.data.CustomCommandEntity

sealed class OfflineAction {
    data class OpenApp(val query: String, val displayLabel: String) : OfflineAction()
    data class OpenSettings(val settingsAction: String, val label: String) : OfflineAction()
    data class Flashlight(val enabled: Boolean) : OfflineAction()
    data class VolumeAdjust(val raise: Boolean) : OfflineAction()
    data class RingerMode(val mode: Int, val label: String) : OfflineAction()
    data class DialContact(val target: String, val resolvedPhone: String?, val resolvedName: String?) : OfflineAction()
    data class WebSearch(val query: String) : OfflineAction()
    data class OpenUrl(val url: String) : OfflineAction()
    data class AddTask(val title: String) : OfflineAction()
    data class AddNote(val title: String, val content: String) : OfflineAction()
    data class SaveMemory(val key: String, val value: String) : OfflineAction()
    data class NavigateScreen(val route: String, val label: String) : OfflineAction()
    data object ShowTasks : OfflineAction()
    data object OpenTermux : OfflineAction()
}

object OfflineCommandEngine {

    fun match(
        rawCommand: String,
        aliases: List<ContactAliasEntity> = emptyList(),
        customCommands: List<CustomCommandEntity> = emptyList()
    ): OfflineAction? {
        val text = rawCommand.trim()
        val lower = text.lowercase()
        if (text.isBlank()) return null

        // 1. User-defined custom commands first
        customCommands.firstOrNull { lower == it.triggerPhrase.trim().lowercase() }?.let { cmd ->
            return when (cmd.actionType) {
                "LAUNCH_APP" -> OfflineAction.OpenApp(cmd.targetValue, cmd.targetValue)
                "OPEN_URL" -> OfflineAction.OpenUrl(cmd.targetValue)
                "OPEN_SETTINGS" -> OfflineAction.OpenSettings(cmd.targetValue, cmd.triggerPhrase)
                else -> null
            }
        }

        // 2. Flashlight (BN + EN)
        if (lower.contains("flashlight on") || lower.contains("torch on") ||
            text.contains("ফ্ল্যাশলাইট চালু") || text.contains("টর্চ চালু") || text.contains("লাইট জ্বালাও")
        ) {
            return OfflineAction.Flashlight(true)
        }
        if (lower.contains("flashlight off") || lower.contains("torch off") ||
            text.contains("ফ্ল্যাশলাইট বন্ধ") || text.contains("টর্চ বন্ধ") || text.contains("লাইট নিভাও")
        ) {
            return OfflineAction.Flashlight(false)
        }

        // 3. Volume & Ringer
        if (lower.contains("volume up") || lower.contains("louder") || text.contains("ভলিউম বাড়াও") || text.contains("সাউন্ড বাড়াও")) {
            return OfflineAction.VolumeAdjust(true)
        }
        if (lower.contains("volume down") || lower.contains("quieter") || text.contains("ভলিউম কমাও") || text.contains("সাউন্ড কমাও")) {
            return OfflineAction.VolumeAdjust(false)
        }
        if (lower == "vibrate" || lower.contains("vibrate mode") || text.contains("ভাইব্রেট")) {
            return OfflineAction.RingerMode(android.media.AudioManager.RINGER_MODE_VIBRATE, "Vibrate")
        }
        if (lower.contains("normal mode") || lower.contains("ring mode") || text.contains("নরমাল মোড")) {
            return OfflineAction.RingerMode(android.media.AudioManager.RINGER_MODE_NORMAL, "Normal")
        }

        // 4. Settings panels (BN + EN)
        val settingsRules = listOf(
            listOf("wi-fi", "wifi", "ওয়াইফাই", "ওয়াই-ফাই") to (android.provider.Settings.ACTION_WIFI_SETTINGS to "Wi-Fi Settings"),
            listOf("bluetooth", "ব্লুটুথ") to (android.provider.Settings.ACTION_BLUETOOTH_SETTINGS to "Bluetooth Settings"),
            listOf("airplane", "flight mode", "এয়ারপ্লেন") to (android.provider.Settings.ACTION_AIRPLANE_MODE_SETTINGS to "Airplane Mode"),
            listOf("location", "gps", "লোকেশন") to (android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS to "Location Settings"),
            listOf("battery saver", "battery setting", "ব্যাটারি") to (android.provider.Settings.ACTION_BATTERY_SAVER_SETTINGS to "Battery Saver"),
            listOf("display setting", "brightness setting", "ডিসপ্লে") to (android.provider.Settings.ACTION_DISPLAY_SETTINGS to "Display Settings"),
            listOf("mobile data", "network setting", "মোবাইল নেটওয়ার্ক") to (android.provider.Settings.ACTION_DATA_ROAMING_SETTINGS to "Mobile Network"),
            listOf("notification setting", "নোটিফিকেশন") to (android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS to "Notification / DND Settings"),
            listOf("rotation", "রোটেট", "রোটেশন") to (android.provider.Settings.ACTION_DISPLAY_SETTINGS to "Screen Rotation Settings")
        )
        for ((keywords, pair) in settingsRules) {
            if (keywords.any { lower.contains(it) || text.contains(it) }) {
                return OfflineAction.OpenSettings(pair.first, pair.second)
            }
        }

        // 5. Termux & GitHub
        if (lower.contains("open termux") || lower == "termux" || text.contains("Termux খোলো") || text.contains("টার্মাক্স খোলো")) {
            return OfflineAction.OpenTermux
        }
        if (lower.contains("open github") || text.contains("GitHub খোলো") || text.contains("গিটহাব খোলো")) {
            return OfflineAction.OpenUrl("https://github.com")
        }

        // 6. Common App Launches (BN + EN)
        val appAliases = listOf(
            listOf("chrome", "ক্রোম") to "Chrome",
            listOf("firefox", "ফায়ারফক্স") to "Firefox",
            listOf("youtube", "ইউটিউব") to "YouTube",
            listOf("whatsapp", "হোয়াটসঅ্যাপ") to "WhatsApp"
        )
        if (lower.startsWith("open ") || text.contains("খোলো")) {
            for ((keys, label) in appAliases) {
                if (keys.any { lower.contains(it) || text.contains(it) }) {
                    return OfflineAction.OpenApp(label, label)
                }
            }
            if (lower.startsWith("open ")) {
                val target = text.removePrefix("open ").removePrefix("Open ").trim()
                if (target.isNotEmpty() && !target.contains("setting")) {
                    return OfflineAction.OpenApp(target, target)
                }
            }
        }

        // 7. Web Search
        if (lower.startsWith("search ") || lower.startsWith("google ") || text.contains("সার্চ করো")) {
            val q = text
                .replace(Regex("(?i)^(google-এ|google|search|সার্চ করো|খুঁজো)\\s*"), "")
                .replace("সার্চ করো", "")
                .replace("Google-এ", "")
                .trim()
            if (q.isNotEmpty()) return OfflineAction.WebSearch(q)
        }

        // 8. Calling / Alias recognition (BN + EN)
        if (lower.startsWith("call ") || text.contains("ফোন দাও") || text.contains("কল করো") || text.contains("ডায়াল করো")) {
            val targetRaw = text
                .replace(Regex("(?i)^call\\s+"), "")
                .replace("কে ফোন দাও", "")
                .replace("ফোন দাও", "")
                .replace("কে কল করো", "")
                .replace("কল করো", "")
                .replace("নাম্বারটা ডায়াল করো", "")
                .replace("ডায়াল করো", "")
                .trim()
            val aliasHit = aliases.firstOrNull { alias ->
                targetRaw.equals(alias.alias, ignoreCase = true) ||
                    text.lowercase().contains(alias.alias.lowercase())
            }
            return OfflineAction.DialContact(
                target = targetRaw.ifBlank { "Dialer" },
                resolvedPhone = aliasHit?.phoneNumber,
                resolvedName = aliasHit?.contactName ?: aliasHit?.alias
            )
        }

        // 9. Productivity shortcuts
        if (text.contains("আজকের কাজগুলো দেখাও") || text.contains("আমার কাজ") || lower == "show tasks" || lower == "my tasks") {
            return OfflineAction.ShowTasks
        }
        if (lower.startsWith("add task ") || lower.startsWith("remind me ") || text.contains("রিমাইন্ডার দাও")) {
            val clean = text
                .replace(Regex("(?i)^(add task|remind me to|remind me)\\s+"), "")
                .replace("আমাকে একটা রিমাইন্ডার দাও", "")
                .replace("রিমাইন্ডার দাও", "")
                .trim()
            if (clean.length >= 2) return OfflineAction.AddTask(clean)
        }
        if (lower.startsWith("note ") || lower.startsWith("add note ") || text.contains("নোট লিখো")) {
            val clean = text
                .replace(Regex("(?i)^(add note|note)\\s*[:\\-]?\\s*"), "")
                .replace("নোট লিখো", "")
                .trim()
            if (clean.isNotEmpty()) {
                return OfflineAction.AddNote(clean.take(40), clean)
            }
        }
        if (lower.startsWith("remember ") || text.contains("মনে রাখো")) {
            val clean = text
                .replace(Regex("(?i)^remember\\s+(that\\s+)?"), "")
                .replace("মনে রাখো", "")
                .trim()
            if (clean.isNotEmpty()) {
                return OfflineAction.SaveMemory("Note", clean)
            }
        }

        // 10. Internal screen navigation shortcuts
        if (text.contains("নোটগুলো দেখাও") || lower.contains("show notes")) {
            return OfflineAction.NavigateScreen("productivity", "Personal Assistant")
        }
        if (lower.contains("open security") || text.contains("সিকিউরিটি")) {
            return OfflineAction.NavigateScreen("security", "Security Center")
        }
        if (lower.contains("open browser") || text.contains("ব্রাউজার")) {
            return OfflineAction.NavigateScreen("browser", "Browser Agent")
        }

        return null
    }
}
