package com.example.babycare

import android.content.Context

class ReminderStorage(context: Context) {
    private val prefs = context.getSharedPreferences("baby_reminders", Context.MODE_PRIVATE)

    fun save(reminders: List<Reminder>) {
        val serialized = reminders.joinToString("\n") { reminder ->
            listOf(
                reminder.id,
                reminder.title,
                reminder.type.name,
                reminder.startAtMillis.toString(),
                reminder.intervalHours.toString(),
                reminder.enabled.toString()
            ).joinToString("|") { it.replace("|", " ").replace("\n", " ") }
        }
        prefs.edit().putString("list", serialized).apply()
    }

    fun load(): List<Reminder> {
        val value = prefs.getString("list", null) ?: return emptyList()
        return value
            .split("\n")
            .mapNotNull { line ->
                val parts = line.split("|")
                if (parts.size != 6) return@mapNotNull null
                runCatching {
                    Reminder(
                        id = parts[0],
                        title = parts[1],
                        type = ReminderType.valueOf(parts[2]),
                        startAtMillis = parts[3].toLong(),
                        intervalHours = parts[4].toInt(),
                        enabled = parts[5].toBoolean()
                    )
                }.getOrNull()
            }
    }
}
