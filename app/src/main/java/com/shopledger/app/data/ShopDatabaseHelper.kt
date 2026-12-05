package com.shopledger.app.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class ShopDatabaseHelper(context: Context) : SQLiteOpenHelper(
    context,
    DATABASE_NAME,
    null,
    DATABASE_VERSION
) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE shops (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                branch_name TEXT NOT NULL,
                phone TEXT NOT NULL DEFAULT '',
                address TEXT NOT NULL DEFAULT '',
                tax_type TEXT NOT NULL DEFAULT 'NONE',
                tax_rate_percent REAL NOT NULL DEFAULT 2.0,
                fixed_monthly_expense REAL NOT NULL DEFAULT 0.0
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE categories (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL UNIQUE
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE brands (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL UNIQUE
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE suppliers (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                phone TEXT NOT NULL DEFAULT '',
                note TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE products (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                shop_id INTEGER NOT NULL DEFAULT 1,
                name TEXT NOT NULL,
                sku TEXT NOT NULL DEFAULT '',
                barcode TEXT NOT NULL DEFAULT '',
                cost_price REAL NOT NULL DEFAULT 0.0,
                selling_price REAL NOT NULL DEFAULT 0.0,
                stock_qty INTEGER NOT NULL DEFAULT 0,
                low_stock_threshold INTEGER NOT NULL DEFAULT 5,
                unit TEXT NOT NULL DEFAULT 'pcs',
                category_id INTEGER,
                brand_id INTEGER,
                supplier_id INTEGER,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE customers (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                shop_id INTEGER NOT NULL DEFAULT 1,
                name TEXT NOT NULL,
                phone TEXT NOT NULL DEFAULT '',
                credit_balance REAL NOT NULL DEFAULT 0.0,
                note TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE sales (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                shop_id INTEGER NOT NULL DEFAULT 1,
                customer_id INTEGER,
                customer_label TEXT NOT NULL DEFAULT '',
                payment_method TEXT NOT NULL,
                subtotal REAL NOT NULL,
                discount REAL NOT NULL DEFAULT 0.0,
                tax_amount REAL NOT NULL DEFAULT 0.0,
                total_amount REAL NOT NULL,
                total_cost REAL NOT NULL,
                is_voided INTEGER NOT NULL DEFAULT 0,
                void_reason TEXT NOT NULL DEFAULT '',
                shift_id INTEGER,
                staff_name TEXT NOT NULL DEFAULT 'Owner',
                note TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE sale_items (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                sale_id INTEGER NOT NULL,
                product_id INTEGER NOT NULL,
                product_name TEXT NOT NULL,
                quantity INTEGER NOT NULL,
                unit_price REAL NOT NULL,
                unit_cost REAL NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE credit_payments (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                shop_id INTEGER NOT NULL DEFAULT 1,
                customer_id INTEGER NOT NULL,
                customer_name TEXT NOT NULL,
                amount REAL NOT NULL,
                payment_method TEXT NOT NULL DEFAULT 'CASH',
                note TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE expenses (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                shop_id INTEGER NOT NULL DEFAULT 1,
                category TEXT NOT NULL,
                title TEXT NOT NULL,
                amount REAL NOT NULL,
                note TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE purchases (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                shop_id INTEGER NOT NULL DEFAULT 1,
                supplier_id INTEGER,
                supplier_name TEXT NOT NULL DEFAULT '',
                total_amount REAL NOT NULL,
                paid_amount REAL NOT NULL,
                note TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE purchase_items (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                purchase_id INTEGER NOT NULL,
                product_id INTEGER NOT NULL,
                product_name TEXT NOT NULL,
                quantity INTEGER NOT NULL,
                unit_cost REAL NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE capital_entries (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                shop_id INTEGER NOT NULL DEFAULT 1,
                type TEXT NOT NULL,
                source TEXT NOT NULL,
                amount REAL NOT NULL,
                note TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE stock_counts (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                shop_id INTEGER NOT NULL DEFAULT 1,
                note TEXT NOT NULL DEFAULT '',
                applied INTEGER NOT NULL DEFAULT 1,
                total_variance_qty INTEGER NOT NULL DEFAULT 0,
                total_variance_value REAL NOT NULL DEFAULT 0.0,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE stock_count_items (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                stock_count_id INTEGER NOT NULL,
                product_id INTEGER NOT NULL,
                product_name TEXT NOT NULL,
                system_qty INTEGER NOT NULL,
                counted_qty INTEGER NOT NULL,
                unit_cost REAL NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE shifts (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                shop_id INTEGER NOT NULL DEFAULT 1,
                opened_by TEXT NOT NULL,
                opened_at INTEGER NOT NULL,
                closed_at INTEGER,
                opening_cash REAL NOT NULL DEFAULT 0.0,
                expected_cash REAL NOT NULL DEFAULT 0.0,
                counted_cash REAL NOT NULL DEFAULT 0.0,
                total_cash_sales REAL NOT NULL DEFAULT 0.0,
                total_credit_sales REAL NOT NULL DEFAULT 0.0,
                total_expenses REAL NOT NULL DEFAULT 0.0,
                total_credit_payments REAL NOT NULL DEFAULT 0.0,
                status TEXT NOT NULL DEFAULT 'OPEN',
                note TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE staff_users (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                shop_id INTEGER NOT NULL DEFAULT 1,
                name TEXT NOT NULL,
                role TEXT NOT NULL DEFAULT 'OWNER',
                phone TEXT NOT NULL DEFAULT '',
                active INTEGER NOT NULL DEFAULT 1
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE activity_logs (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                shop_id INTEGER NOT NULL DEFAULT 1,
                actor_name TEXT NOT NULL,
                action_type TEXT NOT NULL,
                description TEXT NOT NULL,
                created_at INTEGER NOT NULL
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

        seedDefaults(db)
    }

    private fun seedDefaults(db: SQLiteDatabase) {
        val now = System.currentTimeMillis()
        db.execSQL(
            "INSERT INTO shops (id, name, branch_name, tax_type, tax_rate_percent, fixed_monthly_expense) VALUES (1, 'Main', 'Beya', 'TURNOVER', 2.0, 0.0)"
        )
        db.execSQL(
            "INSERT INTO staff_users (id, shop_id, name, role, phone, active) VALUES (1, 1, 'Owner', 'OWNER', '', 1)"
        )
        db.execSQL(
            "INSERT INTO shifts (id, shop_id, opened_by, opened_at, opening_cash, status) VALUES (1, 1, 'Owner', ?, 0.0, 'OPEN')",
            arrayOf(now)
        )
        db.execSQL("INSERT OR REPLACE INTO preferences (key, value) VALUES ('language', 'am')")
        db.execSQL("INSERT OR REPLACE INTO preferences (key, value) VALUES ('calendar_mode', 'ET')")
        db.execSQL("INSERT OR REPLACE INTO preferences (key, value) VALUES ('hide_amounts', 'false')")
        db.execSQL("INSERT OR REPLACE INTO preferences (key, value) VALUES ('active_shop_id', '1')")
        db.execSQL("INSERT OR REPLACE INTO preferences (key, value) VALUES ('active_staff_name', 'Owner')")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Future migrations go here without dropping user data.
    }

    companion object {
        const val DATABASE_NAME = "shop_ledger.db"
        const val DATABASE_VERSION = 1
    }
}
