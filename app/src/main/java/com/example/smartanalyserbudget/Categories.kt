package com.example.smartanalyserbudget

import android.content.Context
import android.graphics.drawable.GradientDrawable
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols

const val CURRENCY = "DA"   // change en "DT" si tu veux des dinars tunisiens

data class Category(
    val name: String,
    val emoji: String,
    val bgColor: Int,     // fond clair de la pastille
    val iconRes: Int,     // icône vectorielle
    val tint: Int         // couleur forte de l'icône (aussi utilisée dans les graphiques)
)

object Categories {
    val all = listOf(
        Category("Alimentation", "🍴", 0xFFFFF1D6.toInt(), R.drawable.ic_cat_food, 0xFFF59E0B.toInt()),
        Category("Transport", "🚗", 0xFFDBEAFE.toInt(), R.drawable.ic_cat_transport, 0xFF3B82F6.toInt()),
        Category("Shopping", "🛍️", 0xFFFCE7F3.toInt(), R.drawable.ic_cat_shopping, 0xFFEC4899.toInt()),
        Category("Logement", "🏠", 0xFFE0E7FF.toInt(), R.drawable.ic_cat_home, 0xFF6366F1.toInt()),
        Category("Santé", "❤️", 0xFFFFE4E6.toInt(), R.drawable.ic_cat_health, 0xFFF43F5E.toInt()),
        Category("Études", "🎓", 0xFFE0F2FE.toInt(), R.drawable.ic_cat_school, 0xFF0EA5E9.toInt()),
        Category("Loisirs", "🎁", 0xFFF3E8FF.toInt(), R.drawable.ic_cat_gift, 0xFFA855F7.toInt()),
        Category("Autres", "⋯", 0xFFE2E8F0.toInt(), R.drawable.ic_cat_more, 0xFF64748B.toInt())
    )

    fun find(name: String): Category = all.firstOrNull { it.name == name } ?: all.last()
}

object Fmt {
    private val df = DecimalFormat("#,##0", DecimalFormatSymbols().apply { groupingSeparator = ' ' })
    fun money(v: Double): String = "${df.format(v)} $CURRENCY"
}

fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

fun roundedBg(color: Int, radiusPx: Float, strokeColor: Int = 0, strokePx: Int = 0): GradientDrawable =
    GradientDrawable().apply {
        setColor(color)
        cornerRadius = radiusPx
        if (strokePx > 0) setStroke(strokePx, strokeColor)
    }
