package com.example.phonemate.data

import java.util.Locale

object FaqRepository {
    val entries = listOf(
        FaqEntry(
            category = "battery",
            question = "How can I improve my battery life?",
            answer = "To extend battery life, lower your screen brightness, enable Battery Saver mode, and turn off background app refresh for apps you rarely use. If you see battery percentage dropping rapidly, check for rogue apps consuming power in Settings > Battery."
        ),
        FaqEntry(
            category = "battery",
            question = "Should I leave my phone charging overnight?",
            answer = "Modern smartphones use lithium-ion batteries that prevent overcharging. However, keeping the battery constantly at 100% can degrade its lifespan slightly over time. Using optimized charging features (if available) helps mitigate this."
        ),
        FaqEntry(
            category = "battery",
            question = "Why is my phone getting hot while charging?",
            answer = "It is normal for phones to warm up during fast charging. However, if it becomes uncomfortably hot, try removing the case, avoiding intense tasks like gaming while plugged in, or switching to a slower charger."
        ),
        FaqEntry(
            category = "storage",
            question = "How do I free up storage space?",
            answer = "You can free up space by offloading unused apps, clearing app caches (especially for social media apps), deleting old downloaded files, and backing up photos/videos to the cloud before removing them locally."
        ),
        FaqEntry(
            category = "storage",
            question = "What is taking up 'System' or 'Other' storage?",
            answer = "'System' includes the Android OS and core files. 'Other' often consists of cached data, temporary files, and app data. A simple device restart can sometimes clear temporary files and reduce this footprint."
        ),
        FaqEntry(
            category = "storage",
            question = "Can I use an SD card?",
            answer = "If your device has a microSD card slot, you can move photos, videos, and some apps to it. Keep in mind that SD cards are generally slower than internal storage, so it's best not to install high-performance games on them."
        ),
        FaqEntry(
            category = "camera",
            question = "How do I take better low-light photos?",
            answer = "Use your camera's dedicated 'Night Mode'. Hold the phone as steady as possible, or use a tripod, as the shutter stays open longer. Tapping on the subject to focus and manually lowering exposure slightly can also reduce blur."
        ),
        FaqEntry(
            category = "camera",
            question = "How do I scan a QR code?",
            answer = "Open the default camera app and point it at the QR code. Make sure the code is centered and well-lit. A link or pop-up should appear on the screen for you to tap. You don't need a third-party app."
        ),
        FaqEntry(
            category = "camera",
            question = "What is HDR and when should I use it?",
            answer = "HDR (High Dynamic Range) combines multiple exposures to balance shadows and highlights. Use it for landscapes, sunsets, or scenes with bright light and dark shadows. Avoid it for fast-moving subjects."
        ),
        FaqEntry(
            category = "general",
            question = "My phone is running slowly, what should I do?",
            answer = "A simple restart often fixes temporary slowdowns. Also, ensure your software is up to date, check if your storage is almost full (aim for at least 10% free), and close unused apps if they are misbehaving."
        ),
        FaqEntry(
            category = "general",
            question = "How do I take a screenshot?",
            answer = "Press the Power button and Volume Down button simultaneously for a brief moment. You will see a flash on the screen, and a thumbnail will usually appear in the corner."
        ),
        FaqEntry(
            category = "general",
            question = "Is it safe to use public Wi-Fi?",
            answer = "Public Wi-Fi is generally insecure. Avoid accessing sensitive information like bank accounts without using a VPN. Ensure websites use HTTPS (padlock icon) when browsing on public networks."
        ),
        FaqEntry(
            category = "general",
            question = "How do I turn on Do Not Disturb?",
            answer = "Swipe down from the top of your screen to access Quick Settings and tap the 'Do Not Disturb' icon. You can customize which calls or notifications can bypass this mode in Settings > Sound."
        ),
        FaqEntry(
            category = "general",
            question = "What should I do if my phone gets wet?",
            answer = "Turn it off immediately. Do NOT plug it into a charger. Remove the case and SIM tray. Let it dry completely in a well-ventilated area for at least 24 hours before attempting to turn it back on."
        ),
        FaqEntry(
            category = "connectivity",
            question = "Bluetooth is not connecting to my device",
            answer = "Turn Bluetooth off and on again. If that fails, 'forget' the device in your Bluetooth settings and re-pair it. Also ensure the accessory is in pairing mode and has enough battery."
        )
    )

    fun getRelevantEntries(query: String, maxResults: Int = 3): List<FaqEntry> {
        val normalizedQuery = query.lowercase(Locale.getDefault())
        val words = normalizedQuery.split("\\W+".toRegex()).filter { it.isNotBlank() && it.length > 2 }
        
        if (words.isEmpty()) return emptyList()

        return entries.map { entry ->
            val content = (entry.question + " " + entry.answer + " " + entry.category).lowercase(Locale.getDefault())
            val score = words.count { word -> content.contains(word) }
            entry to score
        }
        .filter { it.second > 0 }
        .sortedByDescending { it.second }
        .take(maxResults)
        .map { it.first }
    }
}
