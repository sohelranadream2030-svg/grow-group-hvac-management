package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.MoneyMath
import com.example.data.AuditLog
import com.example.data.LedgerTransaction
import com.example.data.PaymentMethod
import com.example.data.TxStatus
import com.example.data.TxType
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.TransactionRow
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalGrowColors
import java.io.File

@Composable
fun LedgerScreen(
    transactions: List<LedgerTransaction>,
    auditLogs: List<AuditLog>,
    onAddClick: (TxType) -> Unit,
    onEditClick: (LedgerTransaction) -> Unit,
    onChangeStatus: (LedgerTransaction, TxStatus, String) -> Unit,
) {
    var search by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf<TxType?>(null) }
    var selectedMethod by remember { mutableStateOf<PaymentMethod?>(null) }
    var showReversed by remember { mutableStateOf(true) }
    var inspectingTx by remember { mutableStateOf<LedgerTransaction?>(null) }

    val filtered by remember(transactions, search, selectedType, selectedMethod, showReversed) {
        derivedStateOf {
            transactions.filter { tx ->
                val matchesType = selectedType == null || tx.resolvedType == selectedType
                val matchesMethod = selectedMethod == null || tx.resolvedMethod == selectedMethod
                val matchesStatus = showReversed || tx.resolvedStatus == TxStatus.ACTIVE
                val q = search.trim().lowercase()
                val matchesSearch = q.isEmpty() ||
                    tx.txCode.lowercase().contains(q) ||
                    tx.txDate.contains(q) ||
                    tx.description.lowercase().contains(q) ||
                    tx.partyName.lowercase().contains(q) ||
                    tx.category.lowercase().contains(q) ||
                    tx.projectName.lowercase().contains(q) ||
                    tx.bankName.lowercase().contains(q) ||
                    tx.reference.lowercase().contains(q) ||
                    MoneyMath.formatPlainDecimal(tx.amountLaari).contains(q)
                matchesType && matchesMethod && matchesStatus && matchesSearch
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Transaction Ledger", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("${filtered.size} matching record(s) • Zero permanent deletion", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(onClick = { onAddClick(TxType.EXPENSE) }, modifier = Modifier.testTag("ledger_add_button")) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("New")
                }
            }
        }

        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search ID, vendor, category, project, amount...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { search = "" }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("ledger_search_input"),
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(selected = selectedType == null, onClick = { selectedType = null }, label = { Text("All Types") })
                TxType.entries.forEach { t ->
                    FilterChip(
                        selected = selectedType == t,
                        onClick = { selectedType = if (selectedType == t) null else t },
                        label = { Text(t.shortLabel) },
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(selected = selectedMethod == PaymentMethod.CASH, onClick = { selectedMethod = if (selectedMethod == PaymentMethod.CASH) null else PaymentMethod.CASH }, label = { Text("Cash Only") })
                FilterChip(selected = selectedMethod == PaymentMethod.BANK, onClick = { selectedMethod = if (selectedMethod == PaymentMethod.BANK) null else PaymentMethod.BANK }, label = { Text("Bank Only") })
                FilterChip(selected = showReversed, onClick = { showReversed = !showReversed }, label = { Text("Include Reversed") })
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.History,
                    title = "No matching transactions",
                    message = "Adjust your filters or add a new fund receipt, daily expense, or fund return.",
                    actionLabel = "Add Transaction",
                    onAction = { onAddClick(TxType.EXPENSE) },
                )
            }
        } else {
            items(filtered, key = { it.id.ifBlank { it.txCode } }) { tx ->
                TransactionRow(tx = tx, onClick = { inspectingTx = tx })
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }

    inspectingTx?.let { tx ->
        TransactionDetailDialog(
            tx = tx,
            txAuditLogs = auditLogs.filter { it.txId == tx.id || it.txCode == tx.txCode },
            onDismiss = { inspectingTx = null },
            onEdit = { inspectingTx = null; onEditClick(tx) },
            onChangeStatus = { newStatus, reason ->
                onChangeStatus(tx, newStatus, reason)
                inspectingTx = null
            },
        )
    }
}

@Composable
private fun TransactionDetailDialog(
    tx: LedgerTransaction,
    txAuditLogs: List<AuditLog>,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onChangeStatus: (TxStatus, String) -> Unit,
) {
    val semantic = LocalGrowColors.current
    var showReasonBox by remember { mutableStateOf(false) }
    var reason by remember { mutableStateOf("") }
    val isActive = tx.resolvedStatus == TxStatus.ACTIVE

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(tx.resolvedType.label, fontWeight = FontWeight.Bold)
                Text(tx.txCode, fontFamily = JetBrainsMono, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(MoneyMath.formatMvr(tx.amountLaari), fontFamily = JetBrainsMono, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    StatusPill(
                        tx.resolvedStatus.label,
                        if (isActive) semantic.positive else semantic.warning,
                        if (isActive) semantic.positiveContainer else semantic.warningContainer,
                    )
                }
                DetailRow("Date / Time", "${tx.txDate} ${tx.txTime} MVT")
                DetailRow("Payment Mode", if (tx.paymentMethod == "CASH") "Cash" else "Bank (${tx.bankName} ${tx.accountName})")
                DetailRow("Category", tx.category)
                DetailRow("Party / Vendor", tx.partyName)
                if (tx.projectName.isNotBlank()) DetailRow("Project", tx.projectName)
                if (tx.reference.isNotBlank()) DetailRow("Reference", tx.reference)
                DetailRow("Description", tx.description)
                if (tx.notes.isNotBlank()) DetailRow("Notes", tx.notes)
                if (tx.reversalReason.isNotBlank()) DetailRow("Reversal Note", tx.reversalReason)
                DetailRow("Recorded By", tx.createdByName)

                if (tx.receiptLocalUri.isNotBlank()) {
                    val model: Any = if (tx.receiptLocalUri.startsWith("/")) File(tx.receiptLocalUri) else tx.receiptLocalUri
                    AsyncImage(
                        model = model,
                        contentDescription = "Attached receipt photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(120.dp),
                    )
                }

                if (txAuditLogs.isNotEmpty()) {
                    Text("Audit History (${txAuditLogs.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    txAuditLogs.take(3).forEach { log ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text("${log.action}: ${log.reason}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text("${log.actorName} • ${log.timestampLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                if (showReasonBox) {
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text(if (isActive) "Reason for Reversal *" else "Reason for Restoration *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            if (showReasonBox) {
                Button(
                    onClick = {
                        if (reason.isNotBlank()) {
                            onChangeStatus(if (isActive) TxStatus.REVERSED else TxStatus.ACTIVE, reason.trim())
                        }
                    },
                    enabled = reason.isNotBlank(),
                ) {
                    Text(if (isActive) "Confirm Reversal" else "Confirm Restore")
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Edit")
                    }
                    Button(onClick = { showReasonBox = true }) {
                        Icon(if (isActive) Icons.Rounded.Undo else Icons.Rounded.Restore, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(if (isActive) "Reverse" else "Restore")
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
    }
}
