package com.example.smartanalyserbudget

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.security.MessageDigest

data class TransactionItem(
    val id: Long,
    val amount: Double,
    val type: String,      // "income" ou "expense"
    val category: String,
    val note: String,
    val date: Long
)

class DatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, "smartbudget.db", null, 3) {

    companion object {
        const val TOTAL_KEY = "__TOTAL__"   // budget mensuel global
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS transactions (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                amount REAL NOT NULL,
                type TEXT NOT NULL,
                category TEXT NOT NULL,
                note TEXT,
                date INTEGER NOT NULL
            )"""
        )
        createUsersTable(db)
        createBudgetsTable(db)
    }

    // Mise à jour sans perdre les transactions existantes
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) createUsersTable(db)
        if (oldVersion < 3) createBudgetsTable(db)
    }

    private fun createUsersTable(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS users (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                email TEXT NOT NULL UNIQUE,
                password_hash TEXT NOT NULL
            )"""
        )
    }

    private fun hash(p: String): String =
        MessageDigest.getInstance("SHA-256").digest(p.toByteArray())
            .joinToString("") { "%02x".format(it) }

    // ---------- Utilisateurs ----------
    /** Retourne false si l'email existe déjà */
    fun registerUser(name: String, email: String, password: String): Boolean {
        val values = ContentValues().apply {
            put("name", name)
            put("email", email.lowercase())
            put("password_hash", hash(password))
        }
        return writableDatabase.insert("users", null, values) != -1L
    }

    /** Retourne Pair(nom, email) si identifiants corrects, sinon null */
    fun login(emailOrName: String, password: String): Pair<String, String>? {
        val c = readableDatabase.rawQuery(
            "SELECT name, email FROM users WHERE (email=? OR name=? COLLATE NOCASE) AND password_hash=?",
            arrayOf(emailOrName.lowercase(), emailOrName, hash(password))
        )
        c.use { return if (it.moveToFirst()) it.getString(0) to it.getString(1) else null }
    }

    /** Met à jour le nom de l'utilisateur identifié par son email */
    fun updateUserName(email: String, newName: String): Int {
        val v = ContentValues().apply { put("name", newName) }
        return writableDatabase.update("users", v, "email=?", arrayOf(email.lowercase()))
    }

    // ---------- Transactions ----------
    fun insertTransaction(amount: Double, type: String, category: String, note: String): Long {
        val values = ContentValues().apply {
            put("amount", amount)
            put("type", type)
            put("category", category)
            put("note", note)
            put("date", System.currentTimeMillis())
        }
        return writableDatabase.insert("transactions", null, values)
    }

    fun sum(type: String, from: Long = 0L, to: Long = Long.MAX_VALUE): Double {
        val c = readableDatabase.rawQuery(
            "SELECT COALESCE(SUM(amount),0) FROM transactions WHERE type=? AND date>=? AND date<=?",
            arrayOf(type, from.toString(), to.toString())
        )
        c.use { return if (it.moveToFirst()) it.getDouble(0) else 0.0 }
    }

    fun countTransactions(): Int {
        val c = readableDatabase.rawQuery("SELECT COUNT(*) FROM transactions", null)
        c.use { return if (it.moveToFirst()) it.getInt(0) else 0 }
    }

    /** Supprime toutes les transactions et tous les budgets (garde le compte utilisateur) */
    fun deleteAllData() {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("transactions", null, null)
            db.delete("budgets", null, null)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun expensesByCategory(from: Long, to: Long): List<Pair<String, Double>> {
        val list = mutableListOf<Pair<String, Double>>()
        val c = readableDatabase.rawQuery(
            "SELECT category, SUM(amount) AS total FROM transactions " +
                "WHERE type='expense' AND date>=? AND date<=? GROUP BY category ORDER BY total DESC",
            arrayOf(from.toString(), to.toString())
        )
        c.use { while (it.moveToNext()) list.add(it.getString(0) to it.getDouble(1)) }
        return list
    }

    // ---------- Historique ----------
    fun getTransactions(query: String = "", type: String? = null): List<TransactionItem> {
        val where = StringBuilder("1=1")
        val args = mutableListOf<String>()
        if (type != null) { where.append(" AND type=?"); args.add(type) }
        if (query.isNotBlank()) {
            where.append(" AND (category LIKE ? OR note LIKE ? OR CAST(amount AS TEXT) LIKE ?)")
            val q = "%" + query.trim() + "%"
            repeat(3) { args.add(q) }
        }
        val list = mutableListOf<TransactionItem>()
        val c = readableDatabase.rawQuery(
            "SELECT id, amount, type, category, COALESCE(note,''), date FROM transactions " +
                "WHERE $where ORDER BY date DESC, id DESC", args.toTypedArray()
        )
        c.use {
            while (it.moveToNext()) list.add(
                TransactionItem(it.getLong(0), it.getDouble(1), it.getString(2),
                    it.getString(3), it.getString(4), it.getLong(5))
            )
        }
        return list
    }

    fun getTransaction(id: Long): TransactionItem? {
        val c = readableDatabase.rawQuery(
            "SELECT id, amount, type, category, COALESCE(note,''), date FROM transactions WHERE id=?",
            arrayOf(id.toString())
        )
        c.use {
            return if (it.moveToFirst()) TransactionItem(it.getLong(0), it.getDouble(1),
                it.getString(2), it.getString(3), it.getString(4), it.getLong(5)) else null
        }
    }

    fun updateTransaction(id: Long, amount: Double, type: String, category: String, note: String): Int {
        val values = ContentValues().apply {
            put("amount", amount); put("type", type); put("category", category); put("note", note)
        }
        return writableDatabase.update("transactions", values, "id=?", arrayOf(id.toString()))
    }

    fun deleteTransaction(id: Long): Int =
        writableDatabase.delete("transactions", "id=?", arrayOf(id.toString()))

    // ---------- Budgets ----------
    private fun createBudgetsTable(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS budgets (category TEXT PRIMARY KEY, amount REAL NOT NULL)")
    }

    fun setBudget(category: String, amount: Double) {
        val v = ContentValues().apply { put("category", category); put("amount", amount) }
        writableDatabase.insertWithOnConflict("budgets", null, v, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getBudget(category: String): Double? {
        val c = readableDatabase.rawQuery("SELECT amount FROM budgets WHERE category=?", arrayOf(category))
        c.use { return if (it.moveToFirst()) it.getDouble(0) else null }
    }

    fun getAllBudgets(): Map<String, Double> {
        val map = mutableMapOf<String, Double>()
        val c = readableDatabase.rawQuery("SELECT category, amount FROM budgets", null)
        c.use { while (it.moveToNext()) map[it.getString(0)] = it.getDouble(1) }
        return map
    }

    fun deleteBudget(category: String) {
        writableDatabase.delete("budgets", "category=?", arrayOf(category))
    }
}
