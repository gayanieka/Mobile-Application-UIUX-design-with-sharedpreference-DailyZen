package com.example.dailyzen

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.dailyzen.databinding.FragmentMoodBinding
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

class MoodFragment : Fragment() {

    private var _binding: FragmentMoodBinding? = null
    private val binding get() = _binding!!

    private lateinit var moods: MutableList<Prefs.MoodEntry>
    private val shownMoods: MutableList<Prefs.MoodEntry> = mutableListOf()
    private lateinit var adapter: MoodAdapter

    private var pieView: MoodPieChartView? = null
    private var barView: MonthBarChartView? = null

    private var selYear = 0
    private var selMonth = 0 // Calendar.JANUARY..DECEMBER

    // emoji selection
    private var selectedEmojiView: TextView? = null
    private var selectedEmoji: String = "😀"

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentMoodBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(v: View, s: Bundle?) {
        super.onViewCreated(v, s)

        // toolbar > settings (optional)
        binding.toolbarTop.setOnMenuItemClickListener { item ->
            if (item.itemId == R.id.action_settings) {
                startActivity(android.content.Intent(requireContext(), SettingsActivity::class.java))
                true
            } else false
        }

        moods = Prefs.loadMoods(requireContext())

        Calendar.getInstance().apply {
            selYear = get(Calendar.YEAR)
            selMonth = get(Calendar.MONTH)
        }

        // list
        adapter = MoodAdapter(shownMoods)
        binding.rvMoods.layoutManager = LinearLayoutManager(requireContext())
        binding.rvMoods.adapter = adapter

        // charts
        pieView = MoodPieChartView(requireContext())
        binding.chartContainer.removeAllViews()
        binding.chartContainer.addView(
            pieView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                dp(360)
            ).apply { gravity = Gravity.CENTER }
        )
        pieView?.setPadding(dp(16), dp(16), dp(16), dp(16))

        barView = MonthBarChartView(requireContext())
        binding.barChartContainer.removeAllViews()
        binding.barChartContainer.addView(
            barView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        // emoji tap highlight wiring
        val emojis = listOf(
            binding.emojiHappy,
            binding.emojiNeutral,
            binding.emojiSad,
            binding.emojiAngry,
            binding.emojiSleepy
        )
        emojis.forEach { tv ->
            tv.setOnClickListener { selectEmoji(tv) }
        }
        // default selection
        binding.emojiHappy.post { selectEmoji(binding.emojiHappy) }

        // log mood
        binding.btnLogMood.setOnClickListener {
            val entry = Prefs.MoodEntry(selectedEmoji, System.currentTimeMillis())
            moods.add(entry)
            Prefs.saveMoods(requireContext(), moods)

            if (isInMonth(entry.timestamp, selYear, selMonth)) {
                shownMoods.add(entry)
                adapter.notifyItemInserted(shownMoods.size - 1)
                binding.rvMoods.smoothScrollToPosition(shownMoods.size - 1)
                refreshCharts()
                updateMonthSummary(shownMoods)
            }
            setupMonthDropdown()
            Toast.makeText(requireContext(), "Mood logged: $selectedEmoji", Toast.LENGTH_SHORT).show()
        }

        // months
        setupMonthDropdown()
        applyFilterAndRefresh()

        // reset month
        binding.btnResetMonth.setOnClickListener {
            val label = displayMonth(selYear, selMonth)
            AlertDialog.Builder(requireContext())
                .setTitle("Reset $label")
                .setMessage("Clear all mood logs for $label? This cannot be undone.")
                .setPositiveButton("Clear") { d, _ ->
                    moods = moods.filterNot { isInMonth(it.timestamp, selYear, selMonth) }.toMutableList()
                    Prefs.saveMoods(requireContext(), moods)
                    Calendar.getInstance().apply {
                        selYear = get(Calendar.YEAR); selMonth = get(Calendar.MONTH)
                    }
                    setupMonthDropdown()
                    applyFilterAndRefresh()
                    d.dismiss()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    private fun selectEmoji(tv: TextView) {
        // clear previous
        listOf(binding.emojiHappy, binding.emojiNeutral, binding.emojiSad, binding.emojiAngry, binding.emojiSleepy).forEach {
            it.background = null
            it.alpha = 0.6f
        }
        // highlight current
        tv.background = ContextCompat.getDrawable(requireContext(), R.drawable.bg_emoji_selected)
        tv.alpha = 1f
        selectedEmojiView = tv
        selectedEmoji = tv.text.toString()
    }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }

    // ---------- Months ----------

    private fun setupMonthDropdown() {
        val set = TreeSet<YearMonth>(compareByDescending<YearMonth> { it.year }.thenByDescending { it.month })
        for (m in moods) {
            val c = Calendar.getInstance().apply { timeInMillis = m.timestamp }
            set += YearMonth(c.get(Calendar.YEAR), c.get(Calendar.MONTH))
        }
        Calendar.getInstance().apply { set += YearMonth(get(Calendar.YEAR), get(Calendar.MONTH)) }

        val values = set.toList()
        val labels = values.map { ym -> displayMonth(ym.year, ym.month) }

        val dd = binding.ddMonth
        dd.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, labels))

        val idx = values.indexOfFirst { it.year == selYear && it.month == selMonth }.takeIf { it >= 0 } ?: 0
        dd.setText(labels.getOrNull(idx) ?: labels.firstOrNull().orEmpty(), false)

        dd.setOnItemClickListener { _, _, pos, _ ->
            selYear = values[pos].year
            selMonth = values[pos].month
            applyFilterAndRefresh()
        }
    }

    private fun applyFilterAndRefresh() {
        shownMoods.clear()
        shownMoods.addAll(moods.filter { isInMonth(it.timestamp, selYear, selMonth) })
        adapter.notifyDataSetChanged()
        refreshCharts()
        updateMonthSummary(shownMoods)
    }

    private fun refreshCharts() {
        pieView?.setData(shownMoods)
        barView?.setData(buildDailyStats(shownMoods, selYear, selMonth))
    }

    // ---------- Analysis ----------

    private fun updateMonthSummary(list: List<Prefs.MoodEntry>) {
        if (list.isEmpty()) {
            binding.tvMonthSummary.text = "${displayMonth(selYear, selMonth)}: No entries yet."
            return
        }

        val total = list.size
        val byEmoji = list.groupingBy { it.emoji }.eachCount()
        val topEmoji = byEmoji.maxByOrNull { it.value }!!
        val topPct = (topEmoji.value * 100f / total).roundToInt()

        val activeDays = list.map { dayKey(it.timestamp) }.toSet().size
        val dim = daysInMonth(selYear, selMonth)
        val streak = longestDailyStreak(list, topEmoji.key)

        binding.tvMonthSummary.text =
            "${displayMonth(selYear, selMonth)} — " +
                    "$total logs • Top mood ${topEmoji.key} ($topPct%) • " +
                    "Active days $activeDays/$dim • Best ${topEmoji.key} streak ${streak}d"
    }

    private fun buildDailyStats(list: List<Prefs.MoodEntry>, year: Int, month: Int): List<MonthBarChartView.DayStat> {
        val dim = daysInMonth(year, month)
        val byDay = list.groupBy { dayOfMonth(it.timestamp) }
        val out = ArrayList<MonthBarChartView.DayStat>(dim)
        for (d in 1..dim) {
            val entries = byDay[d].orEmpty()
            if (entries.isEmpty()) {
                out += MonthBarChartView.DayStat(d, 0, null)
            } else {
                val count = entries.size
                val topEmoji = entries.groupingBy { it.emoji }.eachCount().maxByOrNull { it.value }!!.key
                out += MonthBarChartView.DayStat(d, count, topEmoji)
            }
        }
        return out
    }

    // ---------- Helpers ----------

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun isInMonth(ts: Long, year: Int, month: Int): Boolean {
        val c = Calendar.getInstance().apply { timeInMillis = ts }
        return c.get(Calendar.YEAR) == year && c.get(Calendar.MONTH) == month
    }

    private fun dayKey(ts: Long): String {
        val c = Calendar.getInstance().apply { timeInMillis = ts }
        return "%04d-%02d-%02d".format(
            c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH)
        )
    }

    private fun dayOfMonth(ts: Long): Int {
        val c = Calendar.getInstance().apply { timeInMillis = ts }
        return c.get(Calendar.DAY_OF_MONTH)
    }

    private fun daysInMonth(year: Int, month: Int): Int {
        val c = Calendar.getInstance()
        c.clear()
        c.set(Calendar.YEAR, year)
        c.set(Calendar.MONTH, month)
        return c.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    private fun displayMonth(year: Int, month: Int): String {
        val c = Calendar.getInstance().apply { set(year, month, 1) }
        return SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(c.time)
    }

    private fun longestDailyStreak(list: List<Prefs.MoodEntry>, emoji: String): Int {
        if (list.isEmpty()) return 0
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val byDay = list.groupBy { dayKey(it.timestamp) }
        val dayWinners = byDay.mapValues { (_, entries) ->
            entries.groupingBy { it.emoji }.eachCount().maxByOrNull { it.value }!!.key
        }
        val daysSorted = dayWinners.keys.map { sdf.parse(it)!!.time }.sorted()

        var best = 0
        var cur = 0
        var prev: Long? = null
        val oneDay = 24L * 60 * 60 * 1000

        for (d in daysSorted) {
            val key = sdf.format(Date(d))
            if (dayWinners[key] == emoji) {
                cur = if (prev != null && d - prev!! == oneDay) cur + 1 else 1
            } else cur = 0
            best = maxOf(best, cur)
            prev = d
        }
        return best
    }

    private data class YearMonth(val year: Int, val month: Int)
}
