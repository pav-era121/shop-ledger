package com.shopledger.app.model

enum class AppLanguage(val code: String, val label: String) {
    AMHARIC("am", "አማርኛ"),
    ENGLISH("en", "English")
}

enum class CalendarMode(val code: String) {
    ETHIOPIAN("ET"),
    GREGORIAN("GC")
}

enum class ExpensePaymentMethod(val code: String) {
    CASH("CASH"),
    TELEBIRR("TELEBIRR"),
    BANK("BANK")
}

enum class ExpenseCategory(val code: String) {
    RENT("RENT"),
    SALARY("SALARY"),
    TRANSPORT("TRANSPORT"),
    UTILITIES("UTILITIES"),
    SUPPLIES("SUPPLIES"),
    FOOD("FOOD"),
    MAINTENANCE("MAINT"),
    OTHER("OTHER")
}

enum class ReportPeriod {
    TODAY,
    THIS_WEEK,
    THIS_MONTH,
    LAST_MONTH,
    THIS_YEAR,
    CUSTOM
}

data class CustomCategory(
    val id: Long = 0L,
    val name: String
)

data class Expense(
    val id: Long = 0L,
    val categoryCode: String = ExpenseCategory.OTHER.code,
    val title: String = "",
    val amount: Double = 0.0,
    val paymentMethod: ExpensePaymentMethod = ExpensePaymentMethod.CASH,
    val isFixedMonthly: Boolean = false,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class AppPreferences(
    val language: AppLanguage = AppLanguage.AMHARIC,
    val calendarMode: CalendarMode = CalendarMode.ETHIOPIAN,
    val hideAmounts: Boolean = false,
    val monthlyBudget: Double = 0.0
)
