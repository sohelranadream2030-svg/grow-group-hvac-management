package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Engineering
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.SecurityStore
import com.example.data.GrowRepository
import com.example.data.LedgerTransaction
import com.example.data.TxType
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.PinLockScreen
import com.example.ui.auth.RegistrationOnboardingScreen
import com.example.ui.auth.performSecureSignOut
import com.example.ui.components.CalculatorDialog
import com.example.ui.components.GrowLogoBadge
import com.example.ui.components.GrowSplashScreen
import com.example.ui.screens.AccountsScreen
import com.example.ui.screens.AuditAndTeamScreen
import com.example.ui.screens.BackupScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HvacProjectsScreen
import com.example.ui.screens.LedgerScreen
import com.example.ui.screens.MoreScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.TransactionFormSheet
import com.example.ui.theme.GrowGroupTheme
import com.example.ui.theme.ThemePreference
import com.example.ui.viewmodel.GrowViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    OVERVIEW("Overview", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    LEDGER("Ledger", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
    ACCOUNTS("Accounts", Icons.Rounded.AccountBalance, Icons.Outlined.AccountBalance),
    HVAC("HVAC", Icons.Rounded.Engineering, Icons.Outlined.Engineering),
    MORE("More", Icons.Rounded.MoreHoriz, Icons.Outlined.MoreHoriz),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val securityStore = remember(context) { SecurityStore(context.applicationContext) }
            val themePref by securityStore.themePreference.collectAsStateWithLifecycle(initialValue = ThemePreference.SYSTEM)
            GrowGroupTheme(themePreference = themePref) {
                GrowAppRoot(securityStore = securityStore, themePreference = themePref)
            }
        }
    }
}

@Composable
private fun GrowAppRoot(
    securityStore: SecurityStore,
    themePreference: ThemePreference,
) {
    val auth = Firebase.auth
    var showSplash by remember { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf(auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    if (showSplash) {
        GrowSplashScreen(onFinished = { showSplash = false })
        return
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedWorkspace(
                uid = user.uid,
                googleEmail = user.email.orEmpty(),
                googleName = user.displayName.orEmpty(),
                securityStore = securityStore,
                themePreference = themePreference,
            )
        }
    }
}

@Composable
private fun AuthenticatedWorkspace(
    uid: String,
    googleEmail: String,
    googleName: String,
    securityStore: SecurityStore,
    themePreference: ThemePreference,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val vm: GrowViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                GrowViewModel(GrowRepository(db), SecurityStore(app), uid)
            }
        }
    )

    LaunchedEffect(vm) {
        vm.toast.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    var pinConfiguredLocal by remember { mutableStateOf<Boolean?>(null) }
    var isUnlocked by remember { mutableStateOf(false) }

    LaunchedEffect(uid) {
        val hasPin = securityStore.hasPin(uid)
        pinConfiguredLocal = hasPin
        isUnlocked = !hasPin // If setting up for first time, onboarding runs first
    }

    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val bankState by vm.bankAccountsState.collectAsStateWithLifecycle()
    val projectState by vm.projectsState.collectAsStateWithLifecycle()
    val txState by vm.transactionsState.collectAsStateWithLifecycle()
    val auditState by vm.auditLogsState.collectAsStateWithLifecycle()
    val backupState by vm.backupsState.collectAsStateWithLifecycle()
    val teamState by vm.teamMembersState.collectAsStateWithLifecycle()
    val categories by vm.allCategories.collectAsStateWithLifecycle()
    val summary by vm.summary.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val banks = (bankState as? UiState.Success)?.data ?: emptyList()
    val projects = (projectState as? UiState.Success)?.data ?: emptyList()
    val transactions = (txState as? UiState.Success)?.data ?: emptyList()
    val auditLogs = (auditState as? UiState.Success)?.data ?: emptyList()
    val backups = (backupState as? UiState.Success)?.data ?: emptyList()
    val teamMembers = (teamState as? UiState.Success)?.data ?: emptyList()

    val signOutAction: () -> Unit = {
        performSecureSignOut(credentialManager, scope) {
            isUnlocked = false
        }
    }

    // Wait briefly while checking local PIN state
    if (pinConfiguredLocal == null || profileState is UiState.Loading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    // First-time registration & PIN setup
    if (pinConfiguredLocal == false || profile == null) {
        RegistrationOnboardingScreen(
            uid = uid,
            googleEmail = googleEmail,
            googleName = googleName,
            securityStore = securityStore,
            onCompleteRegistration = { newProfile ->
                vm.saveProfile(newProfile) {
                    pinConfiguredLocal = true
                    isUnlocked = true
                }
            },
            onSignOut = signOutAction,
        )
        return
    }

    // Trusted-device 6-digit PIN Lock Gate
    if (!isUnlocked) {
        PinLockScreen(
            uid = uid,
            userEmail = profile.email.ifBlank { googleEmail },
            operatorName = profile.fullName.ifBlank { googleName.ifBlank { "Operator" } },
            securityStore = securityStore,
            onUnlocked = { isUnlocked = true },
            onResetPinWithGoogleReauth = {
                scope.launch {
                    securityStore.clearPin(uid)
                    pinConfiguredLocal = false
                }
            },
            onSignOut = signOutAction,
        )
        return
    }

    // Main Authenticated Enterprise App Shell
    var activeTab by remember { mutableStateOf(MainTab.OVERVIEW) }
    var subScreen by remember { mutableStateOf<String?>(null) } // "reports", "backup", "audit", "team", "settings"
    var showTxSheet by remember { mutableStateOf(false) }
    var txSheetType by remember { mutableStateOf(TxType.EXPENSE) }
    var editingTx by remember { mutableStateOf<LedgerTransaction?>(null) }
    var showCalculator by remember { mutableStateOf(false) }

    val openNewTx: (TxType) -> Unit = { t ->
        editingTx = null
        txSheetType = t
        showTxSheet = true
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail && subScreen == null) {
                    NavigationBar {
                        MainTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab; subScreen = null },
                                icon = {
                                    Icon(
                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (subScreen == null && (activeTab == MainTab.OVERVIEW || activeTab == MainTab.LEDGER)) {
                    FloatingActionButton(
                        onClick = { openNewTx(TxType.EXPENSE) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_quick_add"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Record transaction")
                    }
                }
            },
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useRail) {
                    NavigationRail(
                        header = {
                            Spacer(Modifier.height(8.dp))
                            GrowLogoBadge(height = 24.dp, horizontalPadding = 6.dp, verticalPadding = 4.dp)
                            Spacer(Modifier.height(8.dp))
                        },
                        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = activeTab == tab && subScreen == null
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab; subScreen = null },
                                icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, tab.label) },
                                label = { Text(tab.label) },
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (subScreen) {
                        "reports" -> ReportsScreen(
                            profile = profile,
                            banks = banks,
                            projects = projects,
                            transactions = transactions,
                            onBack = { subScreen = null },
                            onMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                        )

                        "backup" -> BackupScreen(
                            profile = profile,
                            backups = backups,
                            onSaveSettings = { email, sched -> vm.updateBackupSettings(email, sched) },
                            onCreateBackup = { label, sched -> vm.runCloudBackup(label, sched) },
                            onRestoreBackup = { rec -> vm.restoreBackup(rec) },
                            onBack = { subScreen = null },
                            onMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                        )

                        "audit", "team", "settings" -> AuditAndTeamScreen(
                            mode = subScreen!!,
                            profile = profile,
                            auditLogs = auditLogs,
                            teamMembers = teamMembers,
                            themePreference = themePreference,
                            securityStore = securityStore,
                            onAddTeamMember = { vm.addTeamMember(it) },
                            onToggleMember = { m, active -> vm.toggleTeamMember(m, active) },
                            onThemeChange = { vm.updateTheme(it) },
                            onLockNow = { isUnlocked = false },
                            onBack = { subScreen = null },
                            onMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                        )

                        else -> when (activeTab) {
                            MainTab.OVERVIEW -> DashboardScreen(
                                profile = profile,
                                summary = summary,
                                projects = projects,
                                transactions = transactions,
                                auditLogs = auditLogs,
                                onQuickAdd = openNewTx,
                                onOpenCalculator = { showCalculator = true },
                                onOpenReports = { subScreen = "reports" },
                                onOpenLedger = { activeTab = MainTab.LEDGER },
                                onOpenAccounts = { activeTab = MainTab.ACCOUNTS },
                                onOpenHvac = { activeTab = MainTab.HVAC },
                                onTransactionClick = { tx ->
                                    editingTx = tx
                                    txSheetType = tx.resolvedType
                                    showTxSheet = true
                                },
                            )

                            MainTab.LEDGER -> LedgerScreen(
                                transactions = transactions,
                                auditLogs = auditLogs,
                                onAddClick = openNewTx,
                                onEditClick = { tx ->
                                    editingTx = tx
                                    txSheetType = tx.resolvedType
                                    showTxSheet = true
                                },
                                onChangeStatus = { tx, status, reason ->
                                    vm.reverseOrRestoreTransaction(tx, status, reason)
                                },
                            )

                            MainTab.ACCOUNTS -> AccountsScreen(
                                summary = summary,
                                onSaveBankAccount = { vm.saveBankAccount(it) },
                                onUpdateOpeningCash = { vm.updateOpeningCash(it) },
                                onQuickTx = openNewTx,
                            )

                            MainTab.HVAC -> HvacProjectsScreen(
                                projects = projects,
                                transactions = transactions,
                                summary = summary,
                                onSaveProject = { vm.saveProject(it) },
                            )

                            MainTab.MORE -> MoreScreen(
                                profile = profile,
                                onOpenReports = { subScreen = "reports" },
                                onOpenBackup = { subScreen = "backup" },
                                onOpenAudit = { subScreen = "audit" },
                                onOpenTeam = { subScreen = "team" },
                                onOpenSettings = { subScreen = "settings" },
                                onOpenCalculator = { showCalculator = true },
                                onLockNow = { isUnlocked = false },
                                onSignOut = signOutAction,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTxSheet) {
        TransactionFormSheet(
            initialType = txSheetType,
            editingTransaction = editingTx,
            existingTxCount = transactions.size,
            banks = banks,
            projects = projects,
            categories = categories,
            onAddCustomCategory = { vm.addCustomCategory(it) },
            onDismiss = { showTxSheet = false; editingTx = null },
            onSubmit = { tx, reason ->
                if (editingTx != null && reason != null) {
                    vm.updateTransaction(editingTx!!, tx, reason) {
                        showTxSheet = false
                        editingTx = null
                    }
                } else {
                    vm.addTransaction(tx) {
                        showTxSheet = false
                        editingTx = null
                    }
                }
            },
        )
    }

    if (showCalculator) {
        CalculatorDialog(onDismiss = { showCalculator = false })
    }
}
