package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Engineering
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.CompanyConstants
import com.example.core.FinancialSummary
import com.example.core.MoneyMath
import com.example.data.HvacProject
import com.example.data.LedgerTransaction
import com.example.data.ProjectStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalGrowColors

@Composable
fun HvacProjectsScreen(
    projects: List<HvacProject>,
    transactions: List<LedgerTransaction>,
    summary: FinancialSummary,
    onSaveProject: (HvacProject) -> Unit,
) {
    var statusFilter by remember { mutableStateOf<ProjectStatus?>(null) }
    var editingProject by remember { mutableStateOf<HvacProject?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var inspectingProject by remember { mutableStateOf<HvacProject?>(null) }
    val semantic = LocalGrowColors.current

    val filtered = projects.filter { statusFilter == null || it.resolvedStatus == statusFilter }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("HVAC Operations", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("${projects.size} project(s) • Sites, materials & equipment", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(onClick = { editingProject = null; showForm = true }, modifier = Modifier.testTag("add_project_button")) {
                    Icon(Icons.Rounded.Add, null)
                    Spacer(Modifier.width(4.dp))
                    Text("Project")
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(selected = statusFilter == null, onClick = { statusFilter = null }, label = { Text("All (${projects.size})") })
                ProjectStatus.entries.forEach { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = if (statusFilter == st) null else st },
                        label = { Text(st.label) },
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Engineering,
                    title = "No HVAC projects yet",
                    message = "Create projects for AC installations, preventive maintenance, copper piping, refrigerant refills, or site inspections.",
                    actionLabel = "Create First Project",
                    onAction = { editingProject = null; showForm = true },
                )
            }
        } else {
            items(filtered, key = { it.id.ifBlank { it.projectCode } }) { proj ->
                val spent = summary.projectExpenseTotals[proj.id] ?: 0L
                val ratio = if (proj.budgetLaari > 0L) (spent.toFloat() / proj.budgetLaari.toFloat()).coerceIn(0f, 1f) else 0f
                val overBudget = proj.budgetLaari > 0L && spent > proj.budgetLaari
                val (pillColor, pillBg) = when (proj.resolvedStatus) {
                    ProjectStatus.ACTIVE -> semantic.positive to semantic.positiveContainer
                    ProjectStatus.PLANNING -> semantic.info to semantic.infoContainer
                    ProjectStatus.ON_HOLD -> semantic.warning to semantic.warningContainer
                    ProjectStatus.COMPLETED -> MaterialTheme.colorScheme.secondary to MaterialTheme.colorScheme.secondaryContainer
                }
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { inspectingProject = proj },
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
                                Text(proj.projectCode, fontFamily = JetBrainsMono, fontSize = 10.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                Text(proj.projectName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                StatusPill(proj.resolvedStatus.label, pillColor, pillBg)
                                IconButton(onClick = { editingProject = proj; showForm = true }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit project")
                                }
                            }
                        }
                        Text(proj.serviceType, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Person, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.width(4.dp))
                                Text(proj.customerName, style = MaterialTheme.typography.bodySmall)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.LocationOn, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.width(4.dp))
                                Text(proj.location, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Expenses: ${MoneyMath.formatMvr(spent)}", fontFamily = JetBrainsMono, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (overBudget) semantic.negative else MaterialTheme.colorScheme.onSurface)
                            Text("Budget: ${MoneyMath.formatMvr(proj.budgetLaari)}", fontFamily = JetBrainsMono, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(999.dp)),
                            color = if (overBudget) semantic.negative else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(80.dp)) }
    }

    if (showForm) {
        ProjectFormDialog(
            existing = editingProject,
            onDismiss = { showForm = false },
            onSave = { proj -> onSaveProject(proj); showForm = false },
        )
    }

    inspectingProject?.let { proj ->
        val projectTxs = transactions.filter { it.projectId == proj.id }
        AlertDialog(
            onDismissRequest = { inspectingProject = null },
            title = { Text("${proj.projectCode} — ${proj.projectName}") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Customer: ${proj.customerName}", style = MaterialTheme.typography.bodySmall)
                    Text("Location: ${proj.location}", style = MaterialTheme.typography.bodySmall)
                    Text("Service: ${proj.serviceType}", style = MaterialTheme.typography.bodySmall)
                    Text("Assigned Staff: ${proj.assignedStaff.ifBlank { "Unassigned" }}", style = MaterialTheme.typography.bodySmall)
                    Text("Timeline: ${proj.startDate} → ${proj.completionDate.ifBlank { "Ongoing" }}", style = MaterialTheme.typography.bodySmall)
                    if (proj.description.isNotBlank()) Text(proj.description, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(4.dp))
                    Text("Linked Transactions (${projectTxs.size})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    if (projectTxs.isEmpty()) {
                        Text("No expenses or funds linked yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        projectTxs.take(10).forEach { tx ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(modifier = Modifier.padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tx.description, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                        Text("${tx.txDate} • ${tx.category}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(MoneyMath.formatMvr(tx.amountLaari), fontFamily = JetBrainsMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectingProject = null }) { Text("Close") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProjectFormDialog(
    existing: HvacProject?,
    onDismiss: () -> Unit,
    onSave: (HvacProject) -> Unit,
) {
    var code by remember { mutableStateOf(existing?.projectCode ?: "GG-HVAC-${(System.currentTimeMillis() % 900) + 100}") }
    var name by remember { mutableStateOf(existing?.projectName ?: "") }
    var customer by remember { mutableStateOf(existing?.customerName ?: "") }
    var location by remember { mutableStateOf(existing?.location ?: "Male', Maldives") }
    var serviceType by remember { mutableStateOf(existing?.serviceType ?: CompanyConstants.HVAC_SERVICE_TYPES.first()) }
    var staff by remember { mutableStateOf(existing?.assignedStaff ?: "") }
    var status by remember { mutableStateOf(existing?.resolvedStatus ?: ProjectStatus.ACTIVE) }
    var startDate by remember { mutableStateOf(existing?.startDate ?: MoneyMath.currentMvtDate()) }
    var completionDate by remember { mutableStateOf(existing?.completionDate ?: "") }
    var budget by remember { mutableStateOf(existing?.let { MoneyMath.formatPlainDecimal(it.budgetLaari) } ?: "0.00") }
    var desc by remember { mutableStateOf(existing?.description ?: "") }
    var serviceExpanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New HVAC Project" else "Edit HVAC Project") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Project ID *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Project Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = customer, onValueChange = { customer = it }, label = { Text("Customer Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Location / Island *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                ExposedDropdownMenuBox(expanded = serviceExpanded, onExpandedChange = { serviceExpanded = it }) {
                    OutlinedTextField(
                        value = serviceType,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Service / Material Scope") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(serviceExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                    )
                    ExposedDropdownMenu(expanded = serviceExpanded, onDismissRequest = { serviceExpanded = false }) {
                        CompanyConstants.HVAC_SERVICE_TYPES.forEach { st ->
                            DropdownMenuItem(text = { Text(st) }, onClick = { serviceType = st; serviceExpanded = false })
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    ProjectStatus.entries.forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.label) })
                    }
                }
                OutlinedTextField(value = staff, onValueChange = { staff = it }, label = { Text("Assigned Staff / Technicians") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = startDate, onValueChange = { startDate = it }, label = { Text("Start Date") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = completionDate, onValueChange = { completionDate = it }, label = { Text("End Date") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(
                    value = budget,
                    onValueChange = { budget = it },
                    label = { Text("Estimated Budget (MVR)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description / Notes") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.trim().length < 2 || customer.trim().length < 2) {
                    error = "Enter project name and customer name."
                } else {
                    onSave(
                        HvacProject(
                            id = existing?.id ?: "",
                            projectCode = code.trim(),
                            projectName = name.trim(),
                            customerName = customer.trim(),
                            location = location.trim(),
                            serviceType = serviceType,
                            assignedStaff = staff.trim(),
                            status = status.name,
                            description = desc.trim(),
                            startDate = startDate.trim(),
                            completionDate = completionDate.trim(),
                            budgetLaari = MoneyMath.parseMvrToLaari(budget) ?: 0L,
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
