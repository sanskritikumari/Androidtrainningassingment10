package com.example.conceptsdemo.ui

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.conceptsdemo.data.Task
import com.example.conceptsdemo.databinding.ItemTaskBinding

/**
 * CONCEPT: RecyclerView + ListAdapter + DiffUtil + ViewHolder pattern.
 * DiffUtil computes the minimal change set, so only changed rows re-render
 * and insert/remove animations come for free.
 */
class TaskAdapter(
    private val onClick: (Task) -> Unit,
    private val onToggle: (Task) -> Unit,
    private val onLongClick: (Task) -> Unit
) : ListAdapter<Task, TaskAdapter.TaskViewHolder>(Diff) {

    inner class TaskViewHolder(private val b: ItemTaskBinding) :
        RecyclerView.ViewHolder(b.root) {

        fun bind(task: Task) {
            b.title.text = task.title
            b.description.text = task.description.ifBlank { "(no description)" }
            b.title.paintFlags =
                if (task.isDone) b.title.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                else b.title.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()

            b.checkbox.setOnCheckedChangeListener(null)   // avoid recycled-listener bugs
            b.checkbox.isChecked = task.isDone
            b.checkbox.setOnCheckedChangeListener { _, _ -> onToggle(task) }

            b.root.setOnClickListener { onClick(task) }
            b.root.setOnLongClickListener { onLongClick(task); true }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = TaskViewHolder(
        ItemTaskBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) =
        holder.bind(getItem(position))

    private object Diff : DiffUtil.ItemCallback<Task>() {
        override fun areItemsTheSame(old: Task, new: Task) = old.id == new.id
        override fun areContentsTheSame(old: Task, new: Task) = old == new
    }
}
