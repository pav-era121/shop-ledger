package com.shopledger.app.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class ExpenseDatabaseHelper(context: Context) : SQLiteOpenHelper(
    context,
    DATABASE_NAME,
    null,
    DATABASE_VERSION
) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE expenses (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                category_code TEXT NOT NULL,
                title TEXT NOT NULL,
                amount REAL NOT NULL,
                payment_method TEXT NOT NULL DEFAULT 'CASH',
                is_fixed_monthly INTEGER NOT NULL DEFAULT 0,
                note TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE custom_categories (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL UNIQUE
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE preferences (
                key TEXT PRIMARY KEY,
                value TEXT NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL("INSERT OR REPLACE INTO preferences (key, value) VALUES ('language', 'am')")
        db.execSQL("INSERT OR REPLACE INTO preferences (key, value) VALUES ('calendar_mode', 'ET')")
        db.execSQL("INSERT OR REPLACE INTO preferences (key, value) VALUES ('hide_amounts', 'false')")
        db.execSQL("INSERT OR REPLACE INTO preferences (key, value) VALUES ('monthly_budget', '0')")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Preserve user data on upgrades
    }

    companion object {
        const val DATABASE_NAME = "expense_ledger.db"
        const val DATABASE_VERSION = 1
    }
}
