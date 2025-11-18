package com.example.dailyzen

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.TextView // Import for View.VISIBLE/GONE if not already available
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.findNavController
import com.example.dailyzen.databinding.FragmentHomeDashboardBinding
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeDashboardBinding? = null
    private val binding get() = _binding!!

    // step counting helper
    private var stepsMgr: StepsManager? = null

    override fun onCreateView(
        inflater: android.view.LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(v: View, s: Bundle?) {
        super.onViewCreated(v, s)

        // ===== Greeting from the logged-in user (AuthManager) =====
        val email = AuthManager.getLoggedInEmail(requireContext())
        val name = if (email != null) {
            AuthManager.getUserName(requireContext(), email)
        } else {
            "User"
        }
        binding.tvGreeting.text = "Hi, $name 👋"

        // HYDRATION summary
        refreshHydrationCard()

        // HABITS summary
        refreshHabitsCard()

        // MOODS summary (small pie)
        val moods = Prefs.loadMoods(requireContext())
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH)
        val monthList = moods.filter { tsInMonth(it.timestamp, year, month) }
        binding.tvMonthMood.text = displayMonth(year, month)

        val pie = MoodPieChartView(requireContext())
        binding.pieMiniContainer.removeAllViews()
        val h = (resources.displayMetrics.density * 180).toInt()
        binding.pieMiniContainer.addView(
            pie,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, h)
        )
        pie.setData(monthList)

        // View buttons -> navigate via Activity's NavController

        binding.btnOpenHydration.setOnClickListener { navTo(R.id.nav_hydration) }
        binding.btnOpenHabits.setOnClickListener    { navTo(R.id.nav_habits) }
        binding.btnOpenMoods.setOnClickListener     { navTo(R.id.nav_mood) }
        binding.btnOpenSteps.setOnClickListener {


            // if use your HomeActivity tab switcher
            (activity as? HomeActivity)?.selectTab(R.id.nav_home) // keep in Home tab (optional)
            startActivity(Intent(requireContext(), StepsActivity::class.java)) // if you made a host activity
        }

        binding.btnOpenEating.setOnClickListener {


            //if use your HomeActivity tab switcher
            (activity as? HomeActivity)?.selectTab(R.id.nav_home) // keep in Home tab (optional)
            startActivity(Intent(requireContext(), EatingActivity::class.java)) // if you made a host activity
        }

        // Steps
        binding.btnStepsGoal.setOnClickListener { promptStepGoal() }
        paintStepsUI()
        ensureActivityRecognitionPermissionThenStart()

        //Eating quick actions
        val ctx = requireContext()
        binding.btnEatHealthy.setOnClickListener {
            Prefs.addMeal(ctx, "Healthy", 350); paintEatingUI()
        }
        binding.btnEatNeutral.setOnClickListener {
            Prefs.addMeal(ctx, "Okay", 500); paintEatingUI()
        }
        binding.btnEatTreat.setOnClickListener {
            Prefs.addMeal(ctx, "Indulgent", 700); paintEatingUI()
        }
        binding.btnEatingReset.setOnClickListener {
            val (start, end) = todayBounds()
            val rest = Prefs.loadMeals(ctx).filterNot { it.timestamp in start..end }
            Prefs.saveMeals(ctx, rest)
            paintEatingUI()
        }
        paintEatingUI()
    }

    /** Always navigate using the Activity’s NavHostFragment */
    private fun navTo(destId: Int) {
        runCatching {
            requireActivity().findNavController(R.id.nav_host_fragment).navigate(destId)
        }
    }

    //  Hydration

    private fun refreshHydrationCard() {
        val ctx = requireContext()
        val target = Prefs.waterTargetMl(ctx)
        val today = Prefs.waterTodayMl(ctx)
        val pct = if (target <= 0) 0 else ((today * 100f) / target).roundToInt().coerceIn(0, 100)

        binding.tvHydrationAmount.text = "$today / $target ml"
        binding.progressHydration.setProgressCompat(pct, true)

        // Check and display completion badge
        val isCompleted = today >= target

        binding.tvHydrationCompletedBadge.visibility = if (isCompleted) View.VISIBLE else View.GONE


        binding.btnAdd250.setOnClickListener {
            Prefs.addWaterMl(ctx, 250)
            refreshHydrationCard()
            if (Prefs.waterTodayMl(ctx) >= target) {
                runCatching { CelebrationOverlay.showOver(requireActivity().findViewById(android.R.id.content)) }
            }
        }
        binding.btnResetWater.setOnClickListener {
            Prefs.resetTodayWater(ctx)
            refreshHydrationCard()
        }
    }

    //Habits

    private fun refreshHabitsCard() {
        val habits = Prefs.loadHabits(requireContext())
        var total = 0
        var done = 0
        for (h in habits) {
            total += h.targetPerDay
            done += h.completed.coerceAtMost(h.targetPerDay)
        }
        val pct = if (total <= 0) 0 else ((done * 100f) / total).roundToInt().coerceIn(0, 100)
        binding.tvHabitsPercent.text = "$pct%"
        binding.progressHabits.setProgressCompat(pct, true)
        binding.tvHabitsSub.text = "Today: $done / $total units"

        // Check and display completion badge
        val isCompleted = pct == 100 && total > 0 // Only complete

        binding.tvHabitsCompletedBadge.visibility = if (isCompleted) View.VISIBLE else View.GONE

    }

    //  Moods helpers

    private fun tsInMonth(ts: Long, y: Int, m: Int): Boolean {
        val c = Calendar.getInstance().apply { timeInMillis = ts }
        return c.get(Calendar.YEAR) == y && c.get(Calendar.MONTH) == m
    }

    private fun displayMonth(year: Int, month: Int): String {
        val c = Calendar.getInstance().apply { set(year, month, 1) }
        return java.text.SimpleDateFormat("MMMM yyyy", java.util.Locale.getDefault()).format(c.time)
    }

    override fun onResume() {
        super.onResume()
        refreshHydrationCard()
        refreshHabitsCard()
        paintStepsUI()
        paintEatingUI()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        stepsMgr?.stop()
        _binding = null
    }

    // Steps

    private fun ensureActivityRecognitionPermissionThenStart() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val granted = ContextCompat.checkSelfPermission(
                requireContext(), Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                requestPermissions(arrayOf(Manifest.permission.ACTIVITY_RECOGNITION), 42)
                return
            }
        }
        startSteps()
    }

    override fun onRequestPermissionsResult(code: Int, perms: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(code, perms, results)
        if (code == 42) startSteps()
    }

    private fun startSteps() {
        stepsMgr?.stop()
        stepsMgr = StepsManager(requireContext()) { todaySteps ->
            Prefs.setStepsToday(requireContext(), todaySteps)
            paintStepsUI()
        }.also { it.start() }
    }

    private fun paintStepsUI() {
        val goal = Prefs.stepGoal(requireContext())
        val steps = Prefs.stepsToday(requireContext())
        val pct = if (goal <= 0) 0 else ((steps * 100f) / goal).roundToInt().coerceIn(0, 100)
        binding.tvSteps.text = "$steps / $goal"
        binding.progressSteps.setProgressCompat(pct, true)
        binding.tvStepsSub.text = if (stepsMgr?.available == true) "Counting with device sensor" else "Step sensor unavailable"

        // ** Check and display completion badge **
        val isCompleted = steps >= goal
        // NOTE: Assumes tvStepsCompletedBadge is the ID of the "Completed" TextView in XML
        binding.tvStepsCompletedBadge.visibility = if (isCompleted) View.VISIBLE else View.GONE
        // ***************************************
    }

    private fun promptStepGoal() {
        val input = android.widget.EditText(requireContext()).apply {
            hint = "Goal (e.g., 8000)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(Prefs.stepGoal(requireContext()).toString())
        }
        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle("Daily step goal")
            .setView(input)
            .setPositiveButton("Save") { d, _ ->
                val v = input.text.toString().toIntOrNull()?.coerceAtLeast(1000) ?: 8000
                Prefs.setStepGoal(requireContext(), v)
                paintStepsUI()
                d.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // ---------------- Eating (dashboard summary) ----------------

    private fun paintEatingUI() {
        val ctx = requireContext()
        val total = Prefs.todayCalories(ctx)
        val target = Prefs.caloriesTarget(ctx)
        val pct = if (target <= 0) 0 else ((total * 100f) / target).roundToInt().coerceIn(0, 100)

        // ** Check and display completion badge (Assuming completion means staying UNDER the target) **
        val isCompleted = total <= target
        // NOTE: Assumes tvEatingCompletedBadge is the ID of the "Completed" TextView in XML
        binding.tvEatingCompletedBadge.visibility = if (isCompleted) View.VISIBLE else View.GONE
        // ******************************************************************************************

        binding.tvEatingSummary.text = "Today: $total / $target kcal"
        binding.progressEating.setProgressCompat(pct, true)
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
}

private class StepsManager(
    private val ctx: Context,
    private val onUpdate: (todaySteps: Int) -> Unit
) : SensorEventListener {

    private val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val sensor: Sensor? = sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    var available: Boolean = sensor != null
        private set

    fun start() {
        if (sensor != null) {
            rolloverIfNewDay()
            sm.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL)
        } else {
            // no sensor: keep using stored steps
            onUpdate(Prefs.stepsToday(ctx))
        }
    }

    fun stop() = sm.unregisterListener(this)

    override fun onSensorChanged(e: SensorEvent) {
        if (e.sensor.type != Sensor.TYPE_STEP_COUNTER) return
        rolloverIfNewDay()
        val raw = e.values[0].toLong() // device lifetime steps

        // If no baseline set for today yet, capture it now
        if (Prefs.stepBaseRaw(ctx) <= 0L) {
            Prefs.setStepBaseRaw(ctx, raw)
        }

        val base = Prefs.stepBaseRaw(ctx)
        val today = (raw - base).coerceAtLeast(0L).toInt()
        Prefs.setStepsToday(ctx, today)
        onUpdate(today)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun rolloverIfNewDay() {
        val todayKey = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
        if (Prefs.stepDay(ctx) != todayKey) {
            Prefs.setStepDay(ctx, todayKey)
            Prefs.setStepsToday(ctx, 0)
            // baseline set lazily on first event via onSensorChanged()
            Prefs.setStepBaseRaw(ctx, 0L)
        }
    }
}