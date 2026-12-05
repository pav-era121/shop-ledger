package com.shopledger.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shopledger.app.data.ShopRepository
import com.shopledger.app.model.ReportPeriod
import com.shopledger.app.model.Sale
import com.shopledger.app.model.Shop
import com.shopledger.app.ui.components.ShopTopBar
import com.shopledger.app.ui.screens.*
import com.shopledger.app.ui.theme.ShopColors
import com.shopledger.app.ui.theme.ShopLedgerTheme
import com.shopledger.app.util.AppStrings
import com.shopledger.app.util.EthiopianCalendarUtil
import com.shopledger.app.util.Formatters
import com.shopledger.app.util.stringsFor
import kotlinx.coroutines.launch

enum class MainTab { HOME, REPORTS, PRODUCTS, MORE }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repo = ShopRepository(applicationContext)

        setContent {
            ShopLedgerTheme {
                ShopLedgerApp(repo = repo)
            }
        }
    }
}

@Composable
fun ShopLedgerApp(repo: ShopRepository) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snap by repo.snapshot.collectAsState()
    val lang = snap.preferences.language
    val s = remember(lang) { stringsFor(lang) }

    var activeTab by remember { mutableStateOf(MainTab.HOME) }
    var subRoute by remember { mutableStateOf(SubRoute.NONE) }
    var selectedSaleForDialog by remember { mutableStateOf<Sale?>(null) }
    var showBranchSwitcher by remember { mutableStateOf(false) }

    var perfRange by remember {
        mutableStateOf(Formatters.periodRange(ReportPeriod.THIS_MONTH, null, null))
    }

    BackHandler(enabled = subRoute != SubRoute.NONE || activeTab != MainTab.HOME) {
        if (subRoute != SubRoute.NONE) {
            subRoute = SubRoute.NONE
        } else {
            activeTab = MainTab.HOME
        }
    }

    if (subRoute != SubRoute.NONE) {
        when (subRoute) {
            SubRoute.NEW_SALE -> NewSaleScreen(
                snap = snap,
                s = s,
                onBack = { subRoute = SubRoute.NONE },
                onCompleteSale = { items, method, custId, label, discount, note ->
                    scope.launch {
                        repo.createSale(items, method, custId, label, discount, note)
                        Toast.makeText(context, s.saleCompleted, Toast.LENGTH_SHORT).show()
                        subRoute = SubRoute.NONE
                    }
                },
                onQuickAddCustomer = { name, phone ->
                    scope.launch { repo.saveCustomer(com.shopledger.app.model.Customer(name = name, phone = phone)) }
                }
            )
            SubRoute.CUSTOMERS -> CustomersScreen(
                snap = snap,
                s = s,
                onBack = { subRoute = SubRoute.NONE },
                onAddCustomer = { c -> scope.launch { repo.saveCustomer(c) } },
                onRecordPayment = { cid, amt, m, note -> scope.launch { repo.recordCreditPayment(cid, amt, m, note) } }
            )
            SubRoute.SALES_HISTORY -> SalesHistoryScreen(
                snap = snap,
                s = s,
                onBack = { subRoute = SubRoute.NONE },
                onSaleClick = { selectedSaleForDialog = it }
            )
            SubRoute.EXPENSES -> ExpensesScreen(
                snap = snap,
                s = s,
                onBack = { subRoute = SubRoute.NONE },
                onAddExpense = { cat, title, amt, note -> scope.launch { repo.addExpense(cat, title, amt, note) } },
                onDeleteExpense = { id -> scope.launch { repo.deleteExpense(id) } }
            )
            SubRoute.PURCHASES -> PurchasesScreen(
                snap = snap,
                s = s,
                onBack = { subRoute = SubRoute.NONE },
                onRecordPurchase = { sid, sname, items, paid, note ->
                    scope.launch { repo.recordPurchase(sid, sname, items, paid, note) }
                }
            )
            SubRoute.STOCK_COUNT -> StockCountScreen(
                snap = snap,
                s = s,
                onBack = { subRoute = SubRoute.NONE },
                onSubmitCount = { items, note, apply ->
                    scope.launch { repo.recordStockCount(items, note, apply) }
                }
            )
            SubRoute.CAPITAL_FINANCE -> CapitalFinanceScreen(
                snap = snap,
                s = s,
                onBack = { subRoute = SubRoute.NONE },
                onAddEntry = { type, src, amt, note -> scope.launch { repo.addCapitalEntry(type, src, amt, note) } }
            )
            SubRoute.CLOSE_SHIFT -> CloseShiftScreen(
                snap = snap,
                repo = repo,
                s = s,
                onBack = { subRoute = SubRoute.NONE },
                onCloseShift = { counted, nextOpen, note ->
                    scope.launch { repo.closeCurrentShift(counted, nextOpen, note) }
                }
            )
            SubRoute.SHIFT_HISTORY -> ShiftHistoryScreen(
                snap = snap,
                s = s,
                onBack = { subRoute = SubRoute.NONE }
            )
            SubRoute.CATEGORIES -> SimpleNameListScreen(
                title = s.categories,
                items = snap.categories.map { it.id to it.name },
                s = s,
                onBack = { subRoute = SubRoute.NONE },
                onAdd = { n -> scope.launch { repo.addCategory(n) } },
                onDelete = { id -> scope.launch { repo.deleteCategory(id) } }
            )
            SubRoute.BRANDS -> SimpleNameListScreen(
                title = s.brands,
                items = snap.brands.map { it.id to it.name },
                s = s,
                onBack = { subRoute = SubRoute.NONE },
                onAdd = { n -> scope.launch { repo.addBrand(n) } },
                onDelete = { id -> scope.launch { repo.deleteBrand(id) } }
            )
            SubRoute.SUPPLIERS -> SuppliersScreen(
                snap = snap,
                s = s,
                onBack = { subRoute = SubRoute.NONE },
                onSaveSupplier = { sup -> scope.launch { repo.saveSupplier(sup) } },
                onDeleteSupplier = { id -> scope.launch { repo.deleteSupplier(id) } }
            )
            SubRoute.USERS_ROLES -> UsersRolesScreen(
                snap = snap,
                s = s,
                onBack = { subRoute = SubRoute.NONE },
                onSaveStaff = { u -> scope.launch { repo.saveStaffUser(u) } },
                onSelectActiveStaff = { n -> scope.launch { repo.setActiveStaff(n) } },
                onDeleteStaff = { id -> scope.launch { repo.deleteStaffUser(id) } }
            )
            SubRoute.ACTIVITY_LOG -> ActivityLogScreen(
                snap = snap,
                s = s,
                onBack = { subRoute = SubRoute.NONE }
            )
            SubRoute.BACKUP_RESTORE -> BackupRestoreScreen(
                snap = snap,
                s = s,
                onBack = { subRoute = SubRoute.NONE },
                onExportJson = { repo.exportBackupJson() },
                onImportCsv = { csv ->
                    scope.launch {
                        val count = repo.importProductsCsv(csv)
                        Toast.makeText(context, "+$count ${s.itemsCountSuffix}", Toast.LENGTH_SHORT).show()
                    }
                }
            )
            SubRoute.SETTINGS -> SettingsScreen(
                snap = snap,
                s = s,
                onBack = { subRoute = SubRoute.NONE },
                onLanguageChange = { l -> scope.launch { repo.setLanguage(l) } },
                onCalendarChange = { c -> scope.launch { repo.setCalendarMode(c) } },
                onSaveShop = { shop -> scope.launch { repo.saveShop(shop) } }
            )
            SubRoute.PRODUCT_PERFORMANCE -> ProductPerformanceScreen(
                snap = snap,
                s = s,
                startMs = perfRange.first,
                endMs = perfRange.second,
                onBack = { subRoute = SubRoute.NONE }
            )
            SubRoute.NONE -> Unit
        }
    } else {
        val todayFormatted = EthiopianCalendarUtil.formatDate(
            System.currentTimeMillis(),
            snap.preferences.calendarMode,
            lang
        )
        val topTitle = when (activeTab) {
            MainTab.HOME -> s.navHome
            MainTab.REPORTS -> s.navReports
            MainTab.PRODUCTS -> s.navProducts
            MainTab.MORE -> s.navMore
        }
        val topSub = when (activeTab) {
            MainTab.HOME -> "${snap.activeShop.name} · ${snap.activeShop.branchName} · $todayFormatted"
            MainTab.PRODUCTS -> "${snap.activeShop.name} · ${snap.products.size} ${s.itemsCountSuffix}"
            else -> "${snap.activeShop.name} · ${snap.activeShop.branchName}"
        }

        Scaffold(
            topBar = {
                ShopTopBar(
                    title = topTitle,
                    subtitle = topSub,
                    hideAmounts = snap.preferences.hideAmounts,
                    statusText = s.offlineReady,
                    onToggleHideAmounts = { scope.launch { repo.toggleHideAmounts() } },
                    onSubtitleClick = { showBranchSwitcher = true },
                    onStatusClick = { subRoute = SubRoute.BACKUP_RESTORE }
                )
            },
            bottomBar = {
                ShopBottomBar(
                    activeTab = activeTab,
                    s = s,
                    onSelectTab = { activeTab = it },
                    onNewSaleClick = { subRoute = SubRoute.NEW_SALE }
                )
            },
            containerColor = ShopColors.Background
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                when (activeTab) {
                    MainTab.HOME -> HomeScreen(
                        snap = snap,
                        s = s,
                        onNavigateCapital = { subRoute = SubRoute.CAPITAL_FINANCE },
                        onNavigateCreditPayment = { subRoute = SubRoute.CUSTOMERS },
                        onNavigateExpenses = { subRoute = SubRoute.EXPENSES },
                        onNavigateProducts = { activeTab = MainTab.PRODUCTS },
                        onNavigateReports = { activeTab = MainTab.REPORTS },
                        onNavigateCustomers = { subRoute = SubRoute.CUSTOMERS },
                        onNavigateSalesHistory = { subRoute = SubRoute.SALES_HISTORY },
                        onSaleClick = { selectedSaleForDialog = it }
                    )
                    MainTab.REPORTS -> ReportsScreen(
                        snap = snap,
                        s = s,
                        onOpenProductPerformance = { _, start, end ->
                            perfRange = start to end
                            subRoute = SubRoute.PRODUCT_PERFORMANCE
                        },
                        onUpdateFixedMonthlyExpense = { amt ->
                            scope.launch { repo.saveShop(snap.activeShop.copy(fixedMonthlyExpense = amt)) }
                        },
                        onOpenTaxSettings = { subRoute = SubRoute.SETTINGS }
                    )
                    MainTab.PRODUCTS -> ProductsScreen(
                        snap = snap,
                        s = s,
                        onSaveProduct = { p -> scope.launch { repo.saveProduct(p) } },
                        onDeleteProduct = { id -> scope.launch { repo.deleteProduct(id) } },
                        onOpenStockCount = { subRoute = SubRoute.STOCK_COUNT }
                    )
                    MainTab.MORE -> MoreScreen(
                        s = s,
                        onNavigate = { subRoute = it },
                        onNavigateProducts = { activeTab = MainTab.PRODUCTS }
                    )
                }
            }
        }
    }

    if (selectedSaleForDialog != null) {
        SaleReceiptDialog(
            sale = selectedSaleForDialog!!,
            s = s,
            lang = lang,
            calendarMode = snap.preferences.calendarMode,
            onDismiss = { selectedSaleForDialog = null },
            onVoidSale = { id, reason ->
                scope.launch { repo.voidSale(id, reason) }
            }
        )
    }

    if (showBranchSwitcher) {
        var newShopName by remember { mutableStateOf("") }
        var newBranchName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showBranchSwitcher = false },
            title = { Text(if (lang.code == "am") "ሱቅ / ቅርንጫፍ ይምረጡ" else "Switch Shop / Branch", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    snap.shops.forEach { sh ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    scope.launch { repo.switchActiveShop(sh.id) }
                                    showBranchSwitcher = false
                                }
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${sh.name} · ${sh.branchName}", fontWeight = FontWeight.Medium)
                            if (sh.id == snap.activeShop.id) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = ShopColors.PrimaryGreen)
                            }
                        }
                    }
                    HorizontalDivider()
                    OutlinedTextField(value = newShopName, onValueChange = { newShopName = it }, label = { Text(if (lang.code == "am") "አዲስ ሱቅ" else "New Shop") }, singleLine = true)
                    OutlinedTextField(value = newBranchName, onValueChange = { newBranchName = it }, label = { Text(if (lang.code == "am") "ቅርንጫፍ" else "Branch") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newShopName.isNotBlank()) {
                            scope.launch {
                                val id = repo.saveShop(Shop(id = 0L, name = newShopName, branchName = newBranchName.ifBlank { "Main" }))
                                repo.switchActiveShop(id)
                            }
                        }
                        showBranchSwitcher = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ShopColors.PrimaryGreen)
                ) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showBranchSwitcher = false }) { Text(s.cancel) } }
        )
    }
}

@Composable
private fun ShopBottomBar(
    activeTab: MainTab,
    s: AppStrings,
    onSelectTab: (MainTab) -> Unit,
    onNewSaleClick: () -> Unit
) {
    Surface(
        color = Color.White,
        shadowElevation = 10.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            BottomNavTab(
                icon = Icons.Default.Home,
                label = s.navHome,
                selected = activeTab == MainTab.HOME,
                onClick = { onSelectTab(MainTab.HOME) }
            )
            BottomNavTab(
                icon = Icons.Default.BarChart,
                label = s.navReports,
                selected = activeTab == MainTab.REPORTS,
                onClick = { onSelectTab(MainTab.REPORTS) }
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable(onClick = onNewSaleClick)
            ) {
                Surface(
                    shape = CircleShape,
                    color = ShopColors.PrimaryGreen,
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Add, contentDescription = s.navSale, tint = Color.White, modifier = Modifier.size(28.dp))
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(s.navSale, fontSize = 10.sp, color = ShopColors.PrimaryGreen, fontWeight = FontWeight.SemiBold)
            }
            BottomNavTab(
                icon = Icons.Default.Inventory2,
                label = s.navProducts,
                selected = activeTab == MainTab.PRODUCTS,
                onClick = { onSelectTab(MainTab.PRODUCTS) }
            )
            BottomNavTab(
                icon = Icons.Default.GridView,
                label = s.navMore,
                selected = activeTab == MainTab.MORE,
                onClick = { onSelectTab(MainTab.MORE) }
            )
        }
    }
}

@Composable
private fun BottomNavTab(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val color = if (selected) ShopColors.PrimaryGreen else ShopColors.MutedGray
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            color = color,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}
