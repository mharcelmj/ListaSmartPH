package ph.listasmart.app.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import ph.listasmart.app.BuildConfig
import ph.listasmart.app.data.ai.GeminiUtangService
import ph.listasmart.app.data.ai.OfflineDemoUtangEngine
import ph.listasmart.app.data.local.PaymentRecordEntity
import ph.listasmart.app.data.local.SampleUtangData
import ph.listasmart.app.data.local.SukiLedger
import ph.listasmart.app.data.local.UtangDao
import ph.listasmart.app.data.local.UtangItemEntity
import ph.listasmart.app.data.model.AdvisorSourceMode
import ph.listasmart.app.data.model.ParsedUtangItem
import ph.listasmart.app.data.model.ParsedUtangResponse
import ph.listasmart.app.data.model.PoliteReminderResponse
import ph.listasmart.app.data.model.ReminderLanguage
import ph.listasmart.app.data.model.StoreSettings
import ph.listasmart.app.data.preferences.ListaPreferencesRepository

data class UtangParseResult(
  val parsed: ParsedUtangResponse,
  val sourceMode: AdvisorSourceMode
)

data class ReminderGenerationResult(
  val reminder: PoliteReminderResponse,
  val sourceMode: AdvisorSourceMode
)

class ListaSmartRepository(
  private val utangDao: UtangDao,
  private val preferences: ListaPreferencesRepository,
  private val geminiService: GeminiUtangService = GeminiUtangService(),
  private val demoEngine: OfflineDemoUtangEngine = OfflineDemoUtangEngine()
) {
  val settingsFlow: Flow<StoreSettings> = preferences.settingsFlow
  val allLedgersFlow: Flow<List<SukiLedger>> = utangDao.observeAllLedgers()

  fun observeLedger(customerId: Long): Flow<SukiLedger?> = utangDao.observeLedger(customerId)

  suspend fun completeOnboarding(
    storeName: String,
    defaultCreditLimitPhp: Double,
    reminderLanguage: ReminderLanguage,
    preloadSampleData: Boolean
  ) {
    preferences.saveStoreSettings(
      storeName = storeName,
      defaultCreditLimitPhp = defaultCreditLimitPhp,
      reminderLanguage = reminderLanguage,
      markOnboardingComplete = true
    )
    if (preloadSampleData && utangDao.countCustomers() == 0) {
      SampleUtangData.seed(utangDao, defaultCreditLimitPhp)
    }
  }

  suspend fun updateStoreSettings(
    storeName: String,
    defaultCreditLimitPhp: Double,
    reminderLanguage: ReminderLanguage
  ) {
    preferences.saveStoreSettings(
      storeName = storeName,
      defaultCreditLimitPhp = defaultCreditLimitPhp,
      reminderLanguage = reminderLanguage,
      markOnboardingComplete = false
    )
  }

  suspend fun setDemoMode(enabled: Boolean) = preferences.setDemoModeEnabled(enabled)

  suspend fun saveUserApiKey(apiKey: String) = preferences.saveUserApiKey(apiKey)

  fun resolveEffectiveApiKey(settings: StoreSettings): String =
    settings.userApiKey.trim().ifBlank { BuildConfig.GEMINI_API_KEY.trim() }

  fun hasBuildConfigKey(): Boolean = BuildConfig.GEMINI_API_KEY.isNotBlank()

  suspend fun resetSampleData(replaceExisting: Boolean) {
    val settings = preferences.settingsFlow.first()
    if (replaceExisting) {
      utangDao.deleteAllCustomers()
    }
    if (replaceExisting || utangDao.countCustomers() == 0) {
      SampleUtangData.seed(utangDao, settings.defaultCreditLimitPhp)
    }
  }

  suspend fun parseUtangNote(rawNote: String): UtangParseResult {
    val settings = preferences.settingsFlow.first()
    val knownNames = utangDao.observeAllLedgers().first().map { it.customer.name }

    return if (settings.demoModeEnabled) {
      val local = demoEngine.parseLocalDemo(rawNote, knownNames)
      UtangParseResult(local, AdvisorSourceMode.OFFLINE_DEMO)
    } else {
      val key = resolveEffectiveApiKey(settings)
      val live = geminiService.parseUtangNote(
        apiKey = key,
        rawNote = rawNote,
        knownCustomerNames = knownNames
      )
      UtangParseResult(live, AdvisorSourceMode.LIVE_GEMINI)
    }
  }

  suspend fun parseUtangFromImage(base64Jpeg: String): UtangParseResult {
    val settings = preferences.settingsFlow.first()
    val knownNames = utangDao.observeAllLedgers().first().map { it.customer.name }

    return if (settings.demoModeEnabled) {
      val local = demoEngine.parseLocalDemoScan(knownNames)
      UtangParseResult(local, AdvisorSourceMode.OFFLINE_DEMO)
    } else {
      val key = resolveEffectiveApiKey(settings)
      val live = geminiService.parseUtangFromImage(
        apiKey = key,
        base64Jpeg = base64Jpeg,
        knownCustomerNames = knownNames
      )
      UtangParseResult(live, AdvisorSourceMode.LIVE_GEMINI)
    }
  }

  suspend fun saveUtangToLedger(
    customerName: String,
    phoneNumber: String = "",
    rawNote: String,
    dueNote: String,
    items: List<ParsedUtangItem>,
    sourceModeLabel: String
  ): Long {
    val settings = preferences.settingsFlow.first()
    val totalPhp = items.sumOf { it.quantity * it.unitPricePhp }
    val entities = items.map { item ->
      UtangItemEntity(
        entryId = 0L,
        itemName = item.itemName.trim(),
        quantity = item.quantity.coerceAtLeast(1),
        unitPricePhp = item.unitPricePhp.coerceAtLeast(0.0),
        subtotalPhp = item.quantity.coerceAtLeast(1) * item.unitPricePhp.coerceAtLeast(0.0),
        priceEstimated = item.priceEstimated
      )
    }
    return utangDao.saveParsedUtang(
      customerName = customerName,
      phoneNumber = phoneNumber,
      defaultCreditLimitPhp = settings.defaultCreditLimitPhp,
      rawNote = rawNote,
      dueNote = dueNote,
      totalPhp = totalPhp,
      sourceMode = sourceModeLabel,
      items = entities
    )
  }

  suspend fun updateCustomerPhone(customerId: Long, phoneNumber: String) =
    utangDao.updateCustomerPhone(customerId, phoneNumber.trim())

  suspend fun recordPayment(customerId: Long, amountPhp: Double, note: String): Boolean {
    if (amountPhp <= 0.0) return false
    val currentBalance = utangDao.observeLedger(customerId).first()?.balancePhp ?: return false
    if (amountPhp > currentBalance + 0.009) return false
    val safeAmount = amountPhp.coerceAtMost(currentBalance)
    utangDao.insertPayment(
      PaymentRecordEntity(
        customerId = customerId,
        amountPhp = safeAmount,
        note = note.trim().ifBlank { "Bayad (Cash)" }
      )
    )
    return true
  }

  suspend fun deleteEntry(entryId: Long) = utangDao.deleteEntryById(entryId)

  suspend fun deletePayment(paymentId: Long) = utangDao.deletePaymentById(paymentId)

  suspend fun deleteCustomer(customerId: Long) = utangDao.deleteCustomerById(customerId)

  suspend fun generatePoliteReminder(
    ledger: SukiLedger,
    language: ReminderLanguage
  ): ReminderGenerationResult {
    val settings = preferences.settingsFlow.first()
    val recentItems = ledger.entries
      .sortedByDescending { it.entry.createdAtMillis }
      .flatMap { it.items }
      .take(5)
      .joinToString(", ") { "${it.quantity}x ${it.itemName}" }
      .ifBlank { "recent store items" }

    return if (settings.demoModeEnabled) {
      val local = demoEngine.generateLocalReminder(
        storeName = settings.storeName,
        customerName = ledger.customer.name,
        balancePhp = ledger.balancePhp,
        recentItemsSummary = recentItems,
        dueNote = ledger.latestDueNote,
        language = language
      )
      ReminderGenerationResult(local, AdvisorSourceMode.OFFLINE_DEMO)
    } else {
      val key = resolveEffectiveApiKey(settings)
      val live = geminiService.generatePoliteReminder(
        apiKey = key,
        storeName = settings.storeName,
        customerName = ledger.customer.name,
        balancePhp = ledger.balancePhp,
        recentItemsSummary = recentItems,
        dueNote = ledger.latestDueNote,
        language = language
      )
      ReminderGenerationResult(live, AdvisorSourceMode.LIVE_GEMINI)
    }
  }
}
