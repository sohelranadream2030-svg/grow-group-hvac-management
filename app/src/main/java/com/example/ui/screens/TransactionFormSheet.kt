package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.MoneyMath
import com.example.data.BankAccount
import com.example.data.HvacProject
import com.example.data.LedgerTransaction
import com.example.data.PaymentMethod
import com.example.data.TxDirection
import com.example.data.TxType
import com.example.ui.components.DateTimeStampBadge
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionFormSheet(
    initialType: TxType,
    editingTransaction: LedgerTransaction? = null,
    existingTxCount: Int,
    banks: List<BankAccount>,
    projects: List<HvacProject>,
    categories: List<String>,
    onAddCustomCategory: (String) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: (LedgerTransaction, String?) -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var txType by remember { mutableStateOf(editingTransaction?.resolvedType ?: initialType) }
    var amountText by remember { mutableStateOf(editingTransaction?.let { MoneyMath.formatPlainDecimal(it.amountLaari) } ?: "") }
    var paymentMethod by remember { mutableStateOf(editingTransaction?.resolvedMethod ?: PaymentMethod.CASH) }
    var direction by remember {
        mutableStateOf(
            editingTransaction?.resolvedDirection
                ?: if (initialType == TxType.FUND_RECEIVED || initialType == TxType.BANK_DEPOSIT || initialType == TxType.BANK_WITHDRAWAL) TxDirection.IN else TxDirection.OUT
        )
    }
    var selectedBankId by remember { mutableStateOf(editingTransaction?.bankAccountId ?: banks.firstOrNull()?.id ?: "") }
    var toBankId by remember { mutableStateOf(editingTransaction?.toBankAccountId ?: banks.getOrNull(1)?.id ?: "") }
    var selectedProjectId by remember { mutableStateOf(editingTransaction?.projectId ?: "") }
    var category by remember {
        mutableStateOf(
            editingTransaction?.category?.ifBlank { null } ?: when (initialType) {
                TxType.FUND_RECEIVED -> "Company Fund"
                TxType.FUND_RETURN -> "Fund Return"
                TxType.BANK_DEPOSIT -> "Bank Deposit"
                TxType.BANK_WITHDRAWAL -> "Cash Withdrawal"
                TxType.INTERNAL_TRANSFER -> "Internal Transfer"
                TxType.CASH_ADJUSTMENT -> "Cash Adjustment"
                TxType.EXPENSE -> categories.firstOrNull() ?: "Other Expenses"
            }
        )
    }
    var partyName by remember { mutableStateOf(editingTransaction?.partyName ?: "") }
    var reference by remember { mutableStateOf(editingTransaction?.reference ?: "") }
    var purpose by remember { mutableStateOf(editingTransaction?.purpose ?: "") }
    var description by remember { mutableStateOf(editingTransaction?.description ?: "") }
    var notes by remember { mutableStateOf(editingTransaction?.notes ?: "") }
    var txDate by remember { mutableStateOf(editingTransaction?.txDate ?: MoneyMath.currentMvtDate()) }
    var txTime by remember { mutableStateOf(editingTransaction?.txTime ?: MoneyMath.currentMvtTime()) }
    var receiptUri by remember { mutableStateOf(editingTransaction?.receiptLocalUri ?: "") }
    var editReason by remember { mutableStateOf("") }
    var newCategoryText by remember { mutableStateOf("") }
    var showAddCat by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var catExpanded by remember { mutableStateOf(false) }
    var bankExpanded by remember { mutableStateOf(false) }
    var toBankExpanded by remember { mutableStateOf(false) }
    var projExpanded by remember { mutableStateOf(false) }

    // Zero-permission Android Photo Picker for receipts/invoices
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            try {
                val dir = File(context.filesDir, "receipts").apply { mkdirs() }
                val outFile = File(dir, "rcpt_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(outFile).use { output -> input.copyTo(output) }
                }
                receiptUri = outFile.absolutePath
            } catch (_: Exception) {
                receiptUri = uri.toString()
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        if (editingTransaction == null) "Record ${txType.label}" else "Edit ${editingTransaction.txCode}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    DateTimeStampBadge("$txDate $txTime MVT")
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close form")
                }
            }

            // Transaction Type Selector (only for new entries)
            if (editingTransaction == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(TxType.FUND_RECEIVED, TxType.EXPENSE, TxType.FUND_RETURN).forEach { t ->
                        FilterChip(
                            selected = txType == t,
                            onClick = {
                                txType = t
                                direction = if (t == TxType.FUND_RECEIVED) TxDirection.IN else TxDirection.OUT
                                category = when (t) {
                                    TxType.FUND_RECEIVED -> "Company Fund"
                                    TxType.FUND_RETURN -> "Fund Return"
                                    else -> categories.firstOrNull() ?: "Other Expenses"
                                }
                            },
                            label = { Text(t.shortLabel) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(TxType.BANK_DEPOSIT, TxType.BANK_WITHDRAWAL, TxType.INTERNAL_TRANSFER, TxType.CASH_ADJUSTMENT).forEach { t ->
                        FilterChip(
                            selected = txType == t,
                            onClick = {
                                txType = t
                                if (t != TxType.CASH_ADJUSTMENT) {
                                    paymentMethod = PaymentMethod.BANK
                                } else {
                                    paymentMethod = PaymentMethod.CASH
                                }
                                category = t.shortLabel
                            },
                            label = { Text(t.shortLabel, maxLines = 1) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Amount in MVR
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it; errorMsg = null },
                label = { Text("Amount (MVR) *") },
                placeholder = { Text("0.00") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("tx_amount_input"),
            )

            // Direction toggle for Cash Adjustment
            if (txType == TxType.CASH_ADJUSTMENT) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = direction == TxDirection.IN,
                        onClick = { direction = TxDirection.IN },
                        label = { Text("Cash Surplus (+)") },
                    )
                    FilterChip(
                        selected = direction == TxDirection.OUT,
                        onClick = { direction = TxDirection.OUT },
                        label = { Text("Cash Shortage (-)") },
                    )
                }
            }

            // Payment Method for Receive / Expense / Return
            if (txType == TxType.FUND_RECEIVED || txType == TxType.EXPENSE || txType == TxType.FUND_RETURN) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = paymentMethod == PaymentMethod.CASH,
                        onClick = { paymentMethod = PaymentMethod.CASH },
                        label = { Text("Cash") },
                        modifier = Modifier.weight(1f),
                    )
                    FilterChip(
                        selected = paymentMethod == PaymentMethod.BANK,
                        onClick = { paymentMethod = PaymentMethod.BANK },
                        label = { Text("Bank Transfer") },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Bank Account picker
            val needsBank = paymentMethod == PaymentMethod.BANK ||
                txType == TxType.BANK_DEPOSIT ||
                txType == TxType.BANK_WITHDRAWAL ||
                txType == TxType.INTERNAL_TRANSFER
            if (needsBank) {
                val chosenBank = banks.firstOrNull { it.id == selectedBankId }
                ExposedDropdownMenuBox(
                    expanded = bankExpanded,
                    onExpandedChange = { bankExpanded = it },
                ) {
                    OutlinedTextField(
                        value = chosenBank?.let { "${it.bankName} — ${it.accountName}" } ?: if (banks.isEmpty()) "No bank account added yet" else "Select bank account",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(if (txType == TxType.INTERNAL_TRANSFER) "From Bank Account *" else "Bank Account *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(bankExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                    )
                    ExposedDropdownMenu(expanded = bankExpanded, onDismissRequest = { bankExpanded = false }) {
                        banks.forEach { b ->
                            DropdownMenuItem(
                                text = { Text("${b.bankName} — ${b.accountName} (${b.accountNumber})") },
                                onClick = { selectedBankId = b.id; bankExpanded = false },
                            )
                        }
                    }
                }
            }

            if (txType == TxType.INTERNAL_TRANSFER) {
                val destBank = banks.firstOrNull { it.id == toBankId }
                ExposedDropdownMenuBox(
                    expanded = toBankExpanded,
                    onExpandedChange = { toBankExpanded = it },
                ) {
                    OutlinedTextField(
                        value = destBank?.let { "${it.bankName} — ${it.accountName}" } ?: "Select destination bank",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("To Bank Account *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(toBankExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                    )
                    ExposedDropdownMenu(expanded = toBankExpanded, onDismissRequest = { toBankExpanded = false }) {
                        banks.filter { it.id != selectedBankId }.forEach { b ->
                            DropdownMenuItem(
                                text = { Text("${b.bankName} — ${b.accountName}") },
                                onClick = { toBankId = b.id; toBankExpanded = false },
                            )
                        }
                    }
                }
            }

            // Category picker for expenses (with custom category creator)
            if (txType == TxType.EXPENSE) {
                ExposedDropdownMenuBox(
                    expanded = catExpanded,
                    onExpandedChange = { catExpanded = it },
                ) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Expense Category *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(catExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                    )
                    ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = { category = cat; catExpanded = false },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("+ Create Custom Category", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) },
                            onClick = { showAddCat = true; catExpanded = false },
                        )
                    }
                }
                if (showAddCat) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newCategoryText,
                            onValueChange = { newCategoryText = it },
                            label = { Text("New Category Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = {
                                if (newCategoryText.trim().length >= 2) {
                                    onAddCustomCategory(newCategoryText.trim())
                                    category = newCategoryText.trim()
                                    newCategoryText = ""
                                    showAddCat = false
                                }
                            },
                            modifier = Modifier.height(50.dp),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Save category")
                        }
                    }
                }
            }

            // Party Name
            val partyLabel = when (txType) {
                TxType.FUND_RECEIVED -> "Received From *"
                TxType.EXPENSE -> "Vendor / Paid To *"
                TxType.FUND_RETURN -> "Recipient Name *"
                else -> "Authorized By / Party *"
            }
            OutlinedTextField(
                value = partyName,
                onValueChange = { partyName = it; errorMsg = null },
                label = { Text(partyLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("tx_party_input"),
            )

            // Description
            OutlinedTextField(
                value = description,
                onValueChange = { description = it; errorMsg = null },
                label = { Text("Description *") },
                singleLine = false,
                maxLines = 2,
                modifier = Modifier.fillMaxWidth().testTag("tx_description_input"),
            )

            // Project picker
            if (projects.isNotEmpty() && (txType == TxType.EXPENSE || txType == TxType.FUND_RECEIVED)) {
                val chosenProj = projects.firstOrNull { it.id == selectedProjectId }
                ExposedDropdownMenuBox(
                    expanded = projExpanded,
                    onExpandedChange = { projExpanded = it },
                ) {
                    OutlinedTextField(
                        value = chosenProj?.let { "${it.projectCode} • ${it.projectName}" } ?: "None / General Operations",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Project / Site (Optional)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(projExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                    )
                    ExposedDropdownMenu(expanded = projExpanded, onDismissRequest = { projExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text("None / General Operations") },
                            onClick = { selectedProjectId = ""; projExpanded = false },
                        )
                        projects.forEach { p ->
                            DropdownMenuItem(
                                text = { Text("${p.projectCode} • ${p.projectName}") },
                                onClick = { selectedProjectId = p.id; projExpanded = false },
                            )
                        }
                    }
                }
            }

            // Reference & Purpose
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = reference,
                    onValueChange = { reference = it },
                    label = { Text("Reference / Slip #") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = txDate,
                    onValueChange = { txDate = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            if (txType == TxType.FUND_RECEIVED) {
                OutlinedTextField(
                    value = purpose,
                    onValueChange = { purpose = it },
                    label = { Text("Purpose") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Additional Notes") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )

            // Zero-permission Photo Picker receipt upload
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = if (receiptUri.isNotBlank()) Icons.Rounded.CheckCircle else Icons.Rounded.AttachFile,
                            contentDescription = null,
                            tint = if (receiptUri.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (receiptUri.isNotBlank()) "Receipt image attached" else "Attach Receipt / Invoice Photo",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    ) {
                        Text(if (receiptUri.isNotBlank()) "Replace" else "Select")
                    }
                }
            }

            if (editingTransaction != null) {
                OutlinedTextField(
                    value = editReason,
                    onValueChange = { editReason = it; errorMsg = null },
                    label = { Text("Reason for Modification (Audit Log) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (errorMsg != null) {
                Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    val amountLaari = MoneyMath.parseMvrToLaari(amountText)
                    val chosenBank = banks.firstOrNull { it.id == selectedBankId }
                    val chosenProj = projects.firstOrNull { it.id == selectedProjectId }
                    when {
                        amountLaari == null || amountLaari <= 0L -> errorMsg = "Enter a valid amount greater than 0.00 MVR."
                        needsBank && chosenBank == null -> errorMsg = "Please add and select a bank account first."
                        txType == TxType.INTERNAL_TRANSFER && (toBankId.isBlank() || toBankId == selectedBankId) -> errorMsg = "Select a different destination bank account."
                        partyName.trim().isEmpty() -> errorMsg = "Please enter the party, vendor, or source name."
                        description.trim().isEmpty() -> errorMsg = "Please enter a brief description."
                        editingTransaction != null && editReason.trim().isEmpty() -> errorMsg = "Please provide a reason for editing (required for audit log)."
                        else -> {
                            val dir = when (txType) {
                                TxType.FUND_RECEIVED, TxType.BANK_DEPOSIT, TxType.BANK_WITHDRAWAL -> TxDirection.IN
                                TxType.CASH_ADJUSTMENT -> direction
                                else -> TxDirection.OUT
                            }
                            val resultTx = LedgerTransaction(
                                id = editingTransaction?.id ?: "",
                                txCode = editingTransaction?.txCode ?: MoneyMath.generateTxCode(txType, existingTxCount),
                                txType = txType.name,
                                amountLaari = amountLaari,
                                direction = dir.name,
                                paymentMethod = if (needsBank) PaymentMethod.BANK.name else PaymentMethod.CASH.name,
                                bankAccountId = if (needsBank) chosenBank?.id.orEmpty() else "",
                                toBankAccountId = if (txType == TxType.INTERNAL_TRANSFER) toBankId else "",
                                bankName = if (needsBank) chosenBank?.bankName.orEmpty() else "",
                                accountName = if (needsBank) chosenBank?.accountName.orEmpty() else "",
                                category = category.ifBlank { txType.shortLabel },
                                projectId = chosenProj?.id.orEmpty(),
                                projectName = chosenProj?.projectName.orEmpty(),
                                partyName = partyName.trim(),
                                reference = reference.trim(),
                                purpose = purpose.trim(),
                                description = description.trim(),
                                notes = notes.trim(),
                                receiptLocalUri = receiptUri,
                                txDate = txDate.trim().ifBlank { MoneyMath.currentMvtDate() },
                                txTime = txTime.trim().ifBlank { MoneyMath.currentMvtTime() },
                                status = editingTransaction?.status ?: "ACTIVE",
                            )
                            onSubmit(resultTx, if (editingTransaction != null) editReason.trim() else null)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("tx_submit_button"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(if (editingTransaction == null) "Save Transaction" else "Update & Record Audit Log", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
