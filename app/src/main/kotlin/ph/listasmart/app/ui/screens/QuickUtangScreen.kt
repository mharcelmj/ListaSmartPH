package ph.listasmart.app.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ph.listasmart.app.data.model.AdvisorSourceMode
import ph.listasmart.app.data.model.ParsedUtangItem
import ph.listasmart.app.data.model.StoreSettings
import ph.listasmart.app.ui.UtangDraftState
import ph.listasmart.app.ui.UtangParseStatus
import ph.listasmart.app.ui.common.ModeStatusBadge
import ph.listasmart.app.ui.common.StatusPill
import ph.listasmart.app.ui.common.formatPhp
import ph.listasmart.app.ui.common.formatPhpExact
import ph.listasmart.app.ui.theme.AlertCrimsonContainer
import ph.listasmart.app.ui.theme.AlertCrimsonOnContainer
import ph.listasmart.app.ui.theme.UtangAmberContainer
import ph.listasmart.app.ui.theme.UtangAmberOnContainer
import ph.listasmart.app.util.ImagePayloadOptimizer
import ph.listasmart.app.util.OptimizedImagePayload

private enum class EntryMode(val label: String) {
  SCAN_LISTA("Scan Lista"),
  VOICE_NOTE("Voice / Note"),
  ITEMIZED("Manual Form")
}

private data class QuickPinoyProduct(val name: String, val pricePhp: Double)

private val QuickStapleProducts = listOf(
  QuickPinoyProduct("Sardines", 27.0),
  QuickPinoyProduct("Kopiko", 14.0),
  QuickPinoyProduct("Mantika", 5.0),
  QuickPinoyProduct("Lucky Me Canton", 15.0),
  QuickPinoyProduct("Itlog", 9.0),
  QuickPinoyProduct("Royal 1.5L", 70.0),
  QuickPinoyProduct("Bigas 1kg", 56.0),
  QuickPinoyProduct("Surf Sachet", 8.0)
)

private val SampleUtangPrompts = listOf(
  "Juan utang a sardines, kopiko, mantika 5 pesos, bayad sa Friday",
  "Ate Maria kuha 2 lucky me 15 each, 1 royal 1.5L 70, 3 itlog 9 each",
  "Pedro palista 1kg bigas 56, surf sachet 8, toyo 14, bayad katapusan"
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun QuickUtangScreen(
  settings: StoreSettings,
  hasApiKey: Boolean,
  knownCustomers: List<String>,
  draft: UtangDraftState,
  noteInput: String,
  scannedImage: OptimizedImagePayload?,
  parseStatus: UtangParseStatus,
  onNoteChange: (String) -> Unit,
  onAnalyze: (String) -> Unit,
  onEnableDemoAndAnalyze: (String) -> Unit,
  onImageOptimized: (OptimizedImagePayload?) -> Unit,
  onScanImage: (OptimizedImagePayload?) -> Unit,
  onEnableDemoAndScanImage: () -> Unit,
  onUpdateCustomer: (String) -> Unit,
  onUpdatePhone: (String) -> Unit,
  onUpdateDueNote: (String) -> Unit,
  onAddProduct: (String, Int, Double) -> Unit,
  onAdjustQty: (Int, Int) -> Unit,
  onEditItem: (Int, String, Int, Double) -> Unit,
  onRemoveItem: (Int) -> Unit,
  onClearDraft: () -> Unit,
  onSaveUtang: () -> Unit,
  onOpenSettings: () -> Unit,
  onShowMessage: (String) -> Unit
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var entryMode by remember { mutableStateOf(EntryMode.SCAN_LISTA) }
  var productNameInput by remember { mutableStateOf("") }
  var qtyInput by remember { mutableStateOf("1") }
  var priceInput by remember { mutableStateOf("") }
  var itemFormError by remember { mutableStateOf<String?>(null) }
  var editingItemIndex by remember { mutableStateOf<Int?>(null) }
  var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
  var isCompressingPhoto by remember { mutableStateOf(false) }

  fun processSelectedImage(uri: Uri) {
    scope.launch {
      isCompressingPhoto = true
      try {
        val optimized = ImagePayloadOptimizer.optimizeFromUri(context, uri)
        onImageOptimized(optimized)
        onScanImage(optimized)
      } catch (e: Exception) {
        onShowMessage("Could not load photo: ${e.message ?: "invalid image"}")
      } finally {
        isCompressingPhoto = false
      }
    }
  }

  // Native Camera capture (FileProvider -> full-res JPEG -> EXIF-fixed <=1280px)
  val cameraLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.TakePicture()
  ) { success ->
    val uri = pendingCameraUri
    if (success && uri != null) {
      processSelectedImage(uri)
    }
  }

  // Android Photo Picker (zero storage permission required!)
  val galleryLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) {
      processSelectedImage(uri)
    }
  }

  // Hands-free Android Speech Recognition -> Gemini Parser
  val voiceLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult()
  ) { activityResult ->
    if (activityResult.resultCode == Activity.RESULT_OK) {
      val spoken = activityResult.data
        ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        ?.firstOrNull()
        ?.trim()
        .orEmpty()
      if (spoken.isNotBlank()) {
        onNoteChange(spoken)
        onAnalyze(spoken)
      }
    }
  }

  val activeMode = if (settings.demoModeEnabled) {
    AdvisorSourceMode.OFFLINE_DEMO
  } else {
    AdvisorSourceMode.LIVE_GEMINI
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // Header & 3-Mode Segmented Switcher
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(text = "Add Utang", style = MaterialTheme.typography.headlineMedium)
          ModeStatusBadge(mode = activeMode)
        }

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          EntryMode.entries.forEachIndexed { idx, mode ->
            SegmentedButton(
              selected = entryMode == mode,
              onClick = { entryMode = mode },
              shape = SegmentedButtonDefaults.itemShape(index = idx, count = EntryMode.entries.size),
              modifier = Modifier.height(48.dp)
            ) {
              Text(
                text = mode.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
              )
            }
          }
        }
      }
    }

    // ==================== MODE 1: SCAN HANDWRITTEN LISTA (GEMINI VISION) ====================
    if (entryMode == EntryMode.SCAN_LISTA) {
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(
                imageVector = Icons.Rounded.DocumentScanner,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
              )
              Text("Scan Handwritten Lista or Receipt", style = MaterialTheme.typography.titleMedium)
            }

            Text(
              text = "Snap a photo of a handwritten paper utang notebook or scratch receipt. Gemini Vision reads the handwriting, lists every product & price, and totals it automatically.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Camera + Gallery Action Buttons
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Button(
                onClick = {
                  try {
                    val uri = ImagePayloadOptimizer.createTempCameraUri(context)
                    pendingCameraUri = uri
                    cameraLauncher.launch(uri)
                  } catch (_: ActivityNotFoundException) {
                    onShowMessage("No camera app available on this device. Try Pick Photo.")
                  } catch (e: Exception) {
                    onShowMessage("Camera launch failed: ${e.message ?: "check camera permission"}")
                  }
                },
                enabled = !isCompressingPhoto && parseStatus !is UtangParseStatus.Loading,
                modifier = Modifier.weight(1f).height(54.dp),
                shape = RoundedCornerShape(14.dp)
              ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text("Take Photo")
              }
              FilledTonalButton(
                onClick = {
                  galleryLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                  )
                },
                enabled = !isCompressingPhoto && parseStatus !is UtangParseStatus.Loading,
                modifier = Modifier.weight(1f).height(54.dp),
                shape = RoundedCornerShape(14.dp)
              ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text("Gallery")
              }
            }

            // Compressed Preview Card (shows EXIF-fixed <=1280px JPEG thumbnail!)
            if (isCompressingPhoto) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
              ) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                Spacer(Modifier.width(10.dp))
                Text("Optimizing photo (EXIF fix & <=1280px JPEG)...", style = MaterialTheme.typography.bodySmall)
              }
            } else if (scannedImage != null) {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(190.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .background(MaterialTheme.colorScheme.surfaceVariant)
              ) {
                Image(
                  bitmap = scannedImage.previewBitmap.asImageBitmap(),
                  contentDescription = "Scanned handwritten lista preview",
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize()
                )
                Surface(
                  modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp),
                  shape = RoundedCornerShape(8.dp),
                  color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                ) {
                  Text(
                    text = "${scannedImage.width}×${scannedImage.height} • ${scannedImage.sizeKb} KB JPEG",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                  )
                }
              }

              OutlinedButton(
                onClick = { onScanImage(scannedImage) },
                enabled = parseStatus !is UtangParseStatus.Loading,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp)
              ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Re-Scan Photo with Gemini Vision")
              }
            }

            if (!settings.demoModeEnabled && !hasApiKey) {
              MissingApiKeyBanner(onOpenSettings = onOpenSettings)
            }
          }
        }
      }
    }

    // ==================== MODE 2: VOICE MIC & QUICK NOTE ====================
    if (entryMode == EntryMode.VOICE_NOTE) {
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            // Big Hands-Free Voice Mic CTA
            Button(
              onClick = {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                  putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                  )
                  putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-PH")
                  putExtra(
                    RecognizerIntent.EXTRA_PROMPT,
                    "Say e.g. \"Juan utang 2 sardines 28, kopiko 14, mantika 5 pesos\""
                  )
                }
                try {
                  voiceLauncher.launch(intent)
                } catch (_: ActivityNotFoundException) {
                  onShowMessage("Voice input unavailable on this device. Type your note below instead.")
                }
              },
              enabled = parseStatus !is UtangParseStatus.Loading,
              modifier = Modifier.fillMaxWidth().height(56.dp),
              shape = RoundedCornerShape(16.dp)
            ) {
              Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(22.dp))
              Spacer(Modifier.width(8.dp))
              Text("Tap & Speak Utang (Hands-Free)", style = MaterialTheme.typography.titleMedium)
            }

            Text(
              text = "Or type / edit natural Filipino, Taglish, or Bisaya shorthand below:",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
              value = noteInput,
              onValueChange = onNoteChange,
              label = { Text("Quick Utang Note") },
              placeholder = {
                Text("e.g., Juan utang a sardines, kopiko, mantika 5 pesos, bayad sa Friday")
              },
              minLines = 3,
              maxLines = 5,
              modifier = Modifier.fillMaxWidth()
            )

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              SampleUtangPrompts.forEachIndexed { idx, sample ->
                val shortLabel = when (idx) {
                  0 -> "Juan: sardines, kopiko, mantika ₱5"
                  1 -> "Ate Maria: 2 lucky me, royal 1.5L, itlog"
                  else -> "Pedro: bigas, surf, toyo"
                }
                AssistChip(
                  onClick = { onNoteChange(sample) },
                  label = { Text(shortLabel) },
                  modifier = Modifier.height(48.dp)
                )
              }
            }

            if (!settings.demoModeEnabled && !hasApiKey) {
              MissingApiKeyBanner(onOpenSettings = onOpenSettings)
            }

            FilledTonalButton(
              onClick = { onAnalyze(noteInput) },
              enabled = noteInput.isNotBlank() && parseStatus !is UtangParseStatus.Loading,
              modifier = Modifier.fillMaxWidth().height(52.dp),
              shape = RoundedCornerShape(14.dp)
            ) {
              Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
              Spacer(Modifier.width(8.dp))
              Text(
                text = if (settings.demoModeEnabled) "Analyze Note (Offline Demo)" else "Analyze Note with Gemini AI",
                style = MaterialTheme.typography.titleSmall
              )
            }
          }
        }
      }
    }

    // ==================== MODE 3: MANUAL ITEMIZED FORM ====================
    if (entryMode == EntryMode.ITEMIZED) {
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Text(text = "1. Who Is Taking Utang?", style = MaterialTheme.typography.titleMedium)

            OutlinedTextField(
              value = draft.customerName,
              onValueChange = onUpdateCustomer,
              label = { Text("Suki / Customer Name") },
              placeholder = { Text("e.g., Juan Dela Cruz") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth()
            )

            if (knownCustomers.isNotEmpty()) {
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(knownCustomers) { sukiName ->
                  FilterChip(
                    selected = draft.customerName.equals(sukiName, ignoreCase = true),
                    onClick = { onUpdateCustomer(sukiName) },
                    label = { Text(sukiName) },
                    modifier = Modifier.height(48.dp)
                  )
                }
              }
            }

            OutlinedTextField(
              value = draft.phoneNumber,
              onValueChange = { input ->
                if (input.all { it.isDigit() || it == '+' || it == '-' || it == ' ' }) {
                  onUpdatePhone(input)
                }
              },
              label = { Text("Mobile Number (Optional, for 1-Tap SMS)") },
              placeholder = { Text("e.g., 09171234567") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
              singleLine = true,
              modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
              value = draft.dueNote,
              onValueChange = onUpdateDueNote,
              label = { Text("Promised Payment / Due Note (Optional)") },
              placeholder = { Text("e.g., Bayad sa Friday") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth()
            )
          }
        }
      }

      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Text(text = "2. Add Utang Product", style = MaterialTheme.typography.titleMedium)

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(QuickStapleProducts) { staple ->
                AssistChip(
                  onClick = {
                    productNameInput = staple.name
                    priceInput = if (staple.pricePhp % 1.0 == 0.0) {
                      staple.pricePhp.toInt().toString()
                    } else {
                      staple.pricePhp.toString()
                    }
                    if (qtyInput.isBlank()) qtyInput = "1"
                    itemFormError = null
                  },
                  label = { Text("${staple.name} ${formatPhp(staple.pricePhp)}") },
                  modifier = Modifier.height(48.dp)
                )
              }
            }

            OutlinedTextField(
              value = productNameInput,
              onValueChange = { productNameInput = it; itemFormError = null },
              label = { Text("Product Name") },
              placeholder = { Text("e.g., Sardines, Kopiko, Mantika") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth()
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              OutlinedTextField(
                value = qtyInput,
                onValueChange = { if (it.all(Char::isDigit)) { qtyInput = it; itemFormError = null } },
                label = { Text("Qty") },
                placeholder = { Text("1") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(0.85f)
              )
              OutlinedTextField(
                value = priceInput,
                onValueChange = {
                  if (it.all { ch -> ch.isDigit() || ch == '.' }) {
                    priceInput = it
                    itemFormError = null
                  }
                },
                label = { Text("Price (₱)") },
                placeholder = { Text("0.00") },
                prefix = { Text("₱ ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1.35f)
              )
            }

            val previewQty = qtyInput.toIntOrNull()?.coerceAtLeast(1) ?: 1
            val previewPrice = priceInput.toDoubleOrNull()
            if (productNameInput.isNotBlank() && previewPrice != null && previewPrice > 0.0) {
              Text(
                text = "Subtotal: $previewQty × ${formatPhpExact(previewPrice)} = ${formatPhpExact(previewQty * previewPrice)}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
              )
            }

            itemFormError?.let { err ->
              Text(text = err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            FilledTonalButton(
              onClick = {
                val qty = qtyInput.toIntOrNull() ?: 1
                val price = priceInput.toDoubleOrNull()
                when {
                  productNameInput.isBlank() -> itemFormError = "Enter a product name (e.g., Sardines)."
                  qty <= 0 -> itemFormError = "Quantity must be at least 1."
                  price == null || price <= 0.0 -> itemFormError = "Enter the price in PHP (e.g., 27 or 5)."
                  else -> {
                    onAddProduct(productNameInput, qty, price)
                    productNameInput = ""
                    qtyInput = "1"
                    priceInput = ""
                    itemFormError = null
                  }
                }
              },
              modifier = Modifier.fillMaxWidth().height(52.dp),
              shape = RoundedCornerShape(14.dp)
            ) {
              Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(20.dp))
              Spacer(Modifier.width(8.dp))
              Text("Add Product to Utang List", style = MaterialTheme.typography.titleSmall)
            }
          }
        }
      }
    }

    // ==================== SHARED AI LOADING / ERROR STATUS ====================
    when (parseStatus) {
      is UtangParseStatus.Idle -> Unit
      is UtangParseStatus.Loading -> {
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
              CircularProgressIndicator(modifier = Modifier.size(40.dp))
              Text(
                text = when {
                  settings.demoModeEnabled -> "Running Offline Demo parser..."
                  entryMode == EntryMode.SCAN_LISTA -> "Gemini Vision is reading the handwritten lista..."
                  else -> "Gemini AI is analyzing your utang note..."
                },
                style = MaterialTheme.typography.titleMedium
              )
              Text(
                text = "Extracting customer, itemized products, and PHP totals into structured cards.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      }

      is UtangParseStatus.Error -> {
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = AlertCrimsonContainer)
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = AlertCrimsonOnContainer)
                Text(
                  text = "Could Not Complete AI Scan",
                  style = MaterialTheme.typography.titleMedium,
                  color = AlertCrimsonOnContainer
                )
              }
              Text(parseStatus.message, style = MaterialTheme.typography.bodySmall, color = AlertCrimsonOnContainer)
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                  onClick = {
                    if (entryMode == EntryMode.SCAN_LISTA) onScanImage(scannedImage)
                    else onAnalyze(noteInput)
                  },
                  modifier = Modifier.weight(1f).height(48.dp)
                ) {
                  Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Retry")
                }
                OutlinedButton(onClick = onOpenSettings, modifier = Modifier.weight(1f).height(48.dp)) {
                  Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Settings")
                }
              }
              FilledTonalButton(
                onClick = {
                  if (entryMode == EntryMode.SCAN_LISTA) onEnableDemoAndScanImage()
                  else onEnableDemoAndAnalyze(noteInput)
                },
                modifier = Modifier.fillMaxWidth().height(48.dp)
              ) {
                Text("Switch to Offline Demo Mode & Preview")
              }
            }
          }
        }
      }
    }

    // ==================== UNIFIED LIVE UTANG CART & AUTO-TOTAL ====================
    if (draft.items.isNotEmpty()) {
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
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
              Column {
                Text(
                  text = if (draft.customerName.isNotBlank()) {
                    "Total Utang for ${draft.customerName}"
                  } else {
                    "Auto-Calculated Utang Total"
                  },
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.84f)
                )
                Text(
                  text = formatPhpExact(draft.computedTotalPhp),
                  style = MaterialTheme.typography.headlineMedium,
                  color = MaterialTheme.colorScheme.onPrimary
                )
              }
              draft.sourceMode?.let { ModeStatusBadge(mode = it) }
            }
            if (draft.assistantNote.isNotBlank()) {
              Text(
                text = draft.assistantNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f)
              )
            }
          }
        }
      }

      if (entryMode != EntryMode.ITEMIZED) {
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedTextField(
                value = draft.customerName,
                onValueChange = onUpdateCustomer,
                label = { Text("Suki / Customer Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
              )
              OutlinedTextField(
                value = draft.dueNote,
                onValueChange = onUpdateDueNote,
                label = { Text("Due Note (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
              )
            }
          }
        }
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(
            text = "Utang Products (${draft.items.size})",
            style = MaterialTheme.typography.titleLarge
          )
          TextButton(onClick = onClearDraft, modifier = Modifier.height(48.dp)) {
            Icon(Icons.Rounded.ClearAll, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Clear")
          }
        }
      }

      itemsIndexed(draft.items) { index, item ->
        DraftUtangItemCard(
          item = item,
          onDecrement = { onAdjustQty(index, -1) },
          onIncrement = { onAdjustQty(index, 1) },
          onEdit = { editingItemIndex = index },
          onDelete = { onRemoveItem(index) }
        )
      }

      item {
        Button(
          onClick = onSaveUtang,
          enabled = draft.items.isNotEmpty() && draft.customerName.isNotBlank(),
          modifier = Modifier.fillMaxWidth().height(56.dp),
          shape = RoundedCornerShape(16.dp)
        ) {
          Icon(Icons.Rounded.BookmarkAdded, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text(
            text = if (draft.customerName.isNotBlank()) {
              "Save ${formatPhpExact(draft.computedTotalPhp)} to ${draft.customerName}'s Lista"
            } else {
              "Enter Customer Name Above to Save"
            },
            style = MaterialTheme.typography.titleMedium
          )
        }
      }
    }
  }

  val editIdx = editingItemIndex
  if (editIdx != null && editIdx in draft.items.indices) {
    val target = draft.items[editIdx]
    UtangItemEditDialog(
      title = "Edit Utang Product",
      initialName = target.itemName,
      initialQty = target.quantity,
      initialPrice = target.unitPricePhp,
      onConfirm = { n, q, p ->
        onEditItem(editIdx, n, q, p)
        editingItemIndex = null
      },
      onDismiss = { editingItemIndex = null }
    )
  }
}

@Composable
private fun MissingApiKeyBanner(onOpenSettings: () -> Unit) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.secondaryContainer
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Text(
        text = "Add a Gemini API key in Settings or toggle Offline Demo Mode.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.weight(1f).padding(end = 8.dp)
      )
      TextButton(onClick = onOpenSettings, modifier = Modifier.height(48.dp)) {
        Text("Settings")
      }
    }
  }
}

@Composable
private fun DraftUtangItemCard(
  item: ParsedUtangItem,
  onDecrement: () -> Unit,
  onIncrement: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onEdit),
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
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
          Text(text = item.itemName, style = MaterialTheme.typography.titleMedium)
          Text(
            text = "${item.quantity} × ${formatPhpExact(item.unitPricePhp)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = formatPhpExact(item.quantity * item.unitPricePhp),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
          )
          if (item.priceEstimated) {
            StatusPill("EST. PRICE", UtangAmberContainer, UtangAmberOnContainer)
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          FilledTonalIconButton(
            onClick = onDecrement,
            enabled = item.quantity > 1,
            modifier = Modifier.size(48.dp)
          ) {
            Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity")
          }
          Text(
            text = "${item.quantity}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
          )
          FilledTonalIconButton(onClick = onIncrement, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Rounded.Add, contentDescription = "Increase quantity")
          }
        }

        Row {
          IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Rounded.Edit, contentDescription = "Edit product", tint = MaterialTheme.colorScheme.primary)
          }
          IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove item", tint = MaterialTheme.colorScheme.error)
          }
        }
      }
    }
  }
}

@Composable
private fun UtangItemEditDialog(
  title: String,
  initialName: String,
  initialQty: Int,
  initialPrice: Double,
  onConfirm: (String, Int, Double) -> Unit,
  onDismiss: () -> Unit
) {
  var name by remember { mutableStateOf(initialName) }
  var qtyText by remember { mutableStateOf(initialQty.toString()) }
  var priceText by remember { mutableStateOf(initialPrice.toString()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Product Name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = qtyText,
            onValueChange = { if (it.all(Char::isDigit)) qtyText = it },
            label = { Text("Qty") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
          OutlinedTextField(
            value = priceText,
            onValueChange = { if (it.all { ch -> ch.isDigit() || ch == '.' }) priceText = it },
            label = { Text("Price (₱)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1.3f)
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val qty = qtyText.toIntOrNull()?.coerceAtLeast(1) ?: 1
          val price = priceText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
          if (name.isNotBlank()) onConfirm(name, qty, price)
        },
        modifier = Modifier.height(48.dp)
      ) {
        Text("Save")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
        Text("Cancel")
      }
    }
  )
}
