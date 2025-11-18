package com.example.dailyzen

import android.graphics.Typeface
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.setPadding
import androidx.recyclerview.widget.RecyclerView

class HabitAdapter(
    val items: MutableList<Prefs.Habit>,
    private val onEdit: (index: Int) -> Unit,
    private val onDelete: (index: Int) -> Unit,
    private val onIncrement: (index: Int) -> Unit,
    private val onDecrement: (index: Int) -> Unit,
    private val onOpen: (index: Int) -> Unit,
) : RecyclerView.Adapter<HabitAdapter.VH>() {

    inner class VH(val root: LinearLayout) : RecyclerView.ViewHolder(root) {
        val title = TextView(root.context).apply { textSize = 16f; setTypeface(typeface, Typeface.BOLD) }
        val subtitle = TextView(root.context).apply { textSize = 13f }
        val btnMinus = ImageButton(root.context).apply { setImageResource(android.R.drawable.ic_media_previous) }
        val btnPlus = ImageButton(root.context).apply { setImageResource(android.R.drawable.ic_media_next) }
        val btnEdit = ImageButton(root.context).apply { setImageResource(android.R.drawable.ic_menu_edit) }
        val btnDelete = ImageButton(root.context).apply { setImageResource(android.R.drawable.ic_menu_delete) }

        init {
            val col = LinearLayout(root.context).apply {
                orientation = LinearLayout.VERTICAL; addView(title); addView(subtitle)
            }
            val actions = LinearLayout(root.context).apply {
                orientation = LinearLayout.HORIZONTAL
                addView(btnMinus); addView(btnPlus); addView(btnEdit); addView(btnDelete)
            }
            root.orientation = LinearLayout.HORIZONTAL
            root.setPadding(16)
            root.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            root.addView(actions)

            root.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) onOpen(pos)
            }
            col.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) onOpen(pos)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(LinearLayout(parent.context))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val h = items[position]
        holder.title.text = h.name

        val completed = h.completed >= h.targetPerDay
        holder.subtitle.text = if (completed)
            "Completed ✅ (${h.completed}/${h.targetPerDay})"
        else
            "Progress: ${h.completed}/${h.targetPerDay}"

        holder.btnMinus.isEnabled = h.completed > 0
        holder.btnPlus.isEnabled = !completed

        holder.btnMinus.setOnClickListener { onDecrement(holder.bindingAdapterPosition) }
        holder.btnPlus.setOnClickListener { onIncrement(holder.bindingAdapterPosition) }
        holder.btnEdit.setOnClickListener { onEdit(holder.bindingAdapterPosition) }
        holder.btnDelete.setOnClickListener { onDelete(holder.bindingAdapterPosition) }
    }

    override fun getItemCount() = items.size
}
