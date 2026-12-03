package ph.listasmart.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ph.listasmart.app.data.local.SukiLedger
import ph.listasmart.app.data.model.StoreSettings
import ph.listasmart.app.ui.common.LedgerStatusBadge
import ph.listasmart.app.ui.common.formatDateTime
import ph.listasmart.app.ui.common.formatPhp
import ph.listasmart.app.ui.common.formatPhpExact
import ph.listasmart.app.ui.theme.AlertCrimson
import ph.listasmart.app.ui.theme.PaidEmerald
import ph.listasmart.app.ui.theme.PaidEmeraldContainer
import ph.listasmart.app.ui.theme.UtangAmber
import ph.listasmart.app.ui.theme.UtangAmberContainer

private enum class LedgerFilter(val label: String) {
  ALL("All"),
  UNPAID("Unpaid"),
  OVER_LIMIT("Over Limit"),
  PAID("Paid")
}

@Composable
fun DashboardScreen(
  settings: StoreSettings,
  ledgers: List<SukiLedger>,
  onOpenSuki: (Long) -> Unit,
  onOpenQuickUtang: () -> Unit,
  onLoadSampleData: () -> Unit
) {
  var searchQuery by remember { mutableStateOf("") }
  var selectedFilter by remember { mutableStateOf(LedgerFilter.ALL) }

  val totalUnpaid = remember(ledgers) { ledgers.sumOf { it.balancePhp } }
  val totalCollected = remember(ledgers) { ledgers.sumOf { it.totalPaidPhp } }
  val activeUnpaidCount = remember(ledgers) { ledgers.count { !it.isSettled } }

  val filteredLedgers = remember(ledgers, searchQuery, selectedFilter) {
    ledgers
      .filter { ledger ->
        val matchesQuery = searchQuery.isBlank() ||
          ledger.customer.name.contains(searchQuery, ignoreCase = true) ||
          ledger.entries.any { entry ->
            entry.items.any { it.itemName.contains(searchQuery, ignoreCase = true) }
          }
        val matchesFilter = when (selectedFilter) {
          LedgerFilter.ALL -> true
          LedgerFilter.UNPAID -> !ledger.isSettled
          LedgerFilter.OVER_LIMIT -> ledger.isOverLimit
          LedgerFilter.PAID -> ledger.isSettled
        }
        matchesQuery && matchesFilter
      }
      .sortedWith(compareByDescending<SukiLedger> { it.balancePhp }.thenByDescending { it.latestActivityMillis })
  }

  Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // Header
      item {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = settings.storeName,
            style = MaterialTheme.typography.headlineMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = "Lista ng Utang • Digital Suki Ledger",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      // KPI Strip
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          DashboardStatCard(
            title = "Total Unpaid",
            value = formatPhp(totalUnpaid),
            subtitle = "$activeUnpaidCount active suki",
            containerColor = if (totalUnpaid > 0.0) UtangAmberContainer else MaterialTheme.colorScheme.surface,
            accentColor = if (totalUnpaid > 0.0) UtangAmber else MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1.25f)
          )
          DashboardStatCard(
            title = "Collected",
            value = formatPhp(totalCollected),
            subtitle = "bayad logged",
            containerColor = if (totalCollected > 0.0) PaidEmeraldContainer else MaterialTheme.colorScheme.surface,
            accentColor = PaidEmerald,
            modifier = Modifier.weight(1f)
          )
        }
      }

      // Quick AI Utang Banner
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.primaryContainer
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
              Text(
                text = "Scan Handwritten Lista or Speak",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer
              )
              Text(
                text = "Snap a photo of paper utang notes or tap Mic — Gemini Vision digitizes & totals it automatically.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
              )
            }
            Button(
              onClick = onOpenQuickUtang,
              modifier = Modifier.height(48.dp),
              shape = RoundedCornerShape(12.dp),
              contentPadding = PaddingValues(horizontal = 14.dp)
            ) {
              Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Scan AI")
            }
          }
        }
      }

      // Search Bar
      item {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = { Text("Search suki name or utang item (e.g., sardines)...") },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth()
        )
      }

      // Filter Chips
      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(LedgerFilter.entries) { filter ->
            val count = when (filter) {
              LedgerFilter.ALL -> ledgers.size
              LedgerFilter.UNPAID -> ledgers.count { !it.isSettled }
              LedgerFilter.OVER_LIMIT -> ledgers.count { it.isOverLimit }
              LedgerFilter.PAID -> ledgers.count { it.isSettled }
            }
            FilterChip(
              selected = selectedFilter == filter,
              onClick = { selectedFilter = filter },
              label = { Text("${filter.label} ($count)") },
              modifier = Modifier.height(48.dp)
            )
          }
        }
      }

      // Suki Ledger List or Empty State
      if (filteredLedgers.isEmpty()) {
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp)
              )
              Text(
                text = if (ledgers.isEmpty()) "No utang records yet" else "No matching suki found",
                style = MaterialTheme.typography.titleMedium
              )
              Text(
                text = if (ledgers.isEmpty()) {
                  "Tap '+ Log Utang' below to analyze your first entry with Gemini AI, or load sample Pinoy suki records."
                } else {
                  "Try clearing your search or switching back to All."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              if (ledgers.isEmpty()) {
                FilledTonalButton(onClick = onLoadSampleData, modifier = Modifier.height(48.dp)) {
                  Text("Load Sample Suki Lista")
                }
              }
            }
          }
        }
      } else {
        items(filteredLedgers, key = { it.customer.id }) { ledger ->
          SukiSummaryCard(ledger = ledger, onClick = { onOpenSuki(ledger.customer.id) })
        }
      }
    }

    // Thumb-zone Log Utang FAB
    ExtendedFloatingActionButton(
      onClick = onOpenQuickUtang,
      icon = { Icon(Icons.Rounded.Add, contentDescription = "Log Utang") },
      text = { Text("Log Utang") },
      containerColor = MaterialTheme.colorScheme.primary,
      contentColor = MaterialTheme.colorScheme.onPrimary,
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(16.dp)
    )
  }
}

@Composable
private fun DashboardStatCard(
  title: String,
  value: String,
  subtitle: String,
  containerColor: Color,
  accentColor: Color,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = containerColor),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      Text(
        text = value,
        style = MaterialTheme.typography.headlineSmall,
        color = accentColor,
        maxLines = 1
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}

@Composable
private fun SukiSummaryCard(
  ledger: SukiLedger,
  onClick: () -> Unit
) {
  val recentItemNames = remember(ledger.entries) {
    ledger.entries
      .sortedByDescending { it.entry.createdAtMillis }
      .flatMap { it.items }
      .map { it.itemName }
      .distinct()
      .take(4)
      .joinToString(", ")
  }

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
          Text(
            text = ledger.customer.name,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = "${ledger.totalProductCount} items logged • ${formatDateTime(ledger.latestActivityMillis)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        LedgerStatusBadge(isSettled = ledger.isSettled, isOverLimit = ledger.isOverLimit)
      }

      if (recentItemNames.isNotBlank()) {
        Text(
          text = "Items: $recentItemNames",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column {
          Text(
            text = if (ledger.isSettled) "Settled Balance" else "Unpaid Utang",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Text(
            text = formatPhpExact(ledger.balancePhp),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = when {
              ledger.isSettled -> PaidEmerald
              ledger.isOverLimit -> AlertCrimson
              else -> UtangAmber
            }
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          if (ledger.latestDueNote.isNotBlank() && !ledger.isSettled) {
            Text(
              text = ledger.latestDueNote,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(end = 4.dp)
            )
          }
          Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = "Open ledger",
            tint = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
    }
  }
}
