package com.shopledger.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shopledger.app.data.ShopSnapshot
import com.shopledger.app.model.PaymentMethod
import com.shopledger.app.model.Sale
import com.shopledger.app.ui.components.SoftIconBox
import com.shopledger.app.ui.components.WhiteCard
import com.shopledger.app.ui.theme.ShopColors
import com.shopledger.app.util.AppStrings
import com.shopledger.app.util.EthiopianCalendarUtil
import com.shopledger.app.util.Formatters
import java.util.Calendar

@Composable
fun HomeScreen(
    snap: ShopSnapshot,
    s: AppStrings,
    onNavigateCapital: () -> Unit,
    onNavigateCreditPayment: () -> Unit,
    onNavigateExpenses: () -> Unit,
    onNavigateProducts: () -> Unit,
    onNavigateReports: () -> Unit,
    onNavigateCustomers: () -> Unit,
    onNavigateSalesHistory: () -> Unit,
    onSaleClick: (Sale) -> Unit
) {
    val lang = snap.preferences.language
    val hide = snap.preferences.hideAmounts

    val calStart = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val activeSales = remember(snap.sales) { snap.sales.filter { !it.isVoided } }
    val todaySales = remember(activeSales, calStart) { activeSales.filter { it.createdAt >= calStart } }
    val todayTotal = todaySales.sumOf { it.totalAmount }
    val todayCash = todaySales.filter { it.paymentMethod == PaymentMethod.CASH || it.paymentMethod == PaymentMethod.BANK }.sumOf { it.totalAmount }
    val todayCredit = todaySales.filter { it.paymentMethod == PaymentMethod.CREDIT }.sumOf { it.totalAmount }

    val totalGrossProfit = activeSales.sumOf { it.grossProfit }
    val totalExpenses = snap.expenses.sumOf { it.amount }
    val netProfit = totalGrossProfit - totalExpenses
    val unpaidCredit = snap.customers.sumOf { it.creditBalance }
    val totalStockValue = snap.products.sumOf { it.stockCostValue }
    val lowStockProducts = remember(snap.products) { snap.products.filter { it.isLowStock } }

    // 7-day bar chart series
    val last7DaysTotals = remember(activeSales) {
        val nowCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        (6 downTo 0).map { offset ->
            val start = nowCal.timeInMillis - offset * 86_400_000L
            val end = start + 86_400_000L
            activeSales.filter { it.createdAt in start until end }.sumOf { it.totalAmount }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ShopColors.Background),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        // Hero dark green card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ShopColors.DeepGreen)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = s.todaysSales,
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = Formatters.money(todayTotal, lang, hide, prefixCurrency = true),
                            color = Color.White,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            LegendDot(Color(0xFF34D399), "${s.cash}: ${Formatters.numberOnly(todayCash, hide)}")
                            LegendDot(ShopColors.Amber, "${s.credit}: ${Formatters.numberOnly(todayCredit, hide)}")
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        SevenDayMiniChart(
                            values = last7DaysTotals,
                            modifier = Modifier
                                .width(108.dp)
                                .height(54.dp)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text("7", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
                    }
                }
            }
        }

        // 4 Quick Action buttons
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    label = s.capital,
                    icon = Icons.Default.AccountBalance,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateCapital
                )
                QuickActionTile(
                    label = s.payment,
                    icon = Icons.Default.Payments,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateCreditPayment
                )
                QuickActionTile(
                    label = s.expense,
                    icon = Icons.Default.Download,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateExpenses
                )
                QuickActionTile(
                    label = s.products,
                    icon = Icons.Default.Inventory2,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateProducts
                )
            }
        }

        // 2x2 KPI Summary Grid
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = s.profit,
                        value = Formatters.money(netProfit, lang, hide),
                        sub = s.afterAllExpenses,
                        dotColor = if (netProfit >= 0) ShopColors.PrimaryGreen else ShopColors.DangerRed,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateReports
                    )
                    KpiCard(
                        title = s.unpaidCredit,
                        value = Formatters.money(unpaidCredit, lang, hide),
                        sub = if (unpaidCredit == 0.0) s.noDebt else "${snap.customers.count { it.creditBalance > 0 }} ${s.customersAndCredit}",
                        dotColor = if (unpaidCredit == 0.0) ShopColors.PrimaryGreen else ShopColors.Amber,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateCustomers
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = s.stockValue,
                        value = Formatters.money(totalStockValue, lang, hide),
                        sub = "${snap.products.size} ${s.itemsCountSuffix}",
                        dotColor = ShopColors.MutedGray,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateProducts
                    )
                    KpiCard(
                        title = s.lowStock,
                        value = "${lowStockProducts.size} ${s.itemsCountSuffix}",
                        sub = if (lowStockProducts.isEmpty()) s.allHealthy else lowStockProducts.take(2).joinToString(", ") { it.name },
                        dotColor = if (lowStockProducts.isEmpty()) ShopColors.PrimaryGreen else ShopColors.Amber,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateProducts
                    )
                }
            }
        }

        // Needs Attention Alert
        if (lowStockProducts.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(
                        text = s.needsAttention,
                        color = ShopColors.TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    WhiteCard(onClick = onNavigateProducts) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(ShopColors.Amber)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${lowStockProducts.size} ${s.lowStockAlertSuffix}",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = ShopColors.TextPrimary
                                )
                                Text(
                                    text = lowStockProducts.take(3).joinToString(", ") { it.name },
                                    fontSize = 12.sp,
                                    color = ShopColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
            }
        }

        // Recent Sales Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = s.recentSales,
                    color = ShopColors.TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = s.viewAll,
                    color = ShopColors.PrimaryGreen,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable(onClick = onNavigateSalesHistory)
                )
            }
        }

        if (snap.sales.isEmpty()) {
            item {
                WhiteCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (lang.code == "am") "ገና ምንም ሽያጭ አልተመዘገበም። ከታች + በመንካት ይሽጡ!" else "No sales recorded yet. Tap + below to record a sale!",
                            color = ShopColors.TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        } else {
            items(snap.sales.take(6), key = { it.id }) { sale ->
                SaleRowCard(
                    sale = sale,
                    s = s,
                    lang = lang,
                    hide = hide,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    onClick = { onSaleClick(sale) }
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(text = label, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
    }
}

@Composable
private fun SevenDayMiniChart(values: List<Double>, modifier: Modifier = Modifier) {
    val maxVal = (values.maxOrNull() ?: 0.0).coerceAtLeast(1.0)
    Canvas(modifier = modifier) {
        val count = values.size.coerceAtLeast(1)
        val spacing = 5.dp.toPx()
        val barWidth = (size.width - spacing * (count - 1)) / count
        values.forEachIndexed { idx, v ->
            val ratio = (v / maxVal).toFloat().coerceIn(0.08f, 1f)
            val barH = size.height * ratio
            val x = idx * (barWidth + spacing)
            val y = size.height - barH
            drawRoundRect(
                color = if (idx == count - 1) Color(0xFF4ADE80) else Color.White.copy(alpha = 0.28f),
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    WhiteCard(modifier = modifier, onClick = onClick) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SoftIconBox(icon = icon, sizeDp = 38)
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = ShopColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    sub: String,
    dotColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    WhiteCard(modifier = modifier, onClick = onClick) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                color = ShopColors.TextSecondary,
                fontSize = 12.sp,
                maxLines = 1
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                color = ShopColors.TextPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = sub,
                    color = ShopColors.TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = ShopColors.MutedGray,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun SaleRowCard(
    sale: Sale,
    s: AppStrings,
    lang: com.shopledger.app.model.AppLanguage,
    hide: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val strike = if (sale.isVoided) TextDecoration.LineThrough else TextDecoration.None
    val textColor = if (sale.isVoided) ShopColors.MutedGray else ShopColors.TextPrimary
    val payLabel = when (sale.paymentMethod) {
        PaymentMethod.CASH -> s.cash
        PaymentMethod.CREDIT -> s.credit
        PaymentMethod.BANK -> s.bank
    }
    WhiteCard(modifier = modifier, onClick = onClick) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            sale.isVoided -> ShopColors.MutedGray
                            sale.paymentMethod == PaymentMethod.CREDIT -> ShopColors.Amber
                            else -> ShopColors.PrimaryGreen
                        }
                    )
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = sale.customerLabel.ifBlank { s.walkInCustomer },
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = textColor,
                    textDecoration = strike,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${EthiopianCalendarUtil.formatTime(sale.createdAt)} · ${sale.itemCount} ${s.itemsCountSuffix} · $payLabel",
                    fontSize = 11.sp,
                    color = ShopColors.TextSecondary,
                    textDecoration = strike
                )
            }
            Text(
                text = Formatters.money(sale.totalAmount, lang, hide, prefixCurrency = true),
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = textColor,
                textDecoration = strike
            )
        }
    }
}
