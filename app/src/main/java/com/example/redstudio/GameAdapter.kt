package com.example.redstudio

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class GameAdapter(
    private val onLaunch: (GameApp) -> Unit,
) : RecyclerView.Adapter<GameAdapter.Holder>() {

    private var items: List<GameApp> = emptyList()

    fun submit(list: List<GameApp>) {
        items = list
        notifyDataSetChanged()
    }

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val icon: ImageView = view.findViewById(R.id.icon)
        val label: TextView = view.findViewById(R.id.label)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(LayoutInflater.from(parent.context).inflate(R.layout.item_game, parent, false))

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val app = items[position]
        holder.icon.setImageDrawable(app.icon)
        holder.label.text = app.label
        holder.itemView.setOnClickListener { onLaunch(app) }
        // Odaklanınca kartı büyüt (gamepad / klavye ile gezinme)
        holder.itemView.setOnFocusChangeListener { v, hasFocus ->
            val s = if (hasFocus) 1.12f else 1f
            v.animate().scaleX(s).scaleY(s).translationZ(if (hasFocus) 12f else 0f)
                .setDuration(140).start()
        }
    }
}
