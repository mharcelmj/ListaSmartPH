package ph.listasmart.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import ph.listasmart.app.ui.ListaSmartViewModel
import ph.listasmart.app.ui.screens.ActivityHistoryScreen
import ph.listasmart.app.ui.screens.DashboardScreen
import ph.listasmart.app.ui.screens.OnboardingScreen
import ph.listasmart.app.ui.screens.QuickUtangScreen
import ph.listasmart.app.ui.screens.SettingsScreen
import ph.listasmart.app.ui.screens.SukiDetailScreen

private data class NavTab(
  val key: NavKey,
  val label: String,
  val icon: ImageVector
)

private val BottomTabs = listOf(
  NavTab(DashboardKey, "Lista", Icons.AutoMirrored.Rounded.ReceiptLong),
  NavTab(QuickUtangKey, "Add Utang", Icons.Rounded.AddCircleOutline),
  NavTab(HistoryKey, "History", Icons.Rounded.History),
  NavTab(SettingsKey, "Settings", Icons.Rounded.Settings)
)

@Composable
fun MainNavigation(viewModel: ListaSmartViewModel) {
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val ledgers by viewModel.ledgers.collectAsStateWithLifecycle()
  val draft by viewModel.draft.collectAsStateWithLifecycle()
  val quickNoteInput by viewModel.quickNoteInput.collectAsStateWithLifecycle()
  val scannedImage by viewModel.scannedImage.collectAsStateWithLifecycle()
  val parseStatus by viewModel.parseStatus.collectAsStateWithLifecycle()
  val reminderState by viewModel.reminderState.collectAsStateWithLifecycle()
  val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(toastMessage) {
    toastMessage?.let { msg ->
      snackbarHostState.showSnackbar(msg)
      viewModel.clearToast()
    }
  }

  val currentSettings = settings
  if (currentSettings == null) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      CircularProgressIndicator()
    }
    return
  }

  if (!currentSettings.onboardingCompleted) {
    OnboardingScreen(
      onComplete = { name, limit, lang, preload ->
        viewModel.completeOnboarding(name, limit, lang, preload)
      }
    )
    return
  }

  val backStack = rememberNavBackStack(DashboardKey)
  val currentKey = backStack.lastOrNull() ?: DashboardKey
  val showBottomBar = currentKey !is SukiDetailKey

  fun navigateToTab(target: NavKey) {
    if (backStack.lastOrNull() == target) return
    while (backStack.size > 1) {
      backStack.removeLastOrNull()
    }
    if (target != DashboardKey) {
      backStack.add(target)
    }
  }

  Scaffold(
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    bottomBar = {
      if (showBottomBar) {
        NavigationBar {
          BottomTabs.forEach { tab ->
            NavigationBarItem(
              selected = currentKey == tab.key,
              onClick = { navigateToTab(tab.key) },
              icon = { Icon(imageVector = tab.icon, contentDescription = tab.label) },
              label = { Text(tab.label) }
            )
          }
        }
      }
    }
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
    ) {
      NavDisplay(
        backStack = backStack,
        onBack = {
          if (backStack.size > 1) {
            backStack.removeLastOrNull()
          }
        },
        entryProvider = entryProvider {
          entry<DashboardKey> {
            DashboardScreen(
              settings = currentSettings,
              ledgers = ledgers,
              onOpenSuki = { customerId ->
                viewModel.clearReminderState()
                backStack.add(SukiDetailKey(customerId))
              },
              onOpenQuickUtang = { navigateToTab(QuickUtangKey) },
              onLoadSampleData = { viewModel.resetSampleData(replaceExisting = false) }
            )
          }
          entry<QuickUtangKey> {
            QuickUtangScreen(
              settings = currentSettings,
              hasApiKey = viewModel.hasEffectiveApiKey(currentSettings),
              knownCustomers = ledgers.map { it.customer.name },
              draft = draft,
              noteInput = quickNoteInput,
              scannedImage = scannedImage,
              parseStatus = parseStatus,
              onNoteChange = viewModel::updateQuickNote,
              onAnalyze = viewModel::analyzeUtangNote,
              onEnableDemoAndAnalyze = viewModel::enableDemoAndAnalyze,
              onImageOptimized = viewModel::setScannedImage,
              onScanImage = viewModel::scanUtangImage,
              onEnableDemoAndScanImage = viewModel::enableDemoAndScanImage,
              onUpdateCustomer = viewModel::updateDraftCustomer,
              onUpdatePhone = viewModel::updateDraftPhone,
              onUpdateDueNote = viewModel::updateDraftDueNote,
              onAddProduct = viewModel::addDraftProduct,
              onAdjustQty = viewModel::adjustDraftItemQuantity,
              onEditItem = viewModel::editDraftItem,
              onRemoveItem = viewModel::removeDraftItem,
              onClearDraft = viewModel::clearDraft,
              onSaveUtang = {
                viewModel.saveDraftUtang { savedCustomerId ->
                  viewModel.clearReminderState()
                  backStack.add(SukiDetailKey(savedCustomerId))
                }
              },
              onOpenSettings = { navigateToTab(SettingsKey) },
              onShowMessage = viewModel::showToast
            )
          }
          entry<HistoryKey> {
            ActivityHistoryScreen(
              ledgers = ledgers,
              onOpenSuki = { customerId ->
                viewModel.clearReminderState()
                backStack.add(SukiDetailKey(customerId))
              }
            )
          }
          entry<SukiDetailKey> { key ->
            val ledger by viewModel.observeLedger(key.customerId)
              .collectAsStateWithLifecycle(initialValue = null)
            SukiDetailScreen(
              ledger = ledger,
              settings = currentSettings,
              reminderState = reminderState,
              onBack = {
                viewModel.clearReminderState()
                if (backStack.size > 1) backStack.removeLastOrNull()
              },
              onAddUtangForSuki = { name, phone ->
                viewModel.prefillUtangForCustomer(name, phone)
                navigateToTab(QuickUtangKey)
              },
              onUpdatePhone = viewModel::updateCustomerPhone,
              onRecordPayment = viewModel::recordPayment,
              onDeleteEntry = viewModel::deleteEntry,
              onDeletePayment = viewModel::deletePayment,
              onDeleteCustomer = { id ->
                viewModel.deleteCustomer(id) {
                  if (backStack.size > 1) backStack.removeLastOrNull()
                }
              },
              onGenerateReminder = viewModel::generateReminder,
              onEnableDemoAndRemind = viewModel::enableDemoAndGenerateReminder,
              onNotifyCopied = { viewModel.showToast("Reminder copied to clipboard!") }
            )
          }
          entry<SettingsKey> {
            SettingsScreen(
              settings = currentSettings,
              hasBuildConfigKey = viewModel.hasBuildConfigKey(),
              onSaveSettings = viewModel::updateStoreSettings,
              onToggleDemoMode = viewModel::setDemoMode,
              onSaveApiKey = viewModel::saveUserApiKey,
              onResetSampleData = { viewModel.resetSampleData(replaceExisting = true) }
            )
          }
        }
      )
    }
  }
}
