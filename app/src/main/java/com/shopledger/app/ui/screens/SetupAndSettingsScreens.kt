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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shopledger.app.data.ShopSnapshot
import com.shopledger.app.model.*
import com.shopledger.app.ui.components.SubScreenTopBar
import com.shopledger.app.ui.components.WhiteCard
import com.shopledger.app.ui.theme.ShopColors
import com.shopledger.app.util.AppStrings
import com.shopledger.app.util.EthiopianCalendarUtil
import com.shopledger.app.util.ReportExporter

@Composable
fun SimpleNameListScreen(
    title: String,
    items: List<Pair<Long, String>>,
    s: AppStrings,
    onBack: () -> Unit,
    onAdd: (String) -> Unit,
    onDelete: (Long) -> Unit
) {
    var text by remember { mutableStateOf("") }
    Scaffold(
        topBar = { SubScreenTopBar(title = title, onBack = onBack) },
        containerColor = ShopColors.Background
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = text, onValueChange = { text = it },
                    placeholder = { Text(title) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (text.isNotBlank()) {
                            onAdd(text)
                            text = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ShopColors.PrimaryGreen)
                ) { Text(s.save) }
            }
            Spacer(Modifier.height(12.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(items, key = { it.first }) { (id, name) ->
                    WhiteCard {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(name, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
                            IconButton(onClick = { onDelete(id) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = ShopColors.MutedGray)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SuppliersScreen(
    snap: ShopSnapshot,
    s: AppStrings,
    onBack: () -> Unit,
    onSaveSupplier: (Supplier) -> Unit,
    onDeleteSupplier: (Long) -> Unit
) {
    val lang = snap.preferences.language
    var showAdd by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            SubScreenTopBar(
                title = s.suppliers,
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(snap.suppliers, key = { it.id }) { sup ->
                WhiteCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sup.name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            if (sup.phone.isNotBlank()) Text(sup.phone, fontSize = 12.sp, color = ShopColors.TextSecondary)
                        }
                        IconButton(onClick = { onDeleteSupplier(sup.id) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = ShopColors.MutedGray)
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(s.suppliers, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(if (lang.code == "am") "ስም" else "Name") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(if (lang.code == "am") "ስልክ" else "Phone") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onSaveSupplier(Supplier(name = name, phone = phone))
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

@Composable
fun UsersRolesScreen(
    snap: ShopSnapshot,
    s: AppStrings,
    onBack: () -> Unit,
    onSaveStaff: (StaffUser) -> Unit,
    onSelectActiveStaff: (String) -> Unit,
    onDeleteStaff: (Long) -> Unit
) {
    val lang = snap.preferences.language
    var showAdd by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            SubScreenTopBar(
                title = s.usersAndRoles,
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showAdd = true }) {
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(snap.staffUsers, key = { it.id }) { u ->
                val isActive = u.name == snap.preferences.activeStaffName
                WhiteCard(onClick = { onSelectActiveStaff(u.name) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(u.name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Text("${u.role.code} ${if (isActive) "• Active" else ""}", fontSize = 12.sp, color = ShopColors.PrimaryGreen)
                        }
                        if (u.id > 1) {
                            IconButton(onClick = { onDeleteStaff(u.id) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = ShopColors.MutedGray)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var role by remember { mutableStateOf(StaffRole.CASHIER) }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(s.usersAndRoles, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(if (lang.code == "am") "የሰራተኛ ስም" else "Staff Name") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StaffRole.entries.forEach { r ->
                            FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r.name, fontSize = 11.sp) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onSaveStaff(StaffUser(name = name, role = role))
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

@Composable
fun ActivityLogScreen(snap: ShopSnapshot, s: AppStrings, onBack: () -> Unit) {
    val lang = snap.preferences.language
    Scaffold(
        topBar = { SubScreenTopBar(title = s.activityLog, onBack = onBack) },
        containerColor = ShopColors.Background
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(snap.activityLogs, key = { it.id }) { log ->
                WhiteCard {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(log.actionType, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = ShopColors.PrimaryGreen)
                            Text(
                                EthiopianCalendarUtil.formatDateTime(log.createdAt, snap.preferences.calendarMode, lang),
                                fontSize = 11.sp,
                                color = ShopColors.TextSecondary
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(log.description, fontSize = 13.sp)
                        Text(log.actorName, fontSize = 11.sp, color = ShopColors.TextSecondary)
                    }
                }
            }
        }
    }
}

@Composable
fun BackupRestoreScreen(
    snap: ShopSnapshot,
    s: AppStrings,
    onBack: () -> Unit,
    onExportJson: suspend () -> String,
    onImportCsv: (String) -> Unit
) {
    val context = LocalContext.current
    val lang = snap.preferences.language
    var csvText by remember { mutableStateOf("") }
    var triggerExport by remember { mutableStateOf(false) }

    LaunchedEffect(triggerExport) {
        if (triggerExport) {
            val json = onExportJson()
            ReportExporter.shareBackupJson(context, json)
            triggerExport = false
        }
    }

    Scaffold(
        topBar = { SubScreenTopBar(title = s.backupAndRestore, onBack = onBack) },
        containerColor = ShopColors.Background
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            WhiteCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (lang.code == "am") "ሙሉ JSON ምትኬ" else "Full Local JSON Backup", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(
                        if (lang.code == "am") "ሁሉንም ዕቃዎች፣ ሽያጮች፣ ደንበኞች እና ወጪዎች ወደ JSON ፋይል ያስቀምጡ።"
                        else "Export all products, sales, customers, capital, and expenses as a JSON file.",
                        fontSize = 13.sp,
                        color = ShopColors.TextSecondary
                    )
                    Button(
                        onClick = { triggerExport = true },
                        colors = ButtonDefaults.buttonColors(containerColor = ShopColors.PrimaryGreen),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (lang.code == "am") "JSON ምትኬ ላክ" else "Export JSON Backup")
                    }
                }
            }

            WhiteCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (lang.code == "am") "ዕቃዎችን በCSV አስገባ" else "Bulk Import Products (CSV)", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(
                        "name,cost,price,qty,unit,barcode",
                        fontSize = 12.sp,
                        color = ShopColors.TextSecondary
                    )
                    OutlinedTextField(
                        value = csvText,
                        onValueChange = { csvText = it },
                        placeholder = { Text("A01,0,150,20,በእ,") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (csvText.isNotBlank()) {
                                onImportCsv(csvText)
                                csvText = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ShopColors.DeepGreen),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (lang.code == "am") "ዕቃዎችን አስገባ" else "Import Products")
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    snap: ShopSnapshot,
    s: AppStrings,
    onBack: () -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onCalendarChange: (CalendarMode) -> Unit,
    onSaveShop: (Shop) -> Unit
) {
    val shop = snap.activeShop
    val lang = snap.preferences.language

    var shopName by remember(shop.id) { mutableStateOf(shop.name) }
    var branchName by remember(shop.id) { mutableStateOf(shop.branchName) }
    var taxType by remember(shop.id) { mutableStateOf(shop.taxType) }
    var taxRate by remember(shop.id) { mutableStateOf(shop.taxRatePercent.toString()) }

    Scaffold(
        topBar = { SubScreenTopBar(title = s.settingsAndProfile, onBack = onBack) },
        containerColor = ShopColors.Background
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                WhiteCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(if (lang.code == "am") "ቋንቋ / Language" else "Language", fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppLanguage.entries.forEach { l ->
                                FilterChip(
                                    selected = snap.preferences.language == l,
                                    onClick = { onLanguageChange(l) },
                                    label = { Text(l.label) }
                                )
                            }
                        }
                        Text(if (lang.code == "am") "ቀን መቁጠሪያ / Calendar" else "Calendar", fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = snap.preferences.calendarMode == CalendarMode.ETHIOPIAN,
                                onClick = { onCalendarChange(CalendarMode.ETHIOPIAN) },
                                label = { Text(if (lang.code == "am") "የኢትዮጵያ (ET)" else "Ethiopian") }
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
                WhiteCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (lang.code == "am") "የሱቅ እና ግብር መረጃ" else "Shop & Tax Profile", fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = shopName, onValueChange = { shopName = it }, label = { Text(if (lang.code == "am") "የሱቅ ስም" else "Shop Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = branchName, onValueChange = { branchName = it }, label = { Text(if (lang.code == "am") "ቅርንጫፍ" else "Branch") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("NONE", "TURNOVER", "VAT").forEach { t ->
                                FilterChip(selected = taxType == t, onClick = { taxType = t }, label = { Text(t, fontSize = 11.sp) })
                            }
                        }
                        OutlinedTextField(
                            value = taxRate, onValueChange = { taxRate = it },
                            label = { Text(if (lang.code == "am") "የግብር መጠን (%)" else "Tax Rate (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                onSaveShop(
                                    shop.copy(
                                        name = shopName.ifBlank { "Main" },
                                        branchName = branchName.ifBlank { "Branch" },
                                        taxType = taxType,
                                        taxRatePercent = taxRate.toDoubleOrNull() ?: 0.0
                                    )
                                )
                                onBack()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ShopColors.PrimaryGreen),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(s.save) }
                    }
                }
            }
        }
    }
}
