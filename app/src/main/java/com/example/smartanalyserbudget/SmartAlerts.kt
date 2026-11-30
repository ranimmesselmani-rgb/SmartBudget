package com.example.smartanalyserbudget

import java.util.Calendar
import kotlin.math.roundToInt

data class SmartAlert(
    val key: String,      // nom de la catégorie ou DatabaseHelper.TOTAL_KEY
    val level: Int,       // 1 = attention (>= 75%), 2 = dépassé (>= 100%)
    val title: String,
    val message: String
)

object SmartAlerts {

    private fun monthBounds(): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        cal.add(Calendar.MONTH, 1)
        return start to (cal.timeInMillis - 1)
    }

    /** Alertes du mois courant, les plus graves d'abord */
    fun currentAlerts(db: DatabaseHelper): List<SmartAlert> {
        val (start, end) = monthBounds()
        val budgets = db.getAllBudgets()
        val spentByCat = db.expensesByCategory(start, end).toMap()
        val totalSpent = spentByCat.values.sum()
        val alerts = mutableListOf<SmartAlert>()

        val total = budgets[DatabaseHelper.TOTAL_KEY]
        if (total != null && total > 0) {
            val pct = (totalSpent / total * 100).roundToInt()
            if (pct >= 100) {
                alerts.add(SmartAlert(DatabaseHelper.TOTAL_KEY, 2, "Budget mensuel dépassé",
                    "Vous avez dépensé ${Fmt.money(totalSpent)} sur ${Fmt.money(total)} ($pct%)."))
            } else if (pct >= 75) {
                alerts.add(SmartAlert(DatabaseHelper.TOTAL_KEY, 1, "Budget mensuel : $pct% consommé",
                    "Il vous reste ${Fmt.money(total - totalSpent)} pour ce mois."))
            }
        }

        for (cat in Categories.all) {
            val budget = budgets[cat.name] ?: continue
            if (budget <= 0) continue
            val spent = spentByCat[cat.name] ?: 0.0
            val pct = (spent / budget * 100).roundToInt()
            if (pct >= 100) {
                alerts.add(SmartAlert(cat.name, 2, "Budget « ${cat.name} » dépassé",
                    "${Fmt.money(spent)} dépensés sur ${Fmt.money(budget)} ($pct%)."))
            } else if (pct >= 75) {
                alerts.add(SmartAlert(cat.name, 1, "« ${cat.name} » : $pct% du budget",
                    "Il vous reste ${Fmt.money(budget - spent)} dans cette catégorie."))
            }
        }
        return alerts.sortedByDescending { it.level }
    }
}
