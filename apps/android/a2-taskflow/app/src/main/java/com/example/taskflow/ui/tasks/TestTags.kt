package com.example.taskflow.ui.tasks

/** Stable semantics tags so UI tests can find elements without relying on visible text. */
object TestTags {
    const val ADD_TASK_FAB = "add_task_fab"
    fun taskRow(title: String) = "task_row:$title"
}
