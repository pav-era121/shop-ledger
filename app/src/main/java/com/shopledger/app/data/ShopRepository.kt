package com.shopledger.app.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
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

data class ShopSnapshot(
    val preferences: AppPreferences = AppPreferences(),
    val shops: List<Shop> = emptyList(),
    val activeShop: Shop = Shop(),
    val products: List<Product> = emptyList(),
    val categories: List<Category> = emptyList(),
    val brands: List<Brand> = emptyList(),
    val suppliers: List<Supplier> = emptyList(),
    val customers: List<Customer> = emptyList(),
    val sales: List<Sale> = emptyList(),
    val creditPayments: List<CreditPayment> = emptyList(),
    val expenses: List<Expense> = emptyList(),
    val purchases: List<Purchase> = emptyList(),
    val capitalEntries: List<CapitalEntry> = emptyList(),
    val stockCounts: List<StockCount> = emptyList(),
    val shifts: List<Shift> = emptyList(),
    val staffUsers: List<StaffUser> = emptyList(),
    val activityLogs: List<ActivityLog> = emptyList()
) {
    val openShift: Shift? get() = shifts.firstOrNull { it.status == "OPEN" }
}

class ShopRepository(context: Context) {
    private val dbHelper = ShopDatabaseHelper(context.applicationContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _snapshot = MutableStateFlow(ShopSnapshot())
    val snapshot: StateFlow<ShopSnapshot> = _snapshot.asStateFlow()

    init {
        scope.launch { reload() }
    }

    suspend fun reload() = withContext(Dispatchers.IO) {
        val db = dbHelper.readableDatabase
        val prefs = readPreferences(db)
        val shops = readShops(db)
        val activeShop = shops.firstOrNull { it.id == prefs.activeShopId } ?: shops.firstOrNull() ?: Shop()
        val shopId = activeShop.id

        val snap = ShopSnapshot(
            preferences = prefs.copy(activeShopId = shopId),
            shops = shops,
            activeShop = activeShop,
            products = readProducts(db, shopId),
            categories = readCategories(db),
            brands = readBrands(db),
            suppliers = readSuppliers(db),
            customers = readCustomers(db, shopId),
            sales = readSales(db, shopId),
            creditPayments = readCreditPayments(db, shopId),
            expenses = readExpenses(db, shopId),
            purchases = readPurchases(db, shopId),
            capitalEntries = readCapitalEntries(db, shopId),
            stockCounts = readStockCounts(db, shopId),
            shifts = readShifts(db, shopId),
            staffUsers = readStaffUsers(db, shopId),
            activityLogs = readActivityLogs(db, shopId)
        )
        _snapshot.value = snap
    }

    // --- Preferences & Shop Settings ---

    suspend fun setLanguage(language: AppLanguage) = withContext(Dispatchers.IO) {
        setPref("language", language.code)
        reload()
    }

    suspend fun setCalendarMode(mode: CalendarMode) = withContext(Dispatchers.IO) {
        setPref("calendar_mode", mode.code)
        reload()
    }

    suspend fun toggleHideAmounts() = withContext(Dispatchers.IO) {
        val current = _snapshot.value.preferences.hideAmounts
        setPref("hide_amounts", (!current).toString())
        reload()
    }

    suspend fun switchActiveShop(shopId: Long) = withContext(Dispatchers.IO) {
        setPref("active_shop_id", shopId.toString())
        reload()
    }

    suspend fun setActiveStaff(name: String) = withContext(Dispatchers.IO) {
        setPref("active_staff_name", name)
        reload()
    }

    suspend fun saveShop(shop: Shop): Long = withContext(Dispatchers.IO) {
        val db = dbHelper.writableDatabase
        val cv = ContentValues().apply {
            put("name", shop.name.trim())
            put("branch_name", shop.branchName.trim())
            put("phone", shop.phone.trim())
            put("address", shop.address.trim())
            put("tax_type", shop.taxType)
            put("tax_rate_percent", shop.taxRatePercent)
            put("fixed_monthly_expense", shop.fixedMonthlyExpense)
        }
        val id = if (shop.id > 0) {
            db.update("shops", cv, "id = ?", arrayOf(shop.id.toString()))
            shop.id
        } else {
            val inserted = db.insert("shops", null, cv)
            db.execSQL(
                "INSERT INTO shifts (shop_id, opened_by, opened_at, opening_cash, status) VALUES (?, ?, ?, 0.0, 'OPEN')",
                arrayOf(inserted, _snapshot.value.preferences.activeStaffName, System.currentTimeMillis())
            )
            inserted
        }
        reload()
        id
    }

    private fun setPref(key: String, value: String) {
        val db = dbHelper.writableDatabase
        val cv = ContentValues().apply {
            put("key", key)
            put("value", value)
        }
        db.insertWithOnConflict("preferences", null, cv, android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE)
    }

    // --- Categories, Brands, Suppliers ---

    suspend fun addCategory(name: String) = withContext(Dispatchers.IO) {
        val clean = name.trim()
        if (clean.isEmpty()) return@withContext
        val db = dbHelper.writableDatabase
        db.insertWithOnConflict(
            "categories", null, ContentValues().apply { put("name", clean) },
            android.database.sqlite.SQLiteDatabase.CONFLICT_IGNORE
        )
        logActivity(db, "CATEGORY", "Added category: $clean")
        reload()
    }

    suspend fun deleteCategory(id: Long) = withContext(Dispatchers.IO) {
        val db = dbHelper.writableDatabase
        db.delete("categories", "id = ?", arrayOf(id.toString()))
        reload()
    }

    suspend fun addBrand(name: String) = withContext(Dispatchers.IO) {
        val clean = name.trim()
        if (clean.isEmpty()) return@withContext
        val db = dbHelper.writableDatabase
        db.insertWithOnConflict(
            "brands", null, ContentValues().apply { put("name", clean) },
            android.database.sqlite.SQLiteDatabase.CONFLICT_IGNORE
        )
        logActivity(db, "BRAND", "Added brand: $clean")
        reload()
    }

    suspend fun deleteBrand(id: Long) = withContext(Dispatchers.IO) {
        val db = dbHelper.writableDatabase
        db.delete("brands", "id = ?", arrayOf(id.toString()))
        reload()
    }

    suspend fun saveSupplier(supplier: Supplier) = withContext(Dispatchers.IO) {
        val db = dbHelper.writableDatabase
        val cv = ContentValues().apply {
            put("name", supplier.name.trim())
            put("phone", supplier.phone.trim())
            put("note", supplier.note.trim())
        }
        if (supplier.id > 0) {
            db.update("suppliers", cv, "id = ?", arrayOf(supplier.id.toString()))
        } else {
            db.insert("suppliers", null, cv)
            logActivity(db, "SUPPLIER", "Added supplier: ${supplier.name.trim()}")
        }
        reload()
    }

    suspend fun deleteSupplier(id: Long) = withContext(Dispatchers.IO) {
        val db = dbHelper.writableDatabase
        db.delete("suppliers", "id = ?", arrayOf(id.toString()))
        reload()
    }

    // --- Products ---

    suspend fun saveProduct(product: Product): Long = withContext(Dispatchers.IO) {
        val db = dbHelper.writableDatabase
        val now = System.currentTimeMillis()
        val shopId = _snapshot.value.activeShop.id
        val cv = ContentValues().apply {
            put("shop_id", shopId)
            put("name", product.name.trim())
            put("sku", product.sku.trim())
            put("barcode", product.barcode.trim())
            put("cost_price", product.costPrice)
            put("selling_price", product.sellingPrice)
            put("stock_qty", product.stockQty)
            put("low_stock_threshold", product.lowStockThreshold)
            put("unit", product.unit.ifBlank { "pcs" })
            if (product.categoryId != null) put("category_id", product.categoryId) else putNull("category_id")
            if (product.brandId != null) put("brand_id", product.brandId) else putNull("brand_id")
            if (product.supplierId != null) put("supplier_id", product.supplierId) else putNull("supplier_id")
            put("updated_at", now)
        }
        val id = if (product.id > 0) {
            db.update("products", cv, "id = ?", arrayOf(product.id.toString()))
            logActivity(db, "PRODUCT_UPDATE", "Updated product: ${product.name}")
            product.id
        } else {
            cv.put("created_at", now)
            val newId = db.insert("products", null, cv)
            logActivity(db, "PRODUCT_ADD", "Added product: ${product.name} (qty ${product.stockQty})")
            newId
        }
        reload()
        id
    }

    suspend fun deleteProduct(productId: Long) = withContext(Dispatchers.IO) {
        val db = dbHelper.writableDatabase
        db.delete("products", "id = ?", arrayOf(productId.toString()))
        logActivity(db, "PRODUCT_DELETE", "Deleted product #$productId")
        reload()
    }

    // --- Customers & Credit ---

    suspend fun saveCustomer(customer: Customer): Long = withContext(Dispatchers.IO) {
        val db = dbHelper.writableDatabase
        val shopId = _snapshot.value.activeShop.id
        val cv = ContentValues().apply {
            put("shop_id", shopId)
            put("name", customer.name.trim())
            put("phone", customer.phone.trim())
            put("note", customer.note.trim())
            if (customer.id == 0L) {
                put("credit_balance", customer.creditBalance)
                put("created_at", System.currentTimeMillis())
            }
        }
        val id = if (customer.id > 0) {
            db.update("customers", cv, "id = ?", arrayOf(customer.id.toString()))
            customer.id
        } else {
            val newId = db.insert("customers", null, cv)
            logActivity(db, "CUSTOMER_ADD", "Added customer: ${customer.name}")
            newId
        }
        reload()
        id
    }

    suspend fun recordCreditPayment(
        customerId: Long,
        amount: Double,
        method: PaymentMethod,
        note: String
    ) = withContext(Dispatchers.IO) {
        if (amount <= 0.0) return@withContext
        val db = dbHelper.writableDatabase
        val shopId = _snapshot.value.activeShop.id
        val customer = _snapshot.value.customers.firstOrNull { it.id == customerId } ?: return@withContext
        db.beginTransaction()
        try {
            val newBalance = (customer.creditBalance - amount).coerceAtLeast(0.0)
            db.execSQL(
                "UPDATE customers SET credit_balance = ? WHERE id = ?",
                arrayOf(newBalance, customerId)
            )
            db.insert(
                "credit_payments",
                null,
                ContentValues().apply {
                    put("shop_id", shopId)
                    put("customer_id", customerId)
                    put("customer_name", customer.name)
                    put("amount", amount)
                    put("payment_method", method.code)
                    put("note", note.trim())
                    put("created_at", System.currentTimeMillis())
                }
            )
            logActivity(db, "CREDIT_PAYMENT", "Payment ${amount} ETB from ${customer.name}")
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        reload()
    }

    // --- Sales (POS) & Voiding ---

    suspend fun createSale(
        items: List<SaleItem>,
        paymentMethod: PaymentMethod,
        customerId: Long?,
        customerLabel: String,
        discount: Double,
        note: String
    ): Long = withContext(Dispatchers.IO) {
        if (items.isEmpty()) return@withContext -1L
        val db = dbHelper.writableDatabase
        val snap = _snapshot.value
        val shop = snap.activeShop
        val shiftId = snap.openShift?.id
        val subtotal = items.sumOf { it.lineTotal }
        val cleanDiscount = discount.coerceIn(0.0, subtotal)
        val afterDiscount = subtotal - cleanDiscount
        val taxAmount = if (shop.taxType != "NONE") afterDiscount * (shop.taxRatePercent / 100.0) else 0.0
        val totalAmount = afterDiscount + taxAmount
        val totalCost = items.sumOf { it.lineCost }
        val now = System.currentTimeMillis()
        var saleId = -1L

        db.beginTransaction()
        try {
            saleId = db.insert(
                "sales",
                null,
                ContentValues().apply {
                    put("shop_id", shop.id)
                    if (customerId != null) put("customer_id", customerId) else putNull("customer_id")
                    put("customer_label", customerLabel.ifBlank { "Walk-in" })
                    put("payment_method", paymentMethod.code)
                    put("subtotal", subtotal)
                    put("discount", cleanDiscount)
                    put("tax_amount", taxAmount)
                    put("total_amount", totalAmount)
                    put("total_cost", totalCost)
                    put("is_voided", 0)
                    if (shiftId != null) put("shift_id", shiftId) else putNull("shift_id")
                    put("staff_name", snap.preferences.activeStaffName)
                    put("note", note.trim())
                    put("created_at", now)
                }
            )

            for (item in items) {
                db.insert(
                    "sale_items",
                    null,
                    ContentValues().apply {
                        put("sale_id", saleId)
                        put("product_id", item.productId)
                        put("product_name", item.productName)
                        put("quantity", item.quantity)
                        put("unit_price", item.unitPrice)
                        put("unit_cost", item.unitCost)
                    }
                )
                db.execSQL(
                    "UPDATE products SET stock_qty = MAX(0, stock_qty - ?), updated_at = ? WHERE id = ?",
                    arrayOf(item.quantity, now, item.productId)
                )
            }

            if (paymentMethod == PaymentMethod.CREDIT && customerId != null) {
                db.execSQL(
                    "UPDATE customers SET credit_balance = credit_balance + ? WHERE id = ?",
                    arrayOf(totalAmount, customerId)
                )
            }

            logActivity(db, "SALE", "Sale #$saleId (${paymentMethod.code}) ${totalAmount} ETB")
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        reload()
        saleId
    }

    suspend fun voidSale(saleId: Long, reason: String) = withContext(Dispatchers.IO) {
        val sale = _snapshot.value.sales.firstOrNull { it.id == saleId } ?: return@withContext
        if (sale.isVoided) return@withContext
        val db = dbHelper.writableDatabase
        val now = System.currentTimeMillis()
        db.beginTransaction()
        try {
            db.execSQL(
                "UPDATE sales SET is_voided = 1, void_reason = ? WHERE id = ?",
                arrayOf(reason.trim(), saleId)
            )
            for (item in sale.items) {
                db.execSQL(
                    "UPDATE products SET stock_qty = stock_qty + ?, updated_at = ? WHERE id = ?",
                    arrayOf(item.quantity, now, item.productId)
                )
            }
            if (sale.paymentMethod == PaymentMethod.CREDIT && sale.customerId != null) {
                db.execSQL(
                    "UPDATE customers SET credit_balance = MAX(0.0, credit_balance - ?) WHERE id = ?",
                    arrayOf(sale.totalAmount, sale.customerId)
                )
            }
            logActivity(db, "SALE_VOID", "Voided sale #$saleId (${sale.totalAmount} ETB)")
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        reload()
    }

    // --- Expenses (Previously Locked) ---

    suspend fun addExpense(category: ExpenseCategory, title: String, amount: Double, note: String) =
        withContext(Dispatchers.IO) {
            if (amount <= 0.0) return@withContext
            val db = dbHelper.writableDatabase
            val shopId = _snapshot.value.activeShop.id
            db.insert(
                "expenses",
                null,
                ContentValues().apply {
                    put("shop_id", shopId)
                    put("category", category.code)
                    put("title", title.trim())
                    put("amount", amount)
                    put("note", note.trim())
                    put("created_at", System.currentTimeMillis())
                }
            )
            logActivity(db, "EXPENSE", "Expense ${category.code}: $title (${amount} ETB)")
            reload()
        }

    suspend fun deleteExpense(id: Long) = withContext(Dispatchers.IO) {
        val db = dbHelper.writableDatabase
        db.delete("expenses", "id = ?", arrayOf(id.toString()))
        reload()
    }

    // --- Purchases / Stock-In (Previously Locked) ---

    suspend fun recordPurchase(
        supplierId: Long?,
        supplierName: String,
        items: List<PurchaseItem>,
        paidAmount: Double,
        note: String
    ) = withContext(Dispatchers.IO) {
        if (items.isEmpty()) return@withContext
        val db = dbHelper.writableDatabase
        val shopId = _snapshot.value.activeShop.id
        val total = items.sumOf { it.lineTotal }
        val now = System.currentTimeMillis()
        db.beginTransaction()
        try {
            val purchaseId = db.insert(
                "purchases",
                null,
                ContentValues().apply {
                    put("shop_id", shopId)
                    if (supplierId != null) put("supplier_id", supplierId) else putNull("supplier_id")
                    put("supplier_name", supplierName.ifBlank { "General Supplier" })
                    put("total_amount", total)
                    put("paid_amount", paidAmount.coerceAtLeast(0.0))
                    put("note", note.trim())
                    put("created_at", now)
                }
            )
            for (item in items) {
                db.insert(
                    "purchase_items",
                    null,
                    ContentValues().apply {
                        put("purchase_id", purchaseId)
                        put("product_id", item.productId)
                        put("product_name", item.productName)
                        put("quantity", item.quantity)
                        put("unit_cost", item.unitCost)
                    }
                )
                db.execSQL(
                    "UPDATE products SET stock_qty = stock_qty + ?, cost_price = ?, updated_at = ? WHERE id = ?",
                    arrayOf(item.quantity, item.unitCost, now, item.productId)
                )
            }
            logActivity(db, "PURCHASE", "Purchase #$purchaseId from $supplierName ($total ETB)")
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        reload()
    }

    // --- Capital & Finance (Previously Locked) ---

    suspend fun addCapitalEntry(type: CapitalType, source: String, amount: Double, note: String) =
        withContext(Dispatchers.IO) {
            if (amount <= 0.0) return@withContext
            val db = dbHelper.writableDatabase
            val shopId = _snapshot.value.activeShop.id
            db.insert(
                "capital_entries",
                null,
                ContentValues().apply {
                    put("shop_id", shopId)
                    put("type", type.code)
                    put("source", source.trim())
                    put("amount", amount)
                    put("note", note.trim())
                    put("created_at", System.currentTimeMillis())
                }
            )
            logActivity(db, "CAPITAL_${type.code}", "$source: $amount ETB")
            reload()
        }

    // --- Stock Count / Physical Audit (Previously Locked) ---

    suspend fun recordStockCount(items: List<StockCountItem>, note: String, applyToInventory: Boolean) =
        withContext(Dispatchers.IO) {
            if (items.isEmpty()) return@withContext
            val db = dbHelper.writableDatabase
            val shopId = _snapshot.value.activeShop.id
            val totalVarQty = items.sumOf { it.variance }
            val totalVarVal = items.sumOf { it.varianceValue }
            val now = System.currentTimeMillis()
            db.beginTransaction()
            try {
                val countId = db.insert(
                    "stock_counts",
                    null,
                    ContentValues().apply {
                        put("shop_id", shopId)
                        put("note", note.trim())
                        put("applied", if (applyToInventory) 1 else 0)
                        put("total_variance_qty", totalVarQty)
                        put("total_variance_value", totalVarVal)
                        put("created_at", now)
                    }
                )
                for (item in items) {
                    db.insert(
                        "stock_count_items",
                        null,
                        ContentValues().apply {
                            put("stock_count_id", countId)
                            put("product_id", item.productId)
                            put("product_name", item.productName)
                            put("system_qty", item.systemQty)
                            put("counted_qty", item.countedQty)
                            put("unit_cost", item.unitCost)
                        }
                    )
                    if (applyToInventory) {
                        db.execSQL(
                            "UPDATE products SET stock_qty = ?, updated_at = ? WHERE id = ?",
                            arrayOf(item.countedQty.coerceAtLeast(0), now, item.productId)
                        )
                    }
                }
                logActivity(db, "STOCK_COUNT", "Stock count #$countId (variance qty $totalVarQty)")
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
            reload()
        }

    // --- Shifts: Close Shift & Shift History (Previously Locked) ---

    fun computeCurrentShiftTotals(snap: ShopSnapshot): Shift? {
        val open = snap.openShift ?: return null
        val since = open.openedAt
        val cashSales = snap.sales.filter {
            !it.isVoided && it.createdAt >= since && it.paymentMethod == PaymentMethod.CASH
        }.sumOf { it.totalAmount }
        val creditSales = snap.sales.filter {
            !it.isVoided && it.createdAt >= since && it.paymentMethod == PaymentMethod.CREDIT
        }.sumOf { it.totalAmount }
        val creditPayments = snap.creditPayments.filter {
            it.createdAt >= since && it.paymentMethod == PaymentMethod.CASH
        }.sumOf { it.amount }
        val expenses = snap.expenses.filter { it.createdAt >= since }.sumOf { it.amount }
        val expected = open.openingCash + cashSales + creditPayments - expenses
        return open.copy(
            totalCashSales = cashSales,
            totalCreditSales = creditSales,
            totalCreditPayments = creditPayments,
            totalExpenses = expenses,
            expectedCash = expected
        )
    }

    suspend fun closeCurrentShift(countedCash: Double, nextOpeningCash: Double, note: String) =
        withContext(Dispatchers.IO) {
            val snap = _snapshot.value
            val current = computeCurrentShiftTotals(snap) ?: return@withContext
            val db = dbHelper.writableDatabase
            val now = System.currentTimeMillis()
            db.beginTransaction()
            try {
                db.update(
                    "shifts",
                    ContentValues().apply {
                        put("closed_at", now)
                        put("expected_cash", current.expectedCash)
                        put("counted_cash", countedCash)
                        put("total_cash_sales", current.totalCashSales)
                        put("total_credit_sales", current.totalCreditSales)
                        put("total_expenses", current.totalExpenses)
                        put("total_credit_payments", current.totalCreditPayments)
                        put("status", "CLOSED")
                        put("note", note.trim())
                    },
                    "id = ?",
                    arrayOf(current.id.toString())
                )
                db.insert(
                    "shifts",
                    null,
                    ContentValues().apply {
                        put("shop_id", snap.activeShop.id)
                        put("opened_by", snap.preferences.activeStaffName)
                        put("opened_at", now + 1)
                        put("opening_cash", nextOpeningCash)
                        put("status", "OPEN")
                    }
                )
                logActivity(db, "SHIFT_CLOSE", "Closed shift #${current.id}: counted $countedCash, expected ${current.expectedCash}")
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
            reload()
        }

    // --- Staff / Users & Roles ---

    suspend fun saveStaffUser(user: StaffUser) = withContext(Dispatchers.IO) {
        val db = dbHelper.writableDatabase
        val shopId = _snapshot.value.activeShop.id
        val cv = ContentValues().apply {
            put("shop_id", shopId)
            put("name", user.name.trim())
            put("role", user.role.code)
            put("phone", user.phone.trim())
            put("active", if (user.active) 1 else 0)
        }
        if (user.id > 0) {
            db.update("staff_users", cv, "id = ?", arrayOf(user.id.toString()))
        } else {
            db.insert("staff_users", null, cv)
            logActivity(db, "STAFF_ADD", "Added staff: ${user.name} (${user.role.code})")
        }
        reload()
    }

    suspend fun deleteStaffUser(id: Long) = withContext(Dispatchers.IO) {
        val db = dbHelper.writableDatabase
        db.delete("staff_users", "id = ?", arrayOf(id.toString()))
        reload()
    }

    // --- Backup & Restore (JSON) ---

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val snap = _snapshot.value
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val productsArr = JSONArray()
        snap.products.forEach { p ->
            productsArr.put(JSONObject().apply {
                put("name", p.name); put("sku", p.sku); put("barcode", p.barcode)
                put("costPrice", p.costPrice); put("sellingPrice", p.sellingPrice)
                put("stockQty", p.stockQty); put("lowStockThreshold", p.lowStockThreshold)
                put("unit", p.unit)
            })
        }
        root.put("products", productsArr)

        val customersArr = JSONArray()
        snap.customers.forEach { c ->
            customersArr.put(JSONObject().apply {
                put("name", c.name); put("phone", c.phone)
                put("creditBalance", c.creditBalance); put("note", c.note)
            })
        }
        root.put("customers", customersArr)

        val expensesArr = JSONArray()
        snap.expenses.forEach { e ->
            expensesArr.put(JSONObject().apply {
                put("category", e.category.code); put("title", e.title)
                put("amount", e.amount); put("note", e.note); put("createdAt", e.createdAt)
            })
        }
        root.put("expenses", expensesArr)

        val capitalArr = JSONArray()
        snap.capitalEntries.forEach { cap ->
            capitalArr.put(JSONObject().apply {
                put("type", cap.type.code); put("source", cap.source)
                put("amount", cap.amount); put("note", cap.note); put("createdAt", cap.createdAt)
            })
        }
        root.put("capitalEntries", capitalArr)

        val salesArr = JSONArray()
        snap.sales.forEach { s ->
            val itemsArr = JSONArray()
            s.items.forEach { it ->
                itemsArr.put(JSONObject().apply {
                    put("productId", it.productId); put("productName", it.productName)
                    put("quantity", it.quantity); put("unitPrice", it.unitPrice); put("unitCost", it.unitCost)
                })
            }
            salesArr.put(JSONObject().apply {
                put("customerLabel", s.customerLabel); put("paymentMethod", s.paymentMethod.code)
                put("subtotal", s.subtotal); put("discount", s.discount); put("taxAmount", s.taxAmount)
                put("totalAmount", s.totalAmount); put("totalCost", s.totalCost)
                put("isVoided", s.isVoided); put("createdAt", s.createdAt); put("items", itemsArr)
            })
        }
        root.put("sales", salesArr)

        root.toString(2)
    }

    suspend fun importProductsCsv(csvText: String): Int = withContext(Dispatchers.IO) {
        val lines = csvText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return@withContext 0
        val db = dbHelper.writableDatabase
        val shopId = _snapshot.value.activeShop.id
        val now = System.currentTimeMillis()
        var imported = 0
        db.beginTransaction()
        try {
            lines.forEachIndexed { idx, line ->
                val parts = line.split(",").map { it.trim().trim('"') }
                if (idx == 0 && parts.firstOrNull()?.lowercase()?.contains("name") == true) return@forEachIndexed
                val name = parts.getOrNull(0).orEmpty()
                if (name.isBlank()) return@forEachIndexed
                val cost = parts.getOrNull(1)?.toDoubleOrNull() ?: 0.0
                val price = parts.getOrNull(2)?.toDoubleOrNull() ?: 0.0
                val qty = parts.getOrNull(3)?.toIntOrNull() ?: 0
                val unit = parts.getOrNull(4)?.ifBlank { "pcs" } ?: "pcs"
                val barcode = parts.getOrNull(5).orEmpty()
                db.insert(
                    "products",
                    null,
                    ContentValues().apply {
                        put("shop_id", shopId)
                        put("name", name)
                        put("barcode", barcode)
                        put("cost_price", cost)
                        put("selling_price", price)
                        put("stock_qty", qty)
                        put("unit", unit)
                        put("created_at", now)
                        put("updated_at", now)
                    }
                )
                imported++
            }
            logActivity(db, "CSV_IMPORT", "Imported $imported products via CSV")
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        reload()
        imported
    }

    private fun logActivity(db: android.database.sqlite.SQLiteDatabase, actionType: String, description: String) {
        val snap = _snapshot.value
        db.insert(
            "activity_logs",
            null,
            ContentValues().apply {
                put("shop_id", snap.activeShop.id)
                put("actor_name", snap.preferences.activeStaffName)
                put("action_type", actionType)
                put("description", description)
                put("created_at", System.currentTimeMillis())
            }
        )
    }

    // --- Readers ---

    private fun readPreferences(db: android.database.sqlite.SQLiteDatabase): AppPreferences {
        val map = mutableMapOf<String, String>()
        db.rawQuery("SELECT key, value FROM preferences", null).use { c ->
            while (c.moveToNext()) map[c.getString(0)] = c.getString(1)
        }
        return AppPreferences(
            language = if (map["language"] == "en") AppLanguage.ENGLISH else AppLanguage.AMHARIC,
            calendarMode = if (map["calendar_mode"] == "GC") CalendarMode.GREGORIAN else CalendarMode.ETHIOPIAN,
            hideAmounts = map["hide_amounts"] == "true",
            activeShopId = map["active_shop_id"]?.toLongOrNull() ?: 1L,
            activeStaffName = map["active_staff_name"] ?: "Owner"
        )
    }

    private fun readShops(db: android.database.sqlite.SQLiteDatabase): List<Shop> = buildList {
        db.rawQuery("SELECT id, name, branch_name, phone, address, tax_type, tax_rate_percent, fixed_monthly_expense FROM shops ORDER BY id ASC", null).use { c ->
            while (c.moveToNext()) {
                add(
                    Shop(
                        id = c.getLong(0),
                        name = c.getString(1),
                        branchName = c.getString(2),
                        phone = c.getString(3),
                        address = c.getString(4),
                        taxType = c.getString(5),
                        taxRatePercent = c.getDouble(6),
                        fixedMonthlyExpense = c.getDouble(7)
                    )
                )
            }
        }
    }

    private fun readCategories(db: android.database.sqlite.SQLiteDatabase): List<Category> = buildList {
        db.rawQuery("SELECT id, name FROM categories ORDER BY name ASC", null).use { c ->
            while (c.moveToNext()) add(Category(c.getLong(0), c.getString(1)))
        }
    }

    private fun readBrands(db: android.database.sqlite.SQLiteDatabase): List<Brand> = buildList {
        db.rawQuery("SELECT id, name FROM brands ORDER BY name ASC", null).use { c ->
            while (c.moveToNext()) add(Brand(c.getLong(0), c.getString(1)))
        }
    }

    private fun readSuppliers(db: android.database.sqlite.SQLiteDatabase): List<Supplier> = buildList {
        db.rawQuery("SELECT id, name, phone, note FROM suppliers ORDER BY name ASC", null).use { c ->
            while (c.moveToNext()) add(Supplier(c.getLong(0), c.getString(1), c.getString(2), c.getString(3)))
        }
    }

    private fun readProducts(db: android.database.sqlite.SQLiteDatabase, shopId: Long): List<Product> = buildList {
        db.rawQuery(
            """SELECT id, shop_id, name, sku, barcode, cost_price, selling_price, stock_qty,
               low_stock_threshold, unit, category_id, brand_id, supplier_id, created_at, updated_at
               FROM products WHERE shop_id = ? ORDER BY name ASC""",
            arrayOf(shopId.toString())
        ).use { c ->
            while (c.moveToNext()) {
                add(
                    Product(
                        id = c.getLong(0),
                        shopId = c.getLong(1),
                        name = c.getString(2),
                        sku = c.getString(3),
                        barcode = c.getString(4),
                        costPrice = c.getDouble(5),
                        sellingPrice = c.getDouble(6),
                        stockQty = c.getInt(7),
                        lowStockThreshold = c.getInt(8),
                        unit = c.getString(9),
                        categoryId = c.nullableLong(10),
                        brandId = c.nullableLong(11),
                        supplierId = c.nullableLong(12),
                        createdAt = c.getLong(13),
                        updatedAt = c.getLong(14)
                    )
                )
            }
        }
    }

    private fun readCustomers(db: android.database.sqlite.SQLiteDatabase, shopId: Long): List<Customer> = buildList {
        db.rawQuery(
            "SELECT id, shop_id, name, phone, credit_balance, note, created_at FROM customers WHERE shop_id = ? ORDER BY credit_balance DESC, name ASC",
            arrayOf(shopId.toString())
        ).use { c ->
            while (c.moveToNext()) {
                add(
                    Customer(
                        id = c.getLong(0),
                        shopId = c.getLong(1),
                        name = c.getString(2),
                        phone = c.getString(3),
                        creditBalance = c.getDouble(4),
                        note = c.getString(5),
                        createdAt = c.getLong(6)
                    )
                )
            }
        }
    }

    private fun readSales(db: android.database.sqlite.SQLiteDatabase, shopId: Long): List<Sale> {
        val itemsBySale = mutableMapOf<Long, MutableList<SaleItem>>()
        db.rawQuery(
            "SELECT id, sale_id, product_id, product_name, quantity, unit_price, unit_cost FROM sale_items",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val saleId = c.getLong(1)
                itemsBySale.getOrPut(saleId) { mutableListOf() }.add(
                    SaleItem(
                        id = c.getLong(0),
                        saleId = saleId,
                        productId = c.getLong(2),
                        productName = c.getString(3),
                        quantity = c.getInt(4),
                        unitPrice = c.getDouble(5),
                        unitCost = c.getDouble(6)
                    )
                )
            }
        }
        return buildList {
            db.rawQuery(
                """SELECT id, shop_id, customer_id, customer_label, payment_method, subtotal, discount,
                   tax_amount, total_amount, total_cost, is_voided, void_reason, shift_id, staff_name, note, created_at
                   FROM sales WHERE shop_id = ? ORDER BY created_at DESC""",
                arrayOf(shopId.toString())
            ).use { c ->
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    add(
                        Sale(
                            id = id,
                            shopId = c.getLong(1),
                            customerId = c.nullableLong(2),
                            customerLabel = c.getString(3),
                            paymentMethod = runCatching { PaymentMethod.valueOf(c.getString(4)) }.getOrDefault(PaymentMethod.CASH),
                            subtotal = c.getDouble(5),
                            discount = c.getDouble(6),
                            taxAmount = c.getDouble(7),
                            totalAmount = c.getDouble(8),
                            totalCost = c.getDouble(9),
                            isVoided = c.getInt(10) == 1,
                            voidReason = c.getString(11),
                            shiftId = c.nullableLong(12),
                            staffName = c.getString(13),
                            note = c.getString(14),
                            createdAt = c.getLong(15),
                            items = itemsBySale[id].orEmpty()
                        )
                    )
                }
            }
        }
    }

    private fun readCreditPayments(db: android.database.sqlite.SQLiteDatabase, shopId: Long): List<CreditPayment> = buildList {
        db.rawQuery(
            "SELECT id, shop_id, customer_id, customer_name, amount, payment_method, note, created_at FROM credit_payments WHERE shop_id = ? ORDER BY created_at DESC",
            arrayOf(shopId.toString())
        ).use { c ->
            while (c.moveToNext()) {
                add(
                    CreditPayment(
                        id = c.getLong(0),
                        shopId = c.getLong(1),
                        customerId = c.getLong(2),
                        customerName = c.getString(3),
                        amount = c.getDouble(4),
                        paymentMethod = runCatching { PaymentMethod.valueOf(c.getString(5)) }.getOrDefault(PaymentMethod.CASH),
                        note = c.getString(6),
                        createdAt = c.getLong(7)
                    )
                )
            }
        }
    }

    private fun readExpenses(db: android.database.sqlite.SQLiteDatabase, shopId: Long): List<Expense> = buildList {
        db.rawQuery(
            "SELECT id, shop_id, category, title, amount, note, created_at FROM expenses WHERE shop_id = ? ORDER BY created_at DESC",
            arrayOf(shopId.toString())
        ).use { c ->
            while (c.moveToNext()) {
                add(
                    Expense(
                        id = c.getLong(0),
                        shopId = c.getLong(1),
                        category = runCatching { ExpenseCategory.valueOf(c.getString(2)) }.getOrDefault(ExpenseCategory.OTHER),
                        title = c.getString(3),
                        amount = c.getDouble(4),
                        note = c.getString(5),
                        createdAt = c.getLong(6)
                    )
                )
            }
        }
    }

    private fun readPurchases(db: android.database.sqlite.SQLiteDatabase, shopId: Long): List<Purchase> {
        val itemsByPurchase = mutableMapOf<Long, MutableList<PurchaseItem>>()
        db.rawQuery("SELECT id, purchase_id, product_id, product_name, quantity, unit_cost FROM purchase_items", null).use { c ->
            while (c.moveToNext()) {
                val pId = c.getLong(1)
                itemsByPurchase.getOrPut(pId) { mutableListOf() }.add(
                    PurchaseItem(c.getLong(0), pId, c.getLong(2), c.getString(3), c.getInt(4), c.getDouble(5))
                )
            }
        }
        return buildList {
            db.rawQuery(
                "SELECT id, shop_id, supplier_id, supplier_name, total_amount, paid_amount, note, created_at FROM purchases WHERE shop_id = ? ORDER BY created_at DESC",
                arrayOf(shopId.toString())
            ).use { c ->
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    add(
                        Purchase(
                            id = id,
                            shopId = c.getLong(1),
                            supplierId = c.nullableLong(2),
                            supplierName = c.getString(3),
                            totalAmount = c.getDouble(4),
                            paidAmount = c.getDouble(5),
                            note = c.getString(6),
                            createdAt = c.getLong(7),
                            items = itemsByPurchase[id].orEmpty()
                        )
                    )
                }
            }
        }
    }

    private fun readCapitalEntries(db: android.database.sqlite.SQLiteDatabase, shopId: Long): List<CapitalEntry> = buildList {
        db.rawQuery(
            "SELECT id, shop_id, type, source, amount, note, created_at FROM capital_entries WHERE shop_id = ? ORDER BY created_at DESC",
            arrayOf(shopId.toString())
        ).use { c ->
            while (c.moveToNext()) {
                add(
                    CapitalEntry(
                        id = c.getLong(0),
                        shopId = c.getLong(1),
                        type = if (c.getString(2) == "WITHDRAWAL") CapitalType.WITHDRAWAL else CapitalType.DEPOSIT,
                        source = c.getString(3),
                        amount = c.getDouble(4),
                        note = c.getString(5),
                        createdAt = c.getLong(6)
                    )
                )
            }
        }
    }

    private fun readStockCounts(db: android.database.sqlite.SQLiteDatabase, shopId: Long): List<StockCount> {
        val itemsByCount = mutableMapOf<Long, MutableList<StockCountItem>>()
        db.rawQuery("SELECT id, stock_count_id, product_id, product_name, system_qty, counted_qty, unit_cost FROM stock_count_items", null).use { c ->
            while (c.moveToNext()) {
                val cId = c.getLong(1)
                itemsByCount.getOrPut(cId) { mutableListOf() }.add(
                    StockCountItem(c.getLong(0), cId, c.getLong(2), c.getString(3), c.getInt(4), c.getInt(5), c.getDouble(6))
                )
            }
        }
        return buildList {
            db.rawQuery(
                "SELECT id, shop_id, note, applied, total_variance_qty, total_variance_value, created_at FROM stock_counts WHERE shop_id = ? ORDER BY created_at DESC",
                arrayOf(shopId.toString())
            ).use { c ->
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    add(
                        StockCount(
                            id = id,
                            shopId = c.getLong(1),
                            note = c.getString(2),
                            applied = c.getInt(3) == 1,
                            totalVarianceQty = c.getInt(4),
                            totalVarianceValue = c.getDouble(5),
                            createdAt = c.getLong(6),
                            items = itemsByCount[id].orEmpty()
                        )
                    )
                }
            }
        }
    }

    private fun readShifts(db: android.database.sqlite.SQLiteDatabase, shopId: Long): List<Shift> = buildList {
        db.rawQuery(
            """SELECT id, shop_id, opened_by, opened_at, closed_at, opening_cash, expected_cash,
               counted_cash, total_cash_sales, total_credit_sales, total_expenses, total_credit_payments, status, note
               FROM shifts WHERE shop_id = ? ORDER BY opened_at DESC""",
            arrayOf(shopId.toString())
        ).use { c ->
            while (c.moveToNext()) {
                add(
                    Shift(
                        id = c.getLong(0),
                        shopId = c.getLong(1),
                        openedBy = c.getString(2),
                        openedAt = c.getLong(3),
                        closedAt = c.nullableLong(4),
                        openingCash = c.getDouble(5),
                        expectedCash = c.getDouble(6),
                        countedCash = c.getDouble(7),
                        totalCashSales = c.getDouble(8),
                        totalCreditSales = c.getDouble(9),
                        totalExpenses = c.getDouble(10),
                        totalCreditPayments = c.getDouble(11),
                        status = c.getString(12),
                        note = c.getString(13)
                    )
                )
            }
        }
    }

    private fun readStaffUsers(db: android.database.sqlite.SQLiteDatabase, shopId: Long): List<StaffUser> = buildList {
        db.rawQuery(
            "SELECT id, shop_id, name, role, phone, active FROM staff_users WHERE shop_id = ? ORDER BY id ASC",
            arrayOf(shopId.toString())
        ).use { c ->
            while (c.moveToNext()) {
                add(
                    StaffUser(
                        id = c.getLong(0),
                        shopId = c.getLong(1),
                        name = c.getString(2),
                        role = runCatching { StaffRole.valueOf(c.getString(3)) }.getOrDefault(StaffRole.CASHIER),
                        phone = c.getString(4),
                        active = c.getInt(5) == 1
                    )
                )
            }
        }
    }

    private fun readActivityLogs(db: android.database.sqlite.SQLiteDatabase, shopId: Long): List<ActivityLog> = buildList {
        db.rawQuery(
            "SELECT id, shop_id, actor_name, action_type, description, created_at FROM activity_logs WHERE shop_id = ? ORDER BY created_at DESC LIMIT 200",
            arrayOf(shopId.toString())
        ).use { c ->
            while (c.moveToNext()) {
                add(
                    ActivityLog(
                        id = c.getLong(0),
                        shopId = c.getLong(1),
                        actorName = c.getString(2),
                        actionType = c.getString(3),
                        description = c.getString(4),
                        createdAt = c.getLong(5)
                    )
                )
            }
        }
    }

    private fun Cursor.nullableLong(index: Int): Long? = if (isNull(index)) null else getLong(index)
}
