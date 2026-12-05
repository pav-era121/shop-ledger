package com.shopledger.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.shopledger.app.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class ExpenseSnapshot(
    val preferences: AppPreferences = AppPreferences(),
    val expenses: List<Expense> = emptyList(),
    val customCategories: List<CustomCategory> = emptyList()
)

class ExpenseRepository(context: Context) {
    private val dbHelper = ExpenseDatabaseHelper(context.applicationContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _snapshot = MutableStateFlow(ExpenseSnapshot())
    val snapshot: StateFlow<ExpenseSnapshot> = _snapshot.asStateFlow()

    init {
        scope.launch { reload() }
    }

    suspend fun reload() = withContext(Dispatchers.IO) {
        val db = dbHelper.readableDatabase
        val prefs = readPreferences(db)
        val expenses = readExpenses(db)
        val cats = readCustomCategories(db)
        _snapshot.value = ExpenseSnapshot(prefs, expenses, cats)
    }

    suspend fun setLanguage(lang: AppLanguage) = withContext(Dispatchers.IO) {
        setPref("language", lang.code)
        reload()
    }

    suspend fun setCalendarMode(mode: CalendarMode) = withContext(Dispatchers.IO) {
        setPref("calendar_mode", mode.code)
        reload()
    }

    suspend fun toggleHideAmounts() = withContext(Dispatchers.IO) {
        setPref("hide_amounts", (!_snapshot.value.preferences.hideAmounts).toString())
        reload()
    }

    suspend fun setMonthlyBudget(amount: Double) = withContext(Dispatchers.IO) {
        setPref("monthly_budget", amount.coerceAtLeast(0.0).toString())
        reload()
    }

    suspend fun saveExpense(expense: Expense) = withContext(Dispatchers.IO) {
        if (expense.amount <= 0.0) return@withContext
        val db = dbHelper.writableDatabase
        val cv = ContentValues().apply {
            put("category_code", expense.categoryCode)
            put("title", expense.title.trim())
            put("amount", expense.amount)
            put("payment_method", expense.paymentMethod.code)
            put("is_fixed_monthly", if (expense.isFixedMonthly) 1 else 0)
            put("note", expense.note.trim())
            put("created_at", expense.createdAt)
        }
        if (expense.id > 0) {
            db.update("expenses", cv, "id = ?", arrayOf(expense.id.toString()))
        } else {
            db.insert("expenses", null, cv)
        }
        reload()
    }

    suspend fun deleteExpense(id: Long) = withContext(Dispatchers.IO) {
        dbHelper.writableDatabase.delete("expenses", "id = ?", arrayOf(id.toString()))
        reload()
    }

    suspend fun addCustomCategory(name: String) = withContext(Dispatchers.IO) {
        val clean = name.trim()
        if (clean.isEmpty()) return@withContext
        dbHelper.writableDatabase.insertWithOnConflict(
            "custom_categories",
            null,
            ContentValues().apply { put("name", clean) },
            SQLiteDatabase.CONFLICT_IGNORE
        )
        reload()
    }

    suspend fun deleteCustomCategory(id: Long) = withContext(Dispatchers.IO) {
        dbHelper.writableDatabase.delete("custom_categories", "id = ?", arrayOf(id.toString()))
        reload()
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val snap = _snapshot.value
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("monthlyBudget", snap.preferences.monthlyBudget)
        val arr = JSONArray()
        snap.expenses.forEach { e ->
            arr.put(JSONObject().apply {
                put("categoryCode", e.categoryCode)
                put("title", e.title)
                put("amount", e.amount)
                put("paymentMethod", e.paymentMethod.code)
                put("isFixedMonthly", e.isFixedMonthly)
                put("note", e.note)
                put("createdAt", e.createdAt)
            })
        }
        root.put("expenses", arr)
        root.toString(2)
    }

    private fun setPref(key: String, value: String) {
        dbHelper.writableDatabase.insertWithOnConflict(
            "preferences",
            null,
            ContentValues().apply {
                put("key", key)
                put("value", value)
            },
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    private fun readPreferences(db: SQLiteDatabase): AppPreferences {
        val map = mutableMapOf<String, String>()
        db.rawQuery("SELECT key, value FROM preferences", null).use { c ->
            while (c.moveToNext()) map[c.getString(0)] = c.getString(1)
        }
        return AppPreferences(
            language = if (map["language"] == "en") AppLanguage.ENGLISH else AppLanguage.AMHARIC,
            calendarMode = if (map["calendar_mode"] == "GC") CalendarMode.GREGORIAN else CalendarMode.ETHIOPIAN,
            hideAmounts = map["hide_amounts"] == "true",
            monthlyBudget = map["monthly_budget"]?.toDoubleOrNull() ?: 0.0
        )
    }

    private fun readExpenses(db: SQLiteDatabase): List<Expense> = buildList {
        db.rawQuery(
            "SELECT id, category_code, title, amount, payment_method, is_fixed_monthly, note, created_at FROM expenses ORDER BY created_at DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                add(
                    Expense(
                        id = c.getLong(0),
                        categoryCode = c.getString(1),
                        title = c.getString(2),
                        amount = c.getDouble(3),
                        paymentMethod = runCatching { ExpensePaymentMethod.valueOf(c.getString(4)) }
                            .getOrDefault(ExpensePaymentMethod.CASH),
                        isFixedMonthly = c.getInt(5) == 1,
                        note = c.getString(6),
                        createdAt = c.getLong(7)
                    )
                )
            }
        }
    }

    private fun readCustomCategories(db: SQLiteDatabase): List<CustomCategory> = buildList {
        db.rawQuery("SELECT id, name FROM custom_categories ORDER BY name ASC", null).use { c ->
            while (c.moveToNext()) add(CustomCategory(c.getLong(0), c.getString(1)))
        }
    }
}
