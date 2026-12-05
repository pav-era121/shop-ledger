package com.shopledger.app.util

import com.shopledger.app.model.AppLanguage
import com.shopledger.app.model.ExpenseCategory
import com.shopledger.app.model.ExpensePaymentMethod

data class AppStrings(
    val appTitle: String,
    val navHome: String,
    val navReports: String,
    val navHistory: String,
    val navSettings: String,
    val offlineReady: String,

    val thisMonthExpenses: String,
    val today: String,
    val thisWeek: String,
    val thisMonth: String,
    val lastMonth: String,
    val thisYear: String,
    val custom: String,

    val monthlyBudget: String,
    val setBudget: String,
    val fixedExpenses: String,
    val variableExpenses: String,
    val recentExpenses: String,
    val viewAll: String,
    val noExpensesYet: String,

    val addExpense: String,
    val editExpense: String,
    val amount: String,
    val description: String,
    val noteOptional: String,
    val fixedMonthlyToggle: String,
    val pickDate: String,
    val save: String,
    val cancel: String,
    val delete: String,

    val categoryBreakdown: String,
    val paymentBreakdown: String,
    val totalExpenses: String,
    val exportPdf: String,
    val exportCsv: String,

    val searchExpenses: String,
    val all: String,

    val language: String,
    val calendar: String,
    val customCategories: String,
    val addCategoryHint: String,
    val backupJson: String,
    val backupJsonSub: String
) {
    fun categoryLabel(code: String): String {
        val isAm = navHome == "መነሻ"
        return when (code) {
            ExpenseCategory.RENT.code -> if (isAm) "ኪራይ" else "Rent"
            ExpenseCategory.SALARY.code -> if (isAm) "ደመወዝ" else "Salaries"
            ExpenseCategory.TRANSPORT.code -> if (isAm) "ትራንስፖርት" else "Transport"
            ExpenseCategory.UTILITIES.code -> if (isAm) "መብራት / ውሃ" else "Utilities"
            ExpenseCategory.SUPPLIES.code -> if (isAm) "ዕቃ / ግብዓት" else "Supplies"
            ExpenseCategory.FOOD.code -> if (isAm) "ምግብ / ሻይ" else "Food & Tea"
            ExpenseCategory.MAINTENANCE.code -> if (isAm) "ጥገና" else "Maintenance"
            ExpenseCategory.OTHER.code -> if (isAm) "ሌላ" else "Other"
            else -> code
        }
    }

    fun paymentLabel(method: ExpensePaymentMethod): String {
        val isAm = navHome == "መነሻ"
        return when (method) {
            ExpensePaymentMethod.CASH -> if (isAm) "ጥሬ ገንዘብ" else "Cash"
            ExpensePaymentMethod.TELEBIRR -> if (isAm) "ቴሌብር" else "Telebirr"
            ExpensePaymentMethod.BANK -> if (isAm) "ባንክ" else "Bank"
        }
    }
}

fun stringsFor(lang: AppLanguage): AppStrings = when (lang) {
    AppLanguage.AMHARIC -> AppStrings(
        appTitle = "ወጪ መዝገብ",
        navHome = "መነሻ",
        navReports = "ሪፖርቶች",
        navHistory = "ታሪክ",
        navSettings = "ቅንብሮች",
        offlineReady = "ከመስመር ውጭ ዝግጁ",

        thisMonthExpenses = "የዚህ ወር ወጪ",
        today = "ዛሬ",
        thisWeek = "በዚህ ሳምንት",
        thisMonth = "በዚህ ወር",
        lastMonth = "ባለፈው ወር",
        thisYear = "በዚህ ዓመት",
        custom = "ብጁ",

        monthlyBudget = "ወርሃዊ በጀት",
        setBudget = "በጀት አዘጋጅ",
        fixedExpenses = "ቋሚ ወጪ",
        variableExpenses = "ተለዋዋጭ ወጪ",
        recentExpenses = "የቅርብ ወጪዎች",
        viewAll = "ሁሉንም እይ →",
        noExpensesYet = "ገና ምንም ወጪ አልተመዘገበም። ከታች + በመንካት ይመዝግቡ!",

        addExpense = "አዲስ ወጪ ጨምር",
        editExpense = "ወጪ አስተካክል",
        amount = "መጠን (ብር)",
        description = "መግለጫ (ምሳሌ፡ ሱቅ ኪራይ)",
        noteOptional = "ማስታወሻ (አማራጭ)",
        fixedMonthlyToggle = "ቋሚ ወርሃዊ ወጪ",
        pickDate = "ቀን ይምረጡ",
        save = "አስቀምጥ",
        cancel = "ሰርዝ",
        delete = "አጥፋ",

        categoryBreakdown = "በምድብ ክፍፍል",
        paymentBreakdown = "በክፍያ መንገድ",
        totalExpenses = "ጠቅላላ ወጪ",
        exportPdf = "ፒዲኤፍ",
        exportCsv = "ኤክሴል (CSV)",

        searchExpenses = "ወጪ ይፈልጉ...",
        all = "ሁሉም",

        language = "ቋንቋ / Language",
        calendar = "ቀን መቁጠሪያ / Calendar",
        customCategories = "ተጨማሪ ምድቦች",
        addCategoryHint = "አዲስ ምድብ ስም",
        backupJson = "JSON ምትኬ ላክ",
        backupJsonSub = "ሁሉንም ወጪዎችዎን በJSON ፋይል ያስቀምጡ"
    )

    AppLanguage.ENGLISH -> AppStrings(
        appTitle = "ExpenseLedger",
        navHome = "Home",
        navReports = "Reports",
        navHistory = "History",
        navSettings = "Settings",
        offlineReady = "Offline Ready",

        thisMonthExpenses = "This Month Expenses",
        today = "Today",
        thisWeek = "This Week",
        thisMonth = "This Month",
        lastMonth = "Last Month",
        thisYear = "This Year",
        custom = "Custom",

        monthlyBudget = "Monthly Budget",
        setBudget = "Set Budget",
        fixedExpenses = "Fixed",
        variableExpenses = "Variable",
        recentExpenses = "Recent Expenses",
        viewAll = "View all →",
        noExpensesYet = "No expenses yet. Tap + below to log your first expense!",

        addExpense = "Add Expense",
        editExpense = "Edit Expense",
        amount = "Amount (ETB)",
        description = "Description (e.g. Shop Rent)",
        noteOptional = "Note (Optional)",
        fixedMonthlyToggle = "Fixed Monthly Expense",
        pickDate = "Pick Date",
        save = "Save",
        cancel = "Cancel",
        delete = "Delete",

        categoryBreakdown = "Category Breakdown",
        paymentBreakdown = "Payment Method Breakdown",
        totalExpenses = "Total Expenses",
        exportPdf = "PDF",
        exportCsv = "Excel (CSV)",

        searchExpenses = "Search expenses...",
        all = "All",

        language = "Language",
        calendar = "Calendar",
        customCategories = "Custom Categories",
        addCategoryHint = "New category name",
        backupJson = "Export JSON Backup",
        backupJsonSub = "Save all your expenses into a JSON file"
    )
}
