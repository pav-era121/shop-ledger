package com.shopledger.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shopledger.app.data.ShopRepository
import com.shopledger.app.data.ShopSnapshot
import com.shopledger.app.model.*
import com.shopledger.app.ui.components.SubScreenTopBar
import com.shopledger.app.ui.components.WhiteCard
import com.shopledger.app.ui.theme.ShopColors
import com.shopledger.app.util.AppStrings
import com.shopledger.app.util.EthiopianCalendarUtil
import com.shopledger.app.util.Formatters

// 1. Customers & Credit Screen
@Composable
fun CustomersScreen(
    snap: ShopSnapshot,
    s: AppStrings,
    onBack: () -> Unit,
    onAddCustomer: (Customer) -> Unit,
    onRecordPayment: (Long, Double, PaymentMethod, String) -> Unit
) {
    val lang = snap.preferences.language
    val hide = snap.preferences.hideAmounts
    var showAddDialog by remember { mutableStateOf(false) }
    var payingCustomer by remember { mutableStateOf<Customer?>(null) }

    val totalDebt = snap.customers.sumOf { it.creditBalance }

    Scaffold(
        topBar = {
            SubScreenTopBar(
                title = s.customersAndCredit,
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showAddDialog = true }) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null, tint = Color.White)
                    }
                }
            )
        },
        containerColor = ShopColors.Background
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                WhiteCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(s.unpaidCredit, fontSize = 12.sp, color = ShopColors.TextSecondary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            Formatters.money(totalDebt, lang, hide),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (totalDebt > 0) ShopColors.Amber else ShopColors.PrimaryGreen
                        )
                    }
                }
            }
            items(snap.customers, key = { it.id }) { cust ->
                WhiteCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cust.name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            if (cust.phone.isNotBlank()) {
                                Text(cust.phone, fontSize = 12.sp, color = ShopColors.TextSecondary)
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                Formatters.money(cust.creditBalance, lang, hide),
                                fontWeight = FontWeight.Bold,
                                color = if (cust.creditBalance > 0) ShopColors.Amber else ShopColors.PrimaryGreen
                            )
                            if (cust.creditBalance > 0) {
                                TextButton(onClick = { payingCustomer = cust }) {
                                    Text(s.payment, fontSize = 12.sp, color = ShopColors.PrimaryGreen)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var openingDebt by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(if (lang.code == "am") "አዲስ ደንበኛ" else "Add Customer", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(if (lang.code == "am") "ስም" else "Name") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(if (lang.code == "am") "ስልክ" else "Phone") }, singleLine = true)
                    OutlinedTextField(
                        value = openingDebt, onValueChange = { openingDebt = it },
                        label = { Text(if (lang.code == "am") "ቀሪ ዱቤ (አማራጭ)" else "Opening Debt (Optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onAddCustomer(Customer(name = name, phone = phone, creditBalance = openingDebt.toDoubleOrNull() ?: 0.0))
                            showAddDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ShopColors.PrimaryGreen)
                ) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text(s.cancel) } }
        )
    }

    if (payingCustomer != null) {
        var amount by remember { mutableStateOf(payingCustomer!!.creditBalance.toString()) }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { payingCustomer = null },
            title = { Text("${s.payment} · ${payingCustomer!!.name}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amount, onValueChange = { amount = it },
                        label = { Text(if (lang.code == "am") "የሚከፈል መጠን (ብር)" else "Amount (ETB)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text(if (lang.code == "am") "ማስታወሻ" else "Note") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amount.toDoubleOrNull() ?: 0.0
                        if (amt > 0) {
                            onRecordPayment(payingCustomer!!.id, amt, PaymentMethod.CASH, note)
                            payingCustomer = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ShopColors.PrimaryGreen)
                ) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { payingCustomer = null }) { Text(s.cancel) } }
        )
    }
}

// 2. Sales History Screen
@Composable
fun SalesHistoryScreen(
    snap: ShopSnapshot,
    s: AppStrings,
    onBack: () -> Unit,
    onSaleClick: (Sale) -> Unit
) {
    val lang = snap.preferences.language
    val hide = snap.preferences.hideAmounts
    Scaffold(
        topBar = { SubScreenTopBar(title = s.salesHistory, onBack = onBack) },
        containerColor = ShopColors.Background
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(snap.sales, key = { it.id }) { sale ->
                SaleRowCard(sale = sale, s = s, lang = lang, hide = hide) { onSaleClick(sale) }
            }
        }
    }
}

// 3. Expenses Screen (Unlocked!)
@Composable
fun ExpensesScreen(
    snap: ShopSnapshot,
    s: AppStrings,
    onBack: () -> Unit,
    onAddExpense: (ExpenseCategory, String, Double, String) -> Unit,
    onDeleteExpense: (Long) -> Unit
) {
    val lang = snap.preferences.language
    val hide = snap.preferences.hideAmounts
    var showAdd by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            SubScreenTopBar(
                title = s.expenses,
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showAdd = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = Color.White)
                    }
                }
            )
        },
        containerColor = ShopColors.Background
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                WhiteCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(s.totalExpenses, fontSize = 12.sp, color = ShopColors.TextSecondary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            Formatters.money(snap.expenses.sumOf { it.amount }, lang, hide),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            items(snap.expenses, key = { it.id }) { exp ->
                WhiteCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(exp.title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Text(
                                "${s.expenseCategoryLabel(exp.category)} · ${EthiopianCalendarUtil.formatDateTime(exp.createdAt, snap.preferences.calendarMode, lang)}",
                                fontSize = 12.sp,
                                color = ShopColors.TextSecondary
                            )
                        }
                        Text(
                            Formatters.money(exp.amount, lang, hide),
                            fontWeight = FontWeight.Bold,
                            color = ShopColors.DangerRed
                        )
                        IconButton(onClick = { onDeleteExpense(exp.id) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = ShopColors.MutedGray)
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var category by remember { mutableStateOf(ExpenseCategory.OTHER) }
        var title by remember { mutableStateOf("") }
        var amount by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        var expanded by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(s.expense, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box {
                        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(s.expenseCategoryLabel(category))
                        }
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            ExpenseCategory.entries.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(s.expenseCategoryLabel(cat)) },
                                    onClick = { category = cat; expanded = false }
                                )
                            }
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(if (lang.code == "am") "መግለጫ" else "Title") }, singleLine = true)
                    OutlinedTextField(
                        value = amount, onValueChange = { amount = it },
                        label = { Text(if (lang.code == "am") "መጠን (ብር)" else "Amount (ETB)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text(if (lang.code == "am") "ማስታወሻ" else "Note") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amount.toDoubleOrNull() ?: 0.0
                        if (title.isNotBlank() && amt > 0) {
                            onAddExpense(category, title, amt, note)
                            showAdd = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ShopColors.PrimaryGreen)
                ) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(s.cancel) } }
        )
    }
}

// 4. Purchases / Stock-In Screen (Unlocked!)
@Composable
fun PurchasesScreen(
    snap: ShopSnapshot,
    s: AppStrings,
    onBack: () -> Unit,
    onRecordPurchase: (Long?, String, List<PurchaseItem>, Double, String) -> Unit
) {
    val lang = snap.preferences.language
    val hide = snap.preferences.hideAmounts
    var showNew by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            SubScreenTopBar(
                title = s.purchases,
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showNew = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = Color.White)
                    }
                }
            )
        },
        containerColor = ShopColors.Background
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(snap.purchases, key = { it.id }) { p ->
                WhiteCard {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(p.supplierName, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Text(Formatters.money(p.totalAmount, lang, hide), fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${p.items.sumOf { it.quantity }} ${s.itemsCountSuffix} · ${EthiopianCalendarUtil.formatDateTime(p.createdAt, snap.preferences.calendarMode, lang)}",
                            fontSize = 12.sp,
                            color = ShopColors.TextSecondary
                        )
                    }
                }
            }
        }
    }

    if (showNew) {
        var selectedProduct by remember { mutableStateOf(snap.products.firstOrNull()) }
        var selectedSupplier by remember { mutableStateOf(snap.suppliers.firstOrNull()) }
        var qtyText by remember { mutableStateOf("10") }
        var costText by remember { mutableStateOf(selectedProduct?.costPrice?.toString() ?: "0") }
        var prodMenu by remember { mutableStateOf(false) }
        var supMenu by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showNew = false },
            title = { Text(s.purchases, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box {
                        OutlinedButton(onClick = { prodMenu = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(selectedProduct?.name ?: s.products)
                        }
                        DropdownMenu(expanded = prodMenu, onDismissRequest = { prodMenu = false }) {
                            snap.products.forEach { prod ->
                                DropdownMenuItem(
                                    text = { Text("${prod.name} (${prod.stockQty})") },
                                    onClick = {
                                        selectedProduct = prod
                                        costText = prod.costPrice.toString()
                                        prodMenu = false
                                    }
                                )
                            }
                        }
                    }
                    Box {
                        OutlinedButton(onClick = { supMenu = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(selectedSupplier?.name ?: s.suppliers)
                        }
                        DropdownMenu(expanded = supMenu, onDismissRequest = { supMenu = false }) {
                            snap.suppliers.forEach { sup ->
                                DropdownMenuItem(
                                    text = { Text(sup.name) },
                                    onClick = { selectedSupplier = sup; supMenu = false }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = qtyText, onValueChange = { qtyText = it },
                        label = { Text(s.quantity) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = costText, onValueChange = { costText = it },
                        label = { Text(s.costPrice) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val p = selectedProduct ?: return@Button
                        val qty = qtyText.toIntOrNull() ?: 0
                        val cost = costText.toDoubleOrNull() ?: 0.0
                        if (qty > 0) {
                            val item = PurchaseItem(productId = p.id, productName = p.name, quantity = qty, unitCost = cost)
                            onRecordPurchase(
                                selectedSupplier?.id,
                                selectedSupplier?.name ?: "General",
                                listOf(item),
                                item.lineTotal,
                                ""
                            )
                            showNew = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ShopColors.PrimaryGreen)
                ) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showNew = false }) { Text(s.cancel) } }
        )
    }
}

// 5. Stock Count Screen (Unlocked!)
@Composable
fun StockCountScreen(
    snap: ShopSnapshot,
    s: AppStrings,
    onBack: () -> Unit,
    onSubmitCount: (List<StockCountItem>, String, Boolean) -> Unit
) {
    val lang = snap.preferences.language
    val counts = remember(snap.products) {
        mutableStateMapOf<Long, String>().apply {
            snap.products.forEach { put(it.id, it.stockQty.toString()) }
        }
    }
    var note by remember { mutableStateOf("") }

    Scaffold(
        topBar = { SubScreenTopBar(title = s.stockCount, onBack = onBack) },
        containerColor = ShopColors.Background,
        bottomBar = {
            Surface(color = Color.White, shadowElevation = 6.dp) {
                Column(modifier = Modifier.padding(14.dp).navigationBarsPadding()) {
                    OutlinedTextField(
                        value = note, onValueChange = { note = it },
                        placeholder = { Text(if (lang.code == "am") "የቆጠራ ማስታወሻ..." else "Audit note...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val items = snap.products.map { p ->
                                val counted = counts[p.id]?.toIntOrNull() ?: p.stockQty
                                StockCountItem(
                                    productId = p.id,
                                    productName = p.name,
                                    systemQty = p.stockQty,
                                    countedQty = counted,
                                    unitCost = p.costPrice
                                )
                            }
                            onSubmitCount(items, note, true)
                            onBack()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ShopColors.PrimaryGreen),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(if (lang.code == "am") "ቆጠራ አረጋግጥ እና ክምችት አዘምን" else "Confirm & Apply Stock Count", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(snap.products, key = { it.id }) { p ->
                val counted = counts[p.id]?.toIntOrNull() ?: p.stockQty
                val diff = counted - p.stockQty
                WhiteCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(
                                if (lang.code == "am") "ስርዓት: ${p.stockQty} · ልዩነት: ${if (diff >= 0) "+$diff" else "$diff"}"
                                else "System: ${p.stockQty} · Diff: ${if (diff >= 0) "+$diff" else "$diff"}",
                                fontSize = 12.sp,
                                color = if (diff == 0) ShopColors.TextSecondary else ShopColors.Amber
                            )
                        }
                        OutlinedTextField(
                            value = counts[p.id] ?: p.stockQty.toString(),
                            onValueChange = { counts[p.id] = it },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.width(88.dp)
                        )
                    }
                }
            }
        }
    }
}

// 6. Capital & Finance Screen (Unlocked!)
@Composable
fun CapitalFinanceScreen(
    snap: ShopSnapshot,
    s: AppStrings,
    onBack: () -> Unit,
    onAddEntry: (CapitalType, String, Double, String) -> Unit
) {
    val lang = snap.preferences.language
    val hide = snap.preferences.hideAmounts
    var showAdd by remember { mutableStateOf(false) }

    val netCapital = snap.capitalEntries.sumOf { if (it.type == CapitalType.DEPOSIT) it.amount else -it.amount }
    val stockCostVal = snap.products.sumOf { it.stockCostValue }

    Scaffold(
        topBar = {
            SubScreenTopBar(
                title = s.capitalAndFinance,
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showAdd = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = Color.White)
                    }
                }
            )
        },
        containerColor = ShopColors.Background
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                WhiteCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(s.capital, fontSize = 12.sp, color = ShopColors.TextSecondary)
                        Text(Formatters.money(netCapital, lang, hide), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = ShopColors.PrimaryGreen)
                        Text("${s.stockValue}: ${Formatters.money(stockCostVal, lang, hide)}", fontSize = 13.sp, color = ShopColors.TextSecondary)
                    }
                }
            }
            items(snap.capitalEntries, key = { it.id }) { cap ->
                WhiteCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cap.source, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Text(
                                EthiopianCalendarUtil.formatDateTime(cap.createdAt, snap.preferences.calendarMode, lang),
                                fontSize = 12.sp,
                                color = ShopColors.TextSecondary
                            )
                        }
                        Text(
                            (if (cap.type == CapitalType.DEPOSIT) "+" else "-") + Formatters.money(cap.amount, lang, hide),
                            fontWeight = FontWeight.Bold,
                            color = if (cap.type == CapitalType.DEPOSIT) ShopColors.PrimaryGreen else ShopColors.DangerRed
                        )
                    }
                }
            }
        }
    }

    if (showAdd) {
        var type by remember { mutableStateOf(CapitalType.DEPOSIT) }
        var source by remember { mutableStateOf("") }
        var amount by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(s.capitalAndFinance, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = type == CapitalType.DEPOSIT,
                            onClick = { type = CapitalType.DEPOSIT },
                            label = { Text(if (lang.code == "am") "ተጨማሪ ካፒታል" else "Deposit") }
                        )
                        FilterChip(
                            selected = type == CapitalType.WITHDRAWAL,
                            onClick = { type = CapitalType.WITHDRAWAL },
                            label = { Text(if (lang.code == "am") "ወጪ / ማውጣት" else "Withdrawal") }
                        )
                    }
                    OutlinedTextField(value = source, onValueChange = { source = it }, label = { Text(if (lang.code == "am") "ምንጭ" else "Source") }, singleLine = true)
                    OutlinedTextField(
                        value = amount, onValueChange = { amount = it },
                        label = { Text(if (lang.code == "am") "መጠን (ብር)" else "Amount (ETB)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text(if (lang.code == "am") "ማስታወሻ" else "Note") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amount.toDoubleOrNull() ?: 0.0
                        if (source.isNotBlank() && amt > 0) {
                            onAddEntry(type, source, amt, note)
                            showAdd = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ShopColors.PrimaryGreen)
                ) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(s.cancel) } }
        )
    }
}

// 7. Close Shift Screen (Unlocked!)
@Composable
fun CloseShiftScreen(
    snap: ShopSnapshot,
    repo: ShopRepository,
    s: AppStrings,
    onBack: () -> Unit,
    onCloseShift: (Double, Double, String) -> Unit
) {
    val lang = snap.preferences.language
    val hide = snap.preferences.hideAmounts
    val current = remember(snap) { repo.computeCurrentShiftTotals(snap) }

    var countedText by remember { mutableStateOf(current?.expectedCash?.toString() ?: "0") }
    var nextOpeningText by remember { mutableStateOf("0") }
    var note by remember { mutableStateOf("") }

    Scaffold(
        topBar = { SubScreenTopBar(title = s.closeShift, onBack = onBack) },
        containerColor = ShopColors.Background
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (current != null) {
                WhiteCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${if (lang.code == "am") "የፈረቃ ማጠቃለያ" else "Current Shift"} #${current.id}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        RowSummary(if (lang.code == "am") "መክፈቻ ጥሬ ገንዘብ" else "Opening Cash", Formatters.money(current.openingCash, lang, hide))
                        RowSummary("${s.cash} ${s.sales}", Formatters.money(current.totalCashSales, lang, hide))
                        RowSummary("${s.credit} ${s.sales}", Formatters.money(current.totalCreditSales, lang, hide))
                        RowSummary("${s.credit} ${s.payment}", Formatters.money(current.totalCreditPayments, lang, hide))
                        RowSummary(s.expenses, Formatters.money(current.totalExpenses, lang, hide))
                        HorizontalDivider(color = ShopColors.Border)
                        RowSummary(if (lang.code == "am") "የሚጠበቅ ጥሬ ገንዘብ" else "Expected Cash", Formatters.money(current.expectedCash, lang, hide))
                    }
                }

                OutlinedTextField(
                    value = countedText, onValueChange = { countedText = it },
                    label = { Text(if (lang.code == "am") "በመሳቢያ የተቆጠረ ጥሬ ገንዘብ (ብር)" else "Counted Cash in Drawer (ETB)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nextOpeningText, onValueChange = { nextOpeningText = it },
                    label = { Text(if (lang.code == "am") "ለቀጣዩ ፈረቃ የሚቀር መክፈቻ (ብር)" else "Next Shift Opening Float (ETB)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note, onValueChange = { note = it },
                    label = { Text(if (lang.code == "am") "ማስታወሻ" else "Note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        onCloseShift(
                            countedText.toDoubleOrNull() ?: 0.0,
                            nextOpeningText.toDoubleOrNull() ?: 0.0,
                            note
                        )
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ShopColors.PrimaryGreen),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(s.closeShift, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun RowSummary(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 14.sp, color = ShopColors.TextSecondary)
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

// 8. Shift History Screen (Unlocked!)
@Composable
fun ShiftHistoryScreen(
    snap: ShopSnapshot,
    s: AppStrings,
    onBack: () -> Unit
) {
    val lang = snap.preferences.language
    val hide = snap.preferences.hideAmounts

    Scaffold(
        topBar = { SubScreenTopBar(title = s.shiftHistory, onBack = onBack) },
        containerColor = ShopColors.Background
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(snap.shifts, key = { it.id }) { shift ->
                WhiteCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("#${shift.id} · ${shift.openedBy} (${shift.status})", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            if (shift.status == "CLOSED") {
                                val diff = shift.variance
                                Text(
                                    (if (diff >= 0) "+" else "") + Formatters.money(diff, lang, hide),
                                    fontWeight = FontWeight.Bold,
                                    color = if (diff == 0.0) ShopColors.PrimaryGreen else ShopColors.Amber
                                )
                            }
                        }
                        Text(
                            EthiopianCalendarUtil.formatDateTime(shift.openedAt, snap.preferences.calendarMode, lang),
                            fontSize = 12.sp,
                            color = ShopColors.TextSecondary
                        )
                        if (shift.status == "CLOSED") {
                            Text(
                                "${if (lang.code == "am") "የሚጠበቅ" else "Expected"}: ${Formatters.money(shift.expectedCash, lang, hide)} · ${if (lang.code == "am") "የተቆጠረ" else "Counted"}: ${Formatters.money(shift.countedCash, lang, hide)}",
                                fontSize = 12.sp,
                                color = ShopColors.TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
