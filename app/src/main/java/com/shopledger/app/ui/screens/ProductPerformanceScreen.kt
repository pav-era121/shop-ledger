package com.shopledger.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shopledger.app.data.ShopSnapshot
import com.shopledger.app.model.ProductPerformanceRow
import com.shopledger.app.ui.components.SubScreenTopBar
import com.shopledger.app.ui.components.WhiteCard
import com.shopledger.app.ui.theme.ShopColors
import com.shopledger.app.util.AppStrings
import com.shopledger.app.util.Formatters

@Composable
fun ProductPerformanceScreen(
    snap: ShopSnapshot,
    s: AppStrings,
    startMs: Long,
    endMs: Long,
    onBack: () -> Unit
) {
    val lang = snap.preferences.language
    val hide = snap.preferences.hideAmounts
    var showSlowMovers by remember { mutableStateOf(false) }

    val rows = remember(snap.products, snap.sales, startMs, endMs) {
        val soldMap = mutableMapOf<Long, Pair<Int, Pair<Double, Double>>>() // qty, (rev, cost)
        snap.sales.filter { !it.isVoided && it.createdAt in startMs..endMs }.forEach { sale ->
            sale.items.forEach { item ->
                val cur = soldMap[item.productId]
                val q = (cur?.first ?: 0) + item.quantity
                val r = (cur?.second?.first ?: 0.0) + item.lineTotal
                val c = (cur?.second?.second ?: 0.0) + item.lineCost
                soldMap[item.productId] = q to (r to c)
            }
        }
        snap.products.map { p ->
            val stats = soldMap[p.id]
            val qty = stats?.first ?: 0
            val rev = stats?.second?.first ?: 0.0
            val cost = stats?.second?.second ?: 0.0
            ProductPerformanceRow(
                productId = p.id,
                productName = p.name,
                unitsSold = qty,
                revenue = rev,
                profit = rev - cost,
                currentStock = p.stockQty
            )
        }
    }

    val sorted = remember(rows, showSlowMovers) {
        if (showSlowMovers) {
            rows.sortedWith(compareBy<ProductPerformanceRow> { it.unitsSold }.thenByDescending { it.currentStock })
        } else {
            rows.sortedWith(compareByDescending<ProductPerformanceRow> { it.profit }.thenByDescending { it.unitsSold })
        }
    }

    Scaffold(
        topBar = { SubScreenTopBar(title = s.productPerformance, onBack = onBack) },
        containerColor = ShopColors.Background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !showSlowMovers,
                    onClick = { showSlowMovers = false },
                    label = { Text(if (lang.code == "am") "ምርጥ አትራፊዎች" else "Top Earners") },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = showSlowMovers,
                    onClick = { showSlowMovers = true },
                    label = { Text(if (lang.code == "am") "ቀስ ተንቀሳቃሾች" else "Slow Movers") },
                    modifier = Modifier.weight(1f)
                )
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(sorted, key = { it.productId }) { row ->
                    WhiteCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(row.productName, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                Text(
                                    if (lang.code == "am") "የተሸጠ: ${row.unitsSold} · ክምችት: ${row.currentStock}"
                                    else "Sold: ${row.unitsSold} · In Stock: ${row.currentStock}",
                                    fontSize = 12.sp,
                                    color = ShopColors.TextSecondary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    Formatters.money(row.profit, lang, hide),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = if (row.profit > 0) ShopColors.PrimaryGreen else ShopColors.TextSecondary
                                )
                                Text(
                                    "${s.sales}: ${Formatters.money(row.revenue, lang, hide)}",
                                    fontSize = 11.sp,
                                    color = ShopColors.TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
