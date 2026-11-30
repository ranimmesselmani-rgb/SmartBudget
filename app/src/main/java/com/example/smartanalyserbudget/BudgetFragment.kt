package com.example.smartanalyserbudget

import android.content.Context
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import java.util.Calendar
import kotlin.math.roundToInt

class BudgetFragment : Fragment(R.layout.fragment_budget) {

    private lateinit var db: DatabaseHelper

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        db = DatabaseHelper(requireContext())
        view.findViewById<View>(R.id.cardTotal).setOnClickListener {
            askBudget("Budget mensuel", DatabaseHelper.TOTAL_KEY)
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun colorFor(pct: Int): Int = when {
        pct > 100 -> 0xFFE5484D.toInt()
        pct >= 75 -> 0xFFFFAD45.toInt()
        else -> 0xFF1E6FE8.toInt()
    }

    /** Barre de progression : pct de 0 à 100 */
    private fun progress(ctx: Context, pct: Int, fill: Int, track: Int, heightDp: Int): View {
        val p = pct.coerceIn(0, 100)
        val r = ctx.dp(heightDp).toFloat()
        val bar = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            weightSum = 100f
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, ctx.dp(heightDp))
            background = roundedBg(track, r)
        }
        if (p > 0) {
            bar.addView(View(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, p.toFloat())
                background = roundedBg(fill, r)
            })
        }
        return bar
    }

    private fun refresh() {
        val v = view ?: return
        val ctx = requireContext()

        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val monthStart = cal.timeInMillis
        cal.add(Calendar.MONTH, 1)
        val monthEnd = cal.timeInMillis - 1

        val budgets = db.getAllBudgets()
        val spentByCat = db.expensesByCategory(monthStart, monthEnd).toMap()
        val totalSpent = spentByCat.values.sum()
        val total = budgets[DatabaseHelper.TOTAL_KEY]

        // ----- Carte Budget mensuel -----
        val pct = if (total != null && total > 0) (totalSpent / total * 100).roundToInt() else 0
        v.findViewById<TextView>(R.id.tvTotalAmount).text = if (total != null) Fmt.money(total) else "Définir"
        v.findViewById<TextView>(R.id.tvSpentInfo).text =
            if (total != null) "${Fmt.money(totalSpent)} dépensés ce mois-ci" else "Touchez pour définir votre budget"
        v.findViewById<TextView>(R.id.tvPercent).text = "$pct%"

        val fillTotal = when {
            pct > 100 -> 0xFFFF6B6B.toInt()
            pct >= 75 -> 0xFFFF9F43.toInt()
            else -> 0xFFFFC83D.toInt()
        }
        val barBox = v.findViewById<LinearLayout>(R.id.totalBarBox)
        barBox.removeAllViews()
        barBox.addView(progress(ctx, pct, fillTotal, 0x33FFFFFF, 12))

        // ----- Message selon l'état -----
        val (msg, bg) = when {
            total == null -> "Définissez un budget pour suivre vos dépenses 🎯" to 0xFFDCE9FF.toInt()
            pct < 50 -> "Excellent ! Vous gérez très bien votre budget 🎉" to 0xFFFFF4DC.toInt()
            pct < 75 -> "Vous êtes sur la bonne voie ! 🎉" to 0xFFFFF4DC.toInt()
            pct < 100 -> "Attention, vous approchez de votre budget ⚠️" to 0xFFFFE9D0.toInt()
            else -> "Budget dépassé ! Réduisez vos dépenses 🚨" to 0xFFFFD6D6.toInt()
        }
        v.findViewById<TextView>(R.id.tvMessage).text = msg
        v.findViewById<View>(R.id.msgBox).background = roundedBg(bg, ctx.dp(16).toFloat())

        // ----- Par catégorie -----
        val list = v.findViewById<LinearLayout>(R.id.catList)
        list.removeAllViews()
        for (cat in Categories.all) {
            val spent = spentByCat[cat.name] ?: 0.0
            val budget = budgets[cat.name]
            val catPct = if (budget != null && budget > 0) (spent / budget * 100).roundToInt() else 0

            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundResource(R.drawable.p3_bg_card)
                setPadding(ctx.dp(14), ctx.dp(12), ctx.dp(14), ctx.dp(14))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = ctx.dp(10) }
                setOnClickListener { askBudget(cat.name, cat.name) }
            }
            val top = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            top.addView(categoryTile(ctx, cat, 44))
            top.addView(TextView(ctx).apply {
                text = cat.name; textSize = 15f
                setTextColor(0xFF1B2A47.toInt())
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    .apply { marginStart = ctx.dp(12) }
            })
            top.addView(TextView(ctx).apply {
                textSize = 13f
                if (budget != null) {
                    val spentTxt = Fmt.money(spent).removeSuffix(" $CURRENCY")
                    text = (if (catPct > 100) "⚠️ " else "") + "$spentTxt / ${Fmt.money(budget)}"
                    setTextColor(if (catPct > 100) 0xFFE5484D.toInt() else 0xFF65728A.toInt())
                } else {
                    text = if (spent > 0) "${Fmt.money(spent)} · pas de budget" else "Pas de budget"
                    setTextColor(0xFF9AA6BA.toInt())
                }
            })
            card.addView(top)

            val bar = progress(ctx, catPct, colorFor(catPct), 0xFFE3EDFC.toInt(), 8)
            bar.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, ctx.dp(8)
            ).apply { topMargin = ctx.dp(10) }
            card.addView(bar)
            list.addView(card)
        }
    }

    private fun askBudget(label: String, key: String) {
        val ctx = requireContext()
        val existing = db.getBudget(key)
        val input = EditText(ctx).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            hint = "Montant en $CURRENCY"
            if (existing != null) {
                setText(if (existing % 1.0 == 0.0) existing.toLong().toString() else existing.toString())
                setSelection(text.length)
            }
        }
        val box = FrameLayout(ctx).apply {
            setPadding(ctx.dp(24), ctx.dp(8), ctx.dp(24), 0)
            addView(input)
        }
        val builder = AlertDialog.Builder(ctx)
            .setTitle("Budget · $label")
            .setView(box)
            .setPositiveButton("Enregistrer") { _, _ ->
                val a = input.text.toString().replace(',', '.').toDoubleOrNull()
                if (a == null || a <= 0.0) {
                    Toast.makeText(ctx, "Entrez un montant valide", Toast.LENGTH_SHORT).show()
                } else {
                    db.setBudget(key, a)
                    refresh()
                }
            }
            .setNegativeButton("Annuler", null)
        if (existing != null) {
            builder.setNeutralButton("Supprimer") { _, _ -> db.deleteBudget(key); refresh() }
        }
        builder.show()
    }
}
