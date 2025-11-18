package com.example.dailyzen

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import com.example.dailyzen.databinding.FragmentEatingBinding
import com.example.dailyzen.ui.charts.SimpleBarChartView
import com.example.dailyzen.ui.charts.SimplePieChartView
import java.util.Calendar
import kotlin.math.roundToInt

class EatingFragment : Fragment() {

    private var _binding: FragmentEatingBinding? = null
    private val binding get() = _binding!!

    private var pieChart: SimplePieChartView? = null
    private var barChart: SimpleBarChartView? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, s: Bundle?): View {
        _binding = FragmentEatingBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(v: View, s: Bundle?) {
        super.onViewCreated(v, s)

        // Back button on toolbar
        binding.toolbarTop.setNavigationOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }

        (binding.ddType as? AutoCompleteTextView)?.setAdapter(
            ArrayAdapter(
                requireContext(),
                android.R.layout.simple_list_item_1,
                listOf("Healthy", "Okay", "Indulgent")
            )
        )
        binding.ddType.setText("Healthy", false)

        pieChart = ensurePieChart()
        barChart = ensureBarChart()

        binding.btnAddHealthy.setOnClickListener {
            Prefs.addMeal(requireContext(), "Healthy", 350); refreshUi()
        }
        binding.btnAddOkay.setOnClickListener {
            Prefs.addMeal(requireContext(), "Okay", 500); refreshUi()
        }
        binding.btnAddIndulge.setOnClickListener {
            Prefs.addMeal(requireContext(), "Indulgent", 700); refreshUi()
        }

        binding.btnAddCustom.setOnClickListener {
            val type = binding.ddType.text?.toString().takeIf { !it.isNullOrBlank() } ?: "Healthy"
            val cals = binding.etCalories.text?.toString()?.toIntOrNull()
            if (cals == null) {
                Toast.makeText(requireContext(), "Enter calories (number)", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            Prefs.addMeal(requireContext(), type, cals)
            binding.etCalories.text?.clear()
            refreshUi()
        }

        binding.btnSetCalTarget.setOnClickListener {
            val t = binding.etCalTarget.text?.toString()?.toIntOrNull()?.coerceAtLeast(0)
            if (t == null) {
                Toast.makeText(requireContext(), "Enter daily target (kcal)", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            Prefs.setCaloriesTarget(requireContext(), t)
            refreshUi()
        }

        binding.btnResetTodayMeals.setOnClickListener {
            val (start, end) = todayBounds()
            val rest = Prefs.loadMeals(requireContext()).filterNot { it.timestamp in start..end }
            Prefs.saveMeals(requireContext(), rest)
            refreshUi()
        }

        binding.etCalTarget.setText(Prefs.caloriesTarget(requireContext()).toString())
        refreshUi()
    }

    private fun refreshUi() {
        val ctx = requireContext()
        val total = Prefs.todayCalories(ctx)
        val target = Prefs.caloriesTarget(ctx)
        val pct = if (target <= 0) 0 else ((total * 100f) / target).roundToInt().coerceIn(0, 100)

        binding.tvToday.text = "Today: $total / $target kcal"
        binding.progressCalories.setProgress(pct, true)
        binding.tvPct.text = "$pct%"

        val (start, end) = todayBounds()
        val todayMeals = Prefs.loadMeals(ctx).filter { it.timestamp in start..end }
        val counts = todayMeals.groupingBy { it.type }.eachCount()

        val pieData = listOf(
            SimplePieChartView.Slice("Healthy",   counts["Healthy"] ?: 0, 0xFF4CAF50.toInt()),
            SimplePieChartView.Slice("Okay",      counts["Okay"] ?: 0,    0xFFFFC107.toInt()),
            SimplePieChartView.Slice("Indulgent", counts["Indulgent"] ?: 0,0xFFF44336.toInt())
        )
        pieChart?.setData(pieData)
        barChart?.setValues(last7DayCalories())

        binding.emptyState.isVisible = todayMeals.isEmpty()
        binding.etCalTarget.setText(target.toString())
    }

    private fun ensurePieChart(): SimplePieChartView {
        val view = binding.pie
        return if (view is SimplePieChartView) view else {
            val container = view as ViewGroup
            container.removeAllViews()
            val chart = SimplePieChartView(requireContext())
            container.addView(chart,
                ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            chart
        }
    }

    private fun ensureBarChart(): SimpleBarChartView {
        val view = binding.bar
        return if (view is SimpleBarChartView) view else {
            val container = view as ViewGroup
            container.removeAllViews()
            val chart = SimpleBarChartView(requireContext())
            container.addView(chart,
                ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            chart
        }
    }

    private fun last7DayCalories(): List<Int> {
        val out = ArrayList<Int>(7)
        val all = Prefs.loadMeals(requireContext())
        for (i in 6 downTo 0) {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -i)
            cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
            val start = cal.timeInMillis
            cal.add(Calendar.DAY_OF_YEAR, 1)
            val end = cal.timeInMillis - 1
            out += all.filter { it.timestamp in start..end }.sumOf { it.calories }
        }
        return out
    }

    private fun todayBounds(): Pair<Long, Long> {
        val c = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val start = c.timeInMillis
        c.add(Calendar.DAY_OF_YEAR, 1)
        return start to (c.timeInMillis - 1)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
        pieChart = null
        barChart = null
    }
}
