package com.example.ui.experience.shared

/**
 * Converts backend chat moderation enum values into concise user-facing status text.
 * Unknown reason codes are deliberately not exposed as raw internal identifiers.
 */
fun formatFolioChatModerationStatus(status: String): String = when (status.trim().lowercase()) {
    "approved" -> "Approved"
    "pending_review" -> "Pending review"
    "rejected" -> "Not sent"
    else -> "Status unavailable"
}

fun formatFolioChatModerationReason(reason: String?): String? = when (reason?.trim()?.lowercase()) {
    null, "" -> null
    "request_declined" -> "The chat request was declined, so its opening message was not shared."
    else -> "The server did not share a displayable reason for this message."
}
