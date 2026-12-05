package com.shopledger.app.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shopledger.app.data.ExpenseSnapshot
import com.shopledger.app.model.ExpensePaymentMethod
import com.shopledger.app.model.ReportPeriod
import com.shopledger.app.ui.components.WhiteCard
import com.shopledger.app.ui.theme.ShopColors
import com.shopledger.app.util.AppStrings
import com.shopledger.app.util.Formatters
import com.shopledger.app.util.ReportExporter
import java.util.Calendar

@Composable
fun ReportsScreen(
    snap: ExpenseSnapshot,
    s: AppStrings
) {
    val context = LocalContext.current
    val lang = snap.preferences.language
    val hide = snap.preferences.hideAmounts

    var selectedPeriod by remember { mutableStateOf(ReportPeriod.THIS_MONTH) }
    var customStart by remember { mutableStateOf<Long?>(null) }
    var customEnd by remember { mutableStateOf<Long?>(null) }

    val (startMs, endMs) = remember(selectedPeriod, customStart, customEnd) {
        Formatters.periodRange(selectedPeriod, customStart, customEnd)
    }

    val filtered = remember(snap.expenses, startMs, endMs) {
        snap.expenses.filter { it.createdAt in startMs..endMs }
    }
    val total = filtered.sumOf { it.amount }

    val byCategory = remember(filtered, total) {
        filtered.groupBy { it.categoryCode }
            .map { (cat, list) ->
                val sum = list.sumOf { it.amount }
                Triple(cat, sum, if (total > 0) (sum / total).toFloat() else 0f)
            }
            .sortedByDescending { it.second }
    }

    val byMethod = remember(filtered, total) {
        ExpensePaymentMethod.entries.map { m ->
            val sum = filtered.filter { it.paymentMethod == m }.sumOf { it.amount }
            Triple(m, sum, if (total > 0) (sum / total).toFloat() else 0f)
        }.filter { it.second > 0 }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(ShopColors.Background),
        contentPadding = PaddingValues(bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    ReportPeriod.TODAY to s.today,
                    ReportPeriod.THIS_WEEK to s.thisWeek,
                    ReportPeriod.THIS_MONTH to s.thisMonth,
                    ReportPeriod.LAST_MONTH to s.lastMonth,
                    ReportPeriod.THIS_YEAR to s.thisYear,
                    ReportPeriod.CUSTOM to s.custom
                ).forEach { (period, label) ->
                    val selected = selectedPeriod == period
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = if (selected) ShopColors.DeepGreen else Color.White,
                        border = BorderStroke(1.dp, if (selected) ShopColors.DeepGreen else ShopColors.Border),
                        modifier = Modifier.clickable {
                            if (period == ReportPeriod.CUSTOM) {
                                val cal = Calendar.getInstance()
                                DatePickerDialog(context, { _, y, m, d ->
                                    customStart = Calendar.getInstance().apply { set(y, m, d, 0, 0, 0) }.timeInMillis
                                    DatePickerDialog(context, { _, y2, m2, d2 ->
                                        customEnd = Calendar.getInstance().apply { set(y2, m2, d2, 23, 59, 59) }.timeInMillis
                                        selectedPeriod = ReportPeriod.CUSTOM
                                    }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                                }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                            } else {
                                selectedPeriod = period
                            }
                        }
                    ) {
                        Text(
                            label,
                            color = if (selected) Color.White else ShopColors.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }

        item {
            WhiteCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("${s.totalExpenses} (${filtered.size})", fontSize = 13.sp, color = ShopColors.TextSecondary)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        Formatters.money(total, lang, hide, prefixCurrency = true),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        item {
            WhiteCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.categoryBreakdown, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ShopColors.TextSecondary)
                    if (byCategory.isEmpty()) {
                        Text("—", color = ShopColors.TextSecondary)
                    } else {
                        byCategory.forEach { (cat, sum, ratio) ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${s.categoryLabel(cat)} (${(ratio * 100).toInt()}%)", fontSize = 13.sp)
                                    Text(Formatters.money(sum, lang, hide), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    color = ShopColors.PrimaryGreen,
                                    trackColor = ShopColors.SoftGreenBg,
                                    modifier = Modifier.fillMaxWidth().height(6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (byMethod.isNotEmpty()) {
            item {
                WhiteCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(s.paymentBreakdown, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ShopColors.TextSecondary)
                        byMethod.forEach { (m, sum, ratio) ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${s.paymentLabel(m)} (${(ratio * 100).toInt()}%)", fontSize = 13.sp)
                                Text(Formatters.money(sum, lang, hide), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WhiteCard(
                    modifier = Modifier.weight(1f),
                    onClick = { ReportExporter.exportPdfAndShare(context, snap, s, filtered, startMs, endMs) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, tint = ShopColors.DangerRed, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(s.exportPdf, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    }
                }
                WhiteCard(
                    modifier = Modifier.weight(1f),
                    onClick = { ReportExporter.exportCsvAndShare(context, snap, s, filtered) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, tint = ShopColors.PrimaryGreen, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(s.exportCsv, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}
