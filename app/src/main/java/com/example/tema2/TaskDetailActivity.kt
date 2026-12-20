package com.example.tema2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FirebaseFirestore

class TaskDetailActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val taskId = intent.getStringExtra("TASK_ID")
        val initialTitle = intent.getStringExtra("TASK_TITLE") ?: ""
        val initialDesc = intent.getStringExtra("TASK_DESC") ?: ""

        setContent {
            MaterialTheme {
                TaskDetailScreen(
                    taskId = taskId,
                    initialTitle = initialTitle,
                    initialDesc = initialDesc,
                    onBack = { finish() },
                    onSaved = { notifTitle, notifMessage, notifId ->
                        NotificationHelper.showNotification(
                            context = this,
                            title = notifTitle,
                            message = notifMessage,
                            id = notifId
                        )
                        finish()
                    },
                    onDeleted = { finish() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailScreen(
    taskId: String?,
    initialTitle: String,
    initialDesc: String,
    onBack: () -> Unit,
    onSaved: (String, String, Int) -> Unit,
    onDeleted: () -> Unit
) {
    val db = remember { FirebaseFirestore.getInstance() }
    var title by remember { mutableStateOf(initialTitle) }
    var description by remember { mutableStateOf(initialDesc) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val isEditing = taskId != null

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

            if (errorMessage != null) {
                Text(
                    text = "Error: $errorMessage",
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    val cleanDesc = description.trim()
                    if (cleanTitle.isEmpty()) return@Button

                    isSaving = true
                    errorMessage = null

                    val data = hashMapOf<String, Any>(
                        "title" to cleanTitle,
                        "description" to cleanDesc
                    )

                    if (!isEditing) {
                        // CREATE
                        db.collection("tasks").add(data)
                            .addOnSuccessListener {
                                onSaved("Task Added", "Created: $cleanTitle", 100)
                            }
                            .addOnFailureListener { e ->
                                isSaving = false
                                errorMessage = e.message
                            }
                    } else {
                        // UPDATE
                        db.collection("tasks").document(taskId!!).update(data)
                            .addOnSuccessListener {
                                onSaved("Task Updated", "Updated: $cleanTitle", 101)
                            }
                            .addOnFailureListener { e ->
                                isSaving = false
                                errorMessage = e.message
                            }
                    }
                },
                enabled = title.isNotBlank() && !isSaving,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isEditing) "Update Task" else "Save Task")
            }

            if (isEditing) {
                OutlinedButton(
                    onClick = {
                        isSaving = true
                        errorMessage = null
                        // DELETE
                        db.collection("tasks").document(taskId!!).delete()
                            .addOnSuccessListener { onDeleted() }
                            .addOnFailureListener { e ->
                                isSaving = false
                                errorMessage = e.message
                            }
                    },
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Delete Task", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
