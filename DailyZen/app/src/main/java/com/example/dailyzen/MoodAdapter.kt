package com.example.dailyzen

import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.*

class MoodAdapter(private val items: MutableList<Prefs.MoodEntry>) :
    RecyclerView.Adapter<MoodAdapter.VH>() {

    private val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

    inner class VH(val root: LinearLayout) : RecyclerView.ViewHolder(root) {
        val emoji = TextView(root.context).apply { textSize = 22f }
        val whenTxt = TextView(root.context).apply { textSize = 14f }
        init {
            root.orientation = LinearLayout.HORIZONTAL
            root.setPadding(16,16,16,16)
            root.addView(emoji)
            root.addView(whenTxt.apply { setPadding(16,0,0,0) })
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(LinearLayout(parent.context))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val m = items[position]
        holder.emoji.text = m.emoji
        holder.whenTxt.text = fmt.format(Date(m.timestamp))
    }

    override fun getItemCount() = items.size
}
