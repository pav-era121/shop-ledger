package com.shopledger.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shopledger.app.data.ExpenseSnapshot
import com.shopledger.app.model.AppLanguage
import com.shopledger.app.model.CalendarMode
import com.shopledger.app.ui.components.WhiteCard
import com.shopledger.app.ui.theme.ShopColors
import com.shopledger.app.util.AppStrings
import com.shopledger.app.util.Formatters
import com.shopledger.app.util.ReportExporter

@Composable
fun SettingsScreen(
    snap: ExpenseSnapshot,
    s: AppStrings,
    onLanguageChange: (AppLanguage) -> Unit,
    onCalendarChange: (CalendarMode) -> Unit,
    onOpenBudgetDialog: () -> Unit,
    onAddCategory: (String) -> Unit,
    onDeleteCategory: (Long) -> Unit,
    onExportJson: suspend () -> String
) {
    val context = LocalContext.current
    val lang = snap.preferences.language
    val hide = snap.preferences.hideAmounts
    var newCat by remember { mutableStateOf("") }
    var triggerExport by remember { mutableStateOf(false) }

    LaunchedEffect(triggerExport) {
        if (triggerExport) {
            val json = onExportJson()
            ReportExporter.shareBackupJson(context, json)
            triggerExport = false
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(ShopColors.Background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            WhiteCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.language, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { l ->
                            FilterChip(
                                selected = snap.preferences.language == l,
                                onClick = { onLanguageChange(l) },
                                label = { Text(l.label) }
                            )
                        }
                    }
                    Text(s.calendar, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = snap.preferences.calendarMode == CalendarMode.ETHIOPIAN,
                            onClick = { onCalendarChange(CalendarMode.ETHIOPIAN) },
                            label = { Text(if (lang == AppLanguage.AMHARIC) "የኢትዮጵያ (ET)" else "Ethiopian (ET)") }
                        )
                        FilterChip(
                            selected = snap.preferences.calendarMode == CalendarMode.GREGORIAN,
                            onClick = { onCalendarChange(CalendarMode.GREGORIAN) },
                            label = { Text("Gregorian") }
                        )
                    }
                }
            }
        }

        item {
            WhiteCard(onClick = onOpenBudgetDialog) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.monthlyBudget, fontWeight = FontWeight.Bold)
                    Text(
                        Formatters.money(snap.preferences.monthlyBudget, lang, hide),
                        color = ShopColors.PrimaryGreen,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        item {
            WhiteCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.customCategories, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newCat,
                            onValueChange = { newCat = it },
                            placeholder = { Text(s.addCategoryHint, fontSize = 13.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (newCat.isNotBlank()) {
                                    onAddCategory(newCat)
                                    newCat = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ShopColors.PrimaryGreen)
                        ) { Text(s.save) }
                    }
                }
            }
        }

        items(snap.customCategories, key = { it.id }) { cat ->
            WhiteCard {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(cat.name, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
                    IconButton(onClick = { onDeleteCategory(cat.id) }) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = ShopColors.MutedGray)
                    }
                }
            }
        }

        item {
            WhiteCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.backupJson, fontWeight = FontWeight.Bold)
                    Text(s.backupJsonSub, fontSize = 12.sp, color = ShopColors.TextSecondary)
                    Button(
                        onClick = { triggerExport = true },
                        colors = ButtonDefaults.buttonColors(containerColor = ShopColors.PrimaryGreen),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(s.backupJson)
                    }
                }
            }
        }
    }
}
