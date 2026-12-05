package com.shopledger.app.util

import com.shopledger.app.model.AppLanguage
import com.shopledger.app.model.CalendarMode
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class EthiopianDate(val year: Int, val month: Int, val day: Int)

object EthiopianCalendarUtil {
    private val amharicMonths = listOf(
        "መስከረም", "ጥቅምት", "ኅዳር", "ታኅሣሥ", "ጥር", "የካቲት",
        "መጋቢት", "ሚያዝያ", "ግንቦት", "ሰኔ", "ሐምሌ", "ነሐሴ", "ጳጉሜ"
    )
    private val englishMonths = listOf(
        "Meskerem", "Tikimt", "Hidar", "Tahsas", "Tir", "Yekatit",
        "Megabit", "Miazia", "Ginbot", "Sene", "Hamle", "Nehase", "Pagume"
    )

    private const val JD_EPOCH_OFFSET_AMETE_MIHRET = 1723856

    fun toEthiopian(millis: Long): EthiopianDate {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return gregorianToEthiopian(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun gregorianToEthiopian(gYear: Int, gMonth: Int, gDay: Int): EthiopianDate {
        val jdn = gregorianToJdn(gYear, gMonth, gDay)
        val r = (jdn - JD_EPOCH_OFFSET_AMETE_MIHRET) % 1461
        val n = (r % 365) + 365 * (r / 1460)
        val year = 4 * ((jdn - JD_EPOCH_OFFSET_AMETE_MIHRET) / 1461) + (r / 365) - (r / 1460)
        val month = (n / 30) + 1
        val day = (n % 30) + 1
        return EthiopianDate(year, month, day)
    }

    private fun gregorianToJdn(year: Int, month: Int, day: Int): Int {
        val a = (14 - month) / 12
        val y = year + 4800 - a
        val m = month + 12 * a - 3
        return day + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045
    }

    fun formatDate(millis: Long, mode: CalendarMode, lang: AppLanguage): String {
        if (mode == CalendarMode.GREGORIAN) {
            val fmt = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
            return fmt.format(Date(millis))
        }
        val et = toEthiopian(millis)
        val mName = if (lang == AppLanguage.AMHARIC) {
            amharicMonths.getOrElse(et.month - 1) { "" }
        } else {
            englishMonths.getOrElse(et.month - 1) { "" }
        }
        return "$mName ${et.day}, ${et.year}"
    }

    fun formatMonthName(millis: Long, mode: CalendarMode, lang: AppLanguage): String {
        if (mode == CalendarMode.GREGORIAN) {
            return SimpleDateFormat("MMMM", Locale.getDefault()).format(Date(millis))
        }
        val et = toEthiopian(millis)
        return if (lang == AppLanguage.AMHARIC) {
            amharicMonths.getOrElse(et.month - 1) { "" }
        } else {
            englishMonths.getOrElse(et.month - 1) { "" }
        }
    }

    fun formatTime(millis: Long): String {
        return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(millis))
    }

    fun formatDateTime(millis: Long, mode: CalendarMode, lang: AppLanguage): String {
        return "${formatDate(millis, mode, lang)} · ${formatTime(millis)}"
    }
}
