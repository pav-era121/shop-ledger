package com.shopledger.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shopledger.app.data.ExpenseSnapshot
import com.shopledger.app.model.Expense
import com.shopledger.app.model.ExpenseCategory
import com.shopledger.app.model.ReportPeriod
import com.shopledger.app.ui.components.SoftIconBox
import com.shopledger.app.ui.components.WhiteCard
import com.shopledger.app.ui.theme.ShopColors
import com.shopledger.app.util.AppStrings
import com.shopledger.app.util.EthiopianCalendarUtil
import com.shopledger.app.util.Formatters
import java.util.Calendar

@Composable
fun HomeScreen(
    snap: ExpenseSnapshot,
    s: AppStrings,
    onQuickAddCategory: (String) -> Unit,
    onEditExpense: (Expense) -> Unit,
    onOpenBudgetDialog: () -> Unit,
    onViewHistory: () -> Unit
) {
    val lang = snap.preferences.language
    val hide = snap.preferences.hideAmounts
    val cal = snap.preferences.calendarMode

    val (todayStart, nowMs) = remember { Formatters.periodRange(ReportPeriod.TODAY, null, null) }
    val (weekStart, _) = remember { Formatters.periodRange(ReportPeriod.THIS_WEEK, null, null) }
    val (monthStart, _) = remember { Formatters.periodRange(ReportPeriod.THIS_MONTH, null, null) }

    val todayTotal = remember(snap.expenses, todayStart) {
        snap.expenses.filter { it.createdAt >= todayStart }.sumOf { it.amount }
    }
    val weekTotal = remember(snap.expenses, weekStart) {
        snap.expenses.filter { it.createdAt >= weekStart }.sumOf { it.amount }
    }
    val monthExpenses = remember(snap.expenses, monthStart) {
        snap.expenses.filter { it.createdAt >= monthStart }
    }
    val monthTotal = monthExpenses.sumOf { it.amount }
    val fixedTotal = monthExpenses.filter { it.isFixedMonthly }.sumOf { it.amount }
    val variableTotal = monthTotal - fixedTotal

    val budget = snap.preferences.monthlyBudget
    val budgetRatio = if (budget > 0) (monthTotal / budget).toFloat().coerceIn(0f, 1f) else 0f

    val last7Days = remember(snap.expenses) {
        val c = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        (6 downTo 0).map { offset ->
            val st = c.timeInMillis - offset * 86_400_000L
            snap.expenses.filter { it.createdAt in st until (st + 86_400_000L) }.sumOf { it.amount }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ShopColors.Background),
        contentPadding = PaddingValues(bottom = 104.dp)
    ) {
        // Dark green hero card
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
                        Text(s.thisMonthExpenses, color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            Formatters.money(monthTotal, lang, hide, prefixCurrency = true),
                            color = Color.White,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "${s.today}: ${Formatters.money(todayTotal, lang, hide)} · ${s.thisWeek}: ${Formatters.money(weekTotal, lang, hide)}",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp
                        )
                    }
                    SevenDayBarChart(
                        values = last7Days,
                        modifier = Modifier.width(104.dp).height(52.dp)
                    )
                }
            }
        }

        // Monthly Budget Card
        item {
            WhiteCard(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                onClick = onOpenBudgetDialog
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (budget > 0) "${s.monthlyBudget} (${(budgetRatio * 100).toInt()}%)" else s.monthlyBudget,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        Text(
                            if (budget > 0) "${Formatters.money(budget, lang, hide)} ›" else "${s.setBudget} ›",
                            color = ShopColors.PrimaryGreen,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (budget > 0) {
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { budgetRatio },
                            color = if (budgetRatio >= 0.9f) ShopColors.DangerRed else ShopColors.PrimaryGreen,
                            trackColor = ShopColors.SoftGreenBg,
                            modifier = Modifier.fillMaxWidth().height(8.dp)
                        )
                    }
                }
            }
        }

        // Fixed vs Variable KPIs
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WhiteCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(s.fixedExpenses, fontSize = 12.sp, color = ShopColors.TextSecondary)
                        Spacer(Modifier.height(4.dp))
                        Text(Formatters.money(fixedTotal, lang, hide), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }
                WhiteCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(s.variableExpenses, fontSize = 12.sp, color = ShopColors.TextSecondary)
                        Spacer(Modifier.height(4.dp))
                        Text(Formatters.money(variableTotal, lang, hide), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 4 Quick-Add Expense Category Buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickCategoryTile(s.categoryLabel(ExpenseCategory.RENT.code), Icons.Default.Home, Modifier.weight(1f)) {
                    onQuickAddCategory(ExpenseCategory.RENT.code)
                }
                QuickCategoryTile(s.categoryLabel(ExpenseCategory.SALARY.code), Icons.Default.Group, Modifier.weight(1f)) {
                    onQuickAddCategory(ExpenseCategory.SALARY.code)
                }
                QuickCategoryTile(s.categoryLabel(ExpenseCategory.TRANSPORT.code), Icons.Default.DirectionsCar, Modifier.weight(1f)) {
                    onQuickAddCategory(ExpenseCategory.TRANSPORT.code)
                }
                QuickCategoryTile(s.categoryLabel(ExpenseCategory.UTILITIES.code), Icons.Default.Bolt, Modifier.weight(1f)) {
                    onQuickAddCategory(ExpenseCategory.UTILITIES.code)
                }
            }
        }

        // Recent Expenses Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(s.recentExpenses, fontSize = 13.sp, color = ShopColors.TextSecondary, fontWeight = FontWeight.Medium)
                Text(
                    s.viewAll,
                    fontSize = 13.sp,
                    color = ShopColors.PrimaryGreen,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable(onClick = onViewHistory)
                )
            }
        }

        if (snap.expenses.isEmpty()) {
            item {
                WhiteCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(s.noExpensesYet, color = ShopColors.TextSecondary, fontSize = 13.sp)
                    }
                }
            }
        } else {
            items(snap.expenses.take(8), key = { it.id }) { exp ->
                ExpenseRowCard(
                    expense = exp,
                    s = s,
                    lang = lang,
                    cal = cal,
                    hide = hide,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    onClick = { onEditExpense(exp) }
                )
            }
        }
    }
}

@Composable
private fun QuickCategoryTile(label: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    WhiteCard(modifier = modifier, onClick = onClick) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SoftIconBox(icon = icon, sizeDp = 36)
            Spacer(Modifier.height(6.dp))
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SevenDayBarChart(values: List<Double>, modifier: Modifier) {
    val maxV = (values.maxOrNull() ?: 0.0).coerceAtLeast(1.0)
    Canvas(modifier = modifier) {
        val count = values.size.coerceAtLeast(1)
        val gap = 5.dp.toPx()
        val barW = (size.width - gap * (count - 1)) / count
        values.forEachIndexed { idx, v ->
            val ratio = (v / maxV).toFloat().coerceIn(0.08f, 1f)
            val h = size.height * ratio
            drawRoundRect(
                color = if (idx == count - 1) Color(0xFFFBBF24) else Color.White.copy(alpha = 0.28f),
                topLeft = Offset(idx * (barW + gap), size.height - h),
                size = Size(barW, h),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
        }
    }
}

@Composable
fun ExpenseRowCard(
    expense: Expense,
    s: AppStrings,
    lang: com.shopledger.app.model.AppLanguage,
    cal: com.shopledger.app.model.CalendarMode,
    hide: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val icon = when (expense.categoryCode) {
        ExpenseCategory.RENT.code -> Icons.Default.Home
        ExpenseCategory.SALARY.code -> Icons.Default.Group
        ExpenseCategory.TRANSPORT.code -> Icons.Default.DirectionsCar
        ExpenseCategory.UTILITIES.code -> Icons.Default.Bolt
        ExpenseCategory.SUPPLIES.code -> Icons.Default.Inventory2
        ExpenseCategory.FOOD.code -> Icons.Default.LocalCafe
        ExpenseCategory.MAINTENANCE.code -> Icons.Default.Build
        else -> Icons.Default.Receipt
    }
    WhiteCard(modifier = modifier, onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SoftIconBox(icon = icon, sizeDp = 38)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    expense.title.ifBlank { s.categoryLabel(expense.categoryCode) },
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${s.categoryLabel(expense.categoryCode)} · ${s.paymentLabel(expense.paymentMethod)} · ${EthiopianCalendarUtil.formatDate(expense.createdAt, cal, lang)}",
                    fontSize = 11.sp,
                    color = ShopColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                "-${Formatters.money(expense.amount, lang, hide)}",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = ShopColors.DangerRed
            )
        }
    }
}
