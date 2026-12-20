package com.example.tema2

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FirebaseFirestore

class CompletedTasksActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val db = FirebaseFirestore.getInstance()
        val appCtx = applicationContext

        setContent {
            MaterialTheme {
                CompletedTasksScreen(
                    onBack = { finish() },
                    onRestore = { task ->
                        db.collection("tasks").document(task.id)
                            .update("completed", false)
                            .addOnFailureListener { e ->
                                Toast.makeText(appCtx, "Restore failed: ${e.message}", Toast.LENGTH_LONG).show()
                            }
                    },
                    onDelete = { task ->
                        NotificationHelper.cancelTimer(appCtx, task.id)
                        db.collection("tasks").document(task.id)
                            .delete()
                            .addOnFailureListener { e ->
                                Toast.makeText(appCtx, "Delete failed: ${e.message}", Toast.LENGTH_LONG).show()
                            }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompletedTasksScreen(
    onBack: () -> Unit,
    onRestore: (Task) -> Unit,
    onDelete: (Task) -> Unit
) {
    val db = remember { FirebaseFirestore.getInstance() }
    val completedTasks = remember { mutableStateListOf<Task>() }

    DisposableEffect(Unit) {
        val listener = db.collection("tasks").addSnapshotListener { snapshots, error ->
            if (error != null) return@addSnapshotListener
            completedTasks.clear()
            snapshots?.documents?.forEach { doc ->
                val task = doc.toObject(Task::class.java)?.copy(id = doc.id)
                if (task != null && task.completed) completedTasks.add(task)
            }
        }
        onDispose { listener.remove() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Finished Tasks") },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (completedTasks.isEmpty()) {
                Text(
                    text = "No finished tasks yet.",
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(completedTasks, key = { it.id }) { task ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    textDecoration = TextDecoration.LineThrough
                                )
                                if (task.description.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = task.description,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(onClick = { onRestore(task) }) {
                                        Text("Restore")
                                    }
                                    TextButton(onClick = { onDelete(task) }) {
                                        Text("Delete", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
