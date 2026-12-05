package com.shopledger.app.util

import com.shopledger.app.model.AppLanguage
import com.shopledger.app.model.ReportPeriod
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToLong

object Formatters {
    private val numFormat = NumberFormat.getNumberInstance(Locale.US).apply {
        maximumFractionDigits = 2
        minimumFractionDigits = 0
    }

    fun money(amount: Double, lang: AppLanguage, hide: Boolean = false, prefixCurrency: Boolean = false): String {
        if (hide) return "••••"
        val clean = if (amount % 1.0 == 0.0) amount.roundToLong().toString() else numFormat.format(amount)
        val formatted = numFormat.format(if (amount % 1.0 == 0.0) amount.roundToLong() else amount)
        val unit = if (lang == AppLanguage.AMHARIC) "ብር" else "ETB"
        val display = if (clean.isNotEmpty()) formatted else "0"
        return if (prefixCurrency) "$unit $display" else "$display $unit"
    }

    fun numberOnly(amount: Double, hide: Boolean = false): String {
        if (hide) return "••••"
        return if (amount % 1.0 == 0.0) {
            numFormat.format(amount.roundToLong())
        } else {
            numFormat.format(amount)
        }
    }

    fun periodRange(
        period: ReportPeriod,
        customStart: Long?,
        customEnd: Long?
    ): Pair<Long, Long> {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val todayStart = cal.timeInMillis

        return when (period) {
            ReportPeriod.TODAY -> todayStart to now
            ReportPeriod.THIS_WEEK -> {
                cal.firstDayOfWeek = Calendar.MONDAY
                cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                if (cal.timeInMillis > now) cal.add(Calendar.WEEK_OF_YEAR, -1)
                cal.timeInMillis to now
            }
            ReportPeriod.THIS_MONTH -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.timeInMillis to now
            }
            ReportPeriod.LAST_MONTH -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                val end = cal.timeInMillis - 1
                cal.add(Calendar.MONTH, -1)
                cal.timeInMillis to end
            }
            ReportPeriod.THIS_YEAR -> {
                cal.set(Calendar.DAY_OF_YEAR, 1)
                cal.timeInMillis to now
            }
            ReportPeriod.CUSTOM -> {
                val s = customStart ?: (todayStart - 7L * 86400_000L)
                val e = customEnd ?: now
                minOf(s, e) to maxOf(s, e)
            }
        }
    }
}
