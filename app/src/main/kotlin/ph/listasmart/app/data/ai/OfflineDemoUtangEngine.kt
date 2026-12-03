package ph.listasmart.app.data.ai

import kotlin.math.roundToInt
import ph.listasmart.app.data.model.ParsedUtangItem
import ph.listasmart.app.data.model.ParsedUtangResponse
import ph.listasmart.app.data.model.PoliteReminderResponse
import ph.listasmart.app.data.model.ReminderLanguage

/**
 * Deterministic on-device Filipino/Taglish/Bisaya utang parser and reminder generator used ONLY
 * when Offline Demo Mode is explicitly enabled. Always badged OFFLINE DEMO MODE in the UI.
 */
class OfflineDemoUtangEngine {

  private val defaultPinoyPrices = mapOf(
    "sardines" to ("Sardines" to 27.0),
    "sardinas" to ("Sardines" to 27.0),
    "kopiko" to ("Kopiko Twin Pack" to 14.0),
    "kape" to ("Coffee Sachet" to 14.0),
    "coffee" to ("Coffee Sachet" to 14.0),
    "mantika" to ("Mantika (Cooking Oil)" to 10.0),
    "oil" to ("Mantika (Cooking Oil)" to 10.0),
    "canton" to ("Lucky Me Pancit Canton" to 15.0),
    "lucky me" to ("Lucky Me Noodles" to 15.0),
    "noodles" to ("Instant Noodles" to 15.0),
    "itlog" to ("Itlog (Egg)" to 9.0),
    "egg" to ("Itlog (Egg)" to 9.0),
    "bigas" to ("Bigas (1 kg)" to 56.0),
    "rice" to ("Bigas (1 kg)" to 56.0),
    "royal" to ("Royal Softdrink" to 22.0),
    "coke" to ("Coke" to 22.0),
    "sprite" to ("Sprite" to 22.0),
    "skyflakes" to ("SkyFlakes Crackers" to 9.0),
    "surf" to ("Surf Powder Sachet" to 8.0),
    "sabon" to ("Soap Bar" to 25.0),
    "toyo" to ("Toyo (Soy Sauce)" to 14.0),
    "suka" to ("Suka (Vinegar)" to 12.0),
    "asukal" to ("Asukal (Sugar)" to 15.0),
    "asin" to ("Asin (Salt)" to 5.0),
    "shampoo" to ("Shampoo Sachet" to 8.0),
    "bear brand" to ("Bear Brand Swak" to 13.0),
    "milo" to ("Milo Sachet" to 11.0),
    "piattos" to ("Piattos" to 18.0),
    "corned beef" to ("Corned Beef" to 42.0),
    "load" to ("Prepaid Load" to 50.0)
  )

  fun parseLocalDemo(rawNote: String, knownCustomers: List<String>): ParsedUtangResponse {
    val clean = rawNote.trim()
    val triggerRegex = Regex("""(?i)^([A-Za-z.\s]{2,32}?)\s+(?:utang|kuha|nag-utang|nagutang|palista|lista|borrowed|owes|got)\b[:,\s]*(.+)$""")
    val match = triggerRegex.find(clean)

    val rawCustomer = match?.groupValues?.get(1)?.trim().orEmpty()
    val bodyPart = match?.groupValues?.get(2)?.trim() ?: clean

    val matchedCustomer = resolveCustomerName(rawCustomer, knownCustomers)

    // Extract optional due note (e.g., "bayad sa Friday", "payday", "next week")
    val dueRegex = Regex("""(?i),?\s*((?:bayad|pay|due|ig|sa)\s+(?:sa\s+)?(?:monday|tuesday|wednesday|thursday|friday|saturday|sunday|payday|katapusan|sweldo|kinsenas|tomorrow|ugma|bukas|next week)[^,]*)""")
    val dueMatch = dueRegex.find(bodyPart)
    val dueNote = dueMatch?.groupValues?.get(1)?.trim().orEmpty()
    val itemsText = if (dueMatch != null) bodyPart.removeRange(dueMatch.range).trim(' ', ',') else bodyPart

    val chunks = itemsText
      .split(Regex("""(?i),|\band\b|\bat\b|\bug\b|\n|;"""))
      .map { it.trim() }
      .filter { it.isNotBlank() }

    val parsedItems = chunks.mapNotNull { chunk -> parseSingleChunk(chunk) }
    val finalItems = if (parsedItems.isEmpty()) {
      listOf(
        ParsedUtangItem(
          itemName = clean.take(36),
          quantity = 1,
          unitPricePhp = 20.0,
          subtotalPhp = 20.0,
          priceEstimated = true
        )
      )
    } else {
      parsedItems
    }

    val total = roundToHalfPeso(finalItems.sumOf { it.subtotalPhp })
    val estCount = finalItems.count { it.priceEstimated }

    return ParsedUtangResponse(
      customerName = matchedCustomer,
      dueNote = dueNote,
      items = finalItems,
      totalPhp = total,
      assistantNote = if (estCount > 0) {
        "Offline Demo parsed ${finalItems.size} items (₱${"%.2f".format(total)}). $estCount price(s) estimated — tap to edit."
      } else {
        "Offline Demo parsed ${finalItems.size} items totaling ₱${"%.2f".format(total)}."
      }
    )
  }

  private fun parseSingleChunk(chunk: String): ParsedUtangItem? {
    var working = chunk
      .replace(Regex("""(?i)^(a|an|ang|mga|isa ka|isang)\s+"""), "")
      .trim()
    if (working.isBlank()) return null

    // Leading quantity e.g., "2 sardines", "3x kopiko", "4 pcs itlog"
    var qty = 1
    val qtyRegex = Regex("""^(\d+)\s*(?:x|pcs?|packs?|cans?|bottles?|sachets?|kg)?\s+(.+)$""", RegexOption.IGNORE_CASE)
    qtyRegex.find(working)?.let { m ->
      qty = m.groupValues[1].toIntOrNull()?.coerceAtLeast(1) ?: 1
      working = m.groupValues[2].trim()
    }

    // Explicit price e.g., "5 pesos", "28 each", "₱14", "15"
    var explicitPrice: Double? = null
    val pesoRegex = Regex("""(?i)(?:₱|php|p)?\s*(\d+(?:\.\d{1,2})?)\s*(?:pesos?|php|each|ea|isa|tag)?\s*$""")
    val priceMatch = pesoRegex.find(working)
    if (priceMatch != null) {
      val candidatePrice = priceMatch.groupValues[1].toDoubleOrNull()
      val withoutPrice = working.removeRange(priceMatch.range).trim(' ', '-', '@')
      if (candidatePrice != null && withoutPrice.isNotBlank()) {
        explicitPrice = candidatePrice
        working = withoutPrice
      }
    }

    val lower = working.lowercase()
    val catalogMatch = defaultPinoyPrices.entries.firstOrNull { (key, _) -> lower.contains(key) }

    val displayName = working.split(" ")
      .filter { it.isNotBlank() }
      .joinToString(" ") { word ->
        word.replaceFirstChar { ch -> ch.uppercase() }
      }
      .ifBlank { catalogMatch?.value?.first ?: "Item" }

    val (unitPrice, estimated) = when {
      explicitPrice != null -> roundToHalfPeso(explicitPrice) to false
      catalogMatch != null -> {
        val base = if (lower.contains("1.5")) 70.0 else catalogMatch.value.second
        base to true
      }
      else -> 15.0 to true
    }

    val subtotal = roundToHalfPeso(qty * unitPrice)
    return ParsedUtangItem(
      itemName = displayName,
      quantity = qty,
      unitPricePhp = unitPrice,
      subtotalPhp = subtotal,
      priceEstimated = estimated
    )
  }

  private fun resolveCustomerName(raw: String, knownCustomers: List<String>): String {
    if (raw.isBlank()) return "Walk-in Suki"
    val exact = knownCustomers.firstOrNull { it.equals(raw, ignoreCase = true) }
    if (exact != null) return exact
    val startsWith = knownCustomers.firstOrNull {
      it.lowercase().startsWith(raw.lowercase()) ||
        it.lowercase().split(" ").any { part -> part == raw.lowercase() }
    }
    if (startsWith != null) return startsWith
    return raw.split(" ")
      .filter { it.isNotBlank() }
      .joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }
  }

  fun generateLocalReminder(
    storeName: String,
    customerName: String,
    balancePhp: Double,
    recentItemsSummary: String,
    dueNote: String,
    language: ReminderLanguage
  ): PoliteReminderResponse {
    val formattedTotal = "₱${"%.2f".format(balancePhp)}"
    val dueSuffix = if (dueNote.isNotBlank()) " ($dueNote)" else ""

    val message = when (language) {
      ReminderLanguage.TAGLISH ->
        "Magandang araw po $customerName! Friendly reminder lang po sa inyong lista sa $storeName: $formattedTotal ($recentItemsSummary)$dueSuffix. Salamat po suki!"
      ReminderLanguage.BISAYA ->
        "Maayong adlaw $customerName! Pahinumdom lang unta sa imong lista diri sa $storeName nga $formattedTotal ($recentItemsSummary)$dueSuffix. Daghang salamat suki!"
      ReminderLanguage.ENGLISH ->
        "Hi $customerName! Just a friendly reminder about your balance of $formattedTotal at $storeName ($recentItemsSummary)$dueSuffix. Thank you so much!"
    }

    return PoliteReminderResponse(
      language = language.label,
      subject = "Friendly Lista Reminder — $storeName",
      message = message
    )
  }

  fun parseLocalDemoScan(knownCustomers: List<String>): ParsedUtangResponse {
    val customer = knownCustomers.firstOrNull() ?: "Juan Dela Cruz"
    val items = listOf(
      ParsedUtangItem("Mega Sardines", 2, 28.0, 56.0, priceEstimated = false),
      ParsedUtangItem("Kopiko Blanca", 1, 14.0, 14.0, priceEstimated = false),
      ParsedUtangItem("Mantika (takal)", 1, 5.0, 5.0, priceEstimated = false)
    )
    return ParsedUtangResponse(
      customerName = customer,
      dueNote = "Bayad sa Friday",
      items = items,
      totalPhp = 75.0,
      assistantNote = "Offline Demo Mode sample scan shown (turn off Offline Demo Mode in Settings for real Live Gemini Vision handwriting OCR)."
    )
  }

  private fun roundToHalfPeso(value: Double): Double =
    (value * 2.0).roundToInt() / 2.0
}
