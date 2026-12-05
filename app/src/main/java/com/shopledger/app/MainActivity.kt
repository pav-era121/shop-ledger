package com.shopledger.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shopledger.app.data.ExpenseRepository
import com.shopledger.app.model.Expense
import com.shopledger.app.model.ExpenseCategory
import com.shopledger.app.ui.components.ShopTopBar
import com.shopledger.app.ui.screens.*
import com.shopledger.app.ui.theme.ShopColors
import com.shopledger.app.ui.theme.ShopLedgerTheme
import com.shopledger.app.util.AppStrings
import com.shopledger.app.util.EthiopianCalendarUtil
import com.shopledger.app.util.stringsFor
import kotlinx.coroutines.launch

enum class ExpenseTab { HOME, REPORTS, HISTORY, SETTINGS }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repo = ExpenseRepository(applicationContext)

        setContent {
            ShopLedgerTheme {
                ExpenseLedgerApp(repo = repo)
            }
        }
    }
}

@Composable
fun ExpenseLedgerApp(repo: ExpenseRepository) {
    val scope = rememberCoroutineScope()
    val snap by repo.snapshot.collectAsState()
    val lang = snap.preferences.language
    val s = remember(lang) { stringsFor(lang) }

    var activeTab by remember { mutableStateOf(ExpenseTab.HOME) }
    var editingExpense by remember { mutableStateOf<Expense?>(null) }
    var showBudgetDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = activeTab != ExpenseTab.HOME) {
        activeTab = ExpenseTab.HOME
    }

    val todayFormatted = EthiopianCalendarUtil.formatDate(
        System.currentTimeMillis(),
        snap.preferences.calendarMode,
        lang
    )

    Scaffold(
        topBar = {
            ShopTopBar(
                title = s.appTitle,
                subtitle = todayFormatted,
                hideAmounts = snap.preferences.hideAmounts,
                statusText = s.offlineReady,
                onToggleHideAmounts = { scope.launch { repo.toggleHideAmounts() } },
                onSubtitleClick = { activeTab = ExpenseTab.SETTINGS },
                onStatusClick = { activeTab = ExpenseTab.SETTINGS }
            )
        },
        bottomBar = {
            ExpenseBottomBar(
                activeTab = activeTab,
                s = s,
                onSelectTab = { activeTab = it },
                onAddClick = { editingExpense = Expense(categoryCode = ExpenseCategory.TRANSPORT.code) }
            )
        },
        containerColor = ShopColors.Background
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (activeTab) {
                ExpenseTab.HOME -> HomeScreen(
                    snap = snap,
                    s = s,
                    onQuickAddCategory = { cat -> editingExpense = Expense(categoryCode = cat) },
                    onEditExpense = { editingExpense = it },
                    onOpenBudgetDialog = { showBudgetDialog = true },
                    onViewHistory = { activeTab = ExpenseTab.HISTORY }
                )
                ExpenseTab.REPORTS -> ReportsScreen(snap = snap, s = s)
                ExpenseTab.HISTORY -> HistoryScreen(
                    snap = snap,
                    s = s,
                    onEditExpense = { editingExpense = it }
                )
                ExpenseTab.SETTINGS -> SettingsScreen(
                    snap = snap,
                    s = s,
                    onLanguageChange = { l -> scope.launch { repo.setLanguage(l) } },
                    onCalendarChange = { c -> scope.launch { repo.setCalendarMode(c) } },
                    onOpenBudgetDialog = { showBudgetDialog = true },
                    onAddCategory = { n -> scope.launch { repo.addCustomCategory(n) } },
                    onDeleteCategory = { id -> scope.launch { repo.deleteCustomCategory(id) } },
                    onExportJson = { repo.exportBackupJson() }
                )
            }
        }
    }

    if (editingExpense != null) {
        ExpenseEditorDialog(
            initial = editingExpense!!,
            customCategories = snap.customCategories,
            s = s,
            lang = lang,
            calMode = snap.preferences.calendarMode,
            onDismiss = { editingExpense = null },
            onSave = { exp ->
                scope.launch { repo.saveExpense(exp) }
                editingExpense = null
            },
            onDelete = if (editingExpense!!.id > 0) {
                {
                    scope.launch { repo.deleteExpense(editingExpense!!.id) }
                    editingExpense = null
                }
            } else null
        )
    }

    if (showBudgetDialog) {
        var budgetInput by remember {
            mutableStateOf(if (snap.preferences.monthlyBudget > 0) snap.preferences.monthlyBudget.toString() else "")
        }
        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            title = { Text(s.setBudget, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = budgetInput,
                    onValueChange = { budgetInput = it },
                    label = { Text(s.amount) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch { repo.setMonthlyBudget(budgetInput.toDoubleOrNull() ?: 0.0) }
                        showBudgetDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ShopColors.PrimaryGreen)
                ) { Text(s.save) }
            },
            dismissButton = {
                TextButton(onClick = { showBudgetDialog = false }) { Text(s.cancel) }
            }
        )
    }
}

@Composable
private fun ExpenseBottomBar(
    activeTab: ExpenseTab,
    s: AppStrings,
    onSelectTab: (ExpenseTab) -> Unit,
    onAddClick: () -> Unit
) {
    Surface(color = Color.White, shadowElevation = 10.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            BottomTab(Icons.Default.Home, s.navHome, activeTab == ExpenseTab.HOME) { onSelectTab(ExpenseTab.HOME) }
            BottomTab(Icons.Default.BarChart, s.navReports, activeTab == ExpenseTab.REPORTS) { onSelectTab(ExpenseTab.REPORTS) }
            Surface(
                shape = CircleShape,
                color = ShopColors.PrimaryGreen,
                shadowElevation = 4.dp,
                modifier = Modifier.size(48.dp).clickable(onClick = onAddClick)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Add, contentDescription = s.addExpense, tint = Color.White, modifier = Modifier.size(28.dp))
                }
            }
            BottomTab(Icons.Default.History, s.navHistory, activeTab == ExpenseTab.HISTORY) { onSelectTab(ExpenseTab.HISTORY) }
            BottomTab(Icons.Default.Settings, s.navSettings, activeTab == ExpenseTab.SETTINGS) { onSelectTab(ExpenseTab.SETTINGS) }
        }
    }
}

@Composable
private fun BottomTab(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    val color = if (selected) ShopColors.PrimaryGreen else ShopColors.MutedGray
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(2.dp))
        Text(label, fontSize = 11.sp, color = color, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
    }
}
