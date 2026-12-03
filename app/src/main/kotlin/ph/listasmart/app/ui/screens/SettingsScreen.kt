package ph.listasmart.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import ph.listasmart.app.data.model.AdvisorSourceMode
import ph.listasmart.app.data.model.ReminderLanguage
import ph.listasmart.app.data.model.StoreSettings
import ph.listasmart.app.ui.common.ModeStatusBadge

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  settings: StoreSettings,
  hasBuildConfigKey: Boolean,
  onSaveSettings: (String, Double, ReminderLanguage) -> Unit,
  onToggleDemoMode: (Boolean) -> Unit,
  onSaveApiKey: (String) -> Unit,
  onResetSampleData: () -> Unit
) {
  var storeName by remember(settings.storeName) { mutableStateOf(settings.storeName) }
  var creditLimitText by remember(settings.defaultCreditLimitPhp) {
    mutableStateOf(settings.defaultCreditLimitPhp.toInt().toString())
  }
  var selectedLanguage by remember(settings.reminderLanguage) {
    mutableStateOf(settings.reminderLanguage)
  }
  var apiKeyInput by remember(settings.userApiKey) { mutableStateOf(settings.userApiKey) }
  var showApiKey by remember { mutableStateOf(false) }

  val keyStatusText = when {
    settings.userApiKey.isNotBlank() -> "Active: Using your on-device Settings API key"
    hasBuildConfigKey -> "Active: Using key injected via local.properties"
    else -> "Not configured yet — enter your Gemini API key below or use Offline Demo Mode"
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = "Settings & Security", style = MaterialTheme.typography.headlineMedium)
        Text(
          text = "Manage your store details, Gemini API key, and transparent Offline Demo Mode.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }

    // Google AI Key & Demo Mode Card
    item {
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(Icons.Rounded.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Text("Google AI (Gemini)", style = MaterialTheme.typography.titleLarge)
            }
            ModeStatusBadge(
              mode = if (settings.demoModeEnabled) AdvisorSourceMode.OFFLINE_DEMO
              else AdvisorSourceMode.LIVE_GEMINI
            )
          }

          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text("Offline Demo Mode", style = MaterialTheme.typography.titleSmall)
                Text(
                  "Uses an on-device Filipino utang parser for unreliable signal. Always badged OFFLINE DEMO MODE.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              Switch(checked = settings.demoModeEnabled, onCheckedChange = onToggleDemoMode)
            }
          }

          Text(text = keyStatusText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)

          OutlinedTextField(
            value = apiKeyInput,
            onValueChange = { apiKeyInput = it },
            label = { Text("Gemini API Key (On-Device Override)") },
            placeholder = { Text("Paste key from aistudio.google.com") },
            singleLine = true,
            visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
              IconButton(onClick = { showApiKey = !showApiKey }, modifier = Modifier.size(48.dp)) {
                Icon(
                  imageVector = if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                  contentDescription = if (showApiKey) "Hide key" else "Show key"
                )
              }
            },
            modifier = Modifier.fillMaxWidth()
          )

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
              onClick = { onSaveApiKey(apiKeyInput) },
              modifier = Modifier.weight(1f).height(48.dp),
              shape = RoundedCornerShape(12.dp)
            ) {
              Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Save Key")
            }
            OutlinedButton(
              onClick = { apiKeyInput = ""; onSaveApiKey("") },
              modifier = Modifier.height(48.dp),
              shape = RoundedCornerShape(12.dp)
            ) {
              Text("Clear")
            }
          }

          Text(
            text = "Security Note: Zero API keys are committed in source code. Keys stay inside local.properties (gitignored) or local DataStore.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
    }

    // Store Settings Card
    item {
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(Icons.Rounded.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("Store & Reminder Settings", style = MaterialTheme.typography.titleLarge)
          }

          OutlinedTextField(
            value = storeName,
            onValueChange = { storeName = it },
            label = { Text("Store Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )

          OutlinedTextField(
            value = creditLimitText,
            onValueChange = { if (it.all { ch -> ch.isDigit() || ch == '.' }) creditLimitText = it },
            label = { Text("Default Credit Limit per Suki (₱)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )

          Text("Default Polite Reminder Language", style = MaterialTheme.typography.labelLarge)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ReminderLanguage.entries.forEach { lang ->
              FilterChip(
                selected = selectedLanguage == lang,
                onClick = { selectedLanguage = lang },
                label = { Text(lang.label) },
                modifier = Modifier.height(48.dp)
              )
            }
          }

          Button(
            onClick = {
              val limit = creditLimitText.toDoubleOrNull() ?: 500.0
              onSaveSettings(storeName, limit, selectedLanguage)
            },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(14.dp)
          ) {
            Text("Save Store Settings")
          }
        }
      }
    }

    // Sample Data Reset Utility
    item {
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Demo & Testing Utilities", style = MaterialTheme.typography.titleMedium)
          Text(
            text = "Restore sample suki records (Juan, Ate Maria, Kuya Carlo) for quick testing or oral defense.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          FilledTonalButton(
            onClick = onResetSampleData,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(12.dp)
          ) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Reset to Sample Pinoy Suki Lista")
          }
        }
      }
    }
  }
}
