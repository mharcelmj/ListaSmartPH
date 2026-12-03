package ph.listasmart.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ph.listasmart.app.data.local.SukiLedger
import ph.listasmart.app.ui.common.StatusPill
import ph.listasmart.app.ui.common.formatDateTime
import ph.listasmart.app.ui.common.formatPhpExact
import ph.listasmart.app.ui.theme.PaidEmerald
import ph.listasmart.app.ui.theme.PaidEmeraldContainer
import ph.listasmart.app.ui.theme.PaidEmeraldOnContainer
import ph.listasmart.app.ui.theme.UtangAmber
import ph.listasmart.app.ui.theme.UtangAmberContainer
import ph.listasmart.app.ui.theme.UtangAmberOnContainer

private enum class ActivityFilter(val label: String) {
  ALL("All"),
  UTANG("Utang Only"),
  BAYAD("Bayad Only")
}

private sealed interface ActivityRow {
  val key: String
  val timestampMillis: Long
  val customerId: Long
  val customerName: String

  data class Utang(
    override val key: String,
    override val timestampMillis: Long,
    override val customerId: Long,
    override val customerName: String,
    val totalPhp: Double,
    val itemsSummary: String,
    val dueNote: String
  ) : ActivityRow

  data class Bayad(
    override val key: String,
    override val timestampMillis: Long,
    override val customerId: Long,
    override val customerName: String,
    val amountPhp: Double,
    val note: String
  ) : ActivityRow
}

@Composable
fun ActivityHistoryScreen(
  ledgers: List<SukiLedger>,
  onOpenSuki: (Long) -> Unit
) {
  var selectedFilter by remember { mutableStateOf(ActivityFilter.ALL) }

  val allRows = remember(ledgers) {
    val rows = mutableListOf<ActivityRow>()
    for (ledger in ledgers) {
      for (entryWithItems in ledger.entries) {
        val summary = entryWithItems.items.joinToString(", ") { "${it.quantity}× ${it.itemName}" }
        rows += ActivityRow.Utang(
          key = "utang_${entryWithItems.entry.id}",
          timestampMillis = entryWithItems.entry.createdAtMillis,
          customerId = ledger.customer.id,
          customerName = ledger.customer.name,
          totalPhp = entryWithItems.entry.totalPhp,
          itemsSummary = summary,
          dueNote = entryWithItems.entry.dueNote
        )
      }
      for (payment in ledger.payments) {
        rows += ActivityRow.Bayad(
          key = "bayad_${payment.id}",
          timestampMillis = payment.paidAtMillis,
          customerId = ledger.customer.id,
          customerName = ledger.customer.name,
          amountPhp = payment.amountPhp,
          note = payment.note
        )
      }
    }
    rows.sortedByDescending { it.timestampMillis }
  }

  val filteredRows = remember(allRows, selectedFilter) {
    when (selectedFilter) {
      ActivityFilter.ALL -> allRows
      ActivityFilter.UTANG -> allRows.filterIsInstance<ActivityRow.Utang>()
      ActivityFilter.BAYAD -> allRows.filterIsInstance<ActivityRow.Bayad>()
    }
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = "Utang & Bayad History", style = MaterialTheme.typography.headlineMedium)
        Text(
          text = "Offline audit log stored in Room SQLite across all suki.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }

    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(ActivityFilter.entries) { filter ->
          FilterChip(
            selected = selectedFilter == filter,
            onClick = { selectedFilter = filter },
            label = { Text(filter.label) },
            modifier = Modifier.height(48.dp)
          )
        }
      }
    }

    if (filteredRows.isEmpty()) {
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Icon(
              imageVector = Icons.Rounded.History,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(44.dp)
            )
            Text("No transactions logged yet", style = MaterialTheme.typography.titleMedium)
          }
        }
      }
    } else {
      items(filteredRows, key = { it.key }) { row ->
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenSuki(row.customerId) },
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                text = row.customerName,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              when (row) {
                is ActivityRow.Utang -> StatusPill("UTANG", UtangAmberContainer, UtangAmberOnContainer)
                is ActivityRow.Bayad -> StatusPill("BAYAD", PaidEmeraldContainer, PaidEmeraldOnContainer)
              }
            }

            when (row) {
              is ActivityRow.Utang -> {
                Text(
                  text = row.itemsSummary,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis
                )
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text(
                    text = formatDateTime(row.timestampMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                  Text(
                    text = "+${formatPhpExact(row.totalPhp)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = UtangAmber
                  )
                }
              }
              is ActivityRow.Bayad -> {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text(
                    text = "${row.note} • ${formatDateTime(row.timestampMillis)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                  Text(
                    text = "-${formatPhpExact(row.amountPhp)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = PaidEmerald
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}
