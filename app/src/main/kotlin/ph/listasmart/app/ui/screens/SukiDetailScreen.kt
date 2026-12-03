package ph.listasmart.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ph.listasmart.app.data.local.PaymentRecordEntity
import ph.listasmart.app.data.local.SukiLedger
import ph.listasmart.app.data.local.UtangEntryWithItems
import ph.listasmart.app.data.model.AdvisorSourceMode
import ph.listasmart.app.data.model.ReminderLanguage
import ph.listasmart.app.data.model.StoreSettings
import ph.listasmart.app.ui.ReminderUiState
import ph.listasmart.app.ui.common.LedgerStatusBadge
import ph.listasmart.app.ui.common.ModeStatusBadge
import ph.listasmart.app.ui.common.StatusPill
import ph.listasmart.app.ui.common.formatDateTime
import ph.listasmart.app.ui.common.formatPhp
import ph.listasmart.app.ui.common.formatPhpExact
import ph.listasmart.app.ui.theme.AlertCrimsonContainer
import ph.listasmart.app.ui.theme.AlertCrimsonOnContainer
import ph.listasmart.app.ui.theme.PaidEmerald
import ph.listasmart.app.ui.theme.PaidEmeraldContainer
import ph.listasmart.app.ui.theme.PaidEmeraldOnContainer
import ph.listasmart.app.ui.theme.UtangAmberContainer
import ph.listasmart.app.ui.theme.UtangAmberOnContainer

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SukiDetailScreen(
  ledger: SukiLedger?,
  settings: StoreSettings,
  reminderState: ReminderUiState,
  onBack: () -> Unit,
  onAddUtangForSuki: (String, String) -> Unit,
  onUpdatePhone: (Long, String) -> Unit,
  onRecordPayment: (Long, Double, String) -> Unit,
  onDeleteEntry: (Long) -> Unit,
  onDeletePayment: (Long) -> Unit,
  onDeleteCustomer: (Long) -> Unit,
  onGenerateReminder: (SukiLedger, ReminderLanguage) -> Unit,
  onEnableDemoAndRemind: (SukiLedger, ReminderLanguage) -> Unit,
  onNotifyCopied: () -> Unit
) {
  val context = LocalContext.current
  var showBayadSheet by remember { mutableStateOf(false) }
  var showEditPhoneDialog by remember { mutableStateOf(false) }
  var selectedLang by remember(settings.reminderLanguage) { mutableStateOf(settings.reminderLanguage) }

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = ledger?.customer?.name ?: "Suki Ledger",
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          if (ledger != null) {
            IconButton(
              onClick = { onDeleteCustomer(ledger.customer.id) },
              modifier = Modifier.size(48.dp)
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Delete suki ledger",
                tint = MaterialTheme.colorScheme.error
              )
            }
          }
        }
      )
    }
  ) { innerPadding ->
    if (ledger == null) {
      Column(
        modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        Text("Suki record not found.", style = MaterialTheme.typography.titleMedium)
      }
      return@Scaffold
    }

    val limitProgress = if (ledger.customer.creditLimitPhp > 0.0) {
      (ledger.balancePhp / ledger.customer.creditLimitPhp).toFloat().coerceIn(0f, 1f)
    } else 0f

    val sortedEntries = remember(ledger.entries) {
      ledger.entries.sortedByDescending { it.entry.createdAtMillis }
    }
    val sortedPayments = remember(ledger.payments) {
      ledger.payments.sortedByDescending { it.paidAtMillis }
    }

    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      // Balance Hero Card
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column {
                Text(
                  text = "Remaining Unpaid Balance",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f)
                )
                Text(
                  text = formatPhpExact(ledger.balancePhp),
                  style = MaterialTheme.typography.headlineMedium,
                  color = MaterialTheme.colorScheme.onPrimary
                )
              }
              LedgerStatusBadge(isSettled = ledger.isSettled, isOverLimit = ledger.isOverLimit)
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column {
                Text(
                  "Total Utang",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                )
                Text(
                  formatPhpExact(ledger.totalUtangPhp),
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onPrimary
                )
              }
              Column(horizontalAlignment = Alignment.End) {
                Text(
                  "Total Bayad",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                )
                Text(
                  formatPhpExact(ledger.totalPaidPhp),
                  style = MaterialTheme.typography.titleSmall,
                  color = PaidEmeraldContainer
                )
              }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text(
                  "Credit Limit (${formatPhp(ledger.customer.creditLimitPhp)})",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                )
                if (ledger.latestDueNote.isNotBlank()) {
                  Text(
                    ledger.latestDueNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimary
                  )
                }
              }
              LinearProgressIndicator(
                progress = { limitProgress },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = if (ledger.isOverLimit) AlertCrimsonContainer else PaidEmeraldContainer,
                trackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.25f)
              )
            }

            // Saved Phone Number Row (tap to add/edit for 1-tap SMS)
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .clickable { showEditPhoneDialog = true },
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Phone,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(18.dp)
                  )
                  Text(
                    text = ledger.customer.phoneNumber.ifBlank { "Add mobile number for 1-tap SMS" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimary
                  )
                }
                Icon(
                  imageVector = Icons.Rounded.Edit,
                  contentDescription = "Edit mobile number",
                  tint = MaterialTheme.colorScheme.onPrimary,
                  modifier = Modifier.size(18.dp)
                )
              }
            }
          }
        }
      }

      // Action Buttons Row (Record Bayad + Add Utang)
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Button(
            onClick = { showBayadSheet = true },
            enabled = !ledger.isSettled,
            modifier = Modifier.weight(1f).height(52.dp),
            shape = RoundedCornerShape(14.dp)
          ) {
            Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Record Bayad")
          }
          FilledTonalButton(
            onClick = { onAddUtangForSuki(ledger.customer.name, ledger.customer.phoneNumber) },
            modifier = Modifier.weight(1f).height(52.dp),
            shape = RoundedCornerShape(14.dp)
          ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Add Utang")
          }
        }
      }

      // 1-Tap AI Polite Payment Reminder Card (Only when balance > 0)
      if (!ledger.isSettled) {
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text("AI Polite Payment Reminder", style = MaterialTheme.typography.titleMedium)
                ModeStatusBadge(
                  mode = if (settings.demoModeEnabled) AdvisorSourceMode.OFFLINE_DEMO
                  else AdvisorSourceMode.LIVE_GEMINI
                )
              }

              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                ReminderLanguage.entries.forEach { lang ->
                  FilterChip(
                    selected = selectedLang == lang,
                    onClick = { selectedLang = lang },
                    label = { Text(lang.label) },
                    modifier = Modifier.height(48.dp)
                  )
                }
              }

              FilledTonalButton(
                onClick = { onGenerateReminder(ledger, selectedLang) },
                enabled = reminderState !is ReminderUiState.Loading,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp)
              ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Draft ${selectedLang.label} Reminder")
              }

              when (reminderState) {
                is ReminderUiState.Idle -> Unit
                is ReminderUiState.Loading -> {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("Drafting polite reminder...", style = MaterialTheme.typography.bodySmall)
                  }
                }
                is ReminderUiState.Error -> {
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AlertCrimsonContainer
                  ) {
                    Column(
                      modifier = Modifier.fillMaxWidth().padding(12.dp),
                      verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                      Text(
                        text = reminderState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = AlertCrimsonOnContainer
                      )
                      OutlinedButton(
                        onClick = { onEnableDemoAndRemind(ledger, selectedLang) },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                      ) {
                        Text("Use Offline Demo Reminder")
                      }
                    }
                  }
                }
                is ReminderUiState.Success -> {
                  val rem = reminderState.result.reminder
                  val savedPhone = ledger.customer.phoneNumber.trim()
                  Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                  ) {
                    Column(
                      modifier = Modifier.fillMaxWidth().padding(14.dp),
                      verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                      Text(text = rem.subject, style = MaterialTheme.typography.labelLarge)
                      Text(text = rem.message, style = MaterialTheme.typography.bodyMedium)

                      // Primary 1-Tap Direct SMS Button
                      Button(
                        onClick = {
                          val smsUri = Uri.parse("smsto:${Uri.encode(savedPhone)}")
                          val smsIntent = Intent(Intent.ACTION_SENDTO, smsUri).apply {
                            putExtra("sms_body", rem.message)
                          }
                          context.startActivity(smsIntent)
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(12.dp)
                      ) {
                        Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                          if (savedPhone.isNotBlank()) "Send SMS to $savedPhone"
                          else "Open in Messages (SMS)"
                        )
                      }

                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                      ) {
                        OutlinedButton(
                          onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("ListaSmart Reminder", rem.message))
                            onNotifyCopied()
                          },
                          modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                          Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                          Spacer(Modifier.width(6.dp))
                          Text("Copy")
                        }
                        FilledTonalButton(
                          onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                              type = "text/plain"
                              putExtra(Intent.EXTRA_SUBJECT, rem.subject)
                              putExtra(Intent.EXTRA_TEXT, rem.message)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Send via Messenger / App"))
                          },
                          modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                          Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                          Spacer(Modifier.width(6.dp))
                          Text("Share")
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      // Itemized Utang Products History
      item {
        Text(
          text = "Itemized Utang Entries (${sortedEntries.size})",
          style = MaterialTheme.typography.titleLarge
        )
      }

      if (sortedEntries.isEmpty()) {
        item {
          Text(
            text = "No utang entries recorded yet.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      } else {
        items(sortedEntries, key = { "entry_${it.entry.id}" }) { entryWithItems ->
          UtangEntryDetailCard(
            entryWithItems = entryWithItems,
            onDelete = { onDeleteEntry(entryWithItems.entry.id) }
          )
        }
      }

      // Payment (Bayad) History
      item {
        Spacer(Modifier.height(4.dp))
        Text(
          text = "Bayad History (${sortedPayments.size})",
          style = MaterialTheme.typography.titleLarge
        )
      }

      if (sortedPayments.isEmpty()) {
        item {
          Text(
            text = "No payments recorded yet.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      } else {
        items(sortedPayments, key = { "payment_${it.id}" }) { payment ->
          PaymentRecordCard(payment = payment, onDelete = { onDeletePayment(payment.id) })
        }
      }
    }

    if (showBayadSheet) {
      val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
      ModalBottomSheet(
        onDismissRequest = { showBayadSheet = false },
        sheetState = sheetState
      ) {
        RecordBayadSheet(
          customerName = ledger.customer.name,
          currentBalancePhp = ledger.balancePhp,
          onConfirm = { amount, note ->
            onRecordPayment(ledger.customer.id, amount, note)
            showBayadSheet = false
          },
          onCancel = { showBayadSheet = false }
        )
      }
    }

    if (showEditPhoneDialog) {
      var phoneInput by remember(ledger.customer.phoneNumber) {
        mutableStateOf(ledger.customer.phoneNumber)
      }
      AlertDialog(
        onDismissRequest = { showEditPhoneDialog = false },
        title = { Text("Suki Mobile Number") },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "Used to pre-address SMS payment reminders directly to ${ledger.customer.name}.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
              value = phoneInput,
              onValueChange = { input ->
                if (input.all { it.isDigit() || it == '+' || it == '-' || it == ' ' }) {
                  phoneInput = input
                }
              },
              label = { Text("Mobile Number") },
              placeholder = { Text("09171234567") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
              singleLine = true,
              modifier = Modifier.fillMaxWidth()
            )
          }
        },
        confirmButton = {
          Button(
            onClick = {
              onUpdatePhone(ledger.customer.id, phoneInput)
              showEditPhoneDialog = false
            },
            modifier = Modifier.height(48.dp)
          ) {
            Text("Save")
          }
        },
        dismissButton = {
          TextButton(onClick = { showEditPhoneDialog = false }, modifier = Modifier.height(48.dp)) {
            Text("Cancel")
          }
        }
      )
    }
  }
}

@Composable
private fun UtangEntryDetailCard(
  entryWithItems: UtangEntryWithItems,
  onDelete: () -> Unit
) {
  val entry = entryWithItems.entry
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = formatDateTime(entry.createdAtMillis),
            style = MaterialTheme.typography.labelLarge
          )
          if (entry.dueNote.isNotBlank()) {
            Text(
              text = entry.dueNote,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary
            )
          }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = formatPhpExact(entry.totalPhp),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
          )
          IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = "Delete entry",
              tint = MaterialTheme.colorScheme.error
            )
          }
        }
      }

      HorizontalDivider()

      entryWithItems.items.forEach { item ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(
            modifier = Modifier.weight(1f).padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Text(
              text = "${item.quantity}× ${item.itemName}",
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.Medium
            )
            if (item.priceEstimated) {
              StatusPill("EST", UtangAmberContainer, UtangAmberOnContainer)
            }
          }
          Text(
            text = formatPhpExact(item.subtotalPhp),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
          )
        }
      }
    }
  }
}

@Composable
private fun PaymentRecordCard(
  payment: PaymentRecordEntity,
  onDelete: () -> Unit
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = PaidEmeraldContainer.copy(alpha = 0.55f))
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "+ ${formatPhpExact(payment.amountPhp)} Bayad",
          style = MaterialTheme.typography.titleSmall,
          color = PaidEmeraldOnContainer
        )
        Text(
          text = "${payment.note} • ${formatDateTime(payment.paidAtMillis)}",
          style = MaterialTheme.typography.bodySmall,
          color = PaidEmeraldOnContainer.copy(alpha = 0.85f)
        )
      }
      IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
        Icon(
          imageVector = Icons.Rounded.DeleteOutline,
          contentDescription = "Delete payment",
          tint = PaidEmerald
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecordBayadSheet(
  customerName: String,
  currentBalancePhp: Double,
  onConfirm: (Double, String) -> Unit,
  onCancel: () -> Unit
) {
  var amountText by remember { mutableStateOf("%.2f".format(currentBalancePhp)) }
  var noteText by remember { mutableStateOf("Cash bayad") }
  var errorText by remember { mutableStateOf<String?>(null) }

  val quickAmounts = listOf(50.0, 100.0, 200.0).filter { it < currentBalancePhp }
  val parsedAmount = amountText.toDoubleOrNull()
  val isOverpayment = parsedAmount != null && parsedAmount > currentBalancePhp + 0.009
  val sukliPhp = if (isOverpayment) (parsedAmount - currentBalancePhp) else 0.0

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 20.dp, vertical = 8.dp)
      .padding(bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    Text(text = "Record Bayad — $customerName", style = MaterialTheme.typography.headlineSmall)
    Text(
      text = "Current unpaid balance: ${formatPhpExact(currentBalancePhp)}",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      FilterChip(
        selected = parsedAmount != null && kotlin.math.abs(parsedAmount - currentBalancePhp) < 0.01,
        onClick = { amountText = "%.2f".format(currentBalancePhp); errorText = null },
        label = { Text("Full (${formatPhp(currentBalancePhp)})", fontWeight = FontWeight.Bold) },
        modifier = Modifier.height(48.dp)
      )
      quickAmounts.forEach { preset ->
        FilterChip(
          selected = parsedAmount != null && kotlin.math.abs(parsedAmount - preset) < 0.01,
          onClick = { amountText = "%.0f".format(preset); errorText = null },
          label = { Text(formatPhp(preset)) },
          modifier = Modifier.height(48.dp)
        )
      }
    }

    OutlinedTextField(
      value = amountText,
      onValueChange = { if (it.all { ch -> ch.isDigit() || ch == '.' }) { amountText = it; errorText = null } },
      label = { Text("Amount Paid (₱)") },
      prefix = { Text("₱ ") },
      isError = isOverpayment || errorText != null,
      supportingText = {
        Text("Maximum allowed: ${formatPhpExact(currentBalancePhp)}")
      },
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
      singleLine = true,
      modifier = Modifier.fillMaxWidth()
    )

    if (isOverpayment && parsedAmount != null) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = AlertCrimsonContainer
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Text(
            text = "Payment exceeds ${formatPhpExact(currentBalancePhp)} balance",
            style = MaterialTheme.typography.titleSmall,
            color = AlertCrimsonOnContainer
          )
          Text(
            text = "You cannot record more than the unpaid debt. If cash given is ${formatPhpExact(parsedAmount)}, sukli (change) is ${formatPhpExact(sukliPhp)}.",
            style = MaterialTheme.typography.bodySmall,
            color = AlertCrimsonOnContainer
          )
          FilledTonalButton(
            onClick = {
              amountText = "%.2f".format(currentBalancePhp)
              errorText = null
            },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(10.dp)
          ) {
            Text("Use Exact ${formatPhpExact(currentBalancePhp)} (Give ${formatPhpExact(sukliPhp)} Sukli)")
          }
        }
      }
    }

    OutlinedTextField(
      value = noteText,
      onValueChange = { noteText = it },
      label = { Text("Payment Note (Optional)") },
      placeholder = { Text("e.g., GCash, Cash, Partial bayad") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth()
    )

    errorText?.let {
      Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      OutlinedButton(
        onClick = onCancel,
        modifier = Modifier.weight(1f).height(52.dp),
        shape = RoundedCornerShape(14.dp)
      ) {
        Text("Cancel")
      }
      Button(
        onClick = {
          val amt = amountText.toDoubleOrNull()
          when {
            amt == null || amt <= 0.0 -> {
              errorText = "Enter a valid payment amount greater than ₱0."
            }
            amt > currentBalancePhp + 0.009 -> {
              errorText = "Payment cannot exceed the ${formatPhpExact(currentBalancePhp)} unpaid debt."
            }
            else -> onConfirm(amt.coerceAtMost(currentBalancePhp), noteText)
          }
        },
        enabled = !isOverpayment && parsedAmount != null && parsedAmount > 0.0,
        modifier = Modifier.weight(1f).height(52.dp),
        shape = RoundedCornerShape(14.dp)
      ) {
        Text("Save Bayad")
      }
    }
  }
}
