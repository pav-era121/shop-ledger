package com.shopledger.app.model

enum class AppLanguage(val code: String, val label: String) {
    AMHARIC("am", "አማርኛ"),
    ENGLISH("en", "English")
}

enum class CalendarMode(val code: String) {
    ETHIOPIAN("ET"),
    GREGORIAN("GC")
}

enum class PaymentMethod(val code: String) {
    CASH("CASH"),
    CREDIT("CREDIT"),
    BANK("BANK")
}

enum class ExpenseCategory(val code: String) {
    RENT("RENT"),
    SALARY("SALARY"),
    TRANSPORT("TRANSPORT"),
    UTILITIES("UTILITIES"),
    OTHER("OTHER")
}

enum class CapitalType(val code: String) {
    DEPOSIT("DEPOSIT"),
    WITHDRAWAL("WITHDRAWAL")
}

enum class StaffRole(val code: String) {
    OWNER("OWNER"),
    MANAGER("MANAGER"),
    CASHIER("CASHIER")
}

data class Shop(
    val id: Long = 1L,
    val name: String = "Main",
    val branchName: String = "Beya",
    val phone: String = "",
    val address: String = "",
    val taxType: String = "NONE", // NONE, TURNOVER, VAT
    val taxRatePercent: Double = 2.0,
    val fixedMonthlyExpense: Double = 0.0
)

data class Category(
    val id: Long = 0L,
    val name: String
)

data class Brand(
    val id: Long = 0L,
    val name: String
)

data class Supplier(
    val id: Long = 0L,
    val name: String,
    val phone: String = "",
    val note: String = ""
)

data class Product(
    val id: Long = 0L,
    val shopId: Long = 1L,
    val name: String,
    val sku: String = "",
    val barcode: String = "",
    val costPrice: Double = 0.0,
    val sellingPrice: Double = 0.0,
    val stockQty: Int = 0,
    val lowStockThreshold: Int = 5,
    val unit: String = "pcs",
    val categoryId: Long? = null,
    val brandId: Long? = null,
    val supplierId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val isLowStock: Boolean get() = stockQty <= lowStockThreshold
    val stockCostValue: Double get() = costPrice * stockQty.coerceAtLeast(0)
}

data class Customer(
    val id: Long = 0L,
    val shopId: Long = 1L,
    val name: String,
    val phone: String = "",
    val creditBalance: Double = 0.0,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class SaleItem(
    val id: Long = 0L,
    val saleId: Long = 0L,
    val productId: Long,
    val productName: String,
    val quantity: Int,
    val unitPrice: Double,
    val unitCost: Double
) {
    val lineTotal: Double get() = quantity * unitPrice
    val lineCost: Double get() = quantity * unitCost
}

data class Sale(
    val id: Long = 0L,
    val shopId: Long = 1L,
    val customerId: Long? = null,
    val customerLabel: String = "",
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val subtotal: Double = 0.0,
    val discount: Double = 0.0,
    val taxAmount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val totalCost: Double = 0.0,
    val isVoided: Boolean = false,
    val voidReason: String = "",
    val shiftId: Long? = null,
    val staffName: String = "Owner",
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val items: List<SaleItem> = emptyList()
) {
    val itemCount: Int get() = items.sumOf { it.quantity }
    val grossProfit: Double get() = if (isVoided) 0.0 else (totalAmount - totalCost)
}

data class CreditPayment(
    val id: Long = 0L,
    val shopId: Long = 1L,
    val customerId: Long,
    val customerName: String,
    val amount: Double,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class Expense(
    val id: Long = 0L,
    val shopId: Long = 1L,
    val category: ExpenseCategory,
    val title: String,
    val amount: Double,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class PurchaseItem(
    val id: Long = 0L,
    val purchaseId: Long = 0L,
    val productId: Long,
    val productName: String,
    val quantity: Int,
    val unitCost: Double
) {
    val lineTotal: Double get() = quantity * unitCost
}

data class Purchase(
    val id: Long = 0L,
    val shopId: Long = 1L,
    val supplierId: Long? = null,
    val supplierName: String = "",
    val totalAmount: Double,
    val paidAmount: Double,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val items: List<PurchaseItem> = emptyList()
)

data class CapitalEntry(
    val id: Long = 0L,
    val shopId: Long = 1L,
    val type: CapitalType,
    val source: String,
    val amount: Double,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class StockCountItem(
    val id: Long = 0L,
    val stockCountId: Long = 0L,
    val productId: Long,
    val productName: String,
    val systemQty: Int,
    val countedQty: Int,
    val unitCost: Double
) {
    val variance: Int get() = countedQty - systemQty
    val varianceValue: Double get() = variance * unitCost
}

data class StockCount(
    val id: Long = 0L,
    val shopId: Long = 1L,
    val note: String = "",
    val applied: Boolean = true,
    val totalVarianceQty: Int = 0,
    val totalVarianceValue: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis(),
    val items: List<StockCountItem> = emptyList()
)

data class Shift(
    val id: Long = 0L,
    val shopId: Long = 1L,
    val openedBy: String,
    val openedAt: Long,
    val closedAt: Long? = null,
    val openingCash: Double = 0.0,
    val expectedCash: Double = 0.0,
    val countedCash: Double = 0.0,
    val totalCashSales: Double = 0.0,
    val totalCreditSales: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val totalCreditPayments: Double = 0.0,
    val status: String = "OPEN", // OPEN, CLOSED
    val note: String = ""
) {
    val variance: Double get() = countedCash - expectedCash
}

data class StaffUser(
    val id: Long = 0L,
    val shopId: Long = 1L,
    val name: String,
    val role: StaffRole = StaffRole.OWNER,
    val phone: String = "",
    val active: Boolean = true
)

data class ActivityLog(
    val id: Long = 0L,
    val shopId: Long = 1L,
    val actorName: String,
    val actionType: String,
    val description: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class AppPreferences(
    val language: AppLanguage = AppLanguage.AMHARIC,
    val calendarMode: CalendarMode = CalendarMode.ETHIOPIAN,
    val hideAmounts: Boolean = false,
    val activeShopId: Long = 1L,
    val activeStaffName: String = "Owner"
)

data class ProductPerformanceRow(
    val productId: Long,
    val productName: String,
    val unitsSold: Int,
    val revenue: Double,
    val profit: Double,
    val currentStock: Int
)

enum class ReportPeriod {
    TODAY,
    THIS_WEEK,
    THIS_MONTH,
    LAST_MONTH,
    THIS_YEAR,
    CUSTOM
}
