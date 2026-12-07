package com.example.ui.experience.shared

import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/**
 * Present server ISO-8601 timestamps in the device's local time zone and locale.
 * The original server value remains unchanged; malformed or timezone-free values
 * are returned verbatim rather than guessed.
 */
fun formatFolioTimestamp(value: String): String {
    val timestamp = runCatching {
        OffsetDateTime.parse(value, DateTimeFormatter.ISO_DATE_TIME)
    }.getOrNull() ?: return value

    val formatter = DateTimeFormatter
        .ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
        .withLocale(Locale.getDefault())

    return runCatching {
        timestamp.atZoneSameInstant(ZoneId.systemDefault()).format(formatter)
    }.getOrDefault(value)
}
