package com.example.util

import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

private val banglaDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

fun Int.toBanglaDigits(): String = this.toString().toBanglaDigits()
fun Long.toBanglaDigits(): String = this.toString().toBanglaDigits()

fun String.toBanglaDigits(): String = buildString(length) {
    for (ch in this@toBanglaDigits) {
        if (ch in '0'..'9') {
            append(banglaDigits[ch - '0'])
        } else {
            append(ch)
        }
    }
}

fun formatBanglaRelativeTime(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return "এইমাত্র"
    val diffMs = (System.currentTimeMillis() - date.time).coerceAtLeast(0L)
    val seconds = diffMs / 1000L
    val minutes = seconds / 60L
    val hours = minutes / 60L
    val days = hours / 24L

    return when {
        seconds < 60L -> "এইমাত্র"
        minutes < 60L -> "${minutes.toBanglaDigits()} মিনিট আগে"
        hours < 24L -> "${hours.toBanglaDigits()} ঘণ্টা আগে"
        days == 1L -> "গতকাল"
        days < 7L -> "${days.toBanglaDigits()} দিন আগে"
        else -> {
            val fmt = SimpleDateFormat("dd MMM, yyyy", Locale("bn", "BD"))
            fmt.format(date).toBanglaDigits()
        }
    }
}
