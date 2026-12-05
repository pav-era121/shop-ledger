package com.shopledger.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shopledger.app.model.AppLanguage
import com.shopledger.app.model.Sale
import com.shopledger.app.ui.theme.ShopColors
import com.shopledger.app.util.AppStrings
import com.shopledger.app.util.EthiopianCalendarUtil
import com.shopledger.app.util.Formatters

@Composable
fun SaleReceiptDialog(
    sale: Sale,
    s: AppStrings,
    lang: AppLanguage,
    calendarMode: com.shopledger.app.model.CalendarMode,
    onDismiss: () -> Unit,
    onVoidSale: (Long, String) -> Unit
) {
    var voidReason by remember { mutableStateOf("") }
    var confirmingVoid by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "${s.receipt} #${sale.id}" + if (sale.isVoided) " (${s.voided})" else "",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "${sale.customerLabel} · ${EthiopianCalendarUtil.formatDateTime(sale.createdAt, calendarMode, lang)}",
                    fontSize = 12.sp,
                    color = ShopColors.TextSecondary
                )
                HorizontalDivider()
                sale.items.forEach { item ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${item.productName} ×${item.quantity}", fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Text(Formatters.money(item.lineTotal, lang), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
                HorizontalDivider()
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(s.total, fontWeight = FontWeight.Bold)
                    Text(Formatters.money(sale.totalAmount, lang), fontWeight = FontWeight.Bold, color = ShopColors.PrimaryGreen)
                }
                if (confirmingVoid && !sale.isVoided) {
                    OutlinedTextField(
                        value = voidReason,
                        onValueChange = { voidReason = it },
                        label = { Text(if (lang == AppLanguage.AMHARIC) "የመሰረዣ ምክንያት" else "Void reason") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            if (!sale.isVoided) {
                if (!confirmingVoid) {
                    TextButton(
                        onClick = { confirmingVoid = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = ShopColors.DangerRed)
                    ) { Text(s.voidSale) }
                } else {
                    Button(
                        onClick = {
                            onVoidSale(sale.id, voidReason)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ShopColors.DangerRed)
                    ) { Text(s.confirm) }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        }
    )
}
