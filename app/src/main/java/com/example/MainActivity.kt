package com.example

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.cloud.GoogleDriveBackupManager
import com.example.data.local.LedgerFlowDatabase
import com.example.data.local.entity.LoanDueEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.ThemeMode
import com.example.data.model.TransactionType
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.LedgerRepository
import com.example.export.ReportExporter
import com.example.security.BiometricAuthHelper
import com.example.ui.components.BudgetEditorDialog
import com.example.ui.components.CurrencyPickerDialog
import com.example.ui.components.DriveSetupDiagnosticSheet
import com.example.ui.components.FloatingPillNavBar
import com.example.ui.components.GoalEditorWorkflowSheet
import com.example.ui.components.GoalFundsSheet
import com.example.ui.components.GoalManageSheet
import com.example.ui.components.LoanEntryWorkflowSheet
import com.example.ui.components.LoanPaymentDialog
import com.example.ui.components.NewEntryWorkflowSheet
import com.example.ui.components.PillNavTab
import com.example.ui.components.QuickActionsSheet
import com.example.ui.components.QuickLogPresetsSheet
import com.example.ui.components.RestoreConfirmationDialog
import com.example.ui.components.SyncConflictDialog
import com.example.ui.components.UpdateAvailableDialog
import com.example.ui.components.UserNameEditorDialog
import com.example.ui.screens.BiometricLockScreen
import com.example.ui.screens.CategorySettingsScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.QuickLogSettingsScreen
import com.example.ui.screens.SavingsGoalsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TransactionDetailsScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.screens.WalletSettingsScreen
import com.example.ui.theme.LedgerFlowTheme
import com.example.ui.viewmodel.LedgerViewModel
import com.example.ui.viewmodel.UiEvent
import com.example.util.FinanceFormatters
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable data object OverviewRoute
@Serializable data object HistoryRoute
@Serializable data object InsightsRoute
@Serializable data object VaultRoute
@Serializable data object SettingsRoute
@Serializable data object WalletSettingsRoute
@Serializable data object CategorySettingsRoute
@Serializable data object QuickLogSettingsRoute
@Serializable data object SavingsGoalsRoute
@Serializable data class TransactionDetailsRoute(val txId: Long)

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: LedgerViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val db = LedgerFlowDatabase.getInstance(app)
                        LedgerViewModel(
                            repository = LedgerRepository(db),
                            prefsRepo = UserPreferencesRepository(app),
                            driveManager = GoogleDriveBackupManager(app),
                            appContext = app.applicationContext
                        )
                    }
                }
            )
            LedgerFlowAppRoot(activity = this, viewModel = viewModel)
        }
    }
}

@Composable
fun LedgerFlowAppRoot(
    activity: FragmentActivity,
    viewModel: LedgerViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val biometricSessionUnlocked by viewModel.biometricSessionUnlocked.collectAsStateWithLifecycle()
    var biometricError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val initialPrefs = UserPreferencesRepository(context).preferencesFlow.first()
        viewModel.initializeBiometricSessionIfNeeded(initialPrefs.biometricLockEnabled)
    }

    fun triggerBiometricPrompt() {
        biometricError = null
        BiometricAuthHelper.authenticate(
            activity = activity,
            title = activity.getString(R.string.biometric_lock_title),
            subtitle = activity.getString(R.string.biometric_lock_subtitle),
            onSuccess = {
                viewModel.markBiometricSessionUnlocked()
                biometricError = null
            },
            onError = { msg ->
                biometricError = msg
            }
        )
    }

    LaunchedEffect(biometricSessionUnlocked, state.preferences.biometricLockEnabled) {
        if (state.preferences.biometricLockEnabled && biometricSessionUnlocked == false) {
            triggerBiometricPrompt()
        }
    }

    val darkTheme = when (state.preferences.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    DisposableEffect(darkTheme) {
        activity.enableEdgeToEdge(
            statusBarStyle = if (darkTheme) {
                SystemBarStyle.dark(AndroidColor.TRANSPARENT)
            } else {
                SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
            },
            navigationBarStyle = if (darkTheme) {
                SystemBarStyle.dark(AndroidColor.TRANSPARENT)
            } else {
                SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
            }
        )
        onDispose {}
    }

    LedgerFlowTheme(darkTheme = darkTheme) {
        if (biometricSessionUnlocked == null) {
            Box(modifier = Modifier.fillMaxSize())
        } else if (state.preferences.biometricLockEnabled && biometricSessionUnlocked == false) {
            BiometricLockScreen(
                errorMessage = biometricError,
                onUnlockClick = { triggerBiometricPrompt() }
            )
        } else {
            LedgerFlowScaffold(
                activity = activity,
                viewModel = viewModel,
                onBiometricEnabledFirstTime = {
                    viewModel.markBiometricSessionUnlocked()
                }
            )
        }
    }
}

@Composable
private fun LedgerFlowScaffold(
    activity: FragmentActivity,
    viewModel: LedgerViewModel,
    onBiometricEnabledFirstTime: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    // Dialog & Sheet states
    var showQuickActionsSheet by remember { mutableStateOf(false) }
    var showQuickLogSheet by remember { mutableStateOf(false) }
    var showTxDialog by remember { mutableStateOf(false) }
    var initialTxType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var showGoalEditorSheet by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var managingGoalId by remember { mutableStateOf<Long?>(null) }
    var fundsGoalId by remember { mutableStateOf<Long?>(null) }
    var fundsIsWithdraw by remember { mutableStateOf(false) }
    var pendingDeleteGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var showLoanDialog by remember { mutableStateOf(false) }
    var payingLoan by remember { mutableStateOf<LoanDueEntity?>(null) }
    var showCurrencyPicker by remember { mutableStateOf(false) }
    var showUserNameDialog by remember { mutableStateOf(false) }
    var showDriveSetupSheet by remember { mutableStateOf(false) }
    var closeSetupSheetOnConnect by remember { mutableStateOf(false) }

    val driveConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        viewModel.onDriveConsentResult(activity, result.data)
    }

    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        uri?.let { viewModel.saveCsvToUri(it) }
    }

    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        uri?.let { viewModel.savePdfToUri(it) }
    }

    val createJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let { viewModel.exportLocalJsonToUri(it) }
    }

    val openJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importLocalJsonFromUri(it) }
    }

    val unknownSourcesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.onUnknownSourcesPermissionResult()
    }

    LaunchedEffect(state.preferences.connectedDriveEmail) {
        if (closeSetupSheetOnConnect && state.preferences.connectedDriveEmail != null) {
            showDriveSetupSheet = false
            closeSetupSheetOnConnect = false
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.text)
                is UiEvent.LaunchDriveConsent -> {
                    val req = IntentSenderRequest.Builder(event.pendingIntent.intentSender).build()
                    driveConsentLauncher.launch(req)
                }
                is UiEvent.OpenDriveSetupGuide -> {
                    closeSetupSheetOnConnect = true
                    showDriveSetupSheet = true
                }
                is UiEvent.ShareFile -> {
                    ReportExporter.shareFile(context, event.uri, event.mimeType, event.title)
                }
                is UiEvent.LaunchApkInstaller -> {
                    val installIntent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(event.apkUri, "application/vnd.android.package-archive")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    try {
                        context.startActivity(installIntent)
                    } catch (_: ActivityNotFoundException) {
                        snackbarHostState.showSnackbar("No package installer available on this device.")
                    }
                }
                is UiEvent.RequestUnknownSourcesPermission -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        val permIntent = Intent(
                            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                            Uri.parse("package:${context.packageName}")
                        )
                        try {
                            unknownSourcesLauncher.launch(permIntent)
                        } catch (_: ActivityNotFoundException) {
                            snackbarHostState.showSnackbar("Enable Install unknown apps for HisabBee in Android Settings.")
                        }
                    }
                }
                is UiEvent.OpenExternalUrl -> {
                    val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(event.url)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    try {
                        context.startActivity(browserIntent)
                    } catch (_: ActivityNotFoundException) {
                        snackbarHostState.showSnackbar("No web browser found to open GitHub Releases.")
                    }
                }
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, activity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onAppForegrounded(activity)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val topTabs = remember {
        listOf(
            PillNavTab("Home", OverviewRoute, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
            PillNavTab("History", HistoryRoute, Icons.Rounded.History, Icons.Outlined.History, "nav_history"),
            PillNavTab("Insights", InsightsRoute, Icons.Rounded.Insights, Icons.Outlined.Insights, "nav_insights"),
            PillNavTab("Loans", VaultRoute, Icons.Rounded.Handshake, Icons.Outlined.Handshake, "nav_loans")
        )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val activeTopTabIndex = topTabs.indexOfFirst { tab ->
        currentDestination?.hasRoute(tab.route::class) == true
    }
    val isTopLevelRoute = activeTopTabIndex >= 0

    fun navigateToTopTab(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openQuickActions() {
        if (state.wallets.isEmpty()) {
            navController.navigate(WalletSettingsRoute)
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Create a wallet first to log transactions")
            }
        } else {
            showQuickActionsSheet = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = if (isTopLevelRoute && !useRail) 84.dp else 0.dp)
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail && isTopLevelRoute) {
                        NavigationRail(
                            header = {
                                FloatingActionButton(
                                    onClick = { openQuickActions() },
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Quick Actions")
                                }
                            }
                        ) {
                            topTabs.forEachIndexed { idx, tab ->
                                val selected = idx == activeTopTabIndex
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTopTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag(tab.tag)
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = OverviewRoute,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable<OverviewRoute> {
                            OverviewScreen(
                                state = state,
                                onOpenSettings = { navController.navigate(SettingsRoute) },
                                onSyncNow = { viewModel.syncNowWithDrive(activity) },
                                onOpenWalletSettings = { navController.navigate(WalletSettingsRoute) },
                                onOpenInsights = { navigateToTopTab(InsightsRoute) },
                                onOpenLoans = { navigateToTopTab(VaultRoute) },
                                onOpenGoals = { navController.navigate(SavingsGoalsRoute) },
                                onOpenCategorySettings = { navController.navigate(CategorySettingsRoute) },
                                onEditUserName = { showUserNameDialog = true }
                            )
                        }

                        composable<HistoryRoute> {
                            HistoryScreen(
                                state = state,
                                onSelectPeriod = viewModel::selectHistoryPeriod,
                                onApplyAdvancedFilters = viewModel::applyAdvancedFilters,
                                onResetAdvancedFilters = viewModel::resetAdvancedFilters,
                                onSelectTxTypeFilter = viewModel::selectTxTypeFilter,
                                onTransactionClick = { tx ->
                                    navController.navigate(TransactionDetailsRoute(tx.id))
                                },
                                onExportClick = { navigateToTopTab(InsightsRoute) }
                            )
                        }

                        composable<InsightsRoute> {
                            InsightsScreen(
                                state = state,
                                onShiftMonth = viewModel::shiftMonth,
                                onAddBudgetClick = { showBudgetDialog = true },
                                onDeleteBudgetClick = viewModel::deleteBudget,
                                onShareCsv = viewModel::shareCsvReport,
                                onSaveCsv = {
                                    createCsvLauncher.launch("HisabBee_Report_${state.selectedMonthKey}.csv")
                                },
                                onSharePdf = viewModel::sharePdfReport,
                                onSavePdf = {
                                    createPdfLauncher.launch("HisabBee_Statement_${state.selectedMonthKey}.pdf")
                                }
                            )
                        }

                        composable<VaultRoute> {
                            VaultScreen(
                                state = state,
                                onAddSavingsGoal = {
                                    editingGoal = null
                                    showGoalEditorSheet = true
                                },
                                onEditGoal = { goal ->
                                    editingGoal = goal
                                    showGoalEditorSheet = true
                                },
                                onContributeGoal = { goal ->
                                    fundsGoalId = goal.id
                                    fundsIsWithdraw = false
                                },
                                onManageGoal = { goal ->
                                    managingGoalId = goal.id
                                },
                                onAddLoanDue = { showLoanDialog = true },
                                onRecordLoanPayment = { loan -> payingLoan = loan },
                                onDeleteLoanDue = viewModel::deleteLoanDue
                            )
                        }

                        composable<SettingsRoute> {
                            val bioAvailability = remember(context) {
                                BiometricAuthHelper.checkAvailability(context)
                            }
                            SettingsScreen(
                                state = state,
                                biometricAvailability = bioAvailability,
                                onBack = { navController.popBackStack() },
                                onEditUserName = { showUserNameDialog = true },
                                onOpenCategorySettings = { navController.navigate(CategorySettingsRoute) },
                                onOpenWalletSettings = { navController.navigate(WalletSettingsRoute) },
                                onOpenQuickLogSettings = { navController.navigate(QuickLogSettingsRoute) },
                                onOpenSavingsGoals = { navController.navigate(SavingsGoalsRoute) },
                                onOpenBudgets = { navigateToTopTab(InsightsRoute) },
                                onOpenCurrencyPicker = { showCurrencyPicker = true },
                                onThemeModeChange = viewModel::setThemeMode,
                                onBiometricToggle = { enabled ->
                                    if (enabled) {
                                        BiometricAuthHelper.authenticate(
                                            activity = activity,
                                            title = "Enable Biometric Lock",
                                            subtitle = "Verify your identity to protect HisabBee",
                                            onSuccess = {
                                                onBiometricEnabledFirstTime()
                                                viewModel.setBiometricLockEnabled(true)
                                            },
                                            onError = { /* keep disabled */ }
                                        )
                                    } else {
                                        viewModel.setBiometricLockEnabled(false)
                                    }
                                },
                                onConnectDrive = { viewModel.connectGoogleDrive(activity) },
                                onDisconnectDrive = viewModel::disconnectGoogleDrive,
                                onOpenDriveSetup = {
                                    closeSetupSheetOnConnect = false
                                    showDriveSetupSheet = true
                                },
                                onAutoSyncToggle = viewModel::setAutoSyncEnabled,
                                onSyncNow = { viewModel.syncNowWithDrive(activity) },
                                onRestoreFromDrive = { viewModel.fetchBackupFromDrive(activity) },
                                onExportLocalJson = {
                                    createJsonLauncher.launch("HisabBee_Backup_${System.currentTimeMillis()}.json")
                                },
                                onImportLocalJson = {
                                    openJsonLauncher.launch(arrayOf("application/json", "*/*"))
                                },
                                onSavePdf = {
                                    createPdfLauncher.launch("HisabBee_Statement_${state.selectedMonthKey}.pdf")
                                },
                                onSaveCsv = {
                                    createCsvLauncher.launch("HisabBee_Report_${state.selectedMonthKey}.csv")
                                },
                                onCheckForUpdates = viewModel::checkForUpdates,
                                onViewAvailableUpdate = viewModel::openAvailableUpdateDialog
                            )
                        }

                        composable<WalletSettingsRoute> {
                            WalletSettingsScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onSaveWallet = viewModel::saveWallet,
                                onReorderWallets = viewModel::reorderWallets,
                                onDeleteWallet = viewModel::deleteWallet,
                                onUnarchiveWallet = viewModel::unarchiveWallet
                            )
                        }

                        composable<CategorySettingsRoute> {
                            CategorySettingsScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onOpenWalletSettings = { navController.navigate(WalletSettingsRoute) },
                                onAddCategory = viewModel::addCategory,
                                onUpdateCategory = viewModel::updateCategory,
                                onDeleteCategory = viewModel::deleteCategory
                            )
                        }

                        composable<QuickLogSettingsRoute> {
                            QuickLogSettingsScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onSavePreset = viewModel::saveQuickLogPreset,
                                onDeletePreset = viewModel::deleteQuickLogPreset,
                                onReorderPresets = viewModel::reorderQuickLogPresets,
                                onRestoreDefaults = viewModel::restoreDefaultQuickLogPresets,
                                onToggleShowRecent = viewModel::setShowRecentInQuickLog
                            )
                        }

                        composable<SavingsGoalsRoute> {
                            SavingsGoalsScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onAddGoal = {
                                    editingGoal = null
                                    showGoalEditorSheet = true
                                },
                                onEditGoal = { goal ->
                                    editingGoal = goal
                                    showGoalEditorSheet = true
                                },
                                onAddFunds = { goal ->
                                    fundsGoalId = goal.id
                                    fundsIsWithdraw = false
                                },
                                onManageGoal = { goal ->
                                    managingGoalId = goal.id
                                }
                            )
                        }

                        composable<TransactionDetailsRoute> { backStack ->
                            val route = backStack.toRoute<TransactionDetailsRoute>()
                            val tx = state.transactions.firstOrNull { it.id == route.txId }
                            TransactionDetailsScreen(
                                tx = tx,
                                wallets = state.allWallets,
                                categories = state.categories,
                                currencySymbol = state.preferences.currencySymbol,
                                onBack = { navController.popBackStack() },
                                onDelete = { target ->
                                    viewModel.deleteTransaction(target)
                                    navController.popBackStack()
                                },
                                onEdit = { target ->
                                    editingTransaction = target
                                    initialTxType = TransactionType.fromRaw(target.type)
                                    showTxDialog = true
                                }
                            )
                        }
                    }
                }

                if (isTopLevelRoute && !useRail) {
                    FloatingPillNavBar(
                        tabs = topTabs,
                        selectedIndex = activeTopTabIndex,
                        onSelectTab = { tab -> navigateToTopTab(tab.route) },
                        onAddClick = { openQuickActions() },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }
    }

    // Sheet & Dialog Hosts
    if (showQuickActionsSheet) {
        QuickActionsSheet(
            canTransfer = state.wallets.size >= 2,
            onDismiss = { showQuickActionsSheet = false },
            onSelectIncome = {
                showQuickActionsSheet = false
                editingTransaction = null
                initialTxType = TransactionType.INCOME
                showTxDialog = true
            },
            onSelectExpense = {
                showQuickActionsSheet = false
                editingTransaction = null
                initialTxType = TransactionType.EXPENSE
                showTxDialog = true
            },
            onSelectTransfer = {
                showQuickActionsSheet = false
                if (state.wallets.size < 2) {
                    navController.navigate(WalletSettingsRoute)
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar("Add a second wallet to transfer between wallets")
                    }
                } else {
                    editingTransaction = null
                    initialTxType = TransactionType.TRANSFER
                    showTxDialog = true
                }
            },
            onSelectQuickLog = {
                showQuickActionsSheet = false
                showQuickLogSheet = true
            }
        )
    }

    if (showQuickLogSheet) {
        QuickLogPresetsSheet(
            wallets = state.wallets,
            savedPresets = state.quickLogPresets,
            categories = state.categories,
            recentTransactions = state.transactions,
            showRecentEntries = state.preferences.showRecentInQuickLog,
            currencySymbol = state.preferences.currencySymbol,
            onDismiss = { showQuickLogSheet = false },
            onManagePresets = {
                showQuickLogSheet = false
                navController.navigate(QuickLogSettingsRoute)
            },
            onLogPreset = { walletId, preset ->
                viewModel.addTransaction(
                    walletId = walletId,
                    destinationWalletId = null,
                    type = preset.type,
                    category = preset.category,
                    amountCents = preset.amountCents,
                    feeCents = 0L,
                    note = preset.note,
                    timestampMillis = System.currentTimeMillis()
                )
                showQuickLogSheet = false
            }
        )
    }

    if (showTxDialog) {
        val editableWallets = remember(state.wallets, state.allWallets, editingTransaction) {
            val editing = editingTransaction
            if (editing == null) {
                state.wallets
            } else {
                val activeIds = state.wallets.map { it.id }.toSet()
                val referencedArchived = state.allWallets.filter { w ->
                    w.id !in activeIds && (w.id == editing.walletId || w.id == editing.destinationWalletId)
                }
                state.wallets + referencedArchived
            }
        }
        NewEntryWorkflowSheet(
            wallets = editableWallets,
            expenseCategories = state.expenseCategories,
            incomeCategories = state.incomeCategories,
            initialType = initialTxType,
            initialTransaction = editingTransaction,
            currencySymbol = state.preferences.currencySymbol,
            onAddCustomCategory = viewModel::addCategory,
            onDismiss = {
                showTxDialog = false
                editingTransaction = null
            },
            onSave = { walletId, destId, type, category, amountCents, feeCents, note, timestampMillis ->
                val editing = editingTransaction
                if (editing == null) {
                    viewModel.addTransaction(walletId, destId, type, category, amountCents, feeCents, note, timestampMillis)
                } else {
                    viewModel.updateTransaction(editing, walletId, destId, type, category, amountCents, feeCents, note, timestampMillis)
                }
                showTxDialog = false
                editingTransaction = null
            }
        )
    }

    if (showBudgetDialog) {
        BudgetEditorDialog(
            monthLabel = FinanceFormatters.formatMonthLabel(state.selectedMonthKey),
            expenseCategories = state.expenseCategories,
            currencySymbol = state.preferences.currencySymbol,
            onDismiss = { showBudgetDialog = false },
            onSave = { category, limitCents ->
                viewModel.saveBudget(category, limitCents)
                showBudgetDialog = false
            }
        )
    }

    if (showGoalEditorSheet) {
        GoalEditorWorkflowSheet(
            initialGoal = editingGoal,
            currencySymbol = state.preferences.currencySymbol,
            onDismiss = {
                showGoalEditorSheet = false
                editingGoal = null
            },
            onSave = { existingId, name, targetCents, savedCents, targetDateMillis, colorHex, iconKey, note ->
                viewModel.saveSavingsGoal(
                    existingId = existingId,
                    name = name,
                    targetCents = targetCents,
                    savedCents = savedCents,
                    targetDateMillis = targetDateMillis,
                    walletId = editingGoal?.walletId,
                    colorHex = colorHex,
                    iconKey = iconKey,
                    note = note
                )
                showGoalEditorSheet = false
                editingGoal = null
            }
        )
    }

    val managingGoal = managingGoalId?.let { id -> state.savingsGoals.firstOrNull { it.id == id } }
    managingGoal?.let { goal ->
        GoalManageSheet(
            goal = goal,
            currencySymbol = state.preferences.currencySymbol,
            onDismiss = { managingGoalId = null },
            onEdit = {
                managingGoalId = null
                editingGoal = goal
                showGoalEditorSheet = true
            },
            onDeposit = {
                managingGoalId = null
                fundsGoalId = goal.id
                fundsIsWithdraw = false
            },
            onWithdraw = {
                managingGoalId = null
                fundsGoalId = goal.id
                fundsIsWithdraw = true
            },
            onDelete = {
                managingGoalId = null
                pendingDeleteGoal = goal
            }
        )
    }

    val fundsGoal = fundsGoalId?.let { id -> state.savingsGoals.firstOrNull { it.id == id } }
    fundsGoal?.let { goal ->
        GoalFundsSheet(
            goal = goal,
            wallets = state.wallets,
            isWithdraw = fundsIsWithdraw,
            currencySymbol = state.preferences.currencySymbol,
            onDismiss = { fundsGoalId = null },
            onConfirm = { amountCents, walletId, timestampMillis ->
                if (fundsIsWithdraw) {
                    viewModel.withdrawFromSavings(goal.id, amountCents, walletId, timestampMillis)
                } else {
                    viewModel.contributeToSavings(goal.id, amountCents, walletId, timestampMillis)
                }
                fundsGoalId = null
            }
        )
    }

    pendingDeleteGoal?.let { goal ->
        AlertDialog(
            onDismissRequest = { pendingDeleteGoal = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Delete Savings Goal?") },
            text = {
                Text(
                    text = "Remove savings goal '${goal.name}'? Existing wallet transactions will remain in history.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteSavingsGoal(goal.id)
                        pendingDeleteGoal = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_goal_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteGoal = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showLoanDialog) {
        LoanEntryWorkflowSheet(
            wallets = state.wallets,
            currencySymbol = state.preferences.currencySymbol,
            onDismiss = { showLoanDialog = false },
            onSave = { direction, category, counterparty, principalCents, timestampMillis, affectWallet, walletId, note ->
                viewModel.saveLoanDue(
                    direction = direction,
                    category = category,
                    counterparty = counterparty,
                    principalCents = principalCents,
                    dueDateMillis = null,
                    note = note,
                    affectWallet = affectWallet,
                    walletId = walletId,
                    createdAtMillis = timestampMillis
                )
                showLoanDialog = false
            }
        )
    }

    payingLoan?.let { loan ->
        LoanPaymentDialog(
            loan = loan,
            wallets = state.wallets,
            currencySymbol = state.preferences.currencySymbol,
            onDismiss = { payingLoan = null },
            onRecordPayment = { paymentCents, walletId ->
                viewModel.recordLoanPayment(loan.id, paymentCents, walletId)
                payingLoan = null
            }
        )
    }

    if (showCurrencyPicker) {
        CurrencyPickerDialog(
            currentSymbol = state.preferences.currencySymbol,
            onDismiss = { showCurrencyPicker = false },
            onSelectCurrency = viewModel::setCurrencySymbol
        )
    }

    if (showUserNameDialog) {
        UserNameEditorDialog(
            currentName = state.preferences.userName,
            onDismiss = { showUserNameDialog = false },
            onSave = viewModel::setUserName
        )
    }

    state.pendingRestoreSnapshot?.let { snapshot ->
        RestoreConfirmationDialog(
            snapshot = snapshot,
            onConfirm = viewModel::confirmRestoreSnapshot,
            onDismiss = viewModel::dismissRestoreSnapshot
        )
    }

    state.pendingSyncConflict?.let { conflict ->
        SyncConflictDialog(
            conflict = conflict,
            onUseCloudVersion = viewModel::resolveConflictUseCloud,
            onKeepThisDevice = { viewModel.resolveConflictKeepLocal(activity) },
            onSaveJsonFirst = {
                createJsonLauncher.launch("HisabBee_ConflictBackup_${System.currentTimeMillis()}.json")
            },
            onDismiss = viewModel::dismissSyncConflict
        )
    }

    if (showDriveSetupSheet) {
        DriveSetupDiagnosticSheet(
            signingInfo = state.appSigningInfo,
            setupError = state.driveSetupError,
            isBusy = state.isDriveBusy,
            onTestConnection = {
                closeSetupSheetOnConnect = true
                viewModel.connectGoogleDrive(activity)
            },
            onDismiss = {
                showDriveSetupSheet = false
                closeSetupSheetOnConnect = false
            }
        )
    }

    val availableRelease = state.appUpdate.availableRelease
    if (state.appUpdate.showUpdateDialog && availableRelease != null) {
        UpdateAvailableDialog(
            updateState = state.appUpdate,
            release = availableRelease,
            onDownloadAndInstall = viewModel::downloadAndInstallUpdate,
            onOpenGitHub = viewModel::openUpdateReleaseInBrowser,
            onDismiss = viewModel::dismissUpdateDialog
        )
    }
}
