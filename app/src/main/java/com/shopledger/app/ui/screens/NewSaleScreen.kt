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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shopledger.app.data.ShopSnapshot
import com.shopledger.app.model.*
import com.shopledger.app.ui.components.SubScreenTopBar
import com.shopledger.app.ui.components.WhiteCard
import com.shopledger.app.ui.theme.ShopColors
import com.shopledger.app.util.AppStrings
import com.shopledger.app.util.Formatters

@Composable
fun NewSaleScreen(
    snap: ShopSnapshot,
    s: AppStrings,
    onBack: () -> Unit,
    onCompleteSale: (
        items: List<SaleItem>,
        method: PaymentMethod,
        customerId: Long?,
        customerLabel: String,
        discount: Double,
        note: String
    ) -> Unit,
    onQuickAddCustomer: (String, String) -> Unit
) {
    val lang = snap.preferences.language
    var query by remember { mutableStateOf("") }
    val cart = remember { mutableStateMapOf<Long, Int>() }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var selectedCustomer by remember { mutableStateOf<Customer?>(null) }
    var walkInLabel by remember { mutableStateOf("") }
    var discountText by remember { mutableStateOf("") }
    var showCustomerPicker by remember { mutableStateOf(false) }

    val filteredProducts = remember(snap.products, query) {
        snap.products.filter {
            query.isBlank() ||
                it.name.contains(query, ignoreCase = true) ||
                it.barcode.contains(query, ignoreCase = true)
        }
    }

    val cartItems = remember(cart.toMap(), snap.products) {
        cart.entries.mapNotNull { (productId, qty) ->
            val p = snap.products.firstOrNull { it.id == productId } ?: return@mapNotNull null
            if (qty <= 0) null
            else SaleItem(
                productId = p.id,
                productName = p.name,
                quantity = qty,
                unitPrice = p.sellingPrice,
                unitCost = p.costPrice
            )
        }
    }

    val subtotal = cartItems.sumOf { it.lineTotal }
    val discount = (discountText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, subtotal)
    val taxRate = if (snap.activeShop.taxType != "NONE") snap.activeShop.taxRatePercent / 100.0 else 0.0
    val taxAmount = (subtotal - discount) * taxRate
    val total = (subtotal - discount + taxAmount).coerceAtLeast(0.0)

    Scaffold(
        topBar = {
            SubScreenTopBar(title = s.newSale, onBack = onBack)
        },
        containerColor = ShopColors.Background,
        bottomBar = {
            Surface(
                color = Color.White,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, ShopColors.Border)
            ) {
                Column(modifier = Modifier.padding(14.dp).navigationBarsPadding()) {
                    // Payment Method Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            PaymentMethod.CASH to s.cash,
                            PaymentMethod.CREDIT to s.credit,
                            PaymentMethod.BANK to s.bank
                        ).forEach { (m, label) ->
                            val selected = paymentMethod == m
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) ShopColors.DeepGreen else ShopColors.Background,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { paymentMethod = m }
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        color = if (selected) Color.White else ShopColors.TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // Customer + Discount Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { showCustomerPicker = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = selectedCustomer?.name ?: walkInLabel.ifBlank { s.walkInCustomer },
                                maxLines = 1
                            )
                        }
                        OutlinedTextField(
                            value = discountText,
                            onValueChange = { discountText = it },
                            placeholder = { Text(s.discount, fontSize = 12.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.width(110.dp)
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Button(
                        onClick = {
                            if (cartItems.isNotEmpty()) {
                                val label = selectedCustomer?.name ?: walkInLabel.ifBlank { s.walkInCustomer }
                                onCompleteSale(
                                    cartItems,
                                    paymentMethod,
                                    selectedCustomer?.id,
                                    label,
                                    discount,
                                    ""
                                )
                            }
                        },
                        enabled = cartItems.isNotEmpty() && (paymentMethod != PaymentMethod.CREDIT || selectedCustomer != null),
                        colors = ButtonDefaults.buttonColors(containerColor = ShopColors.PrimaryGreen),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text(
                            text = if (paymentMethod == PaymentMethod.CREDIT && selectedCustomer == null) {
                                s.selectCustomer
                            } else {
                                "${s.completeSale} · ${Formatters.money(total, lang)}"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(s.searchProducts) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (cartItems.isNotEmpty()) {
                item {
                    WhiteCard {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "${s.navSale} (${cartItems.sumOf { it.quantity }} ${s.itemsCountSuffix})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = ShopColors.DeepGreen
                            )
                            cartItems.forEach { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(item.productName, modifier = Modifier.weight(1f), fontSize = 13.sp)
                                    IconButton(
                                        onClick = {
                                            val cur = cart[item.productId] ?: 0
                                            if (cur <= 1) cart.remove(item.productId) else cart[item.productId] = cur - 1
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) { Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    Text("${item.quantity}", fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp))
                                    IconButton(
                                        onClick = { cart[item.productId] = (cart[item.productId] ?: 0) + 1 },
                                        modifier = Modifier.size(28.dp)
                                    ) { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        Formatters.money(item.lineTotal, lang),
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                            if (taxAmount > 0) {
                                Text(
                                    "${s.tax}: ${Formatters.money(taxAmount, lang)}",
                                    fontSize = 12.sp,
                                    color = ShopColors.TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            items(filteredProducts, key = { it.id }) { p ->
                val inCart = cart[p.id] ?: 0
                WhiteCard(onClick = {
                    cart[p.id] = inCart + 1
                }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(
                                "${Formatters.money(p.sellingPrice, lang)} · ${p.stockQty} ${p.unit}",
                                fontSize = 12.sp,
                                color = if (p.stockQty <= 0) ShopColors.DangerRed else ShopColors.TextSecondary
                            )
                        }
                        if (inCart > 0) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ShopColors.PrimaryGreen
                            ) {
                                Text(
                                    text = "×$inCart",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        } else {
                            Icon(Icons.Default.AddCircleOutline, contentDescription = null, tint = ShopColors.PrimaryGreen)
                        }
                    }
                }
            }
        }
    }

    if (showCustomerPicker) {
        var newName by remember { mutableStateOf("") }
        var newPhone by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCustomerPicker = false },
            title = { Text(s.selectCustomer, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            selectedCustomer = null
                            showCustomerPicker = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(s.walkInCustomer) }

                    OutlinedTextField(
                        value = walkInLabel,
                        onValueChange = { walkInLabel = it; selectedCustomer = null },
                        label = { Text(if (lang.code == "am") "የደንበኛ ስልክ / ማስታወሻ" else "Walk-in Phone / Note") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    HorizontalDivider()
                    snap.customers.take(8).forEach { cust ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedCustomer = cust
                                    showCustomerPicker = false
                                }
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${cust.name} ${cust.phone}", fontSize = 13.sp)
                            if (cust.creditBalance > 0) {
                                Text(Formatters.money(cust.creditBalance, lang), fontSize = 12.sp, color = ShopColors.Amber)
                            }
                        }
                    }

                    HorizontalDivider()
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newName,
                            onValueChange = { newName = it },
                            placeholder = { Text(if (lang.code == "am") "አዲስ ስም" else "New name", fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = newPhone,
                            onValueChange = { newPhone = it },
                            placeholder = { Text("+251...", fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            if (newName.isNotBlank()) {
                                onQuickAddCustomer(newName, newPhone)
                                newName = ""; newPhone = ""
                            }
                        }) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null, tint = ShopColors.PrimaryGreen)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCustomerPicker = false }) { Text(s.save) }
            }
        )
    }
}
