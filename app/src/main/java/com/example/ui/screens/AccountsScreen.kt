package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.BankBalanceSnapshot
import com.example.core.FinancialSummary
import com.example.core.MoneyMath
import com.example.data.BankAccount
import com.example.data.TxType
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MoneyText
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalGrowColors

@Composable
fun AccountsScreen(
    summary: FinancialSummary,
    onSaveBankAccount: (BankAccount) -> Unit,
    onUpdateOpeningCash: (Long) -> Unit,
    onQuickTx: (TxType) -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var editingBank by remember { mutableStateOf<BankAccount?>(null) }
    var showBankDialog by remember { mutableStateOf(false) }
    var showOpeningCashDialog by remember { mutableStateOf(false) }
    val semantic = LocalGrowColors.current

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text("Bank & Cash Management", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Separate physical cash drawer & individual bank ledgers", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Bank Accounts (${summary.bankSnapshots.size})") },
                icon = { Icon(Icons.Rounded.AccountBalance, null) },
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Cash Drawer") },
                icon = { Icon(Icons.Rounded.AccountBalanceWallet, null) },
            )
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondary),
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text("TOTAL BANK BALANCE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.78f))
                            Spacer(Modifier.height(4.dp))
                            MoneyText(summary.totalBankBalanceLaari, color = MaterialTheme.colorScheme.onSecondary, fontSize = 24.sp)
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { editingBank = null; showBankDialog = true },
                                    modifier = Modifier.testTag("add_bank_button"),
                                ) {
                                    Icon(Icons.Rounded.Add, null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add Bank")
                                }
                                OutlinedButton(onClick = { onQuickTx(TxType.INTERNAL_TRANSFER) }) {
                                    Icon(Icons.Rounded.SwapHoriz, null, tint = MaterialTheme.colorScheme.onSecondary)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Transfer", color = MaterialTheme.colorScheme.onSecondary)
                                }
                            }
                        }
                    }
                }

                if (summary.bankSnapshots.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.AccountBalance,
                            title = "No bank accounts configured",
                            message = "Add Bank of Maldives (BML), Maldives Islamic Bank (MIB), or other company accounts.",
                            actionLabel = "Add First Bank Account",
                            onAction = { editingBank = null; showBankDialog = true },
                        )
                    }
                } else {
                    items(summary.bankSnapshots, key = { it.account.id }) { snap ->
                        BankAccountCard(
                            snap = snap,
                            onEdit = { editingBank = snap.account; showBankDialog = true },
                            onDeposit = { onQuickTx(TxType.BANK_DEPOSIT) },
                            onWithdraw = { onQuickTx(TxType.BANK_WITHDRAWAL) },
                        )
                    }
                }
                item { Spacer(Modifier.height(80.dp)) }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("AVAILABLE PHYSICAL CASH", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                IconButton(onClick = { showOpeningCashDialog = true }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit opening cash", tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                            }
                            MoneyText(summary.cashBalanceLaari, color = MaterialTheme.colorScheme.onPrimaryContainer, fontSize = 26.sp)
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onQuickTx(TxType.BANK_WITHDRAWAL) }) { Text("Withdraw") }
                                OutlinedButton(onClick = { onQuickTx(TxType.BANK_DEPOSIT) }) { Text("Deposit") }
                                OutlinedButton(onClick = { onQuickTx(TxType.CASH_ADJUSTMENT) }) { Text("Adjust") }
                            }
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
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Physical Cash Formula Reconciliation", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            ReconRow("Opening Cash", summary.openingCashLaari, MaterialTheme.colorScheme.onSurface)
                            ReconRow("+ Cash Received", summary.cashReceivedLaari, semantic.positive)
                            ReconRow("+ Cash Withdrawn from Bank", summary.bankWithdrawalsToCashLaari, semantic.info)
                            ReconRow("± Cash Adjustments (Net)", summary.cashAdjustmentsNetLaari, MaterialTheme.colorScheme.primary)
                            ReconRow("− Cash Expenses", -summary.cashExpensesLaari, semantic.negative)
                            ReconRow("− Cash Returned", -summary.cashReturnedLaari, semantic.warning)
                            ReconRow("− Cash Deposited into Bank", -summary.cashDepositsToBankLaari, semantic.info)
                            HorizontalDivider()
                            ReconRow("= Available Physical Cash", summary.cashBalanceLaari, MaterialTheme.colorScheme.primary, bold = true)
                        }
                    }
                }
                item { Spacer(Modifier.height(80.dp)) }
            }
        }
    }

    if (showBankDialog) {
        BankAccountDialog(
            existing = editingBank,
            onDismiss = { showBankDialog = false },
            onSave = { acct -> onSaveBankAccount(acct); showBankDialog = false },
        )
    }

    if (showOpeningCashDialog) {
        var cashInput by remember { mutableStateOf(MoneyMath.formatPlainDecimal(summary.openingCashLaari)) }
        AlertDialog(
            onDismissRequest = { showOpeningCashDialog = false },
            title = { Text("Opening Physical Cash (MVR)") },
            text = {
                OutlinedTextField(
                    value = cashInput,
                    onValueChange = { cashInput = it },
                    label = { Text("Opening Cash Balance (MVR)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = {
                    val laari = MoneyMath.parseMvrToLaari(cashInput) ?: 0L
                    onUpdateOpeningCash(laari)
                    showOpeningCashDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showOpeningCashDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun BankAccountCard(
    snap: BankBalanceSnapshot,
    onEdit: () -> Unit,
    onDeposit: () -> Unit,
    onWithdraw: () -> Unit,
) {
    val semantic = LocalGrowColors.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(snap.account.bankName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${snap.account.accountName} • ${snap.account.accountNumber}", fontFamily = JetBrainsMono, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit bank account")
                }
            }
            MoneyText(snap.currentBalanceLaari, fontSize = 20.sp, color = semantic.info)
            HorizontalDivider()
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Opening: ${MoneyMath.formatMvr(snap.account.openingBalanceLaari, false)}", style = MaterialTheme.typography.labelSmall)
                Text("In: +${MoneyMath.formatMvr(snap.bankReceiptsLaari + snap.depositsLaari + snap.transfersInLaari, false)}", style = MaterialTheme.typography.labelSmall, color = semantic.positive)
                Text("Out: -${MoneyMath.formatMvr(snap.bankExpensesLaari + snap.bankReturnsLaari + snap.withdrawalsLaari + snap.transfersOutLaari, false)}", style = MaterialTheme.typography.labelSmall, color = semantic.negative)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onDeposit, modifier = Modifier.weight(1f)) { Text("Cash Deposit") }
                OutlinedButton(onClick = onWithdraw, modifier = Modifier.weight(1f)) { Text("Withdraw Cash") }
            }
        }
    }
}

@Composable
private fun BankAccountDialog(
    existing: BankAccount?,
    onDismiss: () -> Unit,
    onSave: (BankAccount) -> Unit,
) {
    var bankName by remember { mutableStateOf(existing?.bankName ?: "") }
    var accountName by remember { mutableStateOf(existing?.accountName ?: "") }
    var accountNumber by remember { mutableStateOf(existing?.accountNumber ?: "") }
    var opening by remember { mutableStateOf(existing?.let { MoneyMath.formatPlainDecimal(it.openingBalanceLaari) } ?: "0.00") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Bank Account" else "Edit Bank Account") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = bankName, onValueChange = { bankName = it }, label = { Text("Bank Name (e.g. BML, MIB) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = accountName, onValueChange = { accountName = it }, label = { Text("Account Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = accountNumber, onValueChange = { accountNumber = it }, label = { Text("Account Number *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = opening,
                    onValueChange = { opening = it },
                    label = { Text("Opening Balance (MVR)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (bankName.trim().length < 2 || accountName.trim().length < 2 || accountNumber.trim().length < 2) {
                    error = "Fill in bank name, account name, and account number."
                } else {
                    val openLaari = MoneyMath.parseMvrToLaari(opening) ?: 0L
                    onSave(
                        BankAccount(
                            id = existing?.id ?: "",
                            bankName = bankName.trim(),
                            accountName = accountName.trim(),
                            accountNumber = accountNumber.trim(),
                            openingBalanceLaari = openLaari,
                            active = true,
                            notes = notes.trim(),
                        )
                    )
                }
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ReconRow(label: String, laari: Long, color: androidx.compose.ui.graphics.Color, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
        MoneyText(laari, color = color, fontSize = if (bold) 15.sp else 13.sp, fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold)
    }
}
