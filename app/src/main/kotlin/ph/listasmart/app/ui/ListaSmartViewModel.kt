package ph.listasmart.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ph.listasmart.app.data.ListaSmartRepository
import ph.listasmart.app.data.ReminderGenerationResult
import ph.listasmart.app.data.ai.UtangAiException
import ph.listasmart.app.data.local.SukiLedger
import ph.listasmart.app.data.model.AdvisorSourceMode
import ph.listasmart.app.data.model.ParsedUtangItem
import ph.listasmart.app.data.model.ReminderLanguage
import ph.listasmart.app.data.model.StoreSettings
import ph.listasmart.app.util.OptimizedImagePayload

data class UtangDraftState(
  val customerName: String = "",
  val phoneNumber: String = "",
  val dueNote: String = "",
  val items: List<ParsedUtangItem> = emptyList(),
  val rawNote: String = "",
  val assistantNote: String = "",
  val sourceMode: AdvisorSourceMode? = null
) {
  val computedTotalPhp: Double
    get() = ((items.sumOf { it.quantity * it.unitPricePhp }) * 2.0).roundToInt() / 2.0
}

sealed interface UtangParseStatus {
  data object Idle : UtangParseStatus
  data object Loading : UtangParseStatus
  data class Error(
    val message: String,
    val isMissingKey: Boolean = false
  ) : UtangParseStatus
}

sealed interface ReminderUiState {
  data object Idle : ReminderUiState
  data object Loading : ReminderUiState
  data class Success(val result: ReminderGenerationResult) : ReminderUiState
  data class Error(val message: String) : ReminderUiState
}

class ListaSmartViewModel(
  private val repository: ListaSmartRepository
) : ViewModel() {

  val settings: StateFlow<StoreSettings?> = repository.settingsFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

  val ledgers: StateFlow<List<SukiLedger>> = repository.allLedgersFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

  private val _draft = MutableStateFlow(UtangDraftState())
  val draft: StateFlow<UtangDraftState> = _draft.asStateFlow()

  private val _parseStatus = MutableStateFlow<UtangParseStatus>(UtangParseStatus.Idle)
  val parseStatus: StateFlow<UtangParseStatus> = _parseStatus.asStateFlow()

  private val _quickNoteInput = MutableStateFlow("")
  val quickNoteInput: StateFlow<String> = _quickNoteInput.asStateFlow()

  private val _scannedImage = MutableStateFlow<OptimizedImagePayload?>(null)
  val scannedImage: StateFlow<OptimizedImagePayload?> = _scannedImage.asStateFlow()

  private val _reminderState = MutableStateFlow<ReminderUiState>(ReminderUiState.Idle)
  val reminderState: StateFlow<ReminderUiState> = _reminderState.asStateFlow()

  private val _toastMessage = MutableStateFlow<String?>(null)
  val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

  fun clearToast() {
    _toastMessage.value = null
  }

  fun showToast(message: String) {
    _toastMessage.value = message
  }

  fun updateQuickNote(text: String) {
    _quickNoteInput.value = text
  }

  fun prefillUtangForCustomer(customerName: String, phoneNumber: String = "") {
    _draft.value = _draft.value.copy(
      customerName = customerName,
      phoneNumber = phoneNumber
    )
    _quickNoteInput.value = "$customerName utang "
    _parseStatus.value = UtangParseStatus.Idle
  }

  fun clearReminderState() {
    _reminderState.value = ReminderUiState.Idle
  }

  fun observeLedger(customerId: Long): Flow<SukiLedger?> = repository.observeLedger(customerId)

  fun hasBuildConfigKey(): Boolean = repository.hasBuildConfigKey()

  fun hasEffectiveApiKey(currentSettings: StoreSettings): Boolean =
    repository.resolveEffectiveApiKey(currentSettings).isNotBlank()

  fun completeOnboarding(
    storeName: String,
    defaultCreditLimitPhp: Double,
    reminderLanguage: ReminderLanguage,
    preloadSampleData: Boolean
  ) {
    viewModelScope.launch {
      repository.completeOnboarding(
        storeName = storeName,
        defaultCreditLimitPhp = defaultCreditLimitPhp,
        reminderLanguage = reminderLanguage,
        preloadSampleData = preloadSampleData
      )
    }
  }

  fun updateStoreSettings(
    storeName: String,
    defaultCreditLimitPhp: Double,
    reminderLanguage: ReminderLanguage
  ) {
    viewModelScope.launch {
      repository.updateStoreSettings(storeName, defaultCreditLimitPhp, reminderLanguage)
      _toastMessage.value = "Store settings saved"
    }
  }

  fun setDemoMode(enabled: Boolean) {
    viewModelScope.launch {
      repository.setDemoMode(enabled)
      _toastMessage.value = if (enabled) {
        "Offline Demo Mode enabled (badged in UI)"
      } else {
        "Live Gemini AI Mode enabled"
      }
    }
  }

  fun saveUserApiKey(apiKey: String) {
    viewModelScope.launch {
      repository.saveUserApiKey(apiKey)
      _toastMessage.value = if (apiKey.isBlank()) {
        "Custom API key cleared"
      } else {
        "Gemini API key saved securely on device"
      }
    }
  }

  fun resetSampleData(replaceExisting: Boolean) {
    viewModelScope.launch {
      repository.resetSampleData(replaceExisting)
      _toastMessage.value = "Loaded sample Pinoy suki utang records"
    }
  }

  // --- Draft / Itemized Form Actions ---

  fun updateDraftCustomer(name: String) {
    val matchedPhone = ledgers.value
      .firstOrNull { it.customer.name.equals(name.trim(), ignoreCase = true) }
      ?.customer?.phoneNumber
    _draft.value = _draft.value.copy(
      customerName = name,
      phoneNumber = if (!matchedPhone.isNullOrBlank()) matchedPhone else _draft.value.phoneNumber
    )
  }

  fun updateDraftPhone(phone: String) {
    _draft.value = _draft.value.copy(phoneNumber = phone)
  }

  fun updateCustomerPhone(customerId: Long, phone: String) {
    viewModelScope.launch {
      repository.updateCustomerPhone(customerId, phone)
      _toastMessage.value = if (phone.isBlank()) "Phone number cleared" else "Suki mobile number saved"
    }
  }

  fun updateDraftDueNote(due: String) {
    _draft.value = _draft.value.copy(dueNote = due)
  }

  fun addDraftProduct(name: String, qty: Int, unitPricePhp: Double) {
    val cleanName = name.trim()
    if (cleanName.isBlank()) return
    val safeQty = qty.coerceAtLeast(1)
    val safePrice = ((unitPricePhp.coerceAtLeast(0.0)) * 2.0).roundToInt() / 2.0
    val newItem = ParsedUtangItem(
      itemName = cleanName,
      quantity = safeQty,
      unitPricePhp = safePrice,
      subtotalPhp = safeQty * safePrice,
      priceEstimated = false
    )
    _draft.value = _draft.value.copy(items = _draft.value.items + newItem)
    _toastMessage.value = "Added $safeQty× $cleanName"
  }

  fun adjustDraftItemQuantity(index: Int, delta: Int) {
    val current = _draft.value
    if (index !in current.items.indices) return
    val updated = current.items.toMutableList()
    val target = updated[index]
    val newQty = (target.quantity + delta).coerceAtLeast(1)
    updated[index] = target.copy(
      quantity = newQty,
      subtotalPhp = newQty * target.unitPricePhp
    )
    _draft.value = current.copy(items = updated)
  }

  fun editDraftItem(index: Int, newName: String, newQty: Int, newUnitPricePhp: Double) {
    val current = _draft.value
    if (index !in current.items.indices) return
    val updated = current.items.toMutableList()
    val qty = newQty.coerceAtLeast(1)
    val price = ((newUnitPricePhp.coerceAtLeast(0.0)) * 2.0).roundToInt() / 2.0
    updated[index] = ParsedUtangItem(
      itemName = newName.trim().ifBlank { updated[index].itemName },
      quantity = qty,
      unitPricePhp = price,
      subtotalPhp = qty * price,
      priceEstimated = false
    )
    _draft.value = current.copy(items = updated)
  }

  fun removeDraftItem(index: Int) {
    val current = _draft.value
    if (index !in current.items.indices) return
    val updated = current.items.toMutableList().apply { removeAt(index) }
    _draft.value = current.copy(items = updated)
  }

  fun setScannedImage(payload: OptimizedImagePayload?) {
    _scannedImage.value = payload
    _parseStatus.value = UtangParseStatus.Idle
  }

  fun scanUtangImage(payload: OptimizedImagePayload? = _scannedImage.value) {
    if (payload == null) {
      _parseStatus.value = UtangParseStatus.Error("Take a photo or pick an image of the handwritten lista first.")
      return
    }
    _scannedImage.value = payload
    viewModelScope.launch {
      _parseStatus.value = UtangParseStatus.Loading
      try {
        val result = repository.parseUtangFromImage(payload.base64Jpeg)
        val matchedPhone = ledgers.value
          .firstOrNull { it.customer.name.equals(result.parsed.customerName, ignoreCase = true) }
          ?.customer?.phoneNumber.orEmpty()
        _draft.value = UtangDraftState(
          customerName = result.parsed.customerName,
          phoneNumber = matchedPhone,
          dueNote = result.parsed.dueNote,
          items = result.parsed.items,
          rawNote = "[Scanned Handwritten Lista Photo]",
          assistantNote = result.parsed.assistantNote,
          sourceMode = result.sourceMode
        )
        _parseStatus.value = UtangParseStatus.Idle
        _toastMessage.value = "Gemini Vision extracted ${result.parsed.items.size} items (${"₱%.2f".format(result.parsed.totalPhp)})!"
      } catch (e: UtangAiException.MissingApiKey) {
        _parseStatus.value = UtangParseStatus.Error(
          message = e.message ?: "Missing Gemini API key.",
          isMissingKey = true
        )
      } catch (e: Exception) {
        _parseStatus.value = UtangParseStatus.Error(
          message = e.message ?: "Could not read handwritten lista. Try a brighter, closer photo."
        )
      }
    }
  }

  fun enableDemoAndScanImage() {
    val payload = _scannedImage.value
    viewModelScope.launch {
      repository.setDemoMode(true)
      _toastMessage.value = "Offline Demo Mode enabled (badged in UI)"
      _parseStatus.value = UtangParseStatus.Loading
      try {
        val result = repository.parseUtangFromImage(payload?.base64Jpeg ?: "demo")
        _draft.value = UtangDraftState(
          customerName = result.parsed.customerName,
          dueNote = result.parsed.dueNote,
          items = result.parsed.items,
          rawNote = "[Offline Demo Scan]",
          assistantNote = result.parsed.assistantNote,
          sourceMode = result.sourceMode
        )
        _parseStatus.value = UtangParseStatus.Idle
      } catch (e: Exception) {
        _parseStatus.value = UtangParseStatus.Error(e.message ?: "Demo scan failed.")
      }
    }
  }

  fun clearDraft() {
    _draft.value = UtangDraftState()
    _quickNoteInput.value = ""
    _scannedImage.value = null
    _parseStatus.value = UtangParseStatus.Idle
  }

  // --- AI Quick Note Parser Actions ---

  fun analyzeUtangNote(noteText: String = _quickNoteInput.value) {
    val clean = noteText.trim()
    if (clean.isBlank()) {
      _parseStatus.value = UtangParseStatus.Error(
        "Type an utang note first (e.g., \"Juan utang sardines, kopiko, mantika 5 pesos\")."
      )
      return
    }
    _quickNoteInput.value = clean
    viewModelScope.launch {
      _parseStatus.value = UtangParseStatus.Loading
      try {
        val result = repository.parseUtangNote(clean)
        _draft.value = UtangDraftState(
          customerName = result.parsed.customerName,
          dueNote = result.parsed.dueNote,
          items = result.parsed.items,
          rawNote = clean,
          assistantNote = result.parsed.assistantNote,
          sourceMode = result.sourceMode
        )
        _parseStatus.value = UtangParseStatus.Idle
        _toastMessage.value = "AI parsed ${result.parsed.items.size} items (${"₱%.2f".format(result.parsed.totalPhp)})"
      } catch (e: UtangAiException.MissingApiKey) {
        _parseStatus.value = UtangParseStatus.Error(
          message = e.message ?: "Missing Gemini API key.",
          isMissingKey = true
        )
      } catch (e: Exception) {
        _parseStatus.value = UtangParseStatus.Error(
          message = e.message ?: "Could not analyze utang note. Please retry."
        )
      }
    }
  }

  fun enableDemoAndAnalyze(noteText: String = _quickNoteInput.value) {
    val clean = noteText.trim()
    if (clean.isBlank()) return
    viewModelScope.launch {
      repository.setDemoMode(true)
      _toastMessage.value = "Offline Demo Mode enabled (badged in UI)"
      _parseStatus.value = UtangParseStatus.Loading
      try {
        val result = repository.parseUtangNote(clean)
        _draft.value = UtangDraftState(
          customerName = result.parsed.customerName,
          dueNote = result.parsed.dueNote,
          items = result.parsed.items,
          rawNote = clean,
          assistantNote = result.parsed.assistantNote,
          sourceMode = result.sourceMode
        )
        _parseStatus.value = UtangParseStatus.Idle
      } catch (e: Exception) {
        _parseStatus.value = UtangParseStatus.Error(e.message ?: "Demo parse failed.")
      }
    }
  }

  fun saveDraftUtang(onSavedCustomer: (Long) -> Unit) {
    val current = _draft.value
    if (current.customerName.isBlank()) {
      _toastMessage.value = "Enter a customer / suki name first."
      return
    }
    if (current.items.isEmpty()) {
      _toastMessage.value = "Add at least one utang product first."
      return
    }
    viewModelScope.launch {
      val fallbackNote = current.rawNote.ifBlank {
        "${current.customerName} utang " + current.items.joinToString(", ") {
          "${it.quantity} ${it.itemName} ₱${"%.2f".format(it.unitPricePhp)}"
        }
      }
      val customerId = repository.saveUtangToLedger(
        customerName = current.customerName,
        phoneNumber = current.phoneNumber,
        rawNote = fallbackNote,
        dueNote = current.dueNote,
        items = current.items,
        sourceModeLabel = current.sourceMode?.name ?: "MANUAL"
      )
      val savedName = current.customerName
      val savedTotal = current.computedTotalPhp
      _draft.value = UtangDraftState()
      _quickNoteInput.value = ""
      _scannedImage.value = null
      _parseStatus.value = UtangParseStatus.Idle
      _toastMessage.value = "Saved ₱${"%.2f".format(savedTotal)} utang to $savedName's lista!"
      onSavedCustomer(customerId)
    }
  }

  fun recordPayment(customerId: Long, amountPhp: Double, note: String) {
    viewModelScope.launch {
      val saved = repository.recordPayment(customerId, amountPhp, note)
      _toastMessage.value = if (saved) {
        "Recorded ₱${"%.2f".format(amountPhp)} bayad!"
      } else {
        "Payment rejected: cannot exceed remaining unpaid debt."
      }
    }
  }

  fun deleteEntry(entryId: Long) {
    viewModelScope.launch {
      repository.deleteEntry(entryId)
      _toastMessage.value = "Utang entry deleted"
    }
  }

  fun deletePayment(paymentId: Long) {
    viewModelScope.launch {
      repository.deletePayment(paymentId)
      _toastMessage.value = "Payment record removed"
    }
  }

  fun deleteCustomer(customerId: Long, onDeleted: () -> Unit) {
    viewModelScope.launch {
      repository.deleteCustomer(customerId)
      _toastMessage.value = "Suki ledger deleted"
      onDeleted()
    }
  }

  fun generateReminder(ledger: SukiLedger, language: ReminderLanguage) {
    viewModelScope.launch {
      _reminderState.value = ReminderUiState.Loading
      try {
        val result = repository.generatePoliteReminder(ledger, language)
        _reminderState.value = ReminderUiState.Success(result)
      } catch (e: Exception) {
        _reminderState.value = ReminderUiState.Error(
          e.message ?: "Could not generate reminder."
        )
      }
    }
  }

  fun enableDemoAndGenerateReminder(ledger: SukiLedger, language: ReminderLanguage) {
    viewModelScope.launch {
      repository.setDemoMode(true)
      _toastMessage.value = "Offline Demo Mode enabled (badged in UI)"
      _reminderState.value = ReminderUiState.Loading
      try {
        val result = repository.generatePoliteReminder(ledger, language)
        _reminderState.value = ReminderUiState.Success(result)
      } catch (e: Exception) {
        _reminderState.value = ReminderUiState.Error(e.message ?: "Reminder generation failed.")
      }
    }
  }

  companion object {
    fun factory(repository: ListaSmartRepository): ViewModelProvider.Factory =
      object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
          ListaSmartViewModel(repository) as T
      }
  }
}
