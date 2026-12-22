package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.CompanyConstants
import com.example.core.FinancialEngine
import com.example.core.MoneyMath
import com.example.core.PdfReportGenerator
import com.example.data.BankAccount
import com.example.data.HvacProject
import com.example.data.LedgerTransaction
import com.example.data.UserProfile
import com.example.ui.components.GrowLogoBadge
import com.example.ui.components.MoneyText
import com.example.ui.theme.JetBrainsMono
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    profile: UserProfile?,
    banks: List<BankAccount>,
    projects: List<HvacProject>,
    transactions: List<LedgerTransaction>,
    onBack: () -> Unit,
    onMessage: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    var reportType by remember { mutableStateOf(CompanyConstants.REPORT_TYPES.first()) }
    var startDate by remember { mutableStateOf(MoneyMath.mvtMonthStart()) }
    var endDate by remember { mutableStateOf(MoneyMath.currentMvtDate()) }
    var typeExpanded by remember { mutableStateOf(false) }
    var lastPdfFile by remember { mutableStateOf<File?>(null) }

    val filtered = remember(reportType, transactions, startDate, endDate) {
        PdfReportGenerator.filterTransactions(reportType, transactions, startDate, endDate)
    }
    val previewSummary = remember(profile, banks, filtered) {
        FinancialEngine.compute(profile?.openingCashLaari ?: 0L, banks, filtered)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("PDF & Excel Reports", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Branded with official Grow Group logo & TIN", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    ExposedDropdownMenuBox(expanded = typeExpanded, onExpandedChange = { typeExpanded = it }) {
                        OutlinedTextField(
                            value = reportType,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Report Type (12 Templates)") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(typeExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth(),
                        )
                        ExposedDropdownMenu(expanded = typeExpanded, onDismissRequest = { typeExpanded = false }) {
                            CompanyConstants.REPORT_TYPES.forEach { rt ->
                                DropdownMenuItem(
                                    text = { Text(rt) },
                                    onClick = {
                                        reportType = rt
                                        val today = MoneyMath.currentMvtDate()
                                        when (rt) {
                                            "Daily Financial Report" -> { startDate = today; endDate = today }
                                            "Weekly Financial Report" -> { startDate = MoneyMath.mvtDateDaysAgo(6); endDate = today }
                                            "Monthly Financial Report" -> { startDate = MoneyMath.mvtMonthStart(); endDate = today }
                                            "Complete Financial Statement" -> { startDate = MoneyMath.mvtYearStart(); endDate = today }
                                        }
                                        typeExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = startDate, onValueChange = { startDate = it }, label = { Text("Start Date") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = endDate, onValueChange = { endDate = it }, label = { Text("End Date") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Button(
                        onClick = {
                            try {
                                val file = PdfReportGenerator.generateReportPdf(
                                    context = context,
                                    reportType = reportType,
                                    periodLabel = "$startDate to $endDate",
                                    preparedBy = profile?.fullName?.ifBlank { CompanyConstants.DEFAULT_DESIGNATION } ?: CompanyConstants.DEFAULT_DESIGNATION,
                                    openingCashLaari = profile?.openingCashLaari ?: 0L,
                                    bankAccounts = banks,
                                    projects = projects,
                                    transactions = transactions,
                                    startDate = startDate,
                                    endDate = endDate,
                                )
                                lastPdfFile = file
                                onMessage("PDF generated: ${file.name}")
                            } catch (e: Exception) {
                                onMessage("PDF failed: ${e.message}")
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("generate_pdf_button"),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Generate Official PDF Report", fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val pdf = lastPdfFile ?: runCatching {
                                    PdfReportGenerator.generateReportPdf(
                                        context, reportType, "$startDate to $endDate",
                                        profile?.fullName ?: CompanyConstants.DEFAULT_DESIGNATION,
                                        profile?.openingCashLaari ?: 0L, banks, projects, transactions, startDate, endDate
                                    )
                                }.getOrNull()
                                if (pdf != null) {
                                    lastPdfFile = pdf
                                    PdfReportGenerator.shareFile(context, pdf, "application/pdf", "$reportType — ${CompanyConstants.COMPANY_NAME}")
                                } else onMessage("Unable to share PDF.")
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Share, null)
                            Spacer(Modifier.width(4.dp))
                            Text("Share PDF")
                        }
                        OutlinedButton(
                            onClick = {
                                val pdf = lastPdfFile ?: runCatching {
                                    PdfReportGenerator.generateReportPdf(
                                        context, reportType, "$startDate to $endDate",
                                        profile?.fullName ?: CompanyConstants.DEFAULT_DESIGNATION,
                                        profile?.openingCashLaari ?: 0L, banks, projects, transactions, startDate, endDate
                                    )
                                }.getOrNull()
                                if (pdf != null) {
                                    lastPdfFile = pdf
                                    PdfReportGenerator.printPdf(context, pdf, reportType)
                                } else onMessage("Unable to open print preview.")
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Print, null)
                            Spacer(Modifier.width(4.dp))
                            Text("Print")
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                val csv = PdfReportGenerator.generateCsvExport(context, reportType, transactions, startDate, endDate)
                                PdfReportGenerator.shareFile(context, csv, "text/csv", "Excel CSV — $reportType")
                            }.onFailure { onMessage("CSV export failed: ${it.message}") }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(Icons.Rounded.TableChart, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Export & Share Excel CSV")
                    }
                }
            }
        }

        // Live branded document preview
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        GrowLogoBadge(height = 34.dp, horizontalPadding = 8.dp, verticalPadding = 4.dp)
                        Column(horizontalAlignment = Alignment.End) {
                            Text("LIVE PREVIEW", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            Text("TIN: ${CompanyConstants.COMPANY_TIN}", fontFamily = JetBrainsMono, fontSize = 10.sp)
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.primary, thickness = 2.dp)
                    Text(reportType, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Period: $startDate to $endDate • ${filtered.size} record(s)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    HorizontalDivider()
                    PreviewRow("Opening Balance", previewSummary.openingTotalLaari)
                    PreviewRow("Total Funds Received", previewSummary.totalReceivedLaari)
                    PreviewRow("Total Expenses", previewSummary.totalExpensesLaari)
                    PreviewRow("Total Funds Returned", previewSummary.totalReturnedLaari)
                    PreviewRow("Cash Balance", previewSummary.cashBalanceLaari)
                    PreviewRow("Bank Balance", previewSummary.totalBankBalanceLaari)
                    HorizontalDivider()
                    PreviewRow("Closing Company Funds", previewSummary.remainingFundsLaari, bold = true)
                    if (lastPdfFile != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Description, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(6.dp))
                            Text("Saved: ${lastPdfFile!!.name}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(60.dp)) }
    }
}

@Composable
private fun PreviewRow(label: String, laari: Long, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
        MoneyText(laari, fontSize = if (bold) 14.sp else 12.sp, fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold)
    }
}
