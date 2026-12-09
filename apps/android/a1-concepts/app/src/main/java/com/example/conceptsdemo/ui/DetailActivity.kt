package com.example.conceptsdemo.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.format.DateFormat
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.conceptsdemo.data.Task
import com.example.conceptsdemo.data.TaskRepository
import com.example.conceptsdemo.databinding.ActivityDetailBinding
import kotlinx.coroutines.launch

/**
 * CONCEPT: Second Activity.
 *  - Receives data through an EXPLICIT Intent extra (task id)
 *  - Loads from Room with lifecycleScope coroutines
 *  - Sends data out through an IMPLICIT Intent (ACTION_SEND -> any app that can share)
 *  - Up navigation back to MainActivity
 */
class DetailActivity : AppCompatActivity() {

    companion object {
        private const val EXTRA_TASK_ID = "extra_task_id"

        // Factory method: callers can't forget or misspell the extra key
        fun newIntent(context: Context, taskId: Long) =
            Intent(context, DetailActivity::class.java).putExtra(EXTRA_TASK_ID, taskId)
    }

    private lateinit var binding: ActivityDetailBinding
    private var task: Task? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        val id = intent.getLongExtra(EXTRA_TASK_ID, -1L)

        lifecycleScope.launch {
            task = TaskRepository(applicationContext).get(id)
            val t = task ?: run { finish(); return@launch }
            supportActionBar?.title = t.title
            binding.title.text = t.title
            binding.description.text = t.description.ifBlank { "(no description)" }
            binding.status.text = if (t.isDone) "Status: done ✔" else "Status: pending"
            binding.created.text = "Created: " +
                DateFormat.format("dd MMM yyyy, HH:mm", t.createdAt)
        }

        binding.shareButton.setOnClickListener { shareTask() }
    }

    private fun shareTask() {
        val t = task ?: return
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, t.title)
            putExtra(Intent.EXTRA_TEXT, "${t.title}\n\n${t.description}")
        }
        // The system finds every app that can handle ACTION_SEND text/plain
        startActivity(Intent.createChooser(send, "Share task via"))
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
