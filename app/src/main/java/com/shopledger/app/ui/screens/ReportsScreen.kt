package com.shopledger.app.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shopledger.app.data.ShopSnapshot
import com.shopledger.app.model.ExpenseCategory
import com.shopledger.app.model.ReportPeriod
import com.shopledger.app.ui.components.SoftIconBox
import com.shopledger.app.ui.components.WhiteCard
import com.shopledger.app.ui.theme.ShopColors
import com.shopledger.app.util.AppStrings
import com.shopledger.app.util.EthiopianCalendarUtil
import com.shopledger.app.util.Formatters
import com.shopledger.app.util.ReportExporter
import java.util.Calendar

@Composable
fun ReportsScreen(
    snap: ShopSnapshot,
    s: AppStrings,
    onOpenProductPerformance: (ReportPeriod, Long, Long) -> Unit,
    onUpdateFixedMonthlyExpense: (Double) -> Unit,
    onOpenTaxSettings: () -> Unit
) {
    val context = LocalContext.current
    val lang = snap.preferences.language
    val hide = snap.preferences.hideAmounts

    var selectedPeriod by remember { mutableStateOf(ReportPeriod.TODAY) }
    var customStart by remember { mutableStateOf<Long?>(null) }
    var customEnd by remember { mutableStateOf<Long?>(null) }
    var showBreakEvenDialog by remember { mutableStateOf(false) }

    val (startMs, endMs) = remember(selectedPeriod, customStart, customEnd) {
        Formatters.periodRange(selectedPeriod, customStart, customEnd)
    }

    val periodSales = remember(snap.sales, startMs, endMs) {
        snap.sales.filter { !it.isVoided && it.createdAt in startMs..endMs }
    }
    val periodExpenses = remember(snap.expenses, startMs, endMs) {
        snap.expenses.filter { it.createdAt in startMs..endMs }
    }

    val totalSales = periodSales.sumOf { it.totalAmount }
    val totalCogs = periodSales.sumOf { it.totalCost }
    val grossProfit = totalSales - totalCogs
    val grossMarginPct = if (totalSales > 0) (grossProfit / totalSales * 100.0) else 0.0

    val transportExp = periodExpenses.filter { it.category == ExpenseCategory.TRANSPORT }.sumOf { it.amount }
    val operatingExpTotal = periodExpenses.sumOf { it.amount }
    val otherExp = (operatingExpTotal - transportExp).coerceAtLeast(0.0)
    val netProfit = grossProfit - operatingExpTotal
    val netMarginPct = if (totalSales > 0) (netProfit / totalSales * 100.0) else 0.0
    val totalAllExpenses = totalCogs + operatingExpTotal

    // Break-even calculation for current month
    val (monthStart, monthEnd) = remember { Formatters.periodRange(ReportPeriod.THIS_MONTH, null, null) }
    val monthSales = remember(snap.sales, monthStart, monthEnd) {
        snap.sales.filter { !it.isVoided && it.createdAt in monthStart..monthEnd }.sumOf { it.totalAmount }
    }
    val fixedMonthly = snap.activeShop.fixedMonthlyExpense
    val effectiveMarginRatio = if (grossMarginPct > 1.0) grossMarginPct / 100.0 else 0.25
    val breakEvenRevenue = if (fixedMonthly > 0) fixedMonthly / effectiveMarginRatio else 0.0

    val estimatedTax = if (snap.activeShop.taxType == "NONE") 0.0 else {
        totalSales * (snap.activeShop.taxRatePercent / 100.0)
    }

    // Hourly buckets (8..22) for Today, or 8 even buckets for wider ranges
    val chartBuckets = remember(periodSales, selectedPeriod, startMs, endMs) {
        if (selectedPeriod == ReportPeriod.TODAY) {
            val hours = listOf(8, 10, 12, 14, 16, 18, 20, 22)
            val cal = Calendar.getInstance()
            hours.map { h ->
                val sum = periodSales.filter { sale ->
                    cal.timeInMillis = sale.createdAt
                    val sh = cal.get(Calendar.HOUR_OF_DAY)
                    sh in (h - 1)..h
                }.sumOf { it.totalAmount }
                h.toString() to sum
            }
        } else {
            val span = (endMs - startMs).coerceAtLeast(8L)
            val step = span / 8L
            (0 until 8).map { i ->
                val bStart = startMs + i * step
                val bEnd = if (i == 7) endMs else bStart + step
                val sum = periodSales.filter { it.createdAt in bStart..bEnd }.sumOf { it.totalAmount }
                "${i + 1}" to sum
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ShopColors.Background),
        contentPadding = PaddingValues(bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Unlocked Period Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val chips = listOf(
                    ReportPeriod.TODAY to s.today,
                    ReportPeriod.THIS_WEEK to s.thisWeek,
                    ReportPeriod.THIS_MONTH to s.thisMonth,
                    ReportPeriod.LAST_MONTH to s.lastMonth,
                    ReportPeriod.THIS_YEAR to s.thisYear,
                    ReportPeriod.CUSTOM to s.custom
                )
                chips.forEach { (period, label) ->
                    val selected = selectedPeriod == period
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = if (selected) ShopColors.DeepGreen else Color.White,
                        border = BorderStroke(1.dp, if (selected) ShopColors.DeepGreen else ShopColors.Border),
                        modifier = Modifier.clickable {
                            if (period == ReportPeriod.CUSTOM) {
                                val cal = Calendar.getInstance()
                                DatePickerDialog(
                                    context,
                                    { _, y, m, d ->
                                        val c1 = Calendar.getInstance().apply {
                                            set(y, m, d, 0, 0, 0)
                                        }
                                        customStart = c1.timeInMillis
                                        DatePickerDialog(
                                            context,
                                            { _, y2, m2, d2 ->
                                                val c2 = Calendar.getInstance().apply {
                                                    set(y2, m2, d2, 23, 59, 59)
                                                }
                                                customEnd = c2.timeInMillis
                                                selectedPeriod = ReportPeriod.CUSTOM
                                            },
                                            cal.get(Calendar.YEAR),
                                            cal.get(Calendar.MONTH),
                                            cal.get(Calendar.DAY_OF_MONTH)
                                        ).show()
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            } else {
                                selectedPeriod = period
                            }
                        }
                    ) {
                        Text(
                            text = label,
                            color = if (selected) Color.White else ShopColors.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }

        // Sales Chart Card
        item {
            WhiteCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(s.sales, fontSize = 13.sp, color = ShopColors.TextSecondary)
                        Text("${periodSales.size}", fontSize = 13.sp, color = ShopColors.TextSecondary)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = Formatters.money(totalSales, lang, hide, prefixCurrency = true),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = ShopColors.TextPrimary
                    )
                    Spacer(Modifier.height(16.dp))
                    ReportBarChart(
                        buckets = chartBuckets,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(78.dp)
                    )
                }
            }
        }

        // Gross Profit & Net Profit cards
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WhiteCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(s.grossProfit, fontSize = 12.sp, color = ShopColors.TextSecondary)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            Formatters.numberOnly(grossProfit, hide),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = ShopColors.PrimaryGreen
                        )
                        Spacer(Modifier.height(8.dp))
                        Surface(shape = RoundedCornerShape(10.dp), color = ShopColors.SoftGreenBg) {
                            Text(
                                "${grossMarginPct.toInt()}% ${s.margin}",
                                fontSize = 11.sp,
                                color = ShopColors.PrimaryGreen,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                WhiteCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(s.netProfit, fontSize = 12.sp, color = ShopColors.TextSecondary)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            Formatters.numberOnly(netProfit, hide),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (netProfit >= 0) ShopColors.PrimaryGreen else ShopColors.DangerRed
                        )
                        Spacer(Modifier.height(8.dp))
                        Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFFF0F1EC)) {
                            Text(
                                "${netMarginPct.toInt()}% ${s.ofSales}",
                                fontSize = 11.sp,
                                color = ShopColors.TextSecondary,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Break-even Point
        item {
            val monthName = EthiopianCalendarUtil.formatMonthName(
                System.currentTimeMillis(),
                snap.preferences.calendarMode,
                lang
            )
            WhiteCard(
                modifier = Modifier.padding(horizontal = 16.dp),
                onClick = { showBreakEvenDialog = true }
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${s.breakEvenPoint} · $monthName",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            "${s.setUp} ›",
                            color = ShopColors.PrimaryGreen,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    if (fixedMonthly <= 0.0) {
                        Text(
                            s.breakEvenHint,
                            fontSize = 13.sp,
                            color = ShopColors.TextSecondary,
                            lineHeight = 18.sp
                        )
                    } else {
                        val pct = if (breakEvenRevenue > 0) (monthSales / breakEvenRevenue).toFloat().coerceIn(0f, 1f) else 1f
                        Text(
                            "${Formatters.money(monthSales, lang, hide)} / ${Formatters.money(breakEvenRevenue, lang, hide)}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = if (monthSales >= breakEvenRevenue) ShopColors.PrimaryGreen else ShopColors.TextPrimary
                        )
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { pct },
                            color = ShopColors.PrimaryGreen,
                            trackColor = ShopColors.SoftGreenBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                        )
                    }
                }
            }
        }

        // Product Performance (UNLOCKED!)
        item {
            WhiteCard(
                modifier = Modifier.padding(horizontal = 16.dp),
                onClick = { onOpenProductPerformance(selectedPeriod, startMs, endMs) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SoftIconBox(Icons.Default.BarChart)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.productPerformance, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        Text(s.productPerformanceSub, fontSize = 12.sp, color = ShopColors.TextSecondary)
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = ShopColors.MutedGray
                    )
                }
            }
        }

        // Tax Summary
        item {
            WhiteCard(
                modifier = Modifier.padding(horizontal = 16.dp),
                onClick = onOpenTaxSettings
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SoftIconBox(Icons.Default.Sell)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.taxSummary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        Text(
                            if (snap.activeShop.taxType == "NONE") s.taxSummarySub
                            else "${snap.activeShop.taxType} (${snap.activeShop.taxRatePercent}%): ${Formatters.money(estimatedTax, lang, hide)}",
                            fontSize = 12.sp,
                            color = ShopColors.TextSecondary
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = ShopColors.MutedGray
                    )
                }
            }
        }

        // Period Expenses Breakdown
        item {
            WhiteCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.periodExpenses, fontSize = 13.sp, color = ShopColors.TextSecondary, fontWeight = FontWeight.Medium)
                    ExpenseLineRow(s.costOfGoods, Formatters.money(totalCogs, lang, hide, prefixCurrency = true))
                    ExpenseLineRow(s.transport, Formatters.money(transportExp, lang, hide, prefixCurrency = true))
                    ExpenseLineRow(s.otherExpenses, Formatters.money(otherExp, lang, hide, prefixCurrency = true))
                    ExpenseLineRow(s.expenses, Formatters.money(operatingExpTotal, lang, hide, prefixCurrency = true))
                    HorizontalDivider(color = ShopColors.Border)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(s.totalExpenses, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            Formatters.money(totalAllExpenses, lang, hide, prefixCurrency = true),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }

        // PDF & Excel Export Buttons
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WhiteCard(
                    modifier = Modifier.weight(1f),
                    onClick = { ReportExporter.exportPdfAndShare(context, snap, s, selectedPeriod, startMs, endMs) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, tint = ShopColors.DangerRed, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(s.pdf, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    }
                }
                WhiteCard(
                    modifier = Modifier.weight(1f),
                    onClick = { ReportExporter.exportCsvAndShare(context, snap, selectedPeriod, startMs, endMs) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, tint = ShopColors.PrimaryGreen, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(s.excelCsv, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    }
                }
            }
        }
    }

    if (showBreakEvenDialog) {
        var fixedInput by remember { mutableStateOf(if (fixedMonthly > 0) fixedMonthly.toString() else "") }
        AlertDialog(
            onDismissRequest = { showBreakEvenDialog = false },
            title = { Text(s.breakEvenPoint, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.breakEvenHint, fontSize = 13.sp, color = ShopColors.TextSecondary)
                    OutlinedTextField(
                        value = fixedInput,
                        onValueChange = { fixedInput = it },
                        label = { Text(if (lang.code == "am") "ወርሃዊ ቋሚ ወጪ (ብር)" else "Monthly Fixed Cost (ETB)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateFixedMonthlyExpense(fixedInput.toDoubleOrNull() ?: 0.0)
                        showBreakEvenDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ShopColors.PrimaryGreen)
                ) { Text(s.save) }
            },
            dismissButton = {
                TextButton(onClick = { showBreakEvenDialog = false }) { Text(s.cancel) }
            }
        )
    }
}

@Composable
private fun ExpenseLineRow(label: String, amount: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 14.sp, color = ShopColors.TextPrimary)
        Text(amount, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ReportBarChart(buckets: List<Pair<String, Double>>, modifier: Modifier = Modifier) {
    val maxVal = (buckets.maxOfOrNull { it.second } ?: 0.0).coerceAtLeast(1.0)
    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val count = buckets.size.coerceAtLeast(1)
            val gap = 14.dp.toPx()
            val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(8f)
            buckets.forEachIndexed { idx, (_, value) ->
                val ratio = (value / maxVal).toFloat().coerceIn(0.06f, 1f)
                val barH = size.height * ratio
                val x = idx * (barW + gap)
                val y = size.height - barH
                drawRoundRect(
                    color = if (value > 0) ShopColors.PrimaryGreen else Color(0xFFB5C7BA),
                    topLeft = Offset(x, y),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            buckets.forEach { (label, _) ->
                Text(label, fontSize = 10.sp, color = ShopColors.MutedGray)
            }
        }
    }
}
