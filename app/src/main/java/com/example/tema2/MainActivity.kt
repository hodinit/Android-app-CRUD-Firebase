package com.example.tema2

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging

class MainActivity : ComponentActivity() {

    private val requestPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Permission result handled */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        NotificationHelper.createChannel(this)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
            Log.d("FCM_TOKEN", token)
        }

        setContent {
            MaterialTheme {
                TaskListScreen(
                    onAddClick = {
                        startActivity(Intent(this, TaskDetailActivity::class.java))
                    },
                    onFinishedClick = {
                        startActivity(Intent(this, CompletedTasksActivity::class.java))
                    },
                    onTaskClick = { task ->
                        val intent = Intent(this, TaskDetailActivity::class.java).apply {
                            putExtra("TASK_ID", task.id)
                            putExtra("TASK_TITLE", task.title)
                            putExtra("TASK_DESC", task.description)
                            putExtra("TASK_TIMER", task.timerTriggerAt)
                        }
                        startActivity(intent)
                    },
                    onMarkDone = { task ->
                        NotificationHelper.cancelTimer(applicationContext, task.id)
                        FirebaseFirestore.getInstance()
                            .collection("tasks")
                            .document(task.id)
                            .update("completed", true)
                            .addOnFailureListener { e ->
                                Toast.makeText(
                                    applicationContext,
                                    "Update failed: ${e.message}",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskListScreen(
    onAddClick: () -> Unit,
    onFinishedClick: () -> Unit,
    onTaskClick: (Task) -> Unit,
    onMarkDone: (Task) -> Unit
) {
    val db = remember { FirebaseFirestore.getInstance() }
    val tasks = remember { mutableStateListOf<Task>() }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val listener = db.collection("tasks").addSnapshotListener { snapshots, error ->
            if (error != null) {
                errorMessage = error.message
                return@addSnapshotListener
            }
            errorMessage = null
            tasks.clear()
            snapshots?.documents?.forEach { doc ->
                val task = doc.toObject(Task::class.java)?.copy(id = doc.id)
                if (task != null && !task.completed) tasks.add(task)
            }
        }
        onDispose { listener.remove() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Tasks") },
                actions = {
                    TextButton(onClick = onFinishedClick) {
                        Text("Finished")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddClick) {
                Text("+", style = MaterialTheme.typography.headlineSmall)
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                errorMessage != null -> {
                    Text(
                        text = "Firestore error: $errorMessage",
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(16.dp)
                    )
                }
                tasks.isEmpty() -> {
                    Text(
                        text = "No active tasks. Tap + to add one.",
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(tasks, key = { it.id }) { task ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onTaskClick(task) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = false,
                                        onCheckedChange = { onMarkDone(task) }
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = task.title,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        if (task.description.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = task.description,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                        if (task.timerTriggerAt > 0L) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            val expired = task.timerTriggerAt <= System.currentTimeMillis()
                                            Text(
                                                text = if (expired) {
                                                    "Timer expired"
                                                } else {
                                                    "Timer: ${NotificationHelper.formatTime(task.timerTriggerAt)}"
                                                },
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (expired) {
                                                    MaterialTheme.colorScheme.error
                                                } else {
                                                    MaterialTheme.colorScheme.primary
                                                }
                                            )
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
}
