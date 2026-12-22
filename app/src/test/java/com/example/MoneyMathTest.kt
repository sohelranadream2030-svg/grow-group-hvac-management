package com.example

import com.example.core.FinancialEngine
import com.example.core.MoneyMath
import com.example.data.BankAccount
import com.example.data.LedgerTransaction
import com.example.data.PaymentMethod
import com.example.data.TxDirection
import com.example.data.TxStatus
import com.example.data.TxType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MoneyMathTest {
    @Test
    fun reconciliationAndInternalTransfersStayExact() {
        val bml = BankAccount(id = "bml", bankName = "BML", accountName = "Ops", accountNumber = "7701", openingBalanceLaari = 100_000L)
        val mib = BankAccount(id = "mib", bankName = "MIB", accountName = "Reserve", accountNumber = "9901", openingBalanceLaari = 50_000L)
        val today = MoneyMath.currentMvtDate()
        val txs = listOf(
            // Receive cash 200.00
            LedgerTransaction(id = "1", txType = TxType.FUND_RECEIVED.name, amountLaari = 20_000L, direction = TxDirection.IN.name, paymentMethod = PaymentMethod.CASH.name, txDate = today, status = TxStatus.ACTIVE.name),
            // Receive bank 500.00 to BML
            LedgerTransaction(id = "2", txType = TxType.FUND_RECEIVED.name, amountLaari = 50_000L, direction = TxDirection.IN.name, paymentMethod = PaymentMethod.BANK.name, bankAccountId = "bml", txDate = today, status = TxStatus.ACTIVE.name),
            // Expense cash 45.75
            LedgerTransaction(id = "3", txType = TxType.EXPENSE.name, amountLaari = 4_575L, direction = TxDirection.OUT.name, paymentMethod = PaymentMethod.CASH.name, category = "Ferry Charges", txDate = today, status = TxStatus.ACTIVE.name),
            // Withdraw 100.00 from BML to Cash
            LedgerTransaction(id = "4", txType = TxType.BANK_WITHDRAWAL.name, amountLaari = 10_000L, direction = TxDirection.IN.name, paymentMethod = PaymentMethod.BANK.name, bankAccountId = "bml", txDate = today, status = TxStatus.ACTIVE.name),
            // Deposit 50.00 from Cash to MIB
            LedgerTransaction(id = "5", txType = TxType.BANK_DEPOSIT.name, amountLaari = 5_000L, direction = TxDirection.IN.name, paymentMethod = PaymentMethod.BANK.name, bankAccountId = "mib", txDate = today, status = TxStatus.ACTIVE.name),
            // Internal transfer 200.00 from BML to MIB (must NOT affect total company funds!)
            LedgerTransaction(id = "6", txType = TxType.INTERNAL_TRANSFER.name, amountLaari = 20_000L, direction = TxDirection.OUT.name, paymentMethod = PaymentMethod.BANK.name, bankAccountId = "bml", toBankAccountId = "mib", txDate = today, status = TxStatus.ACTIVE.name),
            // Fund return 25.00 cash
            LedgerTransaction(id = "7", txType = TxType.FUND_RETURN.name, amountLaari = 2_500L, direction = TxDirection.OUT.name, paymentMethod = PaymentMethod.CASH.name, txDate = today, status = TxStatus.ACTIVE.name),
            // Reversed expense (must be excluded!)
            LedgerTransaction(id = "8", txType = TxType.EXPENSE.name, amountLaari = 99_999L, direction = TxDirection.OUT.name, paymentMethod = PaymentMethod.CASH.name, txDate = today, status = TxStatus.REVERSED.name),
        )

        val summary = FinancialEngine.compute(openingCashLaari = 10_000L, bankAccounts = listOf(bml, mib), transactions = txs)
        // Expected cash: 100 + 200 + 100 - 45.75 - 25 - 50 = 279.25 (27925)
        assertEquals(27_925L, summary.cashBalanceLaari)
        // Expected BML: 1000 + 500 - 100 - 200 = 1200.00 (120000)
        assertEquals(120_000L, summary.bankSnapshots.first { it.account.id == "bml" }.currentBalanceLaari)
        // Expected MIB: 500 + 50 + 200 = 750.00 (75000)
        assertEquals(75_000L, summary.bankSnapshots.first { it.account.id == "mib" }.currentBalanceLaari)
        assertEquals(195_000L, summary.totalBankBalanceLaari)
        assertEquals(222_925L, summary.remainingFundsLaari)
        assertTrue(summary.isReconciled)
        assertEquals(0L, summary.reconciliationDiffLaari)
    }

    @Test
    fun calculatorPreventsDivideByZero() {
        assertTrue(MoneyMath.evaluateCalculator("100", "0", "÷").isFailure)
        assertEquals("250.5", MoneyMath.evaluateCalculator("501", "2", "÷").getOrNull())
        assertEquals("100.3", MoneyMath.evaluateCalculator("0.1", "100.2", "+").getOrNull())
    }
}
