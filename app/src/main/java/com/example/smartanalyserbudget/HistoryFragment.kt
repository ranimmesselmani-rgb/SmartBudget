package com.example.smartanalyserbudget

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class HistoryFragment : Fragment(R.layout.fragment_history) {

    private lateinit var db: DatabaseHelper
    private lateinit var adapter: TransactionAdapter
    private lateinit var chipAll: TextView
    private lateinit var chipExp: TextView
    private lateinit var chipInc: TextView
    private lateinit var tvEmpty: TextView

    private var filter: String? = null   // null = tout, "expense", "income"
    private var query = ""

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val ctx = requireContext()
        db = DatabaseHelper(ctx)

        chipAll = view.findViewById(R.id.chipAll)
        chipExp = view.findViewById(R.id.chipExpenses)
        chipInc = view.findViewById(R.id.chipIncome)
        tvEmpty = view.findViewById(R.id.tvEmpty)

        adapter = TransactionAdapter(
            onClick = { t ->
                startActivity(Intent(ctx, AddTransactionActivity::class.java).putExtra("id", t.id))
            },
            onLongClick = { t -> confirmDelete(t) }
        )
        val rv = view.findViewById<RecyclerView>(R.id.rvTransactions)
        rv.layoutManager = LinearLayoutManager(ctx)
        rv.adapter = adapter

        chipAll.setOnClickListener { filter = null; refresh() }
        chipExp.setOnClickListener { filter = "expense"; refresh() }
        chipInc.setOnClickListener { filter = "income"; refresh() }

        view.findViewById<EditText>(R.id.etSearch).addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) { query = s?.toString().orEmpty(); refresh() }
        })
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        styleChip(chipAll, filter == null)
        styleChip(chipExp, filter == "expense")
        styleChip(chipInc, filter == "income")
        val list = db.getTransactions(query, filter)
        adapter.submit(list)
        tvEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun styleChip(tv: TextView, active: Boolean) {
        val ctx = requireContext()
        tv.background =
            if (active) roundedBg(0xFF1E6FE8.toInt(), ctx.dp(20).toFloat())
            else roundedBg(0xFFFFFFFF.toInt(), ctx.dp(20).toFloat(), 0xFFC5DBF9.toInt(), ctx.dp(1))
        tv.setTextColor(if (active) 0xFFFFFFFF.toInt() else 0xFF1E6FE8.toInt())
    }

    private fun confirmDelete(t: TransactionItem) {
        AlertDialog.Builder(requireContext())
            .setTitle("Supprimer la transaction ?")
            .setMessage("${t.category} · ${Fmt.money(t.amount)}")
            .setPositiveButton("Supprimer") { _, _ ->
                db.deleteTransaction(t.id)
                Toast.makeText(requireContext(), "Transaction supprimée", Toast.LENGTH_SHORT).show()
                refresh()
            }
            .setNegativeButton("Annuler", null)
            .show()
    }
}
