package com.neural.launcher.domain

import java.text.Normalizer
import java.util.Locale

fun greetingForHour(hour: Int): String = when (hour.coerceIn(0, 23)) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    else -> "Good evening"
}

fun batteryPercent(level: Int, scale: Int): Int? =
    if (level < 0 || scale <= 0) null else ((level.toLong() * 100) / scale).coerceIn(0L, 100L).toInt()

private fun String.searchKey(): String = Normalizer.normalize(this, Normalizer.Form.NFD)
    .replace("\\p{M}+".toRegex(), "").lowercase(Locale.ROOT)

fun matchesAppQuery(label: String, packageName: String, query: String): Boolean {
    val terms = query.trim().searchKey().split("\\s+".toRegex()).filter(String::isNotBlank)
    val haystack = "${label.searchKey()} ${packageName.searchKey()}"
    return terms.all { it in haystack }
}

fun suggestedPackages(hour: Int): List<String> {
    val core = listOf("com.whatsapp", "com.spotify.music", "com.android.chrome", "com.google.android.GoogleCamera",
        "com.android.camera2", "com.motorola.camera3", "com.google.android.youtube",
        "com.google.android.apps.maps", "com.android.vending")
    return when (hour) {
        in 5..10 -> listOf("com.google.android.apps.maps", "com.whatsapp", "com.android.chrome") + core
        in 17..23 -> listOf("com.whatsapp", "com.spotify.music", "com.google.android.youtube") + core
        else -> core
    }.distinct()
}
