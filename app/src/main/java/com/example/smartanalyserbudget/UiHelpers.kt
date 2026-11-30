package com.example.smartanalyserbudget

import android.content.Context
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout

/** Barre de progression (pct de 0 à 100) */
fun buildProgressBar(ctx: Context, pct: Int, fill: Int, track: Int, heightDp: Int): View {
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

/** Pastille d'icône : fond clair + icône colorée */
fun iconTile(ctx: Context, iconRes: Int, tint: Int, bg: Int, sizeDp: Int): ImageView =
    ImageView(ctx).apply {
        setImageResource(iconRes)
        setColorFilter(tint)
        scaleType = ImageView.ScaleType.CENTER_INSIDE
        val pad = ctx.dp(sizeDp / 4)
        setPadding(pad, pad, pad, pad)
        background = roundedBg(bg, ctx.dp(sizeDp / 3).toFloat())
        layoutParams = LinearLayout.LayoutParams(ctx.dp(sizeDp), ctx.dp(sizeDp))
    }

fun categoryTile(ctx: Context, cat: Category, sizeDp: Int): ImageView =
    iconTile(ctx, cat.iconRes, cat.tint, cat.bgColor, sizeDp)
