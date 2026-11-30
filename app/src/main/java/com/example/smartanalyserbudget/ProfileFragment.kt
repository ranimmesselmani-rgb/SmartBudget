package com.example.smartanalyserbudget

import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.materialswitch.MaterialSwitch

class ProfileFragment : Fragment(R.layout.fragment_profile) {

    private class Row(val root: LinearLayout, val subtitle: TextView)

    private lateinit var db: DatabaseHelper
    private lateinit var nameSubtitle: TextView

    private fun dp(v: Int) = requireContext().dp(v)
    private fun prefs() = requireContext().getSharedPreferences("ui", Context.MODE_PRIVATE)
    private fun sessionEmail() =
        requireContext().getSharedPreferences("session", Context.MODE_PRIVATE).getString("email", "") ?: ""

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val ctx = requireContext()
        db = DatabaseHelper(ctx)

        view.findViewById<View>(R.id.ivEditBadge).setOnClickListener { editName() }
        view.findViewById<View>(R.id.tvAvatar).setOnClickListener { editName() }
        view.findViewById<View>(R.id.btnLogout).setOnClickListener { confirmLogout() }

        // ----- Compte -----
        val account = view.findViewById<LinearLayout>(R.id.cardAccount)
        val nameRow = makeRow(
            R.drawable.ic_ui_edit, 0xFF1E6FE8.toInt(), 0xFFDBEAFE.toInt(),
            "Modifier le nom", Session.name(ctx), trailing = chevron()
        ) { editName() }
        nameSubtitle = nameRow.subtitle
        account.addView(nameRow.root)
        account.addView(divider())
        account.addView(makeRow(
            R.drawable.ic_ui_target, 0xFF0EA5E9.toInt(), 0xFFE0F2FE.toInt(),
            "Budget mensuel", "Définir vos limites par catégorie", trailing = chevron()
        ) { openTab(2) }.root)

        // ----- Préférences -----
        val prefsCard = view.findViewById<LinearLayout>(R.id.cardPrefs)
        val sw = MaterialSwitch(ctx).apply {
            isChecked = prefs().getBoolean("notif_budget", true)
            setOnCheckedChangeListener { _, checked -> prefs().edit().putBoolean("notif_budget", checked).apply() }
        }
        prefsCard.addView(makeRow(
            R.drawable.ic_ui_bell, 0xFFF59E0B.toInt(), 0xFFFFF1D6.toInt(),
            "Notifications du budget", "Alertes à 75% et 100% du budget", trailing = sw
        ) { sw.toggle() }.root)
        prefsCard.addView(divider())
        prefsCard.addView(makeRow(
            R.drawable.ic_ui_info, 0xFF6366F1.toInt(), 0xFFE0E7FF.toInt(),
            "À propos de SmartBudget", "Version 1.0", trailing = chevron()
        ) { showAbout() }.root)

        // ----- Données -----
        view.findViewById<LinearLayout>(R.id.cardData).addView(makeRow(
            R.drawable.ic_ui_delete, 0xFFE5484D.toInt(), 0xFFFFE4E6.toInt(),
            "Supprimer toutes les données", "Efface transactions et budgets",
            titleColor = 0xFFE5484D.toInt(), trailing = chevron()
        ) { confirmDelete() }.root)

        bindHeader()
    }

    override fun onResume() {
        super.onResume()
        bindStats()
    }

    // ---------- Construction des lignes ----------
    private fun makeRow(
        icon: Int, tint: Int, bg: Int, title: String, subtitle: String?,
        titleColor: Int = 0xFF1B2A47.toInt(), trailing: View? = null, onClick: (() -> Unit)? = null
    ): Row {
        val ctx = requireContext()
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            )
            if (onClick != null) {
                val tv = TypedValue()
                ctx.theme.resolveAttribute(android.R.attr.selectableItemBackground, tv, true)
                setBackgroundResource(tv.resourceId)
                setOnClickListener { onClick() }
            }
        }
        root.addView(iconTile(ctx, icon, tint, bg, 42))
        val col = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                .apply { marginStart = dp(14) }
        }
        col.addView(TextView(ctx).apply {
            text = title; textSize = 15f; setTextColor(titleColor)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        })
        val sub = TextView(ctx).apply {
            textSize = 12f; setTextColor(0xFF5B6B85.toInt())
            text = subtitle ?: ""
            visibility = if (subtitle == null) View.GONE else View.VISIBLE
        }
        col.addView(sub)
        root.addView(col)
        trailing?.let { root.addView(it) }
        return Row(root, sub)
    }

    private fun chevron(): ImageView = ImageView(requireContext()).apply {
        setImageResource(R.drawable.ic_ui_chevron_right)
        setColorFilter(0xFF8A97AD.toInt())
        layoutParams = LinearLayout.LayoutParams(dp(22), dp(22))
    }

    private fun divider(): View = View(requireContext()).apply {
        setBackgroundColor(0xFFEEF2F9.toInt())
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1))
            .apply { marginStart = dp(72); marginEnd = dp(16) }
    }

    // ---------- Données affichées ----------
    private fun bindHeader() {
        val v = view ?: return
        val ctx = requireContext()
        val name = Session.name(ctx).trim()
        v.findViewById<TextView>(R.id.tvName).text = if (name.isEmpty()) "Utilisateur" else name
        v.findViewById<TextView>(R.id.tvEmail).text = sessionEmail()
        v.findViewById<TextView>(R.id.tvAvatar).text = if (name.isEmpty()) "S" else name.take(1).uppercase()
        nameSubtitle.text = name
    }

    private fun bindStats() {
        val v = view ?: return
        v.findViewById<TextView>(R.id.tvOps).text = db.getTransactions().size.toString()
        v.findViewById<TextView>(R.id.tvProfIncome).text = Fmt.money(db.sum("income"))
        v.findViewById<TextView>(R.id.tvProfExpense).text = Fmt.money(db.sum("expense"))
    }

    // ---------- Actions ----------
    private fun openTab(index: Int) {
        val nav = requireActivity().findViewById<BottomNavigationView>(R.id.bottomNav)
        if (nav != null && nav.menu.size() > index) nav.selectedItemId = nav.menu.getItem(index).itemId
    }

    private fun editName() {
        val ctx = requireContext()
        val input = EditText(ctx).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS
            hint = "Nom complet"
            setText(Session.name(ctx))
            setSelection(text.length)
        }
        val box = FrameLayout(ctx).apply {
            setPadding(dp(24), dp(8), dp(24), 0)
            addView(input)
        }
        AlertDialog.Builder(ctx)
            .setTitle("Modifier le nom")
            .setView(box)
            .setPositiveButton("Enregistrer") { _, _ ->
                val n = input.text.toString().trim()
                if (n.isEmpty()) {
                    Toast.makeText(ctx, "Le nom ne peut pas être vide", Toast.LENGTH_SHORT).show()
                } else {
                    val email = sessionEmail()
                    db.writableDatabase.execSQL(
                        "UPDATE users SET name=? WHERE email=?", arrayOf<Any>(n, email.lowercase())
                    )
                    Session.save(ctx, n, email, Session.isLoggedIn(ctx))
                    bindHeader()
                    Toast.makeText(ctx, "Nom mis à jour ✅", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Annuler", null)
            .show()
    }

    private fun showAbout() {
        AlertDialog.Builder(requireContext())
            .setTitle("SmartBudget")
            .setMessage("Version 1.0\n\nGérez vos finances intelligemment : transactions, budgets, statistiques et conseils personnalisés.\n\nKotlin · SQLite · Material Design")
            .setPositiveButton("OK", null)
            .show()
    }

    private fun confirmDelete() {
        val ctx = requireContext()
        AlertDialog.Builder(ctx)
            .setTitle("Supprimer toutes les données ?")
            .setMessage("Toutes vos transactions et tous vos budgets seront effacés définitivement. Votre compte est conservé.")
            .setPositiveButton("Supprimer") { _, _ ->
                val d = db.writableDatabase
                d.execSQL("DELETE FROM transactions")
                try { d.execSQL("DELETE FROM budgets") } catch (e: Exception) { /* table absente */ }
                bindStats()
                Toast.makeText(ctx, "Données supprimées", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Annuler", null)
            .show()
    }

    private fun confirmLogout() {
        val ctx = requireContext()
        AlertDialog.Builder(ctx)
            .setTitle("Se déconnecter ?")
            .setMessage("Vous devrez saisir à nouveau vos identifiants.")
            .setPositiveButton("Déconnexion") { _, _ ->
                ctx.getSharedPreferences("session", Context.MODE_PRIVATE).edit()
                    .putBoolean("logged_in", false).apply()
                startActivity(Intent(ctx, SplashActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                })
            }
            .setNegativeButton("Annuler", null)
            .show()
    }
}
