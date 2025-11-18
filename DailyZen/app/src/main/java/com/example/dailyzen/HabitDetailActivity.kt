package com.example.dailyzen

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton

class HabitDetailActivity : AppCompatActivity() {

    private lateinit var tvTitle: TextView
    private lateinit var tvProgress: TextView
    private lateinit var tvBottomStatus: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var unitContainer: LinearLayout
    private lateinit var btnMinus: MaterialButton
    private lateinit var btnPlus: MaterialButton
    private lateinit var btnReset: MaterialButton
    private lateinit var btnBack: MaterialButton

    private var index: Int = -1
    private lateinit var habit: Prefs.Habit
    private lateinit var all: MutableList<Prefs.Habit>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_habit_detail)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val sb = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(sb.left, sb.top, sb.right, sb.bottom)
            insets
        }

        // Today-only counts
        Prefs.ensureTodayProgress(this)

        tvTitle        = findViewById(R.id.tvTitle)
        tvProgress     = findViewById(R.id.tvProgress)
        tvBottomStatus = findViewById(R.id.tvBottomStatus)
        progressBar    = findViewById(R.id.progressBar)
        unitContainer  = findViewById(R.id.unitContainer)
        btnMinus       = findViewById(R.id.btnMinus)
        btnPlus        = findViewById(R.id.btnPlus)
        btnReset       = findViewById(R.id.btnReset)
        btnBack        = findViewById(R.id.btnBack)

        btnBack.setOnClickListener {
            val i = Intent(this, HomeActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            startActivity(i)
            finish()
        }

        index = intent.getIntExtra("habit_index", -1)
        all   = Prefs.loadHabits(this)
        habit = all.getOrNull(index) ?: Prefs.Habit("Unknown", 1, 0)

        tvTitle.text = habit.name
        progressBar.max = habit.targetPerDay

        renderUnits()
        renderProgress()

        btnMinus.setOnClickListener {
            val before = habit.completed
            if (habit.completed > 0) {
                habit.completed--
                save()
                // no celebration on minus
            }
        }
        btnPlus.setOnClickListener {
            val before = habit.completed
            if (habit.completed < habit.targetPerDay) {
                habit.completed++
                save()
                maybeCelebrate(before, habit.completed, habit.targetPerDay)
            }
        }
        btnReset.setOnClickListener {
            habit.completed = 0
            save()
        }
    }

    override fun onResume() {
        super.onResume()
        Prefs.ensureTodayProgress(this)
        all = Prefs.loadHabits(this)
        habit = all.getOrNull(index) ?: habit
        renderUnits()
        renderProgress()
    }

    private fun isCompleted(): Boolean = habit.completed >= habit.targetPerDay

    private fun maybeCelebrate(before: Int, after: Int, target: Int) {
        if (before < target && after == target) {
            val t = Toast.makeText(this, "Successfully completed!", Toast.LENGTH_SHORT)
            t.setGravity(Gravity.CENTER, 0, 0); t.show()
            val root: View = findViewById(android.R.id.content)
            CelebrationOverlay.showOver(root)
        }
    }

    /** Show 1..N vertically, centered, no horizontal row */
    private fun renderUnits() {
        unitContainer.removeAllViews()
        val pad = (10 * resources.displayMetrics.density).toInt()

        for (i in 1..habit.targetPerDay) {
            val tv = TextView(this).apply {
                text = i.toString()              // just the number
                textSize = 18f
                setPadding(pad, pad, pad, pad)
                gravity = Gravity.CENTER
                setTextColor(ContextCompat.getColor(this@HabitDetailActivity, android.R.color.white))
                background = ContextCompat.getDrawable(
                    this@HabitDetailActivity,
                    if (i <= habit.completed) R.drawable.habit_unit_on else R.drawable.habit_unit_off
                )
                isEnabled = !isCompleted() || i <= habit.completed
                setOnClickListener {
                    val before = habit.completed
                    habit.completed = i
                    save()
                    maybeCelebrate(before, habit.completed, habit.targetPerDay)
                }
            }

            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = if (i == 1) 0 else pad }

            unitContainer.addView(tv, lp)
        }
    }

    private fun renderProgress() {
        progressBar.progress = habit.completed
        tvProgress.text = "${habit.completed} / ${habit.targetPerDay}"

        // Update bottom status
        tvBottomStatus.text = if (isCompleted())
            "Completed ✅ for today"
        else
            "Keep going…"

        // Disable + when complete
        btnPlus.isEnabled = !isCompleted()

        // Refresh unit backgrounds/enabled
        for (i in 0 until unitContainer.childCount) {
            val tv = unitContainer.getChildAt(i) as TextView
            val idx = i + 1
            tv.background = ContextCompat.getDrawable(
                this,
                if (idx <= habit.completed) R.drawable.habit_unit_on else R.drawable.habit_unit_off
            )
            tv.isEnabled = !isCompleted() || idx <= habit.completed
        }
    }

    private fun save() {
        if (index in all.indices) all[index] = habit
        Prefs.saveHabits(this, all)
        renderProgress()
    }
}
