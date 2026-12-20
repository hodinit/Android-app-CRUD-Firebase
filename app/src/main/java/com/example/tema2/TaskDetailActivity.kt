package com.example.tema2

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FirebaseFirestore

class TaskDetailActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val taskId = intent.getStringExtra("TASK_ID")
        val initialTitle = intent.getStringExtra("TASK_TITLE") ?: ""
        val initialDesc = intent.getStringExtra("TASK_DESC") ?: ""
        val initialTimer = intent.getLongExtra("TASK_TIMER", 0L)
        val db = FirebaseFirestore.getInstance()
        val appCtx = applicationContext

        setContent {
            MaterialTheme {
                TaskDetailScreen(
                    isEditing = taskId != null,
                    initialTitle = initialTitle,
                    initialDesc = initialDesc,
                    initialTimer = initialTimer,
                    onBack = { finish() },
                    onSave = { title, desc, newTriggerAt ->
                        val data = hashMapOf<String, Any>(
                            "title" to title,
                            "description" to desc,
                            "completed" to false,
                            "timerTriggerAt" to newTriggerAt
                        )

                        if (taskId == null) {
                            val docRef = db.collection("tasks").document()
                            val newId = docRef.id

                            docRef.set(data).addOnFailureListener { e ->
                                Log.e("FIRESTORE", "Create failed", e)
                                Toast.makeText(appCtx, "Save failed: ${e.message}", Toast.LENGTH_LONG).show()
                            }

                            if (newTriggerAt > System.currentTimeMillis()) {
                                NotificationHelper.scheduleTimer(appCtx, newId, title, newTriggerAt)
                                Toast.makeText(
                                    appCtx,
                                    "Timer set for ${NotificationHelper.formatTime(newTriggerAt)}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                NotificationHelper.showNotification(appCtx, "Task Added", "Created: $title", 100)
                            }
                        } else {
                            db.collection("tasks").document(taskId).update(data)
                                .addOnFailureListener { e ->
                                    Log.e("FIRESTORE", "Update failed", e)
                                    Toast.makeText(appCtx, "Update failed: ${e.message}", Toast.LENGTH_LONG).show()
                                }

                            if (newTriggerAt > System.currentTimeMillis()) {
                                NotificationHelper.scheduleTimer(appCtx, taskId, title, newTriggerAt)
                                Toast.makeText(
                                    appCtx,
                                    "Timer set for ${NotificationHelper.formatTime(newTriggerAt)}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                NotificationHelper.cancelTimer(appCtx, taskId)
                                NotificationHelper.showNotification(appCtx, "Task Updated", "Updated: $title", 101)
                            }
                        }
                        finish()
                    },
                    onDelete = {
                        taskId?.let { id ->
                            NotificationHelper.cancelTimer(appCtx, id)
                            db.collection("tasks").document(id).delete()
                                .addOnFailureListener { e ->
                                    Log.e("FIRESTORE", "Delete failed", e)
                                    Toast.makeText(appCtx, "Delete failed: ${e.message}", Toast.LENGTH_LONG).show()
                                }
                        }
                        finish()
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailScreen(
    isEditing: Boolean,
    initialTitle: String,
    initialDesc: String,
    initialTimer: Long,
    onBack: () -> Unit,
    onSave: (String, String, Long) -> Unit,
    onDelete: () -> Unit
) {
    var title by remember { mutableStateOf(initialTitle) }
    var description by remember { mutableStateOf(initialDesc) }
    var selectedDelaySeconds by remember { mutableStateOf<Long?>(null) }
    var customMinutesText by remember { mutableStateOf("") }

    val timerStatus = when {
        customMinutesText.toLongOrNull()?.let { it > 0 } == true ->
            "New timer: ${customMinutesText} min from save"
        selectedDelaySeconds == 0L -> "Timer will be cleared"
        selectedDelaySeconds == 10L -> "New timer: 10 sec from save"
        selectedDelaySeconds == 60L -> "New timer: 1 min from save"
        selectedDelaySeconds == 300L -> "New timer: 5 min from save"
        initialTimer > System.currentTimeMillis() ->
            "Active timer: ${NotificationHelper.formatTime(initialTimer)}"
        initialTimer > 0L -> "Previous timer expired"
        else -> "No timer set"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEditing) "Edit Task" else "New Task") },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )

            Text(
                text = "Timer ($timerStatus)",
                style = MaterialTheme.typography.titleSmall
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(10L to "10s", 60L to "1m", 300L to "5m").forEach { (secs, label) ->
                    val isSelected = customMinutesText.isEmpty() && selectedDelaySeconds == secs
                    OutlinedButton(
                        onClick = {
                            customMinutesText = ""
                            selectedDelaySeconds = secs
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(if (isSelected) "[$label]" else label)
                    }
                }
                OutlinedButton(
                    onClick = {
                        customMinutesText = ""
                        selectedDelaySeconds = 0L
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text("Clear")
                }
            }

            OutlinedTextField(
                value = customMinutesText,
                onValueChange = { input ->
                    if (input.all(Char::isDigit)) {
                        customMinutesText = input
                        selectedDelaySeconds = null
                    }
                },
                label = { Text("Custom timer (minutes, optional)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    if (cleanTitle.isEmpty()) return@Button

                    val chosenDelay = selectedDelaySeconds
                    val customMins = customMinutesText.toLongOrNull()
                    val newTriggerAt = when {
                        customMins != null && customMins > 0 ->
                            System.currentTimeMillis() + customMins * 60_000L
                        chosenDelay == 0L -> 0L
                        chosenDelay != null ->
                            System.currentTimeMillis() + chosenDelay * 1000L
                        else -> initialTimer
                    }

                    onSave(cleanTitle, description.trim(), newTriggerAt)
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isEditing) "Update Task" else "Save Task")
            }

            if (isEditing) {
                OutlinedButton(
                    onClick = onDelete,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Delete Task", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
