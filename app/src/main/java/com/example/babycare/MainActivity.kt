package com.example.babycare

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.text.format.DateFormat
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import java.util.Calendar

class MainActivity : ComponentActivity() {
    private lateinit var storage: ReminderStorage
    private lateinit var scheduler: ReminderScheduler

    private val requestNotificationsPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        storage = ReminderStorage(this)
        scheduler = ReminderScheduler(this)

        maybeRequestNotificationPermission()

        setContent {
            MaterialTheme {
                val reminders = remember { mutableStateListOf<Reminder>().apply { addAll(storage.load()) } }
                ReminderScreen(
                    reminders = reminders,
                    onAddReminder = { reminder ->
                        reminders.add(reminder)
                        storage.save(reminders)
                        scheduler.schedule(reminder)
                    },
                    onDeleteReminder = { reminder ->
                        reminders.remove(reminder)
                        storage.save(reminders)
                        scheduler.cancel(reminder)
                    }
                )
            }
        }
    }

    private fun maybeRequestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestNotificationsPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

@Composable
private fun ReminderScreen(
    reminders: List<Reminder>,
    onAddReminder: (Reminder) -> Unit,
    onDeleteReminder: (Reminder) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(ReminderType.FEEDING) }
    var intervalHours by remember { mutableIntStateOf(3) }
    var startAtMillis by remember { mutableLongStateOf(System.currentTimeMillis() + 60_000L) }
    var dropdownExpanded by remember { mutableStateOf(false) }

    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text("Baby Care Scheduler", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Reminder title") },
            placeholder = { Text("e.g., Bottle feeding") }
        )

        Spacer(Modifier.height(8.dp))

        Button(onClick = { dropdownExpanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Type: ${selectedType.displayName}")
        }
        DropdownMenu(expanded = dropdownExpanded, onDismissRequest = { dropdownExpanded = false }) {
            ReminderType.entries.forEach { type ->
                DropdownMenuItem(
                    text = { Text(type.displayName) },
                    onClick = {
                        selectedType = type
                        dropdownExpanded = false
                    }
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = intervalHours.toString(),
            onValueChange = {
                intervalHours = it.toIntOrNull()?.coerceIn(1, 24) ?: intervalHours
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Repeat every (hours)") }
        )

        Spacer(Modifier.height(8.dp))

        Button(
            onClick = {
                val calendar = Calendar.getInstance().apply { timeInMillis = startAtMillis }
                TimePickerDialog(
                    context,
                    { _, hour, minute ->
                        val trigger = Calendar.getInstance().apply {
                            set(Calendar.HOUR_OF_DAY, hour)
                            set(Calendar.MINUTE, minute)
                            set(Calendar.SECOND, 0)
                            if (timeInMillis <= System.currentTimeMillis()) {
                                add(Calendar.DATE, 1)
                            }
                        }
                        startAtMillis = trigger.timeInMillis
                    },
                    calendar.get(Calendar.HOUR_OF_DAY),
                    calendar.get(Calendar.MINUTE),
                    DateFormat.is24HourFormat(context)
                ).show()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Choose first reminder time")
        }

        Spacer(Modifier.height(8.dp))

        Button(
            onClick = {
                if (title.isNotBlank()) {
                    onAddReminder(
                        Reminder(
                            title = title,
                            type = selectedType,
                            startAtMillis = startAtMillis,
                            intervalHours = intervalHours
                        )
                    )
                    title = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Add reminder")
        }

        Spacer(Modifier.height(16.dp))
        Text("Scheduled reminders", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(reminders, key = { it.id }) { reminder ->
                ReminderCard(reminder = reminder, onDelete = { onDeleteReminder(reminder) })
            }
        }
    }
}

@Composable
private fun ReminderCard(reminder: Reminder, onDelete: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f)) {
                Text(reminder.title, fontWeight = FontWeight.Bold)
                Text("Type: ${reminder.type.displayName}")
                Text("Every ${reminder.intervalHours} hour(s)")
            }
            Button(onClick = onDelete) {
                Text("Delete")
            }
        }
    }
}
