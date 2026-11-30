package com.example.smartanalyserbudget

import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class AddTransactionActivity : AppCompatActivity() {

    private val blue = 0xFF1E6FE8.toInt()
    private var isExpense = true
    private var selectedCategory: String? = null

    private lateinit var btnExpense: LinearLayout
    private lateinit var btnIncome: LinearLayout
    private lateinit var tvExpenseLabel: TextView
    private lateinit var tvIncomeLabel: TextView
    private lateinit var etAmount: EditText
    private lateinit var etNote: EditText
    private lateinit var grid: GridLayout
    private lateinit var catSection: LinearLayout
    private lateinit var tvCatIcon: ImageView
    private lateinit var tvCatName: TextView
    private lateinit var tvCatArrow: ImageView
    private val cells = mutableMapOf<String, LinearLayout>()
    private var editingId = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_transaction)

        btnExpense = findViewById(R.id.btnExpense)
        btnIncome = findViewById(R.id.btnIncome)
        tvExpenseLabel = findViewById(R.id.tvExpenseLabel)
        tvIncomeLabel = findViewById(R.id.tvIncomeLabel)
        etAmount = findViewById(R.id.etAmount)
        etNote = findViewById(R.id.etNote)
        grid = findViewById(R.id.gridCategories)
        catSection = findViewById(R.id.catSection)
        tvCatIcon = findViewById(R.id.tvCatIcon)
        tvCatName = findViewById(R.id.tvCatName)
        tvCatArrow = findViewById(R.id.tvCatArrow)

        findViewById<TextView>(R.id.tvCurrency).text = CURRENCY
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        btnExpense.setOnClickListener { setType(true) }
        btnIncome.setOnClickListener { setType(false) }
        findViewById<View>(R.id.btnAdd).setOnClickListener { save() }

        // Le menu déroulant "Choisir une catégorie" ouvre/ferme la grille
        findViewById<View>(R.id.rowCategory).setOnClickListener {
            val open = grid.visibility == View.VISIBLE
            grid.visibility = if (open) View.GONE else View.VISIBLE
            tvCatArrow.setImageResource(if (open) R.drawable.ic_ui_chevron_down else R.drawable.ic_ui_chevron_up)
        }

        buildCategoryGrid()
        setType(true)

        // Mode modification : on arrive depuis l'Historique avec l'id de la transaction
        editingId = intent.getLongExtra("id", -1L)
        if (editingId != -1L) loadForEdit()
        // Raccourcis du Dashboard : "Dépense" ou "Revenu" déjà sélectionné
        if (editingId == -1L) {
            when (intent.getStringExtra("type")) {
                "income" -> setType(false)
                "expense" -> setType(true)
            }
        }
    }

    private fun loadForEdit() {
        val t = DatabaseHelper(this).getTransaction(editingId)
        if (t == null) { finish(); return }
        setType(t.type == "expense")
        etAmount.setText(if (t.amount % 1.0 == 0.0) t.amount.toLong().toString() else t.amount.toString())
        etNote.setText(t.note)
        if (t.type == "expense") selectCategory(t.category)
        findViewById<TextView>(R.id.tvTitle).text = "Modifier la transaction"
        findViewById<TextView>(R.id.btnAdd).text = "Enregistrer"
    }

    private fun setType(expense: Boolean) {
        isExpense = expense
        val r = dp(20).toFloat()
        btnExpense.background =
            if (expense) roundedBg(0xFFFFD6D6.toInt(), r, 0xFFFF5A5F.toInt(), dp(2))
            else roundedBg(0xFFFFEEEE.toInt(), r)
        btnIncome.background =
            if (!expense) roundedBg(0xFFD3F5E6.toInt(), r, 0xFF27C985.toInt(), dp(2))
            else roundedBg(0xFFEEFBF5.toInt(), r)
        tvExpenseLabel.setTextColor(if (expense) 0xFFE5484D.toInt() else 0xFF9AA6BA.toInt())
        tvIncomeLabel.setTextColor(if (!expense) 0xFF16A06A.toInt() else 0xFF9AA6BA.toInt())
        catSection.visibility = if (expense) View.VISIBLE else View.GONE
    }

    private fun buildCategoryGrid() {
        grid.removeAllViews()
        for (cat in Categories.all) {
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                background = roundedBg(cat.bgColor, dp(20).toFloat())
                setOnClickListener { selectCategory(cat.name) }
            }
            cell.addView(ImageView(this).apply {
                setImageResource(cat.iconRes)
                setColorFilter(cat.tint)
                layoutParams = LinearLayout.LayoutParams(dp(30), dp(30))
            })
            cell.addView(TextView(this).apply {
                text = cat.name; textSize = 12f; maxLines = 1; gravity = Gravity.CENTER
                setTextColor(0xFF3E4A63.toInt())
                setPadding(0, dp(4), 0, 0)
            })
            val lp = GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED),
                GridLayout.spec(GridLayout.UNDEFINED, 1f)
            ).apply {
                width = 0; height = dp(88)
                setMargins(dp(5), dp(5), dp(5), dp(5))
            }
            grid.addView(cell, lp)
            cells[cat.name] = cell
        }
    }

    private fun selectCategory(name: String) {
        selectedCategory = name
        val cat = Categories.find(name)
        tvCatIcon.setImageResource(cat.iconRes)
        tvCatIcon.setColorFilter(cat.tint)
        tvCatName.text = name
        tvCatName.setTextColor(0xFF1B2A47.toInt())
        for ((n, cell) in cells) {
            val c = Categories.find(n)
            cell.background =
                if (n == name) roundedBg(c.bgColor, dp(20).toFloat(), blue, dp(2))
                else roundedBg(c.bgColor, dp(20).toFloat())
        }
    }

    private fun save() {
        val amount = etAmount.text.toString().replace(',', '.').toDoubleOrNull()
        if (amount == null || amount <= 0.0) {
            Toast.makeText(this, "Entrez un montant valide", Toast.LENGTH_SHORT).show()
            return
        }
        if (isExpense && selectedCategory == null) {
            Toast.makeText(this, "Choisissez une catégorie", Toast.LENGTH_SHORT).show()
            return
        }
        val type = if (isExpense) "expense" else "income"
        val category = if (isExpense) selectedCategory!! else "Revenus"
        val note = etNote.text.toString().trim()
        val db = DatabaseHelper(this)
        if (editingId != -1L) {
            db.updateTransaction(editingId, amount, type, category, note)
            Toast.makeText(this, "Transaction modifiée ✅", Toast.LENGTH_SHORT).show()
        } else {
            db.insertTransaction(amount, type, category, note)
            Toast.makeText(this, "Transaction ajoutée ✅", Toast.LENGTH_SHORT).show()
        }
        // Alerte intelligente si le budget est presque atteint ou dépassé
        val notifOn = getSharedPreferences("ui", MODE_PRIVATE).getBoolean("notif_budget", true)
        val alerts = if (isExpense && notifOn) SmartAlerts.currentAlerts(db)
            .filter { it.key == category || it.key == DatabaseHelper.TOTAL_KEY } else emptyList()
        if (alerts.isEmpty()) {
            finish()
        } else {
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("⚠️ Alerte budget")
                .setMessage(alerts.joinToString("\n\n") { it.title + "\n" + it.message })
                .setCancelable(false)
                .setPositiveButton("OK") { _, _ -> finish() }
                .show()
        }
    }
}
