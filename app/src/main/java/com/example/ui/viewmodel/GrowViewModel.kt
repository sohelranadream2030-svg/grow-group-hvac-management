package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.CompanyConstants
import com.example.core.FinancialEngine
import com.example.core.FinancialSummary
import com.example.core.SecurityStore
import com.example.data.AuditLog
import com.example.data.BackupRecord
import com.example.data.BankAccount
import com.example.data.CustomCategory
import com.example.data.GrowRepository
import com.example.data.HvacProject
import com.example.data.LedgerTransaction
import com.example.data.TeamMember
import com.example.data.TxStatus
import com.example.data.UserProfile
import com.example.ui.theme.ThemePreference
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class GrowViewModel(
    private val repository: GrowRepository,
    val securityStore: SecurityStore,
    val currentUserId: String,
) : ViewModel() {

    private val _toast = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toast: SharedFlow<String> = _toast.asSharedFlow()

    val isBusy = MutableStateFlow(false)

    private fun <T> observeSafe(
        tag: String,
        flow: kotlinx.coroutines.flow.Flow<T>,
    ): StateFlow<UiState<T>> = flow
        .map<T, UiState<T>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w("GrowVM", "Stream error in $tag", root)
            emit(UiState.Error(root.message ?: "Unable to sync $tag."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiState.Loading)

    val profileState: StateFlow<UiState<UserProfile?>> =
        observeSafe("profile", repository.observeProfile(currentUserId))

    val bankAccountsState: StateFlow<UiState<List<BankAccount>>> =
        observeSafe("bankAccounts", repository.observeBankAccounts(currentUserId))

    val projectsState: StateFlow<UiState<List<HvacProject>>> =
        observeSafe("projects", repository.observeProjects(currentUserId))

    val transactionsState: StateFlow<UiState<List<LedgerTransaction>>> =
        observeSafe("transactions", repository.observeTransactions(currentUserId))

    val customCategoriesState: StateFlow<UiState<List<CustomCategory>>> =
        observeSafe("categories", repository.observeCustomCategories(currentUserId))

    val auditLogsState: StateFlow<UiState<List<AuditLog>>> =
        observeSafe("auditLogs", repository.observeAuditLogs(currentUserId))

    val backupsState: StateFlow<UiState<List<BackupRecord>>> =
        observeSafe("backups", repository.observeBackups(currentUserId))

    val teamMembersState: StateFlow<UiState<List<TeamMember>>> =
        observeSafe("teamMembers", repository.observeTeamMembers(currentUserId))

    val profile: UserProfile? get() = (profileState.value as? UiState.Success)?.data
    val actorName: String get() = profile?.fullName?.ifBlank { CompanyConstants.DEFAULT_DESIGNATION } ?: CompanyConstants.DEFAULT_DESIGNATION

    val allCategories: StateFlow<List<String>> = customCategoriesState
        .map { state ->
            val custom = (state as? UiState.Success)?.data?.map { it.name } ?: emptyList()
            (CompanyConstants.DEFAULT_EXPENSE_CATEGORIES + custom).distinct()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), CompanyConstants.DEFAULT_EXPENSE_CATEGORIES)

    val summary: StateFlow<FinancialSummary> = combine(
        profileState,
        bankAccountsState,
        transactionsState,
    ) { profState, banksState, txState ->
        val openingCash = (profState as? UiState.Success)?.data?.openingCashLaari ?: 0L
        val banks = (banksState as? UiState.Success)?.data ?: emptyList()
        val txs = (txState as? UiState.Success)?.data ?: emptyList()
        FinancialEngine.compute(openingCash, banks, txs)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), FinancialSummary())

    fun saveProfile(profile: UserProfile, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            isBusy.value = true
            repository.createOrUpdateProfile(profile)
                .onSuccess { _toast.tryEmit("Profile saved securely."); onDone() }
                .onFailure { _toast.tryEmit(it.message ?: "Failed to save profile.") }
            isBusy.value = false
        }
    }

    fun updateTheme(pref: ThemePreference) {
        viewModelScope.launch {
            securityStore.setThemePreference(pref)
            repository.updateProfilePreferences(themeMode = pref.name)
            _toast.tryEmit("Theme set to ${pref.label}.")
        }
    }

    fun updateOpeningCash(laari: Long) {
        viewModelScope.launch {
            repository.updateProfilePreferences(openingCashLaari = laari)
                .onSuccess { _toast.tryEmit("Opening physical cash updated.") }
                .onFailure { _toast.tryEmit(it.message ?: "Failed to update opening cash.") }
        }
    }

    fun updateBackupSettings(emailTo: String, schedule: String) {
        viewModelScope.launch {
            repository.updateProfilePreferences(emailBackupTo = emailTo, backupSchedule = schedule)
                .onSuccess { _toast.tryEmit("Backup schedule & email saved.") }
                .onFailure { _toast.tryEmit(it.message ?: "Failed to save backup settings.") }
        }
    }

    fun saveBankAccount(account: BankAccount, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            isBusy.value = true
            repository.saveBankAccount(account)
                .onSuccess { _toast.tryEmit("Bank account saved."); onDone() }
                .onFailure { _toast.tryEmit(it.message ?: "Failed to save bank account.") }
            isBusy.value = false
        }
    }

    fun saveProject(project: HvacProject, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            isBusy.value = true
            repository.saveProject(project)
                .onSuccess { _toast.tryEmit("HVAC project saved."); onDone() }
                .onFailure { _toast.tryEmit(it.message ?: "Failed to save project.") }
            isBusy.value = false
        }
    }

    fun addTransaction(tx: LedgerTransaction, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            isBusy.value = true
            repository.addTransaction(tx, actorName)
                .onSuccess { _toast.tryEmit("${tx.resolvedType.label} recorded."); onDone() }
                .onFailure { _toast.tryEmit(it.message ?: "Failed to record transaction.") }
            isBusy.value = false
        }
    }

    fun updateTransaction(
        original: LedgerTransaction,
        updated: LedgerTransaction,
        reason: String,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            isBusy.value = true
            repository.updateTransaction(original, updated, reason, actorName)
                .onSuccess { _toast.tryEmit("Transaction updated & audit logged."); onDone() }
                .onFailure { _toast.tryEmit(it.message ?: "Failed to update transaction.") }
            isBusy.value = false
        }
    }

    fun reverseOrRestoreTransaction(tx: LedgerTransaction, newStatus: TxStatus, reason: String) {
        viewModelScope.launch {
            isBusy.value = true
            repository.setTransactionStatus(tx, newStatus, reason, actorName)
                .onSuccess {
                    val label = if (newStatus == TxStatus.ACTIVE) "restored" else "reversed"
                    _toast.tryEmit("Transaction $label with audit log.")
                }
                .onFailure { _toast.tryEmit(it.message ?: "Action failed.") }
            isBusy.value = false
        }
    }

    fun addCustomCategory(name: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.addCustomCategory(name)
                .onSuccess { _toast.tryEmit("Category '$name' added."); onDone() }
                .onFailure { _toast.tryEmit(it.message ?: "Failed to add category.") }
        }
    }

    fun addTeamMember(member: TeamMember, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.addTeamMember(member)
                .onSuccess { _toast.tryEmit("Team member added."); onDone() }
                .onFailure { _toast.tryEmit(it.message ?: "Failed to add member.") }
        }
    }

    fun toggleTeamMember(member: TeamMember, active: Boolean) {
        viewModelScope.launch {
            repository.toggleTeamMemberActive(member, active)
                .onSuccess { _toast.tryEmit("${member.fullName} updated.") }
                .onFailure { _toast.tryEmit(it.message ?: "Update failed.") }
        }
    }

    fun runCloudBackup(label: String, scheduleType: String, onCreated: (BackupRecord) -> Unit = {}) {
        viewModelScope.launch {
            isBusy.value = true
            val banks = (bankAccountsState.value as? UiState.Success)?.data ?: emptyList()
            val projects = (projectsState.value as? UiState.Success)?.data ?: emptyList()
            val txs = (transactionsState.value as? UiState.Success)?.data ?: emptyList()
            val bal = summary.value.remainingFundsLaari
            repository.createCloudBackup(label, scheduleType, banks, projects, txs, bal, actorName)
                .onSuccess { rec ->
                    _toast.tryEmit("Cloud backup saved successfully.")
                    onCreated(rec)
                }
                .onFailure { _toast.tryEmit(it.message ?: "Backup failed.") }
            isBusy.value = false
        }
    }

    fun restoreBackup(record: BackupRecord) {
        viewModelScope.launch {
            isBusy.value = true
            repository.restoreFromBackup(record, actorName)
                .onSuccess { msg -> _toast.tryEmit(msg) }
                .onFailure { _toast.tryEmit(it.message ?: "Restore failed.") }
            isBusy.value = false
        }
    }
}
