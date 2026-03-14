package com.example.babycare

import java.util.UUID

enum class ReminderType(val displayName: String) {
    FEEDING("Feeding"),
    DIAPER("Diaper change"),
    SLEEP("Sleep"),
    MEDICINE("Medicine")
}

data class Reminder(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val type: ReminderType,
    val startAtMillis: Long,
    val intervalHours: Int,
    val enabled: Boolean = true
)
