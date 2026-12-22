package com.example.core

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.BankAccount
import com.example.data.HvacProject
import com.example.data.LedgerTransaction
import com.example.data.TxStatus
import com.example.data.TxType
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object PdfReportGenerator {
    private const val PAGE_W = 595 // A4 width in points
    private const val PAGE_H = 842 // A4 height in points
    private const val MARGIN = 36f

    fun generateReportPdf(
        context: Context,
        reportType: String,
        periodLabel: String,
        preparedBy: String,
        openingCashLaari: Long,
        bankAccounts: List<BankAccount>,
        projects: List<HvacProject>,
        transactions: List<LedgerTransaction>,
        startDate: String,
        endDate: String,
    ): File {
        val filtered = filterTransactions(reportType, transactions, startDate, endDate)
        val summary = FinancialEngine.compute(openingCashLaari, bankAccounts, filtered)

        val doc = PdfDocument()
        val logoBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.grow_group_logo)

        val brandOrange = Color.parseColor("#F26522")
        val brandNavy = Color.parseColor("#0F1A2E")
        val brandBlack = Color.parseColor("#0D0D0F")
        val subtleGrey = Color.parseColor("#64748B")
        val lightLine = Color.parseColor("#E2E8F0")
        val lightBg = Color.parseColor("#F8FAFC")

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = brandBlack; textSize = 15f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = brandOrange; textSize = 10.5f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = subtleGrey; textSize = 8.5f }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = brandNavy; textSize = 10.5f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = brandBlack; textSize = 8.5f }
        val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = brandBlack; textSize = 8.5f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = 8f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lightLine; strokeWidth = 0.8f }

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber).create())
        var canvas = page.canvas
        var y = MARGIN

        fun drawFooter() {
            canvas.drawLine(MARGIN, PAGE_H - 36f, PAGE_W - MARGIN, PAGE_H - 36f, linePaint)
            canvas.drawText(
                "${CompanyConstants.COMPANY_NAME} • TIN: ${CompanyConstants.COMPANY_TIN} • ${CompanyConstants.COMPANY_LOCATION}",
                MARGIN, PAGE_H - 22f, metaPaint
            )
            val pText = "Page $pageNumber"
            canvas.drawText(pText, PAGE_W - MARGIN - metaPaint.measureText(pText), PAGE_H - 22f, metaPaint)
        }

        fun drawHeader(isFirstPage: Boolean) {
            if (logoBitmap != null) {
                val targetW = if (isFirstPage) 132f else 90f
                val ratio = logoBitmap.height.toFloat() / logoBitmap.width.toFloat()
                val targetH = targetW * ratio
                val dest = Rect(MARGIN.toInt(), y.toInt(), (MARGIN + targetW).toInt(), (y + targetH).toInt())
                canvas.drawBitmap(logoBitmap, null, dest, null)
            }
            val rightX = PAGE_W - MARGIN
            val rTitle = reportType.uppercase()
            canvas.drawText(rTitle, rightX - subtitlePaint.measureText(rTitle), y + 14f, subtitlePaint)
            val coLine = CompanyConstants.COMPANY_NAME
            canvas.drawText(coLine, rightX - titlePaint.measureText(coLine), y + 32f, titlePaint)
            val tinLine = "TIN: ${CompanyConstants.COMPANY_TIN} | ${CompanyConstants.COMPANY_LOCATION}"
            canvas.drawText(tinLine, rightX - metaPaint.measureText(tinLine), y + 46f, metaPaint)
            val genLine = "Generated: ${MoneyMath.currentMvtDateTimeLabel()} | Period: $periodLabel"
            canvas.drawText(genLine, rightX - metaPaint.measureText(genLine), y + 58f, metaPaint)
            y += if (isFirstPage) 72f else 64f
            fillPaint.color = brandOrange
            canvas.drawRect(MARGIN, y, PAGE_W - MARGIN, y + 3f, fillPaint)
            y += 14f
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > PAGE_H - 52f) {
                drawFooter()
                doc.finishPage(page)
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber).create())
                canvas = page.canvas
                y = MARGIN
                drawHeader(isFirstPage = false)
            }
        }

        drawHeader(isFirstPage = true)

        // Meta strip
        fillPaint.color = lightBg
        canvas.drawRect(MARGIN, y, PAGE_W - MARGIN, y + 26f, fillPaint)
        canvas.drawText("Prepared By: $preparedBy (${CompanyConstants.DEFAULT_DESIGNATION})", MARGIN + 8f, y + 16f, boldBodyPaint)
        val recText = if (summary.isReconciled) "Reconciliation: BALANCED" else "Reconciliation: CHECK DIFF"
        canvas.drawText(recText, PAGE_W - MARGIN - 8f - boldBodyPaint.measureText(recText), y + 16f, boldBodyPaint)
        y += 38f

        // Financial Summary Grid
        canvas.drawText("EXECUTIVE FINANCIAL SUMMARY (MVR)", MARGIN, y, sectionPaint)
        y += 8f
        val kpis = listOf(
            "Opening Balance" to MoneyMath.formatMvr(summary.openingTotalLaari),
            "Total Funds Received" to MoneyMath.formatMvr(summary.totalReceivedLaari),
            "Cash Received" to MoneyMath.formatMvr(summary.cashReceivedLaari),
            "Bank Received" to MoneyMath.formatMvr(summary.bankReceivedLaari),
            "Total Expenses" to MoneyMath.formatMvr(summary.totalExpensesLaari),
            "Total Funds Returned" to MoneyMath.formatMvr(summary.totalReturnedLaari),
            "Available Cash Balance" to MoneyMath.formatMvr(summary.cashBalanceLaari),
            "Total Bank Balance" to MoneyMath.formatMvr(summary.totalBankBalanceLaari),
            "Closing Company Funds" to MoneyMath.formatMvr(summary.remainingFundsLaari),
        )
        val boxW = (PAGE_W - 2 * MARGIN - 16f) / 3f
        kpis.chunked(3).forEach { row ->
            ensureSpace(38f)
            row.forEachIndexed { idx, (label, value) ->
                val x = MARGIN + idx * (boxW + 8f)
                fillPaint.color = if (label == "Closing Company Funds") brandNavy else lightBg
                canvas.drawRect(x, y, x + boxW, y + 32f, fillPaint)
                canvas.drawRect(x, y, x + boxW, y + 32f, Paint().apply {
                    style = Paint.Style.STROKE; color = lightLine; strokeWidth = 0.7f
                })
                val lPaint = if (label == "Closing Company Funds") headerTextPaint else metaPaint
                val vPaint = if (label == "Closing Company Funds") {
                    Paint(boldBodyPaint).apply { color = Color.WHITE; textSize = 9.5f }
                } else {
                    Paint(boldBodyPaint).apply { textSize = 9.5f }
                }
                canvas.drawText(label, x + 7f, y + 12f, lPaint)
                canvas.drawText(value, x + 7f, y + 25f, vPaint)
            }
            y += 38f
        }
        y += 8f

        // Individual Bank Account Balances
        if (summary.bankSnapshots.isNotEmpty()) {
            ensureSpace(40f)
            canvas.drawText("BANK ACCOUNT BALANCES", MARGIN, y, sectionPaint)
            y += 8f
            fillPaint.color = brandNavy
            canvas.drawRect(MARGIN, y, PAGE_W - MARGIN, y + 18f, fillPaint)
            canvas.drawText("Bank & Account", MARGIN + 6f, y + 12f, headerTextPaint)
            canvas.drawText("Account No.", MARGIN + 230f, y + 12f, headerTextPaint)
            canvas.drawText("Opening", MARGIN + 345f, y + 12f, headerTextPaint)
            canvas.drawText("Current Balance", PAGE_W - MARGIN - 80f, y + 12f, headerTextPaint)
            y += 18f
            summary.bankSnapshots.forEach { snap ->
                ensureSpace(18f)
                canvas.drawText("${snap.account.bankName} - ${snap.account.accountName}".take(38), MARGIN + 6f, y + 12f, bodyPaint)
                canvas.drawText(snap.account.accountNumber.take(18), MARGIN + 230f, y + 12f, bodyPaint)
                canvas.drawText(MoneyMath.formatMvr(snap.account.openingBalanceLaari, false), MARGIN + 345f, y + 12f, bodyPaint)
                val bal = MoneyMath.formatMvr(snap.currentBalanceLaari, false)
                canvas.drawText(bal, PAGE_W - MARGIN - 6f - boldBodyPaint.measureText(bal), y + 12f, boldBodyPaint)
                y += 16f
                canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, linePaint)
            }
            y += 12f
        }

        // Category Breakdown if relevant
        if (reportType.contains("Category", true) || reportType.contains("Complete", true) || reportType.contains("Monthly", true)) {
            if (summary.categoryTotals.isNotEmpty()) {
                ensureSpace(40f)
                canvas.drawText("EXPENSE CATEGORY ANALYSIS", MARGIN, y, sectionPaint)
                y += 8f
                summary.categoryTotals.forEach { (cat, total) ->
                    ensureSpace(16f)
                    val pct = MoneyMath.percentage(total, summary.totalExpensesLaari)
                    canvas.drawText(cat.take(36), MARGIN + 6f, y + 11f, bodyPaint)
                    val right = "${MoneyMath.formatMvr(total)} (${String.format("%.1f%%", pct)})"
                    canvas.drawText(right, PAGE_W - MARGIN - 6f - boldBodyPaint.measureText(right), y + 11f, boldBodyPaint)
                    y += 15f
                    canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, linePaint)
                }
                y += 12f
            }
        }

        // HVAC Project Expenses
        if (reportType.contains("Project", true) || reportType.contains("Complete", true)) {
            if (projects.isNotEmpty()) {
                ensureSpace(40f)
                canvas.drawText("HVAC PROJECT EXPENSE SUMMARY", MARGIN, y, sectionPaint)
                y += 8f
                projects.forEach { proj ->
                    ensureSpace(16f)
                    val spent = summary.projectExpenseTotals[proj.id] ?: 0L
                    canvas.drawText("${proj.projectCode} • ${proj.projectName}".take(42), MARGIN + 6f, y + 11f, bodyPaint)
                    val amt = "Spent: ${MoneyMath.formatMvr(spent)} / Budget: ${MoneyMath.formatMvr(proj.budgetLaari)}"
                    canvas.drawText(amt, PAGE_W - MARGIN - 6f - bodyPaint.measureText(amt), y + 11f, bodyPaint)
                    y += 15f
                    canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, linePaint)
                }
                y += 12f
            }
        }

        // Detailed Transactions Table
        ensureSpace(48f)
        canvas.drawText("DETAILED TRANSACTION LEDGER (${filtered.size} RECORD${if (filtered.size == 1) "" else "S"})", MARGIN, y, sectionPaint)
        y += 8f
        fillPaint.color = brandNavy
        canvas.drawRect(MARGIN, y, PAGE_W - MARGIN, y + 18f, fillPaint)
        canvas.drawText("Date", MARGIN + 4f, y + 12f, headerTextPaint)
        canvas.drawText("Ref / Code", MARGIN + 62f, y + 12f, headerTextPaint)
        canvas.drawText("Type / Category", MARGIN + 150f, y + 12f, headerTextPaint)
        canvas.drawText("Description / Party", MARGIN + 255f, y + 12f, headerTextPaint)
        canvas.drawText("Mode", MARGIN + 408f, y + 12f, headerTextPaint)
        canvas.drawText("Amount (MVR)", PAGE_W - MARGIN - 62f, y + 12f, headerTextPaint)
        y += 18f

        if (filtered.isEmpty()) {
            canvas.drawText("No transactions recorded for this reporting period.", MARGIN + 8f, y + 16f, metaPaint)
            y += 28f
        } else {
            filtered.forEachIndexed { idx, tx ->
                ensureSpace(22f)
                if (idx % 2 == 1) {
                    fillPaint.color = lightBg
                    canvas.drawRect(MARGIN, y, PAGE_W - MARGIN, y + 17f, fillPaint)
                }
                val txtPaint = if (tx.resolvedStatus != TxStatus.ACTIVE) metaPaint else bodyPaint
                canvas.drawText(tx.txDate, MARGIN + 4f, y + 11f, txtPaint)
                canvas.drawText(tx.txCode.take(15), MARGIN + 62f, y + 11f, txtPaint)
                canvas.drawText(tx.category.ifBlank { tx.resolvedType.shortLabel }.take(18), MARGIN + 150f, y + 11f, txtPaint)
                canvas.drawText("${tx.description} (${tx.partyName})".take(26), MARGIN + 255f, y + 11f, txtPaint)
                canvas.drawText(if (tx.paymentMethod == "CASH") "Cash" else "Bank", MARGIN + 408f, y + 11f, txtPaint)
                val amtStr = MoneyMath.formatMvr(tx.amountLaari, false) + if (tx.resolvedStatus != TxStatus.ACTIVE) " [R]" else ""
                canvas.drawText(amtStr, PAGE_W - MARGIN - 4f - txtPaint.measureText(amtStr), y + 11f, txtPaint)
                y += 17f
                canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, linePaint)
            }
        }

        // Signature & Management Approval Block
        ensureSpace(92f)
        y += 26f
        val sigW = (PAGE_W - 2 * MARGIN - 48f) / 2f
        canvas.drawLine(MARGIN, y + 36f, MARGIN + sigW, y + 36f, linePaint)
        canvas.drawText("Prepared By: $preparedBy", MARGIN, y + 48f, boldBodyPaint)
        canvas.drawText(CompanyConstants.DEFAULT_DESIGNATION, MARGIN, y + 60f, metaPaint)

        val rightSigX = MARGIN + sigW + 48f
        canvas.drawLine(rightSigX, y + 36f, rightSigX + sigW, y + 36f, linePaint)
        canvas.drawText("Management Approval", rightSigX, y + 48f, boldBodyPaint)
        canvas.drawText("Signature, Date & Company Stamp", rightSigX, y + 60f, metaPaint)

        drawFooter()
        doc.finishPage(page)

        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val safeName = reportType.lowercase().replace(Regex("[^a-z0-9]+"), "_")
        val file = File(dir, "grow_group_${safeName}_${MoneyMath.currentMvtDate()}.pdf")
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()
        logoBitmap?.recycle()
        return file
    }

    fun generateCsvExport(
        context: Context,
        reportType: String,
        transactions: List<LedgerTransaction>,
        startDate: String,
        endDate: String,
    ): File {
        val filtered = filterTransactions(reportType, transactions, startDate, endDate)
        val sb = StringBuilder()
        sb.appendLine("${CompanyConstants.COMPANY_NAME},TIN: ${CompanyConstants.COMPANY_TIN},${reportType}")
        sb.appendLine("Transaction ID,Date (MVT),Time (MVT),Type,Direction,Payment Method,Bank Account,Category,Project,Party/Vendor,Reference,Description,Amount (MVR),Status,Notes")
        filtered.forEach { tx ->
            fun esc(s: String) = "\"" + s.replace("\"", "\"\"") + "\""
            sb.appendLine(
                listOf(
                    esc(tx.txCode), esc(tx.txDate), esc(tx.txTime),
                    esc(tx.resolvedType.label), esc(tx.direction), esc(tx.paymentMethod),
                    esc("${tx.bankName} ${tx.accountName}".trim()), esc(tx.category),
                    esc(tx.projectName), esc(tx.partyName), esc(tx.reference),
                    esc(tx.description), MoneyMath.formatPlainDecimal(tx.amountLaari),
                    esc(tx.status), esc(tx.notes)
                ).joinToString(",")
            )
        }
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, "grow_group_ledger_${MoneyMath.currentMvtDate()}.csv")
        file.writeText(sb.toString())
        return file
    }

    fun filterTransactions(
        reportType: String,
        transactions: List<LedgerTransaction>,
        startDate: String,
        endDate: String,
    ): List<LedgerTransaction> {
        val inRange = transactions.filter { it.txDate in startDate..endDate }
        return when {
            reportType.contains("Cash Statement", true) -> inRange.filter { it.paymentMethod == "CASH" }
            reportType.contains("Bank Statement", true) -> inRange.filter { it.paymentMethod == "BANK" || it.resolvedType == TxType.BANK_DEPOSIT || it.resolvedType == TxType.BANK_WITHDRAWAL || it.resolvedType == TxType.INTERNAL_TRANSFER }
            reportType.contains("Expense", true) -> inRange.filter { it.resolvedType == TxType.EXPENSE }
            reportType.contains("Money Received", true) -> inRange.filter { it.resolvedType == TxType.FUND_RECEIVED }
            reportType.contains("Money Returned", true) -> inRange.filter { it.resolvedType == TxType.FUND_RETURN }
            else -> inRange
        }
    }

    fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    fun printPdf(context: Context, pdfFile: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: android.os.Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                try {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination?.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, null)
    }
}
