package com.example.findit.utils

fun timeAgo(timestampMillis: Long): String {
    val diff = System.currentTimeMillis() - timestampMillis
    if (diff < 0) return "just now"

    val seconds = diff / 1000
    val minutes = seconds / 60
    val hours = minutes / 60
    val days = hours / 24

    return when {
        seconds < 60 -> "just now"
        minutes < 60 -> "$minutes minute${if (minutes > 1) "s" else ""} ago"
        hours < 24 -> "$hours hour${if (hours > 1) "s" else ""} ago"
        days < 30 -> "$days day${if (days > 1) "s" else ""} ago"
        else -> "${days / 30} month${if (days / 30 > 1) "s" else ""} ago"
    }
}