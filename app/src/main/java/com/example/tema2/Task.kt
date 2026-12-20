package com.example.tema2

data class Task(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val completed: Boolean = false,
    val timerTriggerAt: Long = 0L
)
