package com.example.notely.ui.styles

/**
 * One line of log text, parsed the way the spec's rule reads it: a time, a single level letter, a
 * tag, then the message. Anything that does not match is shown as plain text. Shared by the logcat
 * card and the logcat editor so the two cannot disagree.
 */
data class LogLine(
    val raw: String,
    val time: String?,
    val level: Char?,
    val tag: String?,
    val message: String
) {
    val parsed: Boolean get() = level != null
}

private val logPattern = Regex("^(\\d{2}:\\d{2}:\\d{2})\\s+([VDIWE])\\s+(\\S+)\\s+(.*)$")

fun parseLogLine(line: String): LogLine {
    val match = logPattern.find(line)
    return if (match != null) {
        LogLine(
            raw = line,
            time = match.groupValues[1],
            level = match.groupValues[2].first(),
            tag = match.groupValues[3],
            message = match.groupValues[4]
        )
    } else {
        LogLine(raw = line, time = null, level = null, tag = null, message = line)
    }
}

/** The badge colour for a level letter, from the spec's table. */
fun logLevelColor(level: Char): Long = when (level) {
    'I' -> 0xFF97C459
    'W' -> 0xFFFAC775
    'E' -> 0xFFF09595
    'D' -> 0xFF79C0FF
    else -> 0xFF8B949E
}
