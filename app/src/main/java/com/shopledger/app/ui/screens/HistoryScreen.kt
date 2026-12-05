package com.shopledger.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shopledger.app.data.ExpenseSnapshot
import com.shopledger.app.model.Expense
import com.shopledger.app.model.ExpenseCategory
import com.shopledger.app.ui.theme.ShopColors
import com.shopledger.app.util.AppStrings

@Composable
fun HistoryScreen(
    snap: ExpenseSnapshot,
    s: AppStrings,
    onEditExpense: (Expense) -> Unit
) {
    val lang = snap.preferences.language
    val cal = snap.preferences.calendarMode
    val hide = snap.preferences.hideAmounts

    var query by remember { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf("ALL") }

    val allCats = remember(snap.customCategories) {
        ExpenseCategory.entries.map { it.code } + snap.customCategories.map { it.name }
    }

    val filtered = remember(snap.expenses, query, selectedCat) {
        snap.expenses.filter { e ->
            val mCat = selectedCat == "ALL" || e.categoryCode == selectedCat
            val mQ = query.isBlank() ||
                e.title.contains(query, ignoreCase = true) ||
                s.categoryLabel(e.categoryCode).contains(query, ignoreCase = true) ||
                e.note.contains(query, ignoreCase = true)
            mCat && mQ
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(ShopColors.Background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(s.searchExpenses, fontSize = 14.sp, color = ShopColors.MutedGray) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = ShopColors.MutedGray) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) { Icon(Icons.Default.Close, contentDescription = null) }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = ShopColors.PrimaryGreen,
                    unfocusedBorderColor = ShopColors.Border
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CatFilterPill(s.all, selectedCat == "ALL") { selectedCat = "ALL" }
                allCats.forEach { code ->
                    CatFilterPill(s.categoryLabel(code), selectedCat == code) { selectedCat = code }
                }
            }
        }

        items(filtered, key = { it.id }) { exp ->
            ExpenseRowCard(
                expense = exp,
                s = s,
                lang = lang,
                cal = cal,
                hide = hide,
                onClick = { onEditExpense(exp) }
            )
        }
    }
}

@Composable
private fun CatFilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (selected) ShopColors.DeepGreen else Color.White,
        border = BorderStroke(1.dp, if (selected) ShopColors.DeepGreen else ShopColors.Border),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            label,
            color = if (selected) Color.White else ShopColors.TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}
