package com.example.smartanalyserbudget

import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import java.util.Calendar
import kotlin.math.roundToInt

class StatsFragment : Fragment(R.layout.fragment_stats) {

    private lateinit var db: DatabaseHelper
    private lateinit var tabs: List<TextView>
    private var period = 0   // 0 = mensuel, 1 = trimestriel, 2 = annuel

    private val colors = mapOf(
        "Alimentation" to 0xFFFFAD45.toInt(),
        "Transport" to 0xFF1E6FE8.toInt(),
        "Shopping" to 0xFFFF6B6B.toInt(),
        "Logement" to 0xFF5AA2FF.toInt(),
        "Santé" to 0xFFE75A8D.toInt(),
        "Études" to 0xFF27C985.toInt(),
        "Loisirs" to 0xFF9B7BE8.toInt(),
        "Autres" to 0xFF9AA6BA.toInt()
    )
    private val monthShort = arrayOf("Jan", "Fév", "Mar", "Avr", "Mai", "Juin", "Juil", "Août", "Sep", "Oct", "Nov", "Déc")

    private val goodBg = 0xFFE3F7EE.toInt()
    private val warnBg = 0xFFFFF1DC.toInt()
    private val dangerBg = 0xFFFFE3E3.toInt()
    private val infoBg = 0xFFE3EDFC.toInt()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        db = DatabaseHelper(requireContext())
        tabs = listOf(
            view.findViewById(R.id.tabMonth),
            view.findViewById(R.id.tabQuarter),
            view.findViewById(R.id.tabYear)
        )
        tabs.forEachIndexed { i, tv -> tv.setOnClickListener { period = i; refresh() } }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun som(offset: Int): Long = Calendar.getInstance().apply {
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        add(Calendar.MONTH, offset)
    }.timeInMillis

    private fun eom(offset: Int): Long = som(offset + 1) - 1

    private fun refresh() {
        val v = view ?: return
        val ctx = requireContext()

        // Onglets
        tabs.forEachIndexed { i, tv ->
            val active = i == period
            tv.background = if (active) roundedBg(0xFF1E6FE8.toInt(), ctx.dp(14).toFloat()) else null
            tv.setTextColor(if (active) 0xFFFFFFFF.toInt() else 0xFF1E6FE8.toInt())
        }

        val curM = Calendar.getInstance().get(Calendar.MONTH)
        val start: Long; val end: Long; val pStart: Long; val pEnd: Long
        when (period) {
            0 -> { start = som(0); end = eom(0); pStart = som(-1); pEnd = eom(-1) }
            1 -> { start = som(-2); end = eom(0); pStart = som(-5); pEnd = eom(-3) }
            else -> { start = som(-curM); end = eom(11 - curM); pStart = som(-curM - 12); pEnd = eom(-curM - 1) }
        }

        // ----- Donut + légende -----
        val cur = db.expensesByCategory(start, end)
        val total = cur.sumOf { it.second }
        val donut = v.findViewById<DonutChartView>(R.id.donut)
        donut.setData(cur.map { it.second to Categories.find(it.first).tint }, Fmt.money(total), "Dépenses")

        val legend = v.findViewById<LinearLayout>(R.id.legendBox)
        legend.removeAllViews()
        if (cur.isEmpty()) {
            legend.addView(TextView(ctx).apply {
                text = "Aucune dépense sur cette période"
                textSize = 13f; setTextColor(0xFF5B6B85.toInt())
            })
        }
        for ((name, amount) in cur) {
            val pct = if (total > 0) (amount / total * 100).roundToInt() else 0
            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = ctx.dp(6) }
            }
            row.addView(View(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(ctx.dp(10), ctx.dp(10)).apply { marginEnd = ctx.dp(8) }
                background = roundedBg(Categories.find(name).tint, ctx.dp(5).toFloat())
            })
            row.addView(TextView(ctx).apply {
                text = name; textSize = 13f; setTextColor(0xFF3E4A63.toInt())
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            row.addView(TextView(ctx).apply {
                text = "$pct%"; textSize = 13f; setTextColor(0xFF1B2A47.toInt())
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            })
            legend.addView(row)
        }

        // ----- Évolution -----
        val values = mutableListOf<Double>()
        val labels = mutableListOf<String>()
        val day = 86_400_000L
        when (period) {
            0 -> for (i in 0..3) {
                val from = start + i * 7 * day
                val to = if (i == 3) end else start + (i + 1) * 7 * day - 1
                values.add(db.sum("expense", from, to)); labels.add("Sem ${i + 1}")
            }
            1 -> for (i in -2..0) {
                values.add(db.sum("expense", som(i), eom(i))); labels.add(monthShort[(curM + i + 12) % 12])
            }
            else -> for (m in 0..11) {
                val off = m - curM
                values.add(db.sum("expense", som(off), eom(off))); labels.add(monthShort[m])
            }
        }
        v.findViewById<LineChartView>(R.id.lineChart).setData(values, labels)

        // ----- Alertes intelligentes (mois courant) -----
        val alertsBox = v.findViewById<LinearLayout>(R.id.alertsBox)
        alertsBox.removeAllViews()
        val alerts = SmartAlerts.currentAlerts(db)
        if (alerts.isEmpty()) {
            if (db.getAllBudgets().isEmpty())
                addCard(alertsBox, "🎯", "Définissez vos budgets dans l'onglet Budget pour activer les alertes.", infoBg)
            else
                addCard(alertsBox, "✅", "Aucune alerte : vous respectez vos budgets ce mois-ci.", goodBg)
        } else {
            for (a in alerts) {
                addCard(alertsBox, if (a.level == 2) "🚨" else "⚠️", a.title + "\n" + a.message,
                    if (a.level == 2) dangerBg else warnBg)
            }
        }

        // ----- Smart Spending Analyzer -----
        val box = v.findViewById<LinearLayout>(R.id.insightsBox)
        box.removeAllViews()
        val cmp = listOf("le mois précédent", "les 3 mois précédents", "l'année précédente")[period]
        if (total <= 0.0) {
            addCard(box, "💬", "Aucune dépense sur cette période. Ajoutez des transactions pour recevoir des analyses.", infoBg)
        } else {
            val prevTotal = db.sum("expense", pStart, pEnd)
            val prevByCat = db.expensesByCategory(pStart, pEnd).toMap()

            if (prevTotal > 0) {
                val ch = ((total - prevTotal) / prevTotal * 100).roundToInt()
                when {
                    ch >= 5 -> addCard(box, "📈", "Vos dépenses ont augmenté de $ch% par rapport à $cmp.", warnBg)
                    ch <= -5 -> addCard(box, "📉", "Bravo ! Vos dépenses ont baissé de ${-ch}% par rapport à $cmp. 🎉", goodBg)
                    else -> addCard(box, "➖", "Vos dépenses sont stables par rapport à $cmp.", infoBg)
                }
            } else {
                addCard(box, "ℹ️", "Pas encore de données pour comparer avec $cmp.", infoBg)
            }

            var best: Pair<String, Int>? = null
            for ((name, amt) in cur) {
                val prev = prevByCat[name] ?: continue
                if (prev <= 0) continue
                val ch = ((amt - prev) / prev * 100).roundToInt()
                if (ch >= 10 && (best == null || ch > best.second)) best = name to ch
            }
            best?.let { addCard(box, "🔥", "Les dépenses « ${it.first} » ont augmenté de ${it.second}%.", warnBg) }

            val top = cur.first()
            val share = (top.second / total * 100).roundToInt()
            addCard(box, "🏆", "« ${top.first} » est votre plus grosse dépense : $share% du total.", infoBg)

            val saving = Math.round(top.second * 0.15).toDouble().coerceAtLeast(1.0)
            addCard(box, "💡", "Vous pourriez économiser environ ${Fmt.money(saving)} en réduisant de 15% vos dépenses « ${top.first} ».", goodBg)
        }
    }

    private fun addCard(box: LinearLayout, emoji: String, text: String, bg: Int) {
        val ctx = requireContext()
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = roundedBg(bg, ctx.dp(16).toFloat())
            setPadding(ctx.dp(14), ctx.dp(12), ctx.dp(14), ctx.dp(12))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = ctx.dp(8) }
        }
        row.addView(TextView(ctx).apply { this.text = emoji; textSize = 22f })
        row.addView(TextView(ctx).apply {
            this.text = text; textSize = 14f; setTextColor(0xFF1B2A47.toInt())
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                .apply { marginStart = ctx.dp(12) }
        })
        box.addView(row)
    }
}
