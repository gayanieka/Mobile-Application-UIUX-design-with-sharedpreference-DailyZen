package com.example.dailyzen

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import com.example.dailyzen.databinding.FragmentStepsBinding
import com.example.dailyzen.ui.charts.SimpleLineChartView

class StepsFragment : Fragment() {

    private var _binding: FragmentStepsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, s: Bundle?): View {
        _binding = FragmentStepsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(v: View, s: Bundle?) {
        super.onViewCreated(v, s)

        // Back button on toolbar
        binding.toolbarTop.setNavigationOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }

        // Initial paint
        refreshUi()

        binding.btnAdd1k.setOnClickListener {
            val ctx = requireContext()
            Prefs.addSteps(ctx, 1000) // history
            // keep today's counter in sync
            Prefs.setStepsToday(ctx, Prefs.stepsToday(ctx) + 1000)
            refreshUi()
        }
        binding.btnAdd200.setOnClickListener {
            val ctx = requireContext()
            Prefs.addSteps(ctx, 200) // history
            // keep today's counter in sync
            Prefs.setStepsToday(ctx, Prefs.stepsToday(ctx) + 200)
            refreshUi()
        }
        binding.btnResetSteps.setOnClickListener {
            // reset today's steps only
            val ctx = requireContext()
            val today = Prefs.todayKey()
            val rest = Prefs.loadSteps(ctx).filterNot { it.dateKey == today }
            Prefs.saveSteps(ctx, rest)
            // also reset today's counter used by UI
            Prefs.setStepsToday(ctx, 0)
            refreshUi()
        }

        binding.btnSetTarget.setOnClickListener {
            val t = binding.etTarget.text?.toString()?.toIntOrNull()?.coerceAtLeast(0)
                ?: return@setOnClickListener
            Prefs.setStepsTarget(requireContext(), t)
            refreshUi()
        }
    }

    private fun refreshUi() {
        val ctx = requireContext()
        val target = Prefs.stepsTarget(ctx)
        val today = Prefs.stepsToday(ctx)
        val pct = if (target <= 0) 0 else ((today * 100f) / target).toInt().coerceIn(0, 100)
        binding.tvToday.text = "Today: $today / $target steps"
        binding.progressSteps.setProgress(pct, true)
        binding.tvPct.text = "$pct%"

        val last14 = Prefs.stepsLastNDays(ctx, 14).map { it.second }
        (binding.lineChart as SimpleLineChartView).setData(last14)

        // empty state?
        binding.emptyState.isVisible = last14.all { it == 0 }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
