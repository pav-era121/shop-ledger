package com.shopledger.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shopledger.app.data.ShopSnapshot
import com.shopledger.app.model.Product
import com.shopledger.app.ui.components.WhiteCard
import com.shopledger.app.ui.theme.ShopColors
import com.shopledger.app.util.AppStrings
import com.shopledger.app.util.Formatters

@Composable
fun ProductsScreen(
    snap: ShopSnapshot,
    s: AppStrings,
    onSaveProduct: (Product) -> Unit,
    onDeleteProduct: (Long) -> Unit,
    onOpenStockCount: () -> Unit
) {
    val lang = snap.preferences.language
    val hide = snap.preferences.hideAmounts

    var query by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("ALL") } // ALL, LOW_STOCK, TOP_VALUE
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var showEditDialog by remember { mutableStateOf(false) }

    val filtered = remember(snap.products, query, filterMode, selectedCategoryId) {
        snap.products.filter { p ->
            val matchesQuery = query.isBlank() ||
                p.name.contains(query, ignoreCase = true) ||
                p.barcode.contains(query, ignoreCase = true) ||
                p.sku.contains(query, ignoreCase = true)
            val matchesFilter = when (filterMode) {
                "LOW_STOCK" -> p.isLowStock
                else -> true
            }
            val matchesCat = selectedCategoryId == null || p.categoryId == selectedCategoryId
            matchesQuery && matchesFilter && matchesCat
        }
    }

    val totalValue = snap.products.sumOf { it.stockCostValue }
    val lowStockCount = snap.products.count { it.isLowStock }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ShopColors.Background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Search bar
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(s.searchProducts, fontSize = 14.sp, color = ShopColors.MutedGray) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = ShopColors.MutedGray) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, contentDescription = null)
                            }
                        } else {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = ShopColors.PrimaryGreen)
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

            // Filter & Stock Count chips
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChipButton(
                        label = if (filterMode == "LOW_STOCK") "${s.lowStock} ($lowStockCount)" else s.allItems,
                        selected = filterMode != "ALL",
                        onClick = { filterMode = if (filterMode == "ALL") "LOW_STOCK" else "ALL" }
                    )
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, ShopColors.Border),
                        modifier = Modifier.clickable(onClick = onOpenStockCount)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.Checklist,
                                contentDescription = null,
                                tint = ShopColors.PrimaryGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(s.stockCount, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    FilledTonalButton(
                        onClick = {
                            editingProduct = Product(shopId = snap.activeShop.id, name = "")
                            showEditDialog = true
                        },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = ShopColors.PrimaryGreen,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (lang.code == "am") "ጨምር" else "Add", fontSize = 13.sp)
                    }
                }
            }

            // Summary KPI cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    WhiteCard(modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(s.totalStockValue, fontSize = 12.sp, color = ShopColors.TextSecondary)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                Formatters.money(totalValue, lang, hide),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "${snap.products.size} ${s.itemsCountSuffix}",
                                fontSize = 11.sp,
                                color = ShopColors.TextSecondary
                            )
                        }
                    }
                    WhiteCard(modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(s.lowStock, fontSize = 12.sp, color = ShopColors.TextSecondary)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "$lowStockCount ${s.itemsCountSuffix}",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (lowStockCount > 0) ShopColors.Amber else ShopColors.TextPrimary
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                if (lowStockCount == 0) s.allHealthy else s.needsAttention,
                                fontSize = 11.sp,
                                color = ShopColors.TextSecondary
                            )
                        }
                    }
                }
            }

            // Product rows
            items(filtered, key = { it.id }) { product ->
                WhiteCard(onClick = {
                    editingProduct = product
                    showEditDialog = true
                }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = product.name,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ShopColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "${s.costLabel} ${Formatters.numberOnly(product.costPrice, hide)} · ${s.priceLabel} ${Formatters.money(product.sellingPrice, lang, hide)}",
                                fontSize = 12.sp,
                                color = ShopColors.TextSecondary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${product.stockQty}",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (product.isLowStock) ShopColors.Amber else ShopColors.TextPrimary
                            )
                            Text(
                                text = product.unit,
                                fontSize = 11.sp,
                                color = ShopColors.TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog && editingProduct != null) {
        ProductEditorDialog(
            initial = editingProduct!!,
            snap = snap,
            s = s,
            onDismiss = { showEditDialog = false },
            onSave = {
                onSaveProduct(it)
                showEditDialog = false
            },
            onDelete = if (editingProduct!!.id > 0) {
                {
                    onDeleteProduct(editingProduct!!.id)
                    showEditDialog = false
                }
            } else null
        )
    }
}

@Composable
private fun FilterChipButton(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (selected) ShopColors.DeepGreen else Color.White,
        border = BorderStroke(1.dp, if (selected) ShopColors.DeepGreen else ShopColors.Border),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else ShopColors.TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
fun ProductEditorDialog(
    initial: Product,
    snap: ShopSnapshot,
    s: AppStrings,
    onDismiss: () -> Unit,
    onSave: (Product) -> Unit,
    onDelete: (() -> Unit)?
) {
    var name by remember { mutableStateOf(initial.name) }
    var barcode by remember { mutableStateOf(initial.barcode) }
    var costText by remember { mutableStateOf(if (initial.id > 0) initial.costPrice.toString() else "") }
    var priceText by remember { mutableStateOf(if (initial.id > 0) initial.sellingPrice.toString() else "") }
    var qtyText by remember { mutableStateOf(if (initial.id > 0) initial.stockQty.toString() else "") }
    var thresholdText by remember { mutableStateOf(initial.lowStockThreshold.toString()) }
    var unit by remember { mutableStateOf(initial.unit.ifBlank { "በእ" }) }
    var categoryId by remember { mutableStateOf(initial.categoryId) }
    var brandId by remember { mutableStateOf(initial.brandId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initial.id > 0) s.editProduct else s.addProduct,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(s.productName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = barcode,
                    onValueChange = { barcode = it },
                    label = { Text(s.barcodeSku) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = costText,
                        onValueChange = { costText = it },
                        label = { Text(s.costPrice) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text(s.sellingPrice) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it },
                        label = { Text(s.quantity) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text(s.unit) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = thresholdText,
                    onValueChange = { thresholdText = it },
                    label = { Text(s.lowStockThreshold) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (snap.categories.isNotEmpty()) {
                    var expanded by remember { mutableStateOf(false) }
                    val selectedName = snap.categories.firstOrNull { it.id == categoryId }?.name ?: s.categories
                    Box {
                        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(selectedName)
                        }
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            DropdownMenuItem(text = { Text(s.allItems) }, onClick = { categoryId = null; expanded = false })
                            snap.categories.forEach { cat ->
                                DropdownMenuItem(text = { Text(cat.name) }, onClick = { categoryId = cat.id; expanded = false })
                            }
                        }
                    }
                }
                if (snap.brands.isNotEmpty()) {
                    var expanded by remember { mutableStateOf(false) }
                    val selectedName = snap.brands.firstOrNull { it.id == brandId }?.name ?: s.brands
                    Box {
                        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(selectedName)
                        }
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            DropdownMenuItem(text = { Text(s.allItems) }, onClick = { brandId = null; expanded = false })
                            snap.brands.forEach { b ->
                                DropdownMenuItem(text = { Text(b.name) }, onClick = { brandId = b.id; expanded = false })
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            initial.copy(
                                name = name.trim(),
                                barcode = barcode.trim(),
                                costPrice = costText.toDoubleOrNull() ?: 0.0,
                                sellingPrice = priceText.toDoubleOrNull() ?: 0.0,
                                stockQty = qtyText.toIntOrNull() ?: 0,
                                lowStockThreshold = thresholdText.toIntOrNull() ?: 5,
                                unit = unit.ifBlank { "በእ" },
                                categoryId = categoryId,
                                brandId = brandId
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ShopColors.PrimaryGreen)
            ) {
                Text(s.save)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (onDelete != null) {
                    TextButton(onClick = onDelete, colors = ButtonDefaults.textButtonColors(contentColor = ShopColors.DangerRed)) {
                        Text(s.delete)
                    }
                }
                TextButton(onClick = onDismiss) { Text(s.cancel) }
            }
        }
    )
}
