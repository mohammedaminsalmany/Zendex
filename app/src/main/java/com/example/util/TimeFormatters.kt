package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object TimeFormatters {
  fun relativeTime(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): String {
    if (timestampMs <= 0L) return "Recently"
    val diffSec = (nowMs - timestampMs) / 1000L
    if (diffSec < 60L) return "Just now"
    val diffMin = diffSec / 60L
    if (diffMin < 60L) return "${diffMin}m ago"
    val diffHr = diffMin / 60L
    if (diffHr < 24L) return "${diffHr}h ago"
    val diffDay = diffHr / 24L
    if (diffDay < 7L) return "${diffDay}d ago"
    return SimpleDateFormat("MMM d", Locale.US).format(Date(timestampMs))
  }

  fun updatedAgo(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): String {
    if (timestampMs <= 0L) return ""
    val diffMin = ((nowMs - timestampMs) / 60_000L).coerceAtLeast(0L)
    if (diffMin < 1L) return "just now"
    if (diffMin < 60L) return "$diffMin min ago"
    val diffHr = diffMin / 60L
    return if (diffHr < 24L) "$diffHr hr ago" else relativeTime(timestampMs, nowMs)
  }

  fun clockTime(timestampMs: Long): String {
    if (timestampMs <= 0L) return ""
    return SimpleDateFormat("h:mm a", Locale.US).format(Date(timestampMs))
  }

  fun absoluteDate(timestampMs: Long): String {
    if (timestampMs <= 0L) return ""
    return SimpleDateFormat("EEE, MMM d, h:mm a", Locale.US).format(Date(timestampMs))
  }

  fun dayLabel(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): String {
    if (timestampMs <= 0L) return "Earlier"
    val cal =
      Calendar.getInstance(Locale.US).apply {
        timeInMillis = nowMs
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }
    val todayStart = cal.timeInMillis
    val yesterdayStart = todayStart - 86_400_000L
    return when {
      timestampMs >= todayStart -> "Today"
      timestampMs >= yesterdayStart -> "Yesterday"
      else -> SimpleDateFormat("EEEE, MMM d", Locale.US).format(Date(timestampMs))
    }
  }

  fun plural(count: Int, singular: String, pluralForm: String): String =
    "$count ${if (count == 1) singular else pluralForm}"
}
