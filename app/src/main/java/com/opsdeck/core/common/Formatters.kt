package com.opsdeck.core.common

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val shortTime: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d, HH:mm").withZone(ZoneId.systemDefault())

fun formatEpoch(epochMs: Long?): String =
    if (epochMs == null) "Never" else shortTime.format(Instant.ofEpochMilli(epochMs))

fun formatIso(iso: String?): String {
    if (iso.isNullOrBlank()) return "Unknown"
    return runCatching { shortTime.format(Instant.parse(iso)) }.getOrDefault(iso)
}

fun plural(count: Int, one: String, many: String): String =
    "$count ${if (count == 1) one else many}"
