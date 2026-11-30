package com.example.smartanalyserbudget

import android.animation.ValueAnimator
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import java.util.Calendar
import kotlin.math.roundToInt

class HomeFragment : Fragment(R.layout.fragment_home) {

    private data class Insight(val icon: Int, val tint: Int, val text: String, val bg: Int)

    private lateinit var db: DatabaseHelper
    private var animated = false
    private var shownBalance = 0.0
    private var balanceAnimator: ValueAnimator? = null
    private var hidden = false
    private val dayNames = arrayOf("Dim", "Lun", "Mar", "Mer", "Jeu", "Ven", "Sam")

    private fun prefs() = requireContext().getSharedPreferences("ui", Context.MODE_PRIVATE)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val ctx = requireContext()
        db = DatabaseHelper(ctx)
        hidden = prefs().getBoolean("hide_balance", false)

        val first = Session.name(ctx).trim().split(" ").firstOrNull().orEmpty()
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val hello = when { hour < 12 -> "Bonjour"; hour < 18 -> "Bon après-midi"; else -> "Bonsoir" }
        view.findViewById<TextView>(R.id.tvGreeting).text =
            if (first.isEmpty()) "$hello 👋" else "$hello, $first 👋"
        view.findViewById<TextView>(R.id.tvAvatar).text =
            if (first.isEmpty()) "S" else first.take(1).uppercase()

        view.findViewById<View>(R.id.tvAvatar).setOnClickListener { openTab(4) }
        view.findViewById<View>(R.id.tvSeeRecent).setOnClickListener { openTab(1) }
        view.findViewById<View>(R.id.tvSeeCats).setOnClickListener { openTab(2) }
        view.findViewById<View>(R.id.secBudget).setOnClickListener { openTab(2) }
        view.findViewById<View>(R.id.secInsight).setOnClickListener { openTab(3) }
        view.findViewById<View>(R.id.qaBudget).setOnClickListener { openTab(2) }
        view.findViewById<View>(R.id.qaStats).setOnClickListener { openTab(3) }
        view.findViewById<View>(R.id.qaExpense).setOnClickListener { openAdd("expense") }
        view.findViewById<View>(R.id.qaIncome).setOnClickListener { openAdd("income") }
        view.findViewById<FloatingActionButton>(R.id.fabAdd).setOnClickListener { openAdd("expense") }

        view.findViewById<View>(R.id.ivEye).setOnClickListener {
            hidden = !hidden
            prefs().edit().putBoolean("hide_balance", hidden).apply()
            refresh()
        }

        view.findViewById<View>(R.id.btnBell).setOnClickListener {
            val alerts = SmartAlerts.currentAlerts(db)
            if (alerts.isEmpty()) {
                Toast.makeText(ctx, "Aucune nouvelle notification 🎉", Toast.LENGTH_SHORT).show()
            } else {
                AlertDialog.Builder(ctx)
                    .setTitle("Notifications")
                    .setMessage(alerts.joinToString("\n\n") {
                        (if (it.level == 2) "🚨 " else "⚠️ ") + it.title + "\n" + it.message
                    })
                    .setPositiveButton("OK", null)
                    .setNeutralButton("Voir le budget") { _, _ -> openTab(2) }
                    .show()
            }
        }
    }

    private fun openAdd(type: String) {
        startActivity(Intent(requireContext(), AddTransactionActivity::class.java).putExtra("type", type))
    }

    private fun openTab(index: Int) {
        val nav = requireActivity().findViewById<BottomNavigationView>(R.id.bottomNav)
        if (nav != null && nav.menu.size() > index) nav.selectedItemId = nav.menu.getItem(index).itemId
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

        val monthStart = som(0); val monthEnd = eom(0)
        val balance = db.sum("income") - db.sum("expense")
        val monthIncome = db.sum("income", monthStart, monthEnd)
        val monthExpense = db.sum("expense", monthStart, monthEnd)

        // ----- Solde -----
        val tvBalance = v.findViewById<TextView>(R.id.tvBalance)
        val tvIncome = v.findViewById<TextView>(R.id.tvIncome)
        val tvExpense = v.findViewById<TextView>(R.id.tvExpense)
        v.findViewById<ImageView>(R.id.ivEye)
            .setImageResource(if (hidden) R.drawable.ic_ui_eye_off else R.drawable.ic_ui_eye)
        balanceAnimator?.cancel()
        if (hidden) {
            tvBalance.text = "••••• $CURRENCY"
            tvIncome.text = "••••"
            tvExpense.text = "••••"
            shownBalance = balance
        } else {
            tvIncome.text = "+" + Fmt.money(monthIncome)
            tvExpense.text = "-" + Fmt.money(monthExpense)
            if (shownBalance == balance) {
                tvBalance.text = Fmt.money(balance)
            } else {
                balanceAnimator = ValueAnimator.ofFloat(shownBalance.toFloat(), balance.toFloat()).apply {
                    duration = 700
                    addUpdateListener { tvBalance.text = Fmt.money((it.animatedValue as Float).toDouble()) }
                    start()
                }
                shownBalance = balance
            }
        }

        // ----- Alertes -----
        val alerts = SmartAlerts.currentAlerts(db)
        v.findViewById<View>(R.id.bellDot).visibility = if (alerts.isEmpty()) View.GONE else View.VISIBLE

        // ----- Budget du mois -----
        val budgets = db.getAllBudgets()
        val total = budgets[DatabaseHelper.TOTAL_KEY]
        val pctBox = v.findViewById<TextView>(R.id.tvBudgetPct)
        val barBox = v.findViewById<LinearLayout>(R.id.budgetBar)
        val info = v.findViewById<TextView>(R.id.tvBudgetInfo)
        barBox.removeAllViews()
        if (total != null && total > 0) {
            val pct = (monthExpense / total * 100).roundToInt()
            val color = when { pct > 100 -> 0xFFE5484D.toInt(); pct >= 75 -> 0xFFF59E0B.toInt(); else -> 0xFF1E6FE8.toInt() }
            pctBox.text = "$pct%"
            pctBox.setTextColor(color)
            pctBox.background = roundedBg((color and 0x00FFFFFF) or 0x1F000000, ctx.dp(12).toFloat())
            barBox.addView(buildProgressBar(ctx, pct, color, 0xFFE3EDFC.toInt(), 8))
            val cal = Calendar.getInstance()
            val daysLeft = cal.getActualMaximum(Calendar.DAY_OF_MONTH) - cal.get(Calendar.DAY_OF_MONTH) + 1
            val rem = total - monthExpense
            info.text = if (rem > 0)
                "Reste ${Fmt.money(rem)} · ≈ ${Fmt.money(rem / daysLeft)} par jour ($daysLeft j restants)"
            else "Budget dépassé de ${Fmt.money(-rem)}"
        } else {
            pctBox.text = "Définir"
            pctBox.setTextColor(0xFF1E6FE8.toInt())
            pctBox.background = roundedBg(0x1F1E6FE8, ctx.dp(12).toFloat())
            barBox.addView(buildProgressBar(ctx, 0, 0xFF1E6FE8.toInt(), 0xFFE3EDFC.toInt(), 8))
            info.text = "Fixez un budget mensuel pour suivre vos dépenses"
        }

        // ----- Conseil intelligent -----
        val prevExpense = db.sum("expense", som(-1), eom(-1))
        val cats = db.expensesByCategory(monthStart, monthEnd)
        val change = if (prevExpense > 0) ((monthExpense - prevExpense) / prevExpense * 100).roundToInt() else 0
        val insight = when {
            alerts.isNotEmpty() -> {
                val a = alerts.first()
                if (a.level == 2) Insight(R.drawable.ic_ui_warning, 0xFFE5484D.toInt(), a.title + ". " + a.message, 0xFFFFEAEA.toInt())
                else Insight(R.drawable.ic_ui_warning, 0xFFF59E0B.toInt(), a.title + ". " + a.message, 0xFFFFF4DC.toInt())
            }
            monthExpense <= 0.0 ->
                Insight(R.drawable.ic_ui_info, 0xFF1E6FE8.toInt(), "Ajoutez vos premières dépenses pour recevoir des conseils intelligents.", 0xFFE8F1FF.toInt())
            prevExpense > 0 && change >= 10 ->
                Insight(R.drawable.ic_ui_trend_up, 0xFFF59E0B.toInt(), "Vos dépenses ont augmenté de $change% par rapport au mois dernier.", 0xFFFFF4DC.toInt())
            prevExpense > 0 && change <= -10 ->
                Insight(R.drawable.ic_ui_trend_down, 0xFF16A06A.toInt(), "Bravo ! Vos dépenses ont baissé de ${-change}% par rapport au mois dernier.", 0xFFE3F7EE.toInt())
            else -> {
                val top = cats.first()
                val saving = Math.round(top.second * 0.15).toDouble().coerceAtLeast(1.0)
                Insight(R.drawable.ic_ui_bulb, 0xFF16A06A.toInt(),
                    "Vous pourriez économiser environ ${Fmt.money(saving)} en réduisant de 15% vos dépenses « ${top.first} ».", 0xFFE3F7EE.toInt())
            }
        }
        v.findViewById<ImageView>(R.id.ivInsight).apply {
            setImageResource(insight.icon); setColorFilter(insight.tint)
        }
        v.findViewById<TextView>(R.id.tvInsightText).text = insight.text
        v.findViewById<View>(R.id.secInsight).background = roundedBg(insight.bg, ctx.dp(20).toFloat())

        // ----- 7 derniers jours -----
        val values = mutableListOf<Double>()
        val labels = mutableListOf<String>()
        val day = 86_400_000L
        val today0 = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        for (i in 6 downTo 0) {
            val from = today0 - i * day
            values.add(db.sum("expense", from, from + day - 1))
            val dow = Calendar.getInstance().apply { timeInMillis = from }.get(Calendar.DAY_OF_WEEK)
            labels.add(dayNames[dow - 1])
        }
        v.findViewById<LineChartView>(R.id.lineChart7).setData(values, labels)
        v.findViewById<TextView>(R.id.tvWeekTotal).text = Fmt.money(values.sum())

        // ----- Transactions récentes -----
        val recentBox = v.findViewById<LinearLayout>(R.id.recentBox)
        recentBox.removeAllViews()
        val recent = db.getTransactions().take(4)
        v.findViewById<View>(R.id.tvRecentEmpty).visibility = if (recent.isEmpty()) View.VISIBLE else View.GONE
        for (t in recent) {
            val row = layoutInflater.inflate(R.layout.item_transaction, recentBox, false)
            val isExp = t.type == "expense"
            val icon = row.findViewById<ImageView>(R.id.ivIcon)
            if (isExp) {
                val c = Categories.find(t.category)
                icon.setImageResource(c.iconRes); icon.setColorFilter(c.tint)
                icon.background = roundedBg(c.bgColor, ctx.dp(16).toFloat())
            } else {
                icon.setImageResource(R.drawable.ic_ui_arrow_down); icon.setColorFilter(0xFF16A06A.toInt())
                icon.background = roundedBg(0xFFD1FAE5.toInt(), ctx.dp(16).toFloat())
            }
            row.findViewById<TextView>(R.id.tvTitle).text = if (t.note.isNotBlank()) t.note else t.category
            row.findViewById<TextView>(R.id.tvDate).text = formatDate(t.date)
            row.findViewById<TextView>(R.id.tvAmount).apply {
                text = (if (isExp) "-" else "+") + Fmt.money(t.amount)
                setTextColor(if (isExp) 0xFFE5484D.toInt() else 0xFF16A06A.toInt())
            }
            row.setOnClickListener {
                startActivity(Intent(ctx, AddTransactionActivity::class.java).putExtra("id", t.id))
            }
            recentBox.addView(row)
        }

        // ----- Catégories principales -----
        val catsBox = v.findViewById<LinearLayout>(R.id.catsBox)
        val empty = v.findViewById<TextView>(R.id.tvCatsEmpty)
        catsBox.removeAllViews()
        val top4 = cats.take(4)
        val totalCats = cats.sumOf { it.second }
        empty.visibility = if (top4.isEmpty()) View.VISIBLE else View.GONE
        for ((name, amount) in top4) {
            val cat = Categories.find(name)
            val item = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            item.addView(categoryTile(ctx, cat, 52))
            item.addView(TextView(ctx).apply {
                text = name; textSize = 11f; maxLines = 1
                setTextColor(0xFF3E4A63.toInt()); gravity = Gravity.CENTER
                setPadding(0, ctx.dp(6), 0, 0)
            })
            val pct = if (totalCats > 0) (amount / totalCats * 100).roundToInt() else 0
            item.addView(TextView(ctx).apply {
                text = "$pct%"; textSize = 13f
                setTextColor(0xFF1B2A47.toInt()); gravity = Gravity.CENTER
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            })
            catsBox.addView(item)
        }

        if (!animated) { animated = true; playEntrance(v) }
    }

    private fun playEntrance(v: View) {
        val ids = listOf(R.id.secQuick, R.id.secBudget, R.id.secInsight, R.id.secChart, R.id.secRecent, R.id.secCats)
        ids.forEachIndexed { i, id ->
            v.findViewById<View>(id).apply {
                alpha = 0f
                translationY = requireContext().dp(24).toFloat()
                animate().alpha(1f).translationY(0f).setStartDelay(i * 70L).setDuration(350).start()
            }
        }
    }
}
