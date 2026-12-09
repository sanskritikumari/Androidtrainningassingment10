package com.example.conceptsdemo.ui

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.conceptsdemo.databinding.FragmentAddTaskBinding

/**
 * CONCEPT: Second Fragment on the back stack + form input/validation.
 * It writes through the SHARED ViewModel; TaskListFragment sees the new row
 * instantly because Room's Flow re-emits (no manual refresh, no callbacks).
 */
class AddTaskFragment : Fragment() {

    private var _binding: FragmentAddTaskBinding? = null
    private val binding get() = _binding!!
    private val viewModel: TaskViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAddTaskBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.saveButton.setOnClickListener {
            val title = binding.titleInput.text?.toString()?.trim().orEmpty()
            val desc = binding.descInput.text?.toString()?.trim().orEmpty()

            if (title.isEmpty()) {
                binding.titleLayout.error = "Title is required"
                return@setOnClickListener
            }
            viewModel.add(title, desc)
            hideKeyboard()
            parentFragmentManager.popBackStack()  // back to the list
        }
    }

    private fun hideKeyboard() {
        val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE)
            as InputMethodManager
        imm.hideSoftInputFromWindow(binding.root.windowToken, 0)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
