package com.example.data

import android.content.Context
import com.example.R
import com.example.core.CompanyConstants
import com.example.core.MoneyMath
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import kotlin.coroutines.cancellation.CancellationException

class GrowRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> Flow<T>.logStreamErrors(uid: String, path: String, op: OperationType): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val ex = firestoreError ?: (error as? Exception)
            if (ex != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(ex, op, path)
            }
            throw error
        }

    fun observeProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    else null
                }
                .logStreamErrors(uid, path, OperationType.GET)
        )
    }

    fun observeBankAccounts(uid: String): Flow<List<BankAccount>> = flow {
        val path = "users/$uid/bankAccounts"
        emitAll(
            userDoc(uid).collection("bankAccounts").snapshots()
                .map { it.toObjects(BankAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logStreamErrors(uid, path, OperationType.LIST)
        )
    }

    fun observeProjects(uid: String): Flow<List<HvacProject>> = flow {
        val path = "users/$uid/projects"
        emitAll(
            userDoc(uid).collection("projects").snapshots()
                .map { it.toObjects(HvacProject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logStreamErrors(uid, path, OperationType.LIST)
        )
    }

    fun observeTransactions(uid: String): Flow<List<LedgerTransaction>> = flow {
        val path = "users/$uid/transactions"
        emitAll(
            userDoc(uid).collection("transactions").snapshots()
                .map { snap ->
                    snap.toObjects(LedgerTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<LedgerTransaction> { it.txDate }
                                .thenByDescending { it.txTime }
                                .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                        )
                }
                .logStreamErrors(uid, path, OperationType.LIST)
        )
    }

    fun observeCustomCategories(uid: String): Flow<List<CustomCategory>> = flow {
        val path = "users/$uid/categories"
        emitAll(
            userDoc(uid).collection("categories").snapshots()
                .map { snap ->
                    snap.toObjects(CustomCategory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase() }
                }
                .logStreamErrors(uid, path, OperationType.LIST)
        )
    }

    fun observeAuditLogs(uid: String): Flow<List<AuditLog>> = flow {
        val path = "users/$uid/auditLogs"
        emitAll(
            userDoc(uid).collection("auditLogs").snapshots()
                .map { snap ->
                    snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logStreamErrors(uid, path, OperationType.LIST)
        )
    }

    fun observeBackups(uid: String): Flow<List<BackupRecord>> = flow {
        val path = "users/$uid/backups"
        emitAll(
            userDoc(uid).collection("backups").snapshots()
                .map { snap ->
                    snap.toObjects(BackupRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logStreamErrors(uid, path, OperationType.LIST)
        )
    }

    fun observeTeamMembers(uid: String): Flow<List<TeamMember>> = flow {
        val path = "users/$uid/teamMembers"
        emitAll(
            userDoc(uid).collection("teamMembers").snapshots()
                .map { snap ->
                    snap.toObjects(TeamMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.fullName.lowercase() }
                }
                .logStreamErrors(uid, path, OperationType.LIST)
        )
    }

    private suspend fun appendAuditLog(
        uid: String,
        txId: String,
        txCode: String,
        action: String,
        reason: String,
        beforeSummary: String,
        afterSummary: String,
        actorName: String,
    ) {
        val ref = userDoc(uid).collection("auditLogs").document()
        val payload = mapOf(
            "txId" to txId.take(128),
            "txCode" to txCode.take(60),
            "action" to action,
            "reason" to reason.take(500),
            "beforeSummary" to beforeSummary.take(1000),
            "afterSummary" to afterSummary.take(1000),
            "actorName" to actorName.ifBlank { "Operator" }.take(100),
            "timestampLabel" to MoneyMath.currentMvtDateTimeLabel(),
            "createdAt" to FieldValue.serverTimestamp(),
        )
        ref.set(payload).await()
    }

    suspend fun createOrUpdateProfile(profile: UserProfile): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        val path = "users/$uid"
        return try {
            val verifiedEmail = auth.currentUser?.email ?: profile.email
            val isVerifiedBootstrap = auth.currentUser?.isEmailVerified == true &&
                verifiedEmail.equals(CompanyConstants.BOOTSTRAP_OWNER_EMAIL, ignoreCase = true)
            val safeRole = if (isVerifiedBootstrap) UserRole.SUPER_ADMIN.name else UserRole.HEAD_OF_OPERATION.name

            val docRef = userDoc(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "fullName" to profile.fullName.trim().ifBlank { "Grow Operator" }.take(100),
                    "email" to verifiedEmail.trim().take(150),
                    "mobileNumber" to profile.mobileNumber.trim().take(32),
                    "designation" to profile.designation.trim().ifBlank { CompanyConstants.DEFAULT_DESIGNATION }.take(80),
                    "role" to safeRole,
                    "pinConfigured" to profile.pinConfigured,
                    "themeMode" to profile.themeMode,
                    "emailBackupTo" to profile.emailBackupTo.trim().ifBlank { verifiedEmail }.take(300),
                    "backupSchedule" to profile.backupSchedule,
                    "openingCashLaari" to profile.openingCashLaari.coerceAtLeast(0L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
                appendAuditLog(
                    uid = uid, txId = uid, txCode = "PROFILE", action = "PROFILE",
                    reason = "Initial account registration completed",
                    beforeSummary = "None", afterSummary = "${profile.fullName} (${profile.designation})",
                    actorName = profile.fullName
                )
            } else {
                docRef.update(
                    mapOf(
                        "fullName" to profile.fullName.trim().ifBlank { "Grow Operator" }.take(100),
                        "email" to verifiedEmail.trim().take(150),
                        "mobileNumber" to profile.mobileNumber.trim().take(32),
                        "designation" to profile.designation.trim().ifBlank { CompanyConstants.DEFAULT_DESIGNATION }.take(80),
                        "pinConfigured" to profile.pinConfigured,
                        "themeMode" to profile.themeMode,
                        "emailBackupTo" to profile.emailBackupTo.trim().take(300),
                        "backupSchedule" to profile.backupSchedule,
                        "openingCashLaari" to profile.openingCashLaari.coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfilePreferences(
        themeMode: String? = null,
        pinConfigured: Boolean? = null,
        openingCashLaari: Long? = null,
        emailBackupTo: String? = null,
        backupSchedule: String? = null,
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            if (themeMode != null) updates["themeMode"] = themeMode
            if (pinConfigured != null) updates["pinConfigured"] = pinConfigured
            if (openingCashLaari != null) updates["openingCashLaari"] = openingCashLaari.coerceAtLeast(0L)
            if (emailBackupTo != null) updates["emailBackupTo"] = emailBackupTo.trim().take(300)
            if (backupSchedule != null) updates["backupSchedule"] = backupSchedule
            userDoc(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveBankAccount(account: BankAccount): Result<String> {
        var path = "users/bankAccounts"
        return try {
            val uid = requireUserId()
            require(account.bankName.trim().length >= 2) { "Bank name must be at least 2 characters." }
            require(account.accountName.trim().length >= 2) { "Account name must be at least 2 characters." }
            require(account.accountNumber.trim().length >= 2) { "Account number is required." }
            val col = userDoc(uid).collection("bankAccounts")
            val docRef = if (account.id.isBlank()) col.document() else col.document(account.id)
            path = docRef.path
            if (account.id.isBlank()) {
                docRef.set(
                    mapOf(
                        "bankName" to account.bankName.trim().take(100),
                        "accountName" to account.accountName.trim().take(100),
                        "accountNumber" to account.accountNumber.trim().take(60),
                        "openingBalanceLaari" to account.openingBalanceLaari.coerceAtLeast(0L),
                        "active" to account.active,
                        "notes" to account.notes.trim().take(500),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "bankName" to account.bankName.trim().take(100),
                        "accountName" to account.accountName.trim().take(100),
                        "accountNumber" to account.accountNumber.trim().take(60),
                        "openingBalanceLaari" to account.openingBalanceLaari.coerceAtLeast(0L),
                        "active" to account.active,
                        "notes" to account.notes.trim().take(500),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveProject(project: HvacProject): Result<String> {
        var path = "users/projects"
        return try {
            val uid = requireUserId()
            require(project.projectName.trim().length >= 2) { "Project name is required." }
            require(project.customerName.trim().length >= 2) { "Customer name is required." }
            val col = userDoc(uid).collection("projects")
            val docRef = if (project.id.isBlank()) col.document() else col.document(project.id)
            path = docRef.path
            val baseMap = mapOf(
                "projectCode" to project.projectCode.trim().ifBlank { "GG-HVAC-${(System.nanoTime() % 9000) + 1000}" }.take(40),
                "projectName" to project.projectName.trim().take(120),
                "customerName" to project.customerName.trim().take(120),
                "location" to project.location.trim().ifBlank { "Male', Maldives" }.take(120),
                "serviceType" to project.serviceType.trim().ifBlank { "AC Maintenance" }.take(80),
                "assignedStaff" to project.assignedStaff.trim().take(200),
                "status" to project.status,
                "description" to project.description.trim().take(1000),
                "startDate" to project.startDate.trim().ifBlank { MoneyMath.currentMvtDate() }.take(20),
                "completionDate" to project.completionDate.trim().take(20),
                "budgetLaari" to project.budgetLaari.coerceAtLeast(0L),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (project.id.isBlank()) {
                docRef.set(baseMap + ("createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                docRef.update(baseMap).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addTransaction(tx: LedgerTransaction, actorName: String): Result<String> {
        var path = "users/transactions"
        return try {
            val uid = requireUserId()
            require(tx.amountLaari > 0L) { "Amount must be greater than MVR 0.00." }
            require(tx.description.isNotBlank()) { "Description is required." }
            require(tx.partyName.isNotBlank()) { "Party / Vendor / Source name is required." }
            val docRef = userDoc(uid).collection("transactions").document()
            path = docRef.path
            val payload = mapOf(
                "txCode" to tx.txCode.take(50),
                "txType" to tx.txType,
                "amountLaari" to tx.amountLaari,
                "direction" to tx.direction,
                "paymentMethod" to tx.paymentMethod,
                "bankAccountId" to tx.bankAccountId.take(128),
                "toBankAccountId" to tx.toBankAccountId.take(128),
                "bankName" to tx.bankName.take(100),
                "accountName" to tx.accountName.take(100),
                "category" to tx.category.ifBlank { "Other Expenses" }.take(80),
                "projectId" to tx.projectId.take(128),
                "projectName" to tx.projectName.take(120),
                "partyName" to tx.partyName.trim().take(120),
                "reference" to tx.reference.trim().take(120),
                "purpose" to tx.purpose.trim().take(200),
                "description" to tx.description.trim().take(500),
                "notes" to tx.notes.trim().take(1000),
                "receiptLocalUri" to tx.receiptLocalUri.take(500),
                "txDate" to tx.txDate.ifBlank { MoneyMath.currentMvtDate() },
                "txTime" to tx.txTime.ifBlank { MoneyMath.currentMvtTime() },
                "status" to TxStatus.ACTIVE.name,
                "reversalReason" to "",
                "createdByName" to actorName.ifBlank { "Head of Operation" }.take(100),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            appendAuditLog(
                uid = uid,
                txId = docRef.id,
                txCode = tx.txCode,
                action = "CREATE",
                reason = "New ${tx.resolvedType.label} recorded",
                beforeSummary = "None",
                afterSummary = "${tx.resolvedType.label}: ${MoneyMath.formatMvr(tx.amountLaari)} (${tx.partyName})",
                actorName = actorName,
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTransaction(
        original: LedgerTransaction,
        updated: LedgerTransaction,
        reason: String,
        actorName: String,
    ): Result<Unit> {
        var path = "users/transactions/${original.id}"
        return try {
            val uid = requireUserId()
            require(original.id.isNotBlank()) { "Transaction ID missing." }
            require(updated.amountLaari > 0L) { "Amount must be greater than MVR 0.00." }
            require(reason.isNotBlank()) { "Please enter a reason for modification." }
            val docRef = userDoc(uid).collection("transactions").document(original.id)
            path = docRef.path
            docRef.update(
                mapOf(
                    "txType" to updated.txType,
                    "amountLaari" to updated.amountLaari,
                    "direction" to updated.direction,
                    "paymentMethod" to updated.paymentMethod,
                    "bankAccountId" to updated.bankAccountId.take(128),
                    "toBankAccountId" to updated.toBankAccountId.take(128),
                    "bankName" to updated.bankName.take(100),
                    "accountName" to updated.accountName.take(100),
                    "category" to updated.category.ifBlank { "Other Expenses" }.take(80),
                    "projectId" to updated.projectId.take(128),
                    "projectName" to updated.projectName.take(120),
                    "partyName" to updated.partyName.trim().take(120),
                    "reference" to updated.reference.trim().take(120),
                    "purpose" to updated.purpose.trim().take(200),
                    "description" to updated.description.trim().take(500),
                    "notes" to updated.notes.trim().take(1000),
                    "receiptLocalUri" to updated.receiptLocalUri.take(500),
                    "txDate" to updated.txDate,
                    "txTime" to updated.txTime,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            appendAuditLog(
                uid = uid,
                txId = original.id,
                txCode = original.txCode,
                action = "EDIT",
                reason = reason.trim(),
                beforeSummary = "${MoneyMath.formatMvr(original.amountLaari)} | ${original.category} | ${original.partyName} | ${original.description}",
                afterSummary = "${MoneyMath.formatMvr(updated.amountLaari)} | ${updated.category} | ${updated.partyName} | ${updated.description}",
                actorName = actorName,
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setTransactionStatus(
        tx: LedgerTransaction,
        newStatus: TxStatus,
        reason: String,
        actorName: String,
    ): Result<Unit> {
        var path = "users/transactions/${tx.id}"
        return try {
            val uid = requireUserId()
            require(tx.id.isNotBlank()) { "Transaction ID missing." }
            require(reason.isNotBlank()) { "A reason is required for reversal or recovery." }
            val docRef = userDoc(uid).collection("transactions").document(tx.id)
            path = docRef.path
            docRef.update(
                mapOf(
                    "status" to newStatus.name,
                    "reversalReason" to reason.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            appendAuditLog(
                uid = uid,
                txId = tx.id,
                txCode = tx.txCode,
                action = if (newStatus == TxStatus.ACTIVE) "RESTORE" else "REVERSE",
                reason = reason.trim(),
                beforeSummary = "${tx.status} | ${MoneyMath.formatMvr(tx.amountLaari)}",
                afterSummary = "${newStatus.name} | ${MoneyMath.formatMvr(tx.amountLaari)}",
                actorName = actorName,
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addCustomCategory(name: String): Result<Unit> {
        var path = "users/categories"
        return try {
            val uid = requireUserId()
            val cleaned = name.trim()
            require(cleaned.length >= 2) { "Category name must be at least 2 characters." }
            val ref = userDoc(uid).collection("categories").document()
            path = ref.path
            ref.set(
                mapOf(
                    "name" to cleaned.take(60),
                    "iconKey" to "category",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addTeamMember(member: TeamMember): Result<Unit> {
        var path = "users/teamMembers"
        return try {
            val uid = requireUserId()
            require(member.fullName.trim().length >= 2) { "Name is required." }
            require(member.email.contains("@")) { "Valid email is required." }
            val ref = userDoc(uid).collection("teamMembers").document()
            path = ref.path
            ref.set(
                mapOf(
                    "fullName" to member.fullName.trim().take(100),
                    "email" to member.email.trim().take(150),
                    "designation" to member.designation.trim().ifBlank { "Staff" }.take(80),
                    "role" to member.role,
                    "active" to member.active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleTeamMemberActive(member: TeamMember, active: Boolean): Result<Unit> {
        var path = "users/teamMembers/${member.id}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("teamMembers").document(member.id)
            path = ref.path
            ref.update(mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createCloudBackup(
        label: String,
        scheduleType: String,
        banks: List<BankAccount>,
        projects: List<HvacProject>,
        transactions: List<LedgerTransaction>,
        totalBalanceLaari: Long,
        actorName: String,
    ): Result<BackupRecord> {
        var path = "users/backups"
        return try {
            val uid = requireUserId()
            val snapshot = buildSnapshotJson(banks, projects, transactions)
            require(snapshot.length <= 780_000) { "Backup exceeds single cloud archive document limit; export JSON file instead." }
            val ref = userDoc(uid).collection("backups").document()
            path = ref.path
            val tsLabel = MoneyMath.currentMvtDateTimeLabel()
            val payload = mapOf(
                "label" to label.ifBlank { "Grow Backup $tsLabel" }.take(120),
                "scheduleType" to scheduleType,
                "txCount" to transactions.size.toLong(),
                "bankCount" to banks.size.toLong(),
                "projectCount" to projects.size.toLong(),
                "totalBalanceLaari" to totalBalanceLaari,
                "snapshotJson" to snapshot,
                "timestampLabel" to tsLabel,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            ref.set(payload).await()
            appendAuditLog(
                uid = uid, txId = ref.id, txCode = "BACKUP", action = "BACKUP",
                reason = "Cloud backup created ($scheduleType)",
                beforeSummary = "${transactions.size} txs / ${banks.size} banks / ${projects.size} projects",
                afterSummary = "Closing Balance ${MoneyMath.formatMvr(totalBalanceLaari)}",
                actorName = actorName
            )
            Result.success(
                BackupRecord(
                    id = ref.id,
                    label = label,
                    scheduleType = scheduleType,
                    txCount = transactions.size.toLong(),
                    bankCount = banks.size.toLong(),
                    projectCount = projects.size.toLong(),
                    totalBalanceLaari = totalBalanceLaari,
                    snapshotJson = snapshot,
                    timestampLabel = tsLabel,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun restoreFromBackup(record: BackupRecord, actorName: String): Result<String> {
        var path = "users/backups/${record.id}"
        return try {
            val uid = requireUserId()
            val root = JSONObject(record.snapshotJson)
            val txArr = root.optJSONArray("transactions") ?: JSONArray()
            val bankArr = root.optJSONArray("bankAccounts") ?: JSONArray()
            val projArr = root.optJSONArray("projects") ?: JSONArray()

            var restoredCount = 0
            for (i in 0 until bankArr.length()) {
                val obj = bankArr.getJSONObject(i)
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                userDoc(uid).collection("bankAccounts").document(id).set(
                    mapOf(
                        "bankName" to obj.optString("bankName", "Bank"),
                        "accountName" to obj.optString("accountName", "Account"),
                        "accountNumber" to obj.optString("accountNumber", "0000"),
                        "openingBalanceLaari" to obj.optLong("openingBalanceLaari", 0L),
                        "active" to obj.optBoolean("active", true),
                        "notes" to obj.optString("notes", ""),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                restoredCount++
            }
            for (i in 0 until projArr.length()) {
                val obj = projArr.getJSONObject(i)
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                userDoc(uid).collection("projects").document(id).set(
                    mapOf(
                        "projectCode" to obj.optString("projectCode", "PRJ"),
                        "projectName" to obj.optString("projectName", "HVAC Project"),
                        "customerName" to obj.optString("customerName", "Client"),
                        "location" to obj.optString("location", "Male'"),
                        "serviceType" to obj.optString("serviceType", "AC Maintenance"),
                        "assignedStaff" to obj.optString("assignedStaff", ""),
                        "status" to obj.optString("status", "ACTIVE"),
                        "description" to obj.optString("description", ""),
                        "startDate" to obj.optString("startDate", MoneyMath.currentMvtDate()),
                        "completionDate" to obj.optString("completionDate", ""),
                        "budgetLaari" to obj.optLong("budgetLaari", 0L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                restoredCount++
            }
            for (i in 0 until txArr.length()) {
                val obj = txArr.getJSONObject(i)
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                val existing = userDoc(uid).collection("transactions").document(id).get().await()
                if (!existing.exists()) {
                    userDoc(uid).collection("transactions").document(id).set(
                        mapOf(
                            "txCode" to obj.optString("txCode", "GG-RESTORE"),
                            "txType" to obj.optString("txType", "EXPENSE"),
                            "amountLaari" to obj.optLong("amountLaari", 1L).coerceAtLeast(1L),
                            "direction" to obj.optString("direction", "OUT"),
                            "paymentMethod" to obj.optString("paymentMethod", "CASH"),
                            "bankAccountId" to obj.optString("bankAccountId", ""),
                            "toBankAccountId" to obj.optString("toBankAccountId", ""),
                            "bankName" to obj.optString("bankName", ""),
                            "accountName" to obj.optString("accountName", ""),
                            "category" to obj.optString("category", "Other Expenses"),
                            "projectId" to obj.optString("projectId", ""),
                            "projectName" to obj.optString("projectName", ""),
                            "partyName" to obj.optString("partyName", "Unknown"),
                            "reference" to obj.optString("reference", ""),
                            "purpose" to obj.optString("purpose", ""),
                            "description" to obj.optString("description", "Restored transaction"),
                            "notes" to obj.optString("notes", ""),
                            "receiptLocalUri" to obj.optString("receiptLocalUri", ""),
                            "txDate" to obj.optString("txDate", MoneyMath.currentMvtDate()),
                            "txTime" to obj.optString("txTime", MoneyMath.currentMvtTime()),
                            "status" to "ACTIVE",
                            "reversalReason" to "",
                            "createdByName" to obj.optString("createdByName", actorName),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                    restoredCount++
                }
            }
            path = "users/$uid/auditLogs"
            appendAuditLog(
                uid = uid, txId = record.id, txCode = "RESTORE", action = "RESTORE",
                reason = "Restored missing records from backup '${record.label}'",
                beforeSummary = "Backup timestamp: ${record.timestampLabel}",
                afterSummary = "Restored $restoredCount record(s)",
                actorName = actorName
            )
            Result.success("Restored $restoredCount record(s) from ${record.label}.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun buildSnapshotJson(
        banks: List<BankAccount>,
        projects: List<HvacProject>,
        transactions: List<LedgerTransaction>,
    ): String {
        val root = JSONObject()
        root.put("company", CompanyConstants.COMPANY_NAME)
        root.put("tin", CompanyConstants.COMPANY_TIN)
        root.put("exportedAtMvt", MoneyMath.currentMvtDateTimeLabel())
        val bankArr = JSONArray()
        banks.forEach { b ->
            bankArr.put(JSONObject().apply {
                put("id", b.id)
                put("bankName", b.bankName)
                put("accountName", b.accountName)
                put("accountNumber", b.accountNumber)
                put("openingBalanceLaari", b.openingBalanceLaari)
                put("active", b.active)
                put("notes", b.notes)
            })
        }
        val projArr = JSONArray()
        projects.forEach { p ->
            projArr.put(JSONObject().apply {
                put("id", p.id)
                put("projectCode", p.projectCode)
                put("projectName", p.projectName)
                put("customerName", p.customerName)
                put("location", p.location)
                put("serviceType", p.serviceType)
                put("assignedStaff", p.assignedStaff)
                put("status", p.status)
                put("description", p.description)
                put("startDate", p.startDate)
                put("completionDate", p.completionDate)
                put("budgetLaari", p.budgetLaari)
            })
        }
        val txArr = JSONArray()
        transactions.forEach { t ->
            txArr.put(JSONObject().apply {
                put("id", t.id)
                put("txCode", t.txCode)
                put("txType", t.txType)
                put("amountLaari", t.amountLaari)
                put("direction", t.direction)
                put("paymentMethod", t.paymentMethod)
                put("bankAccountId", t.bankAccountId)
                put("toBankAccountId", t.toBankAccountId)
                put("bankName", t.bankName)
                put("accountName", t.accountName)
                put("category", t.category)
                put("projectId", t.projectId)
                put("projectName", t.projectName)
                put("partyName", t.partyName)
                put("reference", t.reference)
                put("purpose", t.purpose)
                put("description", t.description)
                put("notes", t.notes)
                put("receiptLocalUri", t.receiptLocalUri)
                put("txDate", t.txDate)
                put("txTime", t.txTime)
                put("status", t.status)
                put("reversalReason", t.reversalReason)
                put("createdByName", t.createdByName)
            })
        }
        root.put("bankAccounts", bankArr)
        root.put("projects", projArr)
        root.put("transactions", txArr)
        return root.toString()
    }
}
