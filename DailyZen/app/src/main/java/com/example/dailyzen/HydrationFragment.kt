package com.example.dailyzen

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import com.example.dailyzen.databinding.FragmentHydrationBinding
import kotlin.math.roundToInt

class HydrationFragment : Fragment() {

    private var _binding: FragmentHydrationBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHydrationBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(v: View, s: Bundle?) {
        super.onViewCreated(v, s)

        // Edge-to-edge padding like before
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val sb = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(sb.left, sb.top, sb.right, sb.bottom)
            insets
        }
        binding.toolbarTop.setNavigationOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }


        // Top bar
        binding.toolbarTop.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_settings -> {
                    startActivity(android.content.Intent(requireContext(), SettingsActivity::class.java))
                    true
                }
                else -> false
            }
        }

        // Make sure the "today" bucket is correct (same behavior as Home)
        Prefs.waterTodayMl(requireContext()) // calls ensureWaterDay() internally

        // Reminder UI (kept as-is, but reads/writes via Prefs)
        binding.etIntervalMinutes.setText(Prefs.hydrationMinutes(requireContext()).toString())

        binding.btnEnableReminder.setOnClickListener {
            val mins = binding.etIntervalMinutes.text.toString().toIntOrNull()
            if (mins == null || mins <= 0) {
                toast("Enter minutes > 0"); return@setOnClickListener
            }
            Prefs.setHydration(requireContext(), mins, true)
            HydrationWorker.schedule(requireContext(), mins.toLong())
            toast("Hydration reminder ON ($mins min)")
        }
        binding.btnDisableReminder.setOnClickListener {
            Prefs.setHydration(requireContext(), Prefs.hydrationMinutes(requireContext()), false)
            HydrationWorker.cancel(requireContext())
            toast("Hydration reminder OFF")
        }

        // Wire buttons that update the *same* Prefs used by Home
        binding.btnAdd200.setOnClickListener { addWater(200) }
        binding.btnAdd350.setOnClickListener { addWater(350) }
        binding.btnAdd500.setOnClickListener { addWater(500) }

        binding.btnAddCustom.setOnClickListener {
            val ml = binding.etCustomMl.text?.toString()?.toIntOrNull()
            if (ml == null || ml <= 0) { toast("Enter ml > 0"); return@setOnClickListener }
            addWater(ml)
            binding.etCustomMl.text?.clear()
        }

        binding.btnChangeGoal.setOnClickListener {
            val ml = binding.etGoal.text?.toString()?.toIntOrNull()
            if (ml == null || ml < 200) { toast("Enter goal ≥ 200 ml"); return@setOnClickListener }
            Prefs.setWaterTargetMl(requireContext(), ml)
            toast("Daily goal set to ${ml}ml")
            updateUi()          // repaint numbers
            maybeCelebrateIfFull() // in case new goal drops below current intake
        }

        binding.btnResetToday.setOnClickListener {
            Prefs.resetTodayWater(requireContext())
            updateUi()
            toast("Today reset")
        }

        // Initial paint
        updateUi()
    }

    override fun onResume() {
        super.onResume()
        // Ensure we’re on the current day bucket and repaint (same as Home’s behavior)
        Prefs.waterTodayMl(requireContext())
        updateUi()
    }

    private fun addWater(ml: Int) {
        Prefs.addWaterMl(requireContext(), ml)
        updateUi()
        toast("+${ml}ml")
        maybeCelebrateIfFull()
    }

    private fun updateUi() {
        val ctx = requireContext()
        val goal = Prefs.waterTargetMl(ctx)
        val todayMl = Prefs.waterTodayMl(ctx)

        binding.tvGoal.text = "Goal: ${goal}ml"
        binding.tvIntake.text = "Today: ${todayMl}ml"

        // Progress %
        val pct = if (goal <= 0) 0 else ((todayMl * 100f) / goal).roundToInt().coerceIn(0, 100)
        // If your layout uses Material3 LinearProgressIndicator:
        binding.progressHydration.setProgress(pct, true)

        // If you have a bottle custom view, keep it; otherwise this is a no-op.
        runCatching {
            val level = if (goal <= 0) 0f else (todayMl.toFloat() / goal).coerceIn(0f, 1f)
            binding.waterBottle.setLevel(level)
        }

        // === ADDED: Goal Completion Status/Badge Logic ===
        val isCompleted = todayMl >= goal

        // This line assumes you have a TextView with the ID 'tvCompletedStatus'
        // in your fragment_hydration.xml layout to display the badge.
        runCatching {
            if (isCompleted) {
                // If the badge exists and the goal is met, show the status
                binding.tvCompletedStatus.text = "GOAL ACHIEVED 🎉"
                binding.tvCompletedStatus.visibility = View.VISIBLE
            } else {
                // Otherwise, hide the status
                binding.tvCompletedStatus.visibility = View.GONE
            }
        }
        // ===============================================
    }

    /** Show confetti+notification exactly once after reaching goal. */
    private fun maybeCelebrateIfFull() {
        val ctx = requireContext()
        val goal = Prefs.waterTargetMl(ctx)
        val todayMl = Prefs.waterTodayMl(ctx)
        if (goal <= 0 || todayMl < goal) return

        // Visual celebration
        runCatching {
            CelebrationOverlay.showOver(requireActivity().findViewById(android.R.id.content))
        }

        // Optional: smart notification for goal reached
        runCatching {
            NotificationUtils.notifyHydrationGoalReached(ctx, goal)
        }

        toast("Hydration goal achieved! 🎉")
    }

    private fun toast(msg: String) =
        Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}