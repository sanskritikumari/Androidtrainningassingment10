package com.example.conceptsdemo.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.conceptsdemo.databinding.FragmentTaskListBinding
import com.google.android.material.snackbar.Snackbar

/**
 * CONCEPT: Fragment (reusable piece of UI with its own lifecycle).
 *
 * COMBINATION:
 *   Fragment observes ViewModel LiveData (backed by Room)
 *   -> feeds RecyclerView
 *   -> row tap launches DetailActivity with an explicit Intent + extra
 *   -> long-press deletes, Snackbar offers Undo
 *   -> FAB asks the host Activity to swap in AddTaskFragment
 */
class TaskListFragment : Fragment() {

    // Binding is only valid between onCreateView and onDestroyView
    private var _binding: FragmentTaskListBinding? = null
    private val binding get() = _binding!!

    // Same ViewModel instance as AddTaskFragment (scoped to the Activity)
    private val viewModel: TaskViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTaskListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val adapter = TaskAdapter(
            onClick = { task ->
                startActivity(DetailActivity.newIntent(requireContext(), task.id))
            },
            onToggle = { task -> viewModel.toggleDone(task) },
            onLongClick = { task ->
                viewModel.delete(task)
                Snackbar.make(binding.root, "Deleted \"${task.title}\"", Snackbar.LENGTH_LONG)
                    .setAction("Undo") { viewModel.restore(task) }
                    .show()
            }
        )

        binding.recycler.layoutManager = LinearLayoutManager(requireContext())
        binding.recycler.adapter = adapter

        // viewLifecycleOwner: observation stops automatically when the view is destroyed
        viewModel.tasks.observe(viewLifecycleOwner) { tasks ->
            adapter.submitList(tasks)
            binding.emptyView.isVisible = tasks.isEmpty()
        }
        viewModel.pendingCount.observe(viewLifecycleOwner) { count ->
            binding.header.text = "$count pending task(s)"
        }

        binding.fab.setOnClickListener {
            (requireActivity() as? MainActivity)?.showAddTask()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null   // avoid leaking the view hierarchy
    }
}
