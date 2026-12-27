package azoth.core

/** "5 min ago" style text for the history list. */
object TimeAgo {
    fun format(now: Long, then: Long): String {
        val s = (now - then).coerceAtLeast(0) / 1000
        return when {
            s < 60 -> "just now"
            s < 3600 -> "${s / 60} min ago"
            s < 86400 -> "${s / 3600} h ago"
            s < 2 * 86400 -> "yesterday"
            s < 30 * 86400 -> "${s / 86400} days ago"
            else -> java.time.Instant.ofEpochMilli(then).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString()
        }
    }
}
