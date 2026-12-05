package com.shopledger.app

import com.shopledger.app.model.AppLanguage
import com.shopledger.app.util.EthiopianCalendarUtil
import com.shopledger.app.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShopLogicTest {

    @Test
    fun gregorianToEthiopian_meskerem1() {
        // Sep 11, 2024 Gregorian is Meskerem 1, 2017 EC
        val et = EthiopianCalendarUtil.gregorianToEthiopian(2024, 9, 11)
        assertEquals(2017, et.year)
        assertEquals(1, et.month)
        assertEquals(1, et.day)
    }

    @Test
    fun gregorianToEthiopian_hidar25_2019() {
        // Dec 4, 2026 Gregorian -> Hidar 25, 2019 EC
        val et = EthiopianCalendarUtil.gregorianToEthiopian(2026, 12, 4)
        assertEquals(2019, et.year)
        assertEquals(3, et.month)
        assertEquals(25, et.day)
    }

    @Test
    fun moneyFormatting_hidesAndFormatsCorrectly() {
        assertEquals("••••", Formatters.money(1500.0, AppLanguage.AMHARIC, hide = true))
        val visible = Formatters.money(1500.0, AppLanguage.AMHARIC, hide = false, prefixCurrency = true)
        assertTrue(visible.contains("1,500"))
        assertTrue(visible.contains("ብር"))
    }
}
