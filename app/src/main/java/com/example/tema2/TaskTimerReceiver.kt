package com.example.tema2

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class TaskTimerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getStringExtra("TASK_ID") ?: ""
        val taskTitle = intent.getStringExtra("TASK_TITLE") ?: "Task"

        NotificationHelper.createChannel(context)
        NotificationHelper.showNotification(
            context = context,
            title = "Timer Expired",
            message = "Time is up for: $taskTitle",
            id = taskId.hashCode()
        )
    }
}
