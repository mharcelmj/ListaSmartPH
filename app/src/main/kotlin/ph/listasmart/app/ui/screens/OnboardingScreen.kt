package ph.listasmart.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ph.listasmart.app.data.model.ReminderLanguage
import ph.listasmart.app.ui.common.formatPhp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
  onComplete: (
    storeName: String,
    defaultCreditLimitPhp: Double,
    reminderLanguage: ReminderLanguage,
    preloadSampleData: Boolean
  ) -> Unit
) {
  var storeName by remember { mutableStateOf("Tindahan ni Nena") }
  var selectedLimit by remember { mutableDoubleStateOf(500.0) }
  var selectedLanguage by remember { mutableStateOf(ReminderLanguage.TAGLISH) }
  var preloadSample by remember { mutableStateOf(true) }

  val limitPresets = listOf(300.0, 500.0, 1000.0, 2000.0)

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .statusBarsPadding()
      .navigationBarsPadding()
      .imePadding()
  ) {
    Column(
      modifier = Modifier
        .weight(1f)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
      // Hero Branding Banner
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.primary
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Box(
              modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f)),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                contentDescription = "ListaSmart PH Logo",
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(30.dp)
              )
            }
            Column {
              Text(
                text = "ListaSmart PH",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onPrimary
              )
              Text(
                text = "AI Utang & Suki Debt Tracker",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f)
              )
            }
          }
          Text(
            text = "Just type \"Juan utang sardines, kopiko, mantika 5 pesos\" — Gemini automatically lists every product, totals the utang, and tracks partial or full bayad offline.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.94f)
          )
        }
      }

      // Setup Card
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
          Text(text = "Set Up Your Lista Notebook", style = MaterialTheme.typography.titleLarge)

          OutlinedTextField(
            value = storeName,
            onValueChange = { storeName = it },
            label = { Text("Store / Owner Name") },
            placeholder = { Text("e.g., Tindahan ni Nena") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )

          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = "Default Suki Credit Limit (PHP)", style = MaterialTheme.typography.titleSmall)
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              limitPresets.forEach { limit ->
                FilterChip(
                  selected = selectedLimit == limit,
                  onClick = { selectedLimit = limit },
                  label = { Text(formatPhp(limit), fontWeight = FontWeight.SemiBold) },
                  modifier = Modifier.height(48.dp)
                )
              }
            }
          }

          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = "Polite Reminder Language", style = MaterialTheme.typography.titleSmall)
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              ReminderLanguage.entries.forEach { lang ->
                FilterChip(
                  selected = selectedLanguage == lang,
                  onClick = { selectedLanguage = lang },
                  label = { Text(lang.label) },
                  leadingIcon = if (selectedLanguage == lang) {
                    {
                      Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                      )
                    }
                  } else null,
                  modifier = Modifier.height(48.dp)
                )
              }
            }
            Text(
              text = selectedLanguage.hint,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }

          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(text = "Preload Sample Suki Lista", style = MaterialTheme.typography.titleSmall)
                Text(
                  text = "Includes Juan (sardines, kopiko, mantika), Ate Maria (partial bayad), and Kuya Carlo (paid) so you can explore right away.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              Switch(checked = preloadSample, onCheckedChange = { preloadSample = it })
            }
          }
        }
      }
    }

    // Thumb-zone CTA
    Surface(shadowElevation = 6.dp, color = MaterialTheme.colorScheme.surface) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 14.dp)
      ) {
        Button(
          onClick = {
            onComplete(
              storeName.trim().ifBlank { "Tindahan ni Nena" },
              selectedLimit,
              selectedLanguage,
              preloadSample
            )
          },
          modifier = Modifier.fillMaxWidth().height(56.dp),
          shape = RoundedCornerShape(16.dp)
        ) {
          Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
          Spacer(Modifier.size(8.dp))
          Text("Open My Lista Notebook", style = MaterialTheme.typography.titleMedium)
        }
      }
    }
  }
}
