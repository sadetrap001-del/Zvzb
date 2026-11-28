package com.example.redstudio

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

/**
 * Seçim Android'in odak (focus) sistemine bağlı değil; adapter kendisi tutuyor.
 * Böylece girdi hangi ekrandan gelirse gelsin vurgu doğru kartta görünür.
 */
class GameAdapter(
    private val onLaunch: (Int) -> Unit,
) : RecyclerView.Adapter<GameAdapter.Holder>() {

    var items: List<GameApp> = emptyList()
        private set

    var selected = 0
        private set

    fun submit(list: List<GameApp>) {
        items = list
        selected = 0
        notifyDataSetChanged()
    }

    fun select(position: Int) {
        if (position == selected || position !in items.indices) return
        val old = selected
        selected = position
        notifyItemChanged(old)
        notifyItemChanged(position)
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

        val isSel = position == selected
        holder.itemView.isActivated = isSel
        val s = if (isSel) 1.12f else 1f
        holder.itemView.animate().scaleX(s).scaleY(s)
            .translationZ(if (isSel) 12f else 0f).setDuration(120).start()

        holder.itemView.setOnClickListener {
            val pos = holder.bindingAdapterPosition
            if (pos != RecyclerView.NO_POSITION) {
                select(pos)
                onLaunch(pos)
            }
        }
    }
}
