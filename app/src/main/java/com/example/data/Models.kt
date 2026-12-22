package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val label: String) {
    SUPER_ADMIN("Super Admin"),
    HEAD_OF_OPERATION("Head of Operation"),
    MANAGEMENT_VIEWER("Management / Viewer");

    companion object {
        fun fromRaw(raw: String?): UserRole = entries.firstOrNull { it.name == raw } ?: HEAD_OF_OPERATION
    }
}

enum class TxType(val label: String, val shortLabel: String) {
    FUND_RECEIVED("Fund Received", "Received"),
    EXPENSE("Daily Expense", "Expense"),
    FUND_RETURN("Fund Returned", "Returned"),
    BANK_DEPOSIT("Cash Deposited to Bank", "Deposit"),
    BANK_WITHDRAWAL("Cash Withdrawn from Bank", "Withdrawal"),
    INTERNAL_TRANSFER("Internal Bank Transfer", "Transfer"),
    CASH_ADJUSTMENT("Cash Adjustment", "Cash Adj.");

    companion object {
        fun fromRaw(raw: String?): TxType = entries.firstOrNull { it.name == raw } ?: EXPENSE
    }
}

enum class TxDirection(val label: String) {
    IN("Inflow (+)"),
    OUT("Outflow (-)");

    companion object {
        fun fromRaw(raw: String?): TxDirection = entries.firstOrNull { it.name == raw } ?: OUT
    }
}

enum class PaymentMethod(val label: String) {
    CASH("Cash"),
    BANK("Bank Transfer");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod = entries.firstOrNull { it.name == raw } ?: CASH
    }
}

enum class TxStatus(val label: String) {
    ACTIVE("Active"),
    REVERSED("Reversed"),
    VOIDED("Voided");

    companion object {
        fun fromRaw(raw: String?): TxStatus = entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class ProjectStatus(val label: String) {
    PLANNING("Planning"),
    ACTIVE("Active"),
    ON_HOLD("On Hold"),
    COMPLETED("Completed");

    companion object {
        fun fromRaw(raw: String?): ProjectStatus = entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class BackupSchedule(val label: String) {
    DAILY("Daily Backup"),
    WEEKLY("Weekly Backup"),
    MONTHLY("Monthly Archive");

    companion object {
        fun fromRaw(raw: String?): BackupSchedule = entries.firstOrNull { it.name == raw } ?: DAILY
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val mobileNumber: String = "",
    val designation: String = "HEAD OF OPERATION",
    val role: String = UserRole.HEAD_OF_OPERATION.name,
    val pinConfigured: Boolean = false,
    val themeMode: String = "SYSTEM",
    val emailBackupTo: String = "",
    val backupSchedule: String = BackupSchedule.DAILY.name,
    val openingCashLaari: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val resolvedRole: UserRole get() = UserRole.fromRaw(role)
    val resolvedBackupSchedule: BackupSchedule get() = BackupSchedule.fromRaw(backupSchedule)
}

@Keep
@IgnoreExtraProperties
data class BankAccount(
    @DocumentId val id: String = "",
    val bankName: String = "",
    val accountName: String = "",
    val accountNumber: String = "",
    val openingBalanceLaari: Long = 0L,
    val active: Boolean = true,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class HvacProject(
    @DocumentId val id: String = "",
    val projectCode: String = "",
    val projectName: String = "",
    val customerName: String = "",
    val location: String = "",
    val serviceType: String = "",
    val assignedStaff: String = "",
    val status: String = ProjectStatus.ACTIVE.name,
    val description: String = "",
    val startDate: String = "",
    val completionDate: String = "",
    val budgetLaari: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val resolvedStatus: ProjectStatus get() = ProjectStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class LedgerTransaction(
    @DocumentId val id: String = "",
    val txCode: String = "",
    val txType: String = TxType.EXPENSE.name,
    val amountLaari: Long = 0L,
    val direction: String = TxDirection.OUT.name,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val bankAccountId: String = "",
    val toBankAccountId: String = "",
    val bankName: String = "",
    val accountName: String = "",
    val category: String = "",
    val projectId: String = "",
    val projectName: String = "",
    val partyName: String = "",
    val reference: String = "",
    val purpose: String = "",
    val description: String = "",
    val notes: String = "",
    val receiptLocalUri: String = "",
    val txDate: String = "",
    val txTime: String = "",
    val status: String = TxStatus.ACTIVE.name,
    val reversalReason: String = "",
    val createdByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val resolvedType: TxType get() = TxType.fromRaw(txType)
    val resolvedDirection: TxDirection get() = TxDirection.fromRaw(direction)
    val resolvedMethod: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
    val resolvedStatus: TxStatus get() = TxStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class CustomCategory(
    @DocumentId val id: String = "",
    val name: String = "",
    val iconKey: String = "category",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val txId: String = "",
    val txCode: String = "",
    val action: String = "CREATE",
    val reason: String = "",
    val beforeSummary: String = "",
    val afterSummary: String = "",
    val actorName: String = "",
    val timestampLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BackupRecord(
    @DocumentId val id: String = "",
    val label: String = "",
    val scheduleType: String = "MANUAL",
    val txCount: Long = 0L,
    val bankCount: Long = 0L,
    val projectCount: Long = 0L,
    val totalBalanceLaari: Long = 0L,
    val snapshotJson: String = "{}",
    val timestampLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TeamMember(
    @DocumentId val id: String = "",
    val fullName: String = "",
    val email: String = "",
    val designation: String = "",
    val role: String = UserRole.MANAGEMENT_VIEWER.name,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val resolvedRole: UserRole get() = UserRole.fromRaw(role)
}
