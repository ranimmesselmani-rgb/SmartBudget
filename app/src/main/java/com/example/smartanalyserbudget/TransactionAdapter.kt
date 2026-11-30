package com.example.smartanalyserbudget

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.util.Calendar

private val MONTHS = arrayOf("Janv.", "Févr.", "Mars", "Avr.", "Mai", "Juin",
    "Juil.", "Août", "Sept.", "Oct.", "Nov.", "Déc.")

fun formatDate(ms: Long): String {
    val c = Calendar.getInstance().apply { timeInMillis = ms }
    return "${c.get(Calendar.DAY_OF_MONTH)} ${MONTHS[c.get(Calendar.MONTH)]} ${c.get(Calendar.YEAR)}"
}

class TransactionAdapter(
    private val onClick: (TransactionItem) -> Unit,
    private val onLongClick: (TransactionItem) -> Unit
) : RecyclerView.Adapter<TransactionAdapter.VH>() {

    private var items: List<TransactionItem> = emptyList()

    fun submit(list: List<TransactionItem>) {
        items = list
        notifyDataSetChanged()
    }

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val icon: ImageView = v.findViewById(R.id.ivIcon)
        val title: TextView = v.findViewById(R.id.tvTitle)
        val date: TextView = v.findViewById(R.id.tvDate)
        val amount: TextView = v.findViewById(R.id.tvAmount)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(LayoutInflater.from(parent.context).inflate(R.layout.item_transaction, parent, false))

    override fun getItemCount() = items.size

    override fun onBindViewHolder(h: VH, position: Int) {
        val t = items[position]
        val ctx = h.itemView.context
        val isExpense = t.type == "expense"

        if (isExpense) {
            val cat = Categories.find(t.category)
            h.icon.setImageResource(cat.iconRes)
            h.icon.setColorFilter(cat.tint)
            h.icon.background = roundedBg(cat.bgColor, ctx.dp(16).toFloat())
        } else {
            h.icon.setImageResource(R.drawable.ic_ui_arrow_down)
            h.icon.setColorFilter(0xFF16A06A.toInt())
            h.icon.background = roundedBg(0xFFD1FAE5.toInt(), ctx.dp(16).toFloat())
        }

        h.title.text = if (t.note.isNotBlank()) t.note else t.category
        h.date.text = if (t.note.isNotBlank()) "${t.category} · ${formatDate(t.date)}" else formatDate(t.date)
        h.amount.text = (if (isExpense) "-" else "+") + Fmt.money(t.amount)
        h.amount.setTextColor(if (isExpense) 0xFFE5484D.toInt() else 0xFF16A06A.toInt())

        h.itemView.setOnClickListener { onClick(t) }
        h.itemView.setOnLongClickListener { onLongClick(t); true }
    }
}
