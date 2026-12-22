package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Engineering
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.CompanyConstants
import com.example.core.FinancialSummary
import com.example.core.MoneyMath
import com.example.data.AuditLog
import com.example.data.HvacProject
import com.example.data.LedgerTransaction
import com.example.data.TxType
import com.example.data.UserProfile
import com.example.ui.components.CashVsBankDonutChart
import com.example.ui.components.CategoryBreakdownBars
import com.example.ui.components.DailyExpenseBarChart
import com.example.ui.components.DateTimeStampBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GrowLogoBadge
import com.example.ui.components.KpiCard
import com.example.ui.components.MoneyText
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TransactionRow
import com.example.ui.theme.GrowNavy
import com.example.ui.theme.GrowOrange
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalGrowColors

@Composable
fun DashboardScreen(
    profile: UserProfile?,
    summary: FinancialSummary,
    projects: List<HvacProject>,
    transactions: List<LedgerTransaction>,
    auditLogs: List<AuditLog>,
    onQuickAdd: (TxType) -> Unit,
    onOpenCalculator: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenLedger: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenHvac: () -> Unit,
    onTransactionClick: (LedgerTransaction) -> Unit,
) {
    val semantic = LocalGrowColors.current
    var showNotifications by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Executive Header with EXACT uploaded logo
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    GrowLogoBadge(height = 34.dp, horizontalPadding = 8.dp, verticalPadding = 5.dp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = profile?.fullName?.ifBlank { CompanyConstants.DEFAULT_DESIGNATION } ?: CompanyConstants.DEFAULT_DESIGNATION,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "TIN: ${CompanyConstants.COMPANY_TIN}",
                            fontFamily = JetBrainsMono,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onOpenCalculator, modifier = Modifier.testTag("dash_calc_button")) {
                        Icon(Icons.Rounded.Calculate, contentDescription = "Open financial calculator")
                    }
                    IconButton(onClick = { showNotifications = true }, modifier = Modifier.testTag("dash_notifications_button")) {
                        Icon(Icons.Rounded.Notifications, contentDescription = "Notifications and recent audit logs")
                    }
                }
            }
        }

        // Hero Remaining Company Funds Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = GrowNavy),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(GrowNavy, Color(0xFF1A2945), Color(0xFF2B221F))
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "REMAINING COMPANY FUNDS",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFCBD5E1),
                                fontWeight = FontWeight.Bold,
                            )
                            Surface(
                                color = if (summary.isReconciled) Color(0xFF14532D) else Color(0xFF7F1D1D),
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = if (summary.isReconciled) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                                        contentDescription = null,
                                        tint = if (summary.isReconciled) Color(0xFF4ADE80) else Color(0xFFFCA5A5),
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        if (summary.isReconciled) "Reconciled" else "Check Diff",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        MoneyText(
                            laari = summary.remainingFundsLaari,
                            color = Color.White,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Opening ${MoneyMath.formatMvr(summary.openingTotalLaari)} • ${summary.activeTxCount} active entries",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF94A3B8),
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            HeroMiniStat("Today Expenses", MoneyMath.formatMvr(summary.todayExpensesLaari), Modifier.weight(1f))
                            HeroMiniStat("Today Received", MoneyMath.formatMvr(summary.todayReceivedLaari), Modifier.weight(1f))
                            HeroMiniStat("Today Txns", summary.todayTransactionsCount.toString(), Modifier.weight(0.65f))
                        }
                    }
                }
            }
        }

        // Quick Action Strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QuickActionChip("Receive Fund", Icons.Rounded.ArrowDownward, GrowOrange) { onQuickAdd(TxType.FUND_RECEIVED) }
                QuickActionChip("Add Expense", Icons.Rounded.ArrowUpward, semantic.negative) { onQuickAdd(TxType.EXPENSE) }
                QuickActionChip("Return Fund", Icons.Rounded.Payments, semantic.warning) { onQuickAdd(TxType.FUND_RETURN) }
                QuickActionChip("Transfer", Icons.Rounded.SwapHoriz, semantic.info) { onQuickAdd(TxType.INTERNAL_TRANSFER) }
                QuickActionChip("PDF Report", Icons.Rounded.PictureAsPdf, MaterialTheme.colorScheme.secondary, onOpenReports)
            }
        }

        // 8 Core Financial KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard("Total Received", summary.totalReceivedLaari, Icons.Rounded.TrendingUp, semantic.positive, semantic.positiveContainer, Modifier.weight(1f))
                    KpiCard("Total Expenses", summary.totalExpensesLaari, Icons.Rounded.TrendingDown, semantic.negative, semantic.negativeContainer, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard("Cash Received", summary.cashReceivedLaari, Icons.Rounded.Payments, semantic.positive, semantic.positiveContainer, Modifier.weight(1f))
                    KpiCard("Bank Received", summary.bankReceivedLaari, Icons.Rounded.AccountBalance, semantic.info, semantic.infoContainer, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard("Cash Balance", summary.cashBalanceLaari, Icons.Rounded.AccountBalanceWallet, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, Modifier.weight(1f), onClick = onOpenAccounts)
                    KpiCard("Bank Balance", summary.totalBankBalanceLaari, Icons.Rounded.AccountBalance, semantic.info, semantic.infoContainer, Modifier.weight(1f), onClick = onOpenAccounts)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard("Funds Returned", summary.totalReturnedLaari, Icons.Rounded.SwapHoriz, semantic.warning, semantic.warningContainer, Modifier.weight(1f))
                    KpiCard("Monthly Expense", summary.monthlyExpensesLaari, Icons.Rounded.ReceiptLong, semantic.negative, semantic.negativeContainer, Modifier.weight(1f), subtitle = "This mo.")
                }
            }
        }

        // Weekly / Monthly Summary Strip
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Period Financial Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        DateTimeStampBadge()
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PeriodSummaryPill("7-Day Inflow", summary.weeklyReceivedLaari, semantic.positive, Modifier.weight(1f))
                        PeriodSummaryPill("7-Day Spend", summary.weeklyExpensesLaari, semantic.negative, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PeriodSummaryPill("Month Inflow", summary.monthlyReceivedLaari, semantic.info, Modifier.weight(1f))
                        PeriodSummaryPill("Year Spend", summary.yearlyExpensesLaari, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    }
                }
            }
        }

        // Cash Flow Donut & 7-Day Expense Bar Chart
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Cash vs Bank Liquidity", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(14.dp))
                    CashVsBankDonutChart(summary.cashBalanceLaari, summary.totalBankBalanceLaari)
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("7-Day Daily Expense Trend", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Maldives local dates (UTC+05:00)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(14.dp))
                    DailyExpenseBarChart(summary.lastSevenDaysExpense)
                }
            }
        }

        // Expense Category Analysis
        if (summary.categoryTotals.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Expense Category Analysis", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        CategoryBreakdownBars(summary.categoryTotals, summary.totalExpensesLaari)
                    }
                }
            }
        }

        // Bank Account Overview
        item {
            SectionHeader("Bank Account Overview", actionLabel = "Manage", onActionClick = onOpenAccounts)
            Spacer(Modifier.height(6.dp))
            if (summary.bankSnapshots.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.AccountBalance,
                    title = "No bank accounts yet",
                    message = "Add BML, MIB, or corporate bank accounts to track deposits, withdrawals, and balances separately from cash.",
                    actionLabel = "Add Bank Account",
                    onAction = onOpenAccounts,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    summary.bankSnapshots.forEach { snap ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenAccounts),
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(semantic.infoContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.AccountBalance, contentDescription = null, tint = semantic.info, modifier = Modifier.size(20.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(snap.account.bankName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${snap.account.accountName} • ${snap.account.accountNumber}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                MoneyText(snap.currentBalanceLaari, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }
        }

        // HVAC Project Expenses Preview
        if (projects.isNotEmpty()) {
            item {
                SectionHeader("HVAC Project Expenses", actionLabel = "All Projects", onActionClick = onOpenHvac)
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    projects.take(3).forEach { proj ->
                        val spent = summary.projectExpenseTotals[proj.id] ?: 0L
                        val pct = if (proj.budgetLaari > 0L) (spent.toFloat() / proj.budgetLaari.toFloat()).coerceIn(0f, 1f) else 0f
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenHvac),
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Rounded.Engineering, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(proj.projectName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    StatusPill(proj.resolvedStatus.label, semantic.info, semantic.infoContainer)
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Spent: ${MoneyMath.formatMvr(spent)}", fontFamily = JetBrainsMono, fontSize = 11.sp)
                                    Text("Budget: ${MoneyMath.formatMvr(proj.budgetLaari)}", fontFamily = JetBrainsMono, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { pct },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                                    color = if (spent > proj.budgetLaari && proj.budgetLaari > 0L) semantic.negative else MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recent Activities
        item {
            SectionHeader("Recent Activities", actionLabel = "View Ledger", onActionClick = onOpenLedger)
            Spacer(Modifier.height(6.dp))
            if (transactions.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.Add,
                    title = "Ready for live operations",
                    message = "Record your first company fund receipt, daily HVAC expense, or bank deposit. Every figure reconciles automatically.",
                    actionLabel = "Record Fund Received",
                    onAction = { onQuickAdd(TxType.FUND_RECEIVED) },
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    transactions.take(5).forEach { tx ->
                        TransactionRow(tx = tx, onClick = { onTransactionClick(tx) })
                    }
                }
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }

    if (showNotifications) {
        AlertDialog(
            onDismissRequest = { showNotifications = false },
            title = { Text("Activity & Notifications") },
            text = {
                if (auditLogs.isEmpty()) {
                    Text("No notifications yet. All transactions, reversals, edits, and backups appear here automatically.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        auditLogs.take(8).forEach { log ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("${log.action} • ${log.txCode}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    Text(log.afterSummary, style = MaterialTheme.typography.bodySmall)
                                    Text("${log.actorName} • ${log.timestampLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNotifications = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun HeroMiniStat(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = Color.White.copy(alpha = 0.08f),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFFCBD5E1), maxLines = 1)
            Spacer(Modifier.height(2.dp))
            Text(value, fontFamily = JetBrainsMono, fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun PeriodSummaryPill(label: String, laari: Long, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(2.dp))
            MoneyText(laari, color = color, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun QuickActionChip(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.height(48.dp).clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(26.dp).clip(CircleShape).background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
    }
}
