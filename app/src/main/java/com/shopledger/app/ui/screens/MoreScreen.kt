package com.shopledger.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shopledger.app.ui.components.SoftIconBox
import com.shopledger.app.ui.components.WhiteCard
import com.shopledger.app.ui.theme.ShopColors
import com.shopledger.app.util.AppStrings

enum class SubRoute {
    NONE,
    NEW_SALE,
    CUSTOMERS,
    STOCK_COUNT,
    SALES_HISTORY,
    EXPENSES,
    PURCHASES,
    CLOSE_SHIFT,
    SHIFT_HISTORY,
    CATEGORIES,
    BRANDS,
    SUPPLIERS,
    USERS_ROLES,
    CAPITAL_FINANCE,
    ACTIVITY_LOG,
    BACKUP_RESTORE,
    SETTINGS,
    PRODUCT_PERFORMANCE
}

@Composable
fun MoreScreen(
    s: AppStrings,
    onNavigate: (SubRoute) -> Unit,
    onNavigateProducts: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ShopColors.Background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Section 1: Business (ንግድ)
        item {
            SectionLabel(s.sectionBusiness)
            WhiteCard {
                MoreMenuRow(Icons.Default.Group, s.customersAndCredit, s.customersAndCreditSub) { onNavigate(SubRoute.CUSTOMERS) }
                RowDivider()
                MoreMenuRow(Icons.Default.Inventory2, s.products, "${s.costLabel}, ${s.stockValue}", onClick = onNavigateProducts)
                RowDivider()
                MoreMenuRow(Icons.Default.Checklist, s.stockCount, s.stockCountSub) { onNavigate(SubRoute.STOCK_COUNT) }
                RowDivider()
                MoreMenuRow(Icons.Default.AccessTime, s.salesHistory, s.salesHistorySub) { onNavigate(SubRoute.SALES_HISTORY) }
                RowDivider()
                MoreMenuRow(Icons.Default.Payments, s.expenses, s.expensesSub) { onNavigate(SubRoute.EXPENSES) }
                RowDivider()
                MoreMenuRow(Icons.Default.LocalShipping, s.purchases, s.purchasesSub) { onNavigate(SubRoute.PURCHASES) }
                RowDivider()
                MoreMenuRow(Icons.Default.PointOfSale, s.closeShift, s.closeShiftSub) { onNavigate(SubRoute.CLOSE_SHIFT) }
                RowDivider()
                MoreMenuRow(Icons.Default.Inventory, s.shiftHistory, s.shiftHistorySub) { onNavigate(SubRoute.SHIFT_HISTORY) }
            }
        }

        // Section 2: Organize (ማዋቀር)
        item {
            SectionLabel(s.sectionSetup)
            WhiteCard {
                MoreMenuRow(Icons.Default.GridView, s.categories, s.categoriesSub) { onNavigate(SubRoute.CATEGORIES) }
                RowDivider()
                MoreMenuRow(Icons.Default.Sell, s.brands, s.brandsSub) { onNavigate(SubRoute.BRANDS) }
                RowDivider()
                MoreMenuRow(Icons.Default.LocalShipping, s.suppliers, s.suppliersSub) { onNavigate(SubRoute.SUPPLIERS) }
            }
        }

        // Section 3: Account (መለያ)
        item {
            SectionLabel(s.sectionAccount)
            WhiteCard {
                MoreMenuRow(Icons.Default.Group, s.usersAndRoles, s.usersAndRolesSub) { onNavigate(SubRoute.USERS_ROLES) }
                RowDivider()
                MoreMenuRow(Icons.Default.AccountBalance, s.capitalAndFinance, s.capitalAndFinanceSub) { onNavigate(SubRoute.CAPITAL_FINANCE) }
                RowDivider()
                MoreMenuRow(Icons.Default.History, s.activityLog, s.activityLogSub) { onNavigate(SubRoute.ACTIVITY_LOG) }
                RowDivider()
                MoreMenuRow(Icons.Default.Sync, s.backupAndRestore, s.backupAndRestoreSub) { onNavigate(SubRoute.BACKUP_RESTORE) }
                RowDivider()
                MoreMenuRow(Icons.Default.Settings, s.settingsAndProfile, s.settingsAndProfileSub) { onNavigate(SubRoute.SETTINGS) }
            }
        }

        // Offline privacy footer
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Shield,
                    contentDescription = null,
                    tint = ShopColors.MutedGray,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = s.localPrivacyBanner,
                    fontSize = 11.sp,
                    color = ShopColors.TextSecondary,
                    lineHeight = 15.sp
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = ShopColors.TextSecondary,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
    )
}

@Composable
private fun RowDivider() {
    HorizontalDivider(
        color = ShopColors.Border.copy(alpha = 0.7f),
        modifier = Modifier.padding(start = 68.dp)
    )
}

@Composable
private fun MoreMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SoftIconBox(icon = icon, sizeDp = 40)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = ShopColors.TextPrimary)
            Text(subtitle, fontSize = 12.sp, color = ShopColors.TextSecondary)
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = ShopColors.MutedGray
        )
    }
}
