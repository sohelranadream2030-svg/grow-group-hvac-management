package com.example.core

import com.example.data.BankAccount
import com.example.data.LedgerTransaction
import com.example.data.PaymentMethod
import com.example.data.TxDirection
import com.example.data.TxStatus
import com.example.data.TxType
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Decimal-safe integer minor-unit engine for Maldivian Rufiyaa (1 MVR = 100 Laari).
 * Never uses Double/Float for ledger arithmetic.
 */
object MoneyMath {
    private val mvtZone: TimeZone = TimeZone.getTimeZone("GMT+05:00")
    private val hundred = BigDecimal(100)

    fun parseMvrToLaari(input: String): Long? {
        val cleaned = input.trim().replace(",", "").replace("MVR", "", ignoreCase = true).trim()
        if (cleaned.isEmpty()) return null
        return try {
            val bd = BigDecimal(cleaned).setScale(2, RoundingMode.HALF_UP)
            val laari = bd.multiply(hundred).longValueExact()
            if (laari < 0L) null else laari
        } catch (_: Exception) {
            null
        }
    }

    fun formatMvr(laari: Long, includeCurrency: Boolean = true): String {
        val bd = BigDecimal.valueOf(laari).divide(hundred, 2, RoundingMode.HALF_UP)
        val df = DecimalFormat("#,##0.00")
        val absStr = df.format(bd.abs())
        val sign = if (laari < 0L) "-" else ""
        return if (includeCurrency) "$sign${CompanyConstants.CURRENCY} $absStr" else "$sign$absStr"
    }

    fun formatPlainDecimal(laari: Long): String {
        return BigDecimal.valueOf(laari).divide(hundred, 2, RoundingMode.HALF_UP).toPlainString()
    }

    fun percentage(part: Long, total: Long): Double {
        if (total <= 0L) return 0.0
        return BigDecimal.valueOf(part)
            .multiply(hundred)
            .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP)
            .toDouble()
    }

    fun currentMvtDate(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = mvtZone
    }.format(Date())

    fun currentMvtTime(): String = SimpleDateFormat("HH:mm:ss", Locale.US).apply {
        timeZone = mvtZone
    }.format(Date())

    fun currentMvtDateTimeLabel(): String = SimpleDateFormat("yyyy-MM-dd HH:mm 'MVT'", Locale.US).apply {
        timeZone = mvtZone
    }.format(Date())

    fun mvtDateDaysAgo(days: Int): String {
        val cal = Calendar.getInstance(mvtZone)
        cal.add(Calendar.DAY_OF_YEAR, -days)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = mvtZone
        }.format(cal.time)
    }

    fun mvtMonthStart(): String {
        val cal = Calendar.getInstance(mvtZone)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = mvtZone
        }.format(cal.time)
    }

    fun mvtYearStart(): String {
        val cal = Calendar.getInstance(mvtZone)
        cal.set(Calendar.MONTH, Calendar.JANUARY)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = mvtZone
        }.format(cal.time)
    }

    fun generateTxCode(type: TxType, existingCount: Int): String {
        val prefix = when (type) {
            TxType.FUND_RECEIVED -> "RCV"
            TxType.EXPENSE -> "EXP"
            TxType.FUND_RETURN -> "RET"
            TxType.BANK_DEPOSIT -> "DEP"
            TxType.BANK_WITHDRAWAL -> "WDR"
            TxType.INTERNAL_TRANSFER -> "TRF"
            TxType.CASH_ADJUSTMENT -> "ADJ"
        }
        val dateCompact = currentMvtDate().replace("-", "")
        val seq = (existingCount + 1).toString().padStart(3, '0')
        val rand = ((System.nanoTime() % 900L) + 100L).toString()
        return "GG-$prefix-$dateCompact-$seq$rand"
    }

    /** Exact BigDecimal arithmetic for the built-in calculator. Prevents division by zero. */
    fun evaluateCalculator(leftRaw: String, rightRaw: String, op: String): Result<String> {
        val a = leftRaw.trim().toBigDecimalOrNull()
            ?: return Result.failure(IllegalArgumentException("Enter a valid first number."))
        val b = rightRaw.trim().toBigDecimalOrNull()
            ?: return Result.failure(IllegalArgumentException("Enter a valid second number."))
        return try {
            val res = when (op) {
                "+" -> a.add(b)
                "-" -> a.subtract(b)
                "×" -> a.multiply(b)
                "÷" -> {
                    if (b.compareTo(BigDecimal.ZERO) == 0) {
                        return Result.failure(ArithmeticException("Cannot divide by zero."))
                    }
                    a.divide(b, 6, RoundingMode.HALF_UP)
                }
                else -> return Result.failure(IllegalArgumentException("Unsupported operation."))
            }.stripTrailingZeros()
            Result.success(if (res.compareTo(BigDecimal.ZERO) == 0) "0" else res.toPlainString())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

data class BankBalanceSnapshot(
    val account: BankAccount,
    val depositsLaari: Long,
    val withdrawalsLaari: Long,
    val bankReceiptsLaari: Long,
    val bankExpensesLaari: Long,
    val bankReturnsLaari: Long,
    val transfersInLaari: Long,
    val transfersOutLaari: Long,
    val currentBalanceLaari: Long,
)

data class FinancialSummary(
    val openingCashLaari: Long = 0L,
    val openingBankLaari: Long = 0L,
    val openingTotalLaari: Long = 0L,
    val totalReceivedLaari: Long = 0L,
    val cashReceivedLaari: Long = 0L,
    val bankReceivedLaari: Long = 0L,
    val totalExpensesLaari: Long = 0L,
    val cashExpensesLaari: Long = 0L,
    val bankExpensesLaari: Long = 0L,
    val totalReturnedLaari: Long = 0L,
    val cashReturnedLaari: Long = 0L,
    val bankReturnedLaari: Long = 0L,
    val bankWithdrawalsToCashLaari: Long = 0L,
    val cashDepositsToBankLaari: Long = 0L,
    val cashAdjustmentsNetLaari: Long = 0L,
    val cashBalanceLaari: Long = 0L,
    val totalBankBalanceLaari: Long = 0L,
    val remainingFundsLaari: Long = 0L,
    val isReconciled: Boolean = true,
    val reconciliationDiffLaari: Long = 0L,
    val todayTransactionsCount: Int = 0,
    val todayExpensesLaari: Long = 0L,
    val todayReceivedLaari: Long = 0L,
    val weeklyExpensesLaari: Long = 0L,
    val weeklyReceivedLaari: Long = 0L,
    val monthlyExpensesLaari: Long = 0L,
    val monthlyReceivedLaari: Long = 0L,
    val yearlyExpensesLaari: Long = 0L,
    val bankSnapshots: List<BankBalanceSnapshot> = emptyList(),
    val categoryTotals: List<Pair<String, Long>> = emptyList(),
    val projectExpenseTotals: Map<String, Long> = emptyMap(),
    val lastSevenDaysExpense: List<Pair<String, Long>> = emptyList(),
    val activeTxCount: Int = 0,
)

object FinancialEngine {
    fun compute(
        openingCashLaari: Long,
        bankAccounts: List<BankAccount>,
        transactions: List<LedgerTransaction>,
    ): FinancialSummary {
        val activeTxs = transactions.filter { it.resolvedStatus == TxStatus.ACTIVE }
        val today = MoneyMath.currentMvtDate()
        val weekStart = MoneyMath.mvtDateDaysAgo(6)
        val monthStart = MoneyMath.mvtMonthStart()
        val yearStart = MoneyMath.mvtYearStart()

        var cashReceived = 0L
        var bankReceived = 0L
        var cashExpenses = 0L
        var bankExpenses = 0L
        var cashReturned = 0L
        var bankReturned = 0L
        var withdrawalsToCash = 0L
        var depositsToBank = 0L
        var cashAdjNet = 0L

        var todayTxCount = 0
        var todayExp = 0L
        var todayRcv = 0L
        var weekExp = 0L
        var weekRcv = 0L
        var monthExp = 0L
        var monthRcv = 0L
        var yearExp = 0L

        val categoryMap = linkedMapOf<String, Long>()
        val projectMap = linkedMapOf<String, Long>()

        val bankReceiptsMap = mutableMapOf<String, Long>()
        val bankDepositsMap = mutableMapOf<String, Long>()
        val bankWithdrawalsMap = mutableMapOf<String, Long>()
        val bankExpensesMap = mutableMapOf<String, Long>()
        val bankReturnsMap = mutableMapOf<String, Long>()
        val transfersInMap = mutableMapOf<String, Long>()
        val transfersOutMap = mutableMapOf<String, Long>()

        val dailyExpenseBuckets = linkedMapOf<String, Long>()
        for (d in 6 downTo 0) {
            dailyExpenseBuckets[MoneyMath.mvtDateDaysAgo(d)] = 0L
        }

        for (tx in activeTxs) {
            val amount = tx.amountLaari
            val type = tx.resolvedType
            val method = tx.resolvedMethod
            val dir = tx.resolvedDirection
            val date = tx.txDate

            if (date == today) todayTxCount++

            when (type) {
                TxType.FUND_RECEIVED -> {
                    if (method == PaymentMethod.CASH) cashReceived += amount
                    else {
                        bankReceived += amount
                        if (tx.bankAccountId.isNotBlank()) {
                            bankReceiptsMap[tx.bankAccountId] = (bankReceiptsMap[tx.bankAccountId] ?: 0L) + amount
                        }
                    }
                    if (date == today) todayRcv += amount
                    if (date >= weekStart && date <= today) weekRcv += amount
                    if (date >= monthStart && date <= today) monthRcv += amount
                }

                TxType.EXPENSE -> {
                    if (method == PaymentMethod.CASH) cashExpenses += amount
                    else {
                        bankExpenses += amount
                        if (tx.bankAccountId.isNotBlank()) {
                            bankExpensesMap[tx.bankAccountId] = (bankExpensesMap[tx.bankAccountId] ?: 0L) + amount
                        }
                    }
                    val cat = tx.category.ifBlank { "Other Expenses" }
                    categoryMap[cat] = (categoryMap[cat] ?: 0L) + amount
                    if (tx.projectId.isNotBlank()) {
                        projectMap[tx.projectId] = (projectMap[tx.projectId] ?: 0L) + amount
                    }
                    if (date == today) todayExp += amount
                    if (date >= weekStart && date <= today) weekExp += amount
                    if (date >= monthStart && date <= today) monthExp += amount
                    if (date >= yearStart && date <= today) yearExp += amount
                    if (dailyExpenseBuckets.containsKey(date)) {
                        dailyExpenseBuckets[date] = (dailyExpenseBuckets[date] ?: 0L) + amount
                    }
                }

                TxType.FUND_RETURN -> {
                    if (method == PaymentMethod.CASH) cashReturned += amount
                    else {
                        bankReturned += amount
                        if (tx.bankAccountId.isNotBlank()) {
                            bankReturnsMap[tx.bankAccountId] = (bankReturnsMap[tx.bankAccountId] ?: 0L) + amount
                        }
                    }
                }

                TxType.BANK_WITHDRAWAL -> {
                    withdrawalsToCash += amount
                    if (tx.bankAccountId.isNotBlank()) {
                        bankWithdrawalsMap[tx.bankAccountId] = (bankWithdrawalsMap[tx.bankAccountId] ?: 0L) + amount
                    }
                }

                TxType.BANK_DEPOSIT -> {
                    depositsToBank += amount
                    if (tx.bankAccountId.isNotBlank()) {
                        bankDepositsMap[tx.bankAccountId] = (bankDepositsMap[tx.bankAccountId] ?: 0L) + amount
                    }
                }

                TxType.INTERNAL_TRANSFER -> {
                    if (tx.bankAccountId.isNotBlank()) {
                        transfersOutMap[tx.bankAccountId] = (transfersOutMap[tx.bankAccountId] ?: 0L) + amount
                    }
                    if (tx.toBankAccountId.isNotBlank()) {
                        transfersInMap[tx.toBankAccountId] = (transfersInMap[tx.toBankAccountId] ?: 0L) + amount
                    }
                }

                TxType.CASH_ADJUSTMENT -> {
                    cashAdjNet += if (dir == TxDirection.IN) amount else -amount
                }
            }
        }

        val totalReceived = cashReceived + bankReceived
        val totalExpenses = cashExpenses + bankExpenses
        val totalReturned = cashReturned + bankReturned
        val openingBank = bankAccounts.sumOf { it.openingBalanceLaari }
        val openingTotal = openingCashLaari + openingBank

        // Exact cash formula
        val cashBalance = openingCashLaari + cashReceived + withdrawalsToCash + cashAdjNet -
            cashExpenses - cashReturned - depositsToBank

        // Individual bank account balances
        val snapshots = bankAccounts.map { acct ->
            val rcv = bankReceiptsMap[acct.id] ?: 0L
            val dep = bankDepositsMap[acct.id] ?: 0L
            val wdr = bankWithdrawalsMap[acct.id] ?: 0L
            val exp = bankExpensesMap[acct.id] ?: 0L
            val ret = bankReturnsMap[acct.id] ?: 0L
            val trIn = transfersInMap[acct.id] ?: 0L
            val trOut = transfersOutMap[acct.id] ?: 0L
            val bal = acct.openingBalanceLaari + rcv + dep + trIn - exp - ret - wdr - trOut
            BankBalanceSnapshot(
                account = acct,
                depositsLaari = dep,
                withdrawalsLaari = wdr,
                bankReceiptsLaari = rcv,
                bankExpensesLaari = exp,
                bankReturnsLaari = ret,
                transfersInLaari = trIn,
                transfersOutLaari = trOut,
                currentBalanceLaari = bal,
            )
        }
        val totalBankBalance = snapshots.sumOf { it.currentBalanceLaari }

        // Exact remaining funds formula
        val remainingFunds = openingTotal + totalReceived + cashAdjNet - totalExpenses - totalReturned
        val diff = (cashBalance + totalBankBalance) - remainingFunds

        return FinancialSummary(
            openingCashLaari = openingCashLaari,
            openingBankLaari = openingBank,
            openingTotalLaari = openingTotal,
            totalReceivedLaari = totalReceived,
            cashReceivedLaari = cashReceived,
            bankReceivedLaari = bankReceived,
            totalExpensesLaari = totalExpenses,
            cashExpensesLaari = cashExpenses,
            bankExpensesLaari = bankExpenses,
            totalReturnedLaari = totalReturned,
            cashReturnedLaari = cashReturned,
            bankReturnedLaari = bankReturned,
            bankWithdrawalsToCashLaari = withdrawalsToCash,
            cashDepositsToBankLaari = depositsToBank,
            cashAdjustmentsNetLaari = cashAdjNet,
            cashBalanceLaari = cashBalance,
            totalBankBalanceLaari = totalBankBalance,
            remainingFundsLaari = remainingFunds,
            isReconciled = diff == 0L,
            reconciliationDiffLaari = diff,
            todayTransactionsCount = todayTxCount,
            todayExpensesLaari = todayExp,
            todayReceivedLaari = todayRcv,
            weeklyExpensesLaari = weekExp,
            weeklyReceivedLaari = weekRcv,
            monthlyExpensesLaari = monthExp,
            monthlyReceivedLaari = monthRcv,
            yearlyExpensesLaari = yearExp,
            bankSnapshots = snapshots,
            categoryTotals = categoryMap.entries.sortedByDescending { it.value }.map { it.key to it.value },
            projectExpenseTotals = projectMap,
            lastSevenDaysExpense = dailyExpenseBuckets.entries.map { it.key to it.value },
            activeTxCount = activeTxs.size,
        )
    }
}
