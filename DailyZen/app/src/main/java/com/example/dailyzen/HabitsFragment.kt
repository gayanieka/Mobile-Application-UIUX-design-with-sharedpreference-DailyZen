package com.example.dailyzen

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isGone
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.dailyzen.databinding.FragmentHabitsBinding

class HabitsFragment : Fragment() {

    private var _binding: FragmentHabitsBinding? = null
    private val binding get() = _binding!!

    private lateinit var habits: MutableList<Prefs.Habit>
    private lateinit var adapter: HabitAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHabitsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(v: View, s: Bundle?) {
        super.onViewCreated(v, s)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val sb = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(sb.left, sb.top, sb.right, sb.bottom)
            insets
        }

        binding.toolbarTop.setOnMenuItemClickListener { item ->
            if (item.itemId == R.id.action_settings) {
                startActivity(android.content.Intent(requireContext(), SettingsActivity::class.java))
                true
            } else false
        }

        // This resets per-day progress if a new day
        Prefs.ensureTodayProgress(requireContext())
        habits = Prefs.loadHabits(requireContext())

        adapter = HabitAdapter(
            items = habits,
            onEdit = { idx -> showAddEditDialog(idx) },
            onDelete = { idx ->
                habits.removeAt(idx)
                saveAndRefresh()
            },
            onIncrement = { idx ->
                val h = habits[idx]
                val before = h.completed
                if (h.completed < h.targetPerDay) h.completed++
                saveAndRefresh()
                if (before < h.targetPerDay && h.completed == h.targetPerDay) {
                    Toast.makeText(requireContext(), "Successfully completed!", Toast.LENGTH_SHORT).show()
                    CelebrationOverlay.showOver(requireActivity().findViewById(android.R.id.content))
                }
            },
            onDecrement = { idx ->
                val h = habits[idx]
                if (h.completed > 0) h.completed--
                saveAndRefresh()
            },
            onOpen = { idx ->
                val i = Intent(requireActivity(), HabitDetailActivity::class.java)
                    .putExtra("habit_index", idx)
                startActivity(i)
            }
        )

        binding.rvHabits.layoutManager = LinearLayoutManager(requireContext())
        binding.rvHabits.adapter = adapter

        binding.fabAddHabit.setOnClickListener { showAddEditDialog() }

        updateEmptyState()
        updateProgress(animated = false)
    }

    private fun showAddEditDialog(editIndex: Int? = null) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_habit, null)
        val etName = dialogView.findViewById<EditText>(R.id.etHabitName)
        val etTarget = dialogView.findViewById<EditText>(R.id.etHabitTarget)

        if (editIndex != null) {
            val h = habits[editIndex]
            etName.setText(h.name)
            etTarget.setText(h.targetPerDay.toString())
        }

        AlertDialog.Builder(requireContext())
            .setTitle(if (editIndex == null) "Add Habit" else "Edit Habit")
            .setView(dialogView)
            .setPositiveButton("Save") { d, _ ->
                val name = etName.text.toString().trim().ifEmpty { "New habit" }
                val target = (etTarget.text.toString().toIntOrNull() ?: 1).coerceAtLeast(1)

                if (editIndex == null) {
                    habits.add(Prefs.Habit(name, target, 0))
                } else {
                    habits[editIndex].apply {
                        this.name = name
                        this.targetPerDay = target
                        if (completed > targetPerDay) completed = targetPerDay
                    }
                }
                saveAndRefresh()
                d.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun saveAndRefresh() {
        Prefs.saveHabits(requireContext(), habits)
        adapter.notifyDataSetChanged()
        updateEmptyState()
        updateProgress(animated = true)
    }

    private fun updateEmptyState() {
        val isEmpty = habits.isEmpty()
        binding.emptyState.isVisible = isEmpty
        binding.rvHabits.isGone = isEmpty
    }

    private fun updateProgress(animated: Boolean) {
        var total = 0
        var done = 0
        for (h in habits) {
            total += h.targetPerDay
            done += h.completed.coerceAtMost(h.targetPerDay)
        }
        val pct = if (total <= 0) 0 else ((done * 100f) / total).toInt().coerceIn(0, 100)

        runCatching { binding.tvPercent.text = "$pct%" }
        binding.progressDay.setProgressCompat(pct, animated)
    }

    override fun onResume() {
        super.onResume()
        Prefs.ensureTodayProgress(requireContext()) // daily reset if needed
        val latest = Prefs.loadHabits(requireContext())
        habits.clear()
        habits.addAll(latest)
        adapter.notifyDataSetChanged()
        updateEmptyState()
        updateProgress(animated = true)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

}
