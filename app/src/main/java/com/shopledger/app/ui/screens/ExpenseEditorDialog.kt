package com.shopledger.app.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shopledger.app.model.*
import com.shopledger.app.ui.theme.ShopColors
import com.shopledger.app.util.AppStrings
import com.shopledger.app.util.EthiopianCalendarUtil
import java.util.Calendar

@Composable
fun ExpenseEditorDialog(
    initial: Expense,
    customCategories: List<CustomCategory>,
    s: AppStrings,
    lang: AppLanguage,
    calMode: CalendarMode,
    onDismiss: () -> Unit,
    onSave: (Expense) -> Unit,
    onDelete: (() -> Unit)?
) {
    val context = LocalContext.current
    var categoryCode by remember { mutableStateOf(initial.categoryCode) }
    var title by remember { mutableStateOf(initial.title) }
    var amountText by remember { mutableStateOf(if (initial.id > 0) initial.amount.toString() else "") }
    var method by remember { mutableStateOf(initial.paymentMethod) }
    var isFixed by remember { mutableStateOf(initial.isFixedMonthly) }
    var note by remember { mutableStateOf(initial.note) }
    var createdAt by remember { mutableStateOf(initial.createdAt) }

    val allCats = remember(customCategories) {
        ExpenseCategory.entries.map { it.code } + customCategories.map { it.name }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initial.id > 0) s.editExpense else s.addExpense,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    allCats.forEach { code ->
                        FilterChip(
                            selected = categoryCode == code,
                            onClick = { categoryCode = code },
                            label = { Text(s.categoryLabel(code), fontSize = 11.sp) }
                        )
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text(s.amount) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(s.description) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExpensePaymentMethod.entries.forEach { m ->
                        FilterChip(
                            selected = method == m,
                            onClick = { method = m },
                            label = { Text(s.paymentLabel(m), fontSize = 11.sp) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isFixed, onCheckedChange = { isFixed = it })
                        Text(s.fixedMonthlyToggle, fontSize = 12.sp)
                    }
                    TextButton(onClick = {
                        val c = Calendar.getInstance().apply { timeInMillis = createdAt }
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                val picked = Calendar.getInstance().apply { set(y, m, d) }
                                createdAt = picked.timeInMillis
                            },
                            c.get(Calendar.YEAR),
                            c.get(Calendar.MONTH),
                            c.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    }) {
                        Text(EthiopianCalendarUtil.formatDate(createdAt, calMode, lang), fontSize = 11.sp)
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(s.noteOptional) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    if (amt > 0.0) {
                        onSave(
                            initial.copy(
                                categoryCode = categoryCode,
                                title = title.ifBlank { s.categoryLabel(categoryCode) },
                                amount = amt,
                                paymentMethod = method,
                                isFixedMonthly = isFixed,
                                note = note,
                                createdAt = createdAt
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ShopColors.PrimaryGreen)
            ) { Text(s.save) }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(contentColor = ShopColors.DangerRed)
                    ) { Text(s.delete) }
                }
                TextButton(onClick = onDismiss) { Text(s.cancel) }
            }
        }
    )
}
