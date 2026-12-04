package ph.listasmart.app.data.ai

import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import ph.listasmart.app.data.model.ParsedUtangItem
import ph.listasmart.app.data.model.ParsedUtangResponse
import ph.listasmart.app.data.model.PoliteReminderResponse
import ph.listasmart.app.data.model.ReminderLanguage

sealed class UtangAiException(message: String, cause: Throwable? = null) : Exception(message, cause) {
  class MissingApiKey : UtangAiException(
    "No Gemini API key configured yet. Add your key in Settings or switch to Offline Demo Mode."
  )

  class NetworkError(detail: String, cause: Throwable? = null) : UtangAiException(detail, cause)
  class AuthError : UtangAiException(
    "Gemini API key was rejected (HTTP 401/403). Double-check your key in Settings."
  )

  class RateLimitError : UtangAiException(
    "Gemini API rate limit reached (HTTP 429). Wait a few seconds and tap Retry."
  )

  class ApiError(code: Int, detail: String) : UtangAiException(
    "Gemini API returned HTTP $code: $detail"
  )

  class ParseError(detail: String, cause: Throwable? = null) : UtangAiException(detail, cause)
}

class GeminiUtangService(
  private val json: Json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    explicitNulls = false
  }
) {
  companion object {
    private const val INTERACTIONS_ENDPOINT =
      "https://generativelanguage.googleapis.com/v1beta/interactions"
    // Prioritize highest-availability, lowest-latency models first to avoid 503 spikes
    private val MODEL_FALLBACK_CHAIN = listOf(
      "gemini-3.5-flash-lite",
      "gemini-3.1-flash-lite",
      "gemini-4-hydrogen"
    )
    private const val API_REVISION = "2026-05-20"
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
  }

  private val client = OkHttpClient.Builder()
    .connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(30, TimeUnit.SECONDS)
    .writeTimeout(15, TimeUnit.SECONDS)
    .build()

  suspend fun parseUtangNote(
    apiKey: String,
    rawNote: String,
    knownCustomerNames: List<String>
  ): ParsedUtangResponse = withContext(Dispatchers.IO) {
    val cleanNote = rawNote.trim()
    require(cleanNote.isNotEmpty()) { "Type an utang note first." }

    val existingHint = if (knownCustomerNames.isEmpty()) {
      "None yet."
    } else {
      knownCustomerNames.joinToString(", ")
    }

    val systemInstruction = """
      You are ListaSmart PH, an Embedded Process AI parser for Philippine sari-sari store utang (credit/debt) notes written in English, Tagalog, Taglish, or Bisaya/Cebuano.
      Your job is to extract the customer name, itemized utang products, quantities, PHP unit prices, subtotals, due date/promise note, and grand total into strict JSON.

      Rules:
      1. Match customer_name to an existing suki name if it clearly refers to the same person (e.g., "Juan" -> "Juan Dela Cruz" if listed in Known Suki); otherwise capitalize cleanly (e.g., "Dodong", "Juan", "Ate Maria"). If no name is written, use "Walk-in Suki".
      2. Ignore entry/header dates such as "December 3 2026", "Dec 3", or "12/03/26" — NEVER treat date numbers (like 3 or 2026) as product quantities or PHP prices.
      3. Extract every product/item mentioned (e.g., sardines, kopiko twin pack, mantika, lucky me, bigas, itlog, coke, surf, load).
      4. PHILIPPINE SARI-SARI NOTEBOOK PRICING CONVENTION (CRITICAL):
         - Most Filipino tindera/tindero write "[Qty] [Product Name] [Line Total]" where the number at the end is ALREADY the TOTAL amount for that line (e.g., "2 Kopiko Twin Pack 40" means 2 packs totaling PHP 40 -> quantity=2, unit_price_php=20.0, subtotal_php=40.0, price_estimated=false; "3 Lucky Me 45" -> quantity=3, unit_price_php=15.0, subtotal_php=45.0).
         - ONLY treat the number as a per-piece unit price (multiply qty * number) when explicit unit-price cues appear (like "each", "ea", "@", "tig-", "tag-", "per pc", "x") OR when Philippine retail sanity clearly shows it is a single-unit price (e.g., "2 Royal 1.5L 70" -> PHP 70 each = PHP 140 total, since a 1.5L bottle cannot cost PHP 35).
         - For single-item totals like "mantika 5 pesos" or "asin 5", set quantity=1, unit_price_php=5.0, subtotal_php=5.0, price_estimated=false.
      5. If an item has NO price mentioned (e.g., "Juan utang a sardines, kopiko, mantika 5 pesos"), estimate a realistic current Philippine sari-sari store retail price in PHP (e.g., Sardines ~27, Kopiko twin pack ~14–20, Lucky Me ~15, Egg ~9, SkyFlakes ~9, Royal/Coke mismo ~22, 1.5L ~70, Surf sachet ~8, Bigas 1kg ~56) and set price_estimated = true so the store owner knows to verify or tap to edit it!
      6. Extract any payment promise into due_note (e.g., "Bayad sa Friday", "Payday 15th", "Next week"), or "" if none mentioned. Do NOT put the entry's recording date in due_note unless it is explicitly a promised payment date.
      7. Always ensure subtotal_php = quantity * unit_price_php and total_php = sum of all subtotal_php.
      8. Return ONLY valid JSON matching the required schema.
    """.trimIndent()

    val userInput = """
      Known Suki Customers: $existingHint
      Utang Note to Parse: "$cleanNote"
    """.trimIndent()

    val rawJson = executeStructuredCall(
      apiKey = apiKey,
      systemInstruction = systemInstruction,
      inputElement = JsonPrimitive(userInput),
      schema = buildUtangParserSchema()
    )

    val parsed = try {
      json.decodeFromString(ParsedUtangResponse.serializer(), cleanJsonText(rawJson))
    } catch (e: Exception) {
      throw UtangAiException.ParseError("Could not parse structured utang items. Please retry.", e)
    }

    reconcileUtangTotals(parsed)
  }

  suspend fun parseUtangFromImage(
    apiKey: String,
    base64Jpeg: String,
    knownCustomerNames: List<String>
  ): ParsedUtangResponse = withContext(Dispatchers.IO) {
    require(base64Jpeg.isNotBlank()) { "Capture or pick a photo of the handwritten lista first." }

    val existingHint = if (knownCustomerNames.isEmpty()) {
      "None yet."
    } else {
      knownCustomerNames.joinToString(", ")
    }

    val systemInstruction = """
      You are ListaSmart PH Vision, a Multimodal AI scanner that digitizes handwritten Philippine sari-sari store utang (debt) notebooks, counter scratch notes, or receipts into strict JSON.

      Rules:
      1. Carefully read all handwritten or printed text in the image (English, Tagalog, Taglish, or Bisaya).
      2. Extract the customer_name (match to Known Suki Customers if clearly the same person; otherwise capitalize cleanly, or use "Walk-in Suki" if no customer name appears on the paper).
      3. Ignore entry/header dates written on the notebook (e.g., "December 3 2026", "Dec 3", "12/03/26") — NEVER misread date digits as quantities or PHP prices.
      4. Extract EVERY listed product/item, its quantity (default 1 if not written), its PHP unit_price_php, and subtotal_php.
      5. PHILIPPINE TINDERA NOTEBOOK CONVENTION (CRITICAL):
         - On real handwritten Philippine sari-sari store utang lists, the rightmost number on a line "[Qty] [Product Name] [Amount]" is almost always the LINE TOTAL (subtotal) so the store owner can add the column down!
         - Example: "Dodong December 3 2026, 2 Kopiko Twin Pack 40" -> quantity=2, unit_price_php=20.0, subtotal_php=40.0, price_estimated=false (NOT 2 x 40 = 80!).
         - Example: "3 Lucky Me 45" -> quantity=3, unit_price_php=15.0, subtotal_php=45.0, price_estimated=false.
         - ONLY treat the written number as a per-piece unit price (multiply qty * number) if an explicit unit marker is written ("@", "each", "ea", "tig-", "tag-", "per pc") OR if Philippine retail price sanity clearly proves it is a single-unit price (e.g., "2 Royal 1.5L 70" -> PHP 70 each = PHP 140 total).
      6. If a written item has NO visible price, estimate a realistic Philippine sari-sari retail price in PHP and set price_estimated = true so the store owner sees an amber EST. PRICE badge to verify.
      7. Extract any promised payment date or note into due_note (or "" if none).
      8. Always ensure subtotal_php = quantity * unit_price_php and total_php = sum of all subtotal_php.
      9. If the image is blurry or contains no readable items, return an empty items array and explain cleanly in assistant_note.
      10. Return ONLY valid JSON matching the required schema.
    """.trimIndent()

    val multimodalInput = buildJsonArray {
      add(
        buildJsonObject {
          put("type", "text")
          put(
            "text",
            "Read this photo of a handwritten utang notebook / receipt and extract the customer, itemized products, quantities, PHP prices, due note, and total.\nKnown Suki Customers: $existingHint"
          )
        }
      )
      add(
        buildJsonObject {
          put("type", "image")
          put("data", base64Jpeg)
          put("mime_type", "image/jpeg")
        }
      )
    }

    val rawJson = executeStructuredCall(
      apiKey = apiKey,
      systemInstruction = systemInstruction,
      inputElement = multimodalInput,
      schema = buildUtangParserSchema()
    )

    val parsed = try {
      json.decodeFromString(ParsedUtangResponse.serializer(), cleanJsonText(rawJson))
    } catch (e: Exception) {
      throw UtangAiException.ParseError("Could not parse scanned lista items. Try a clearer photo.", e)
    }

    if (parsed.items.isEmpty()) {
      throw UtangAiException.ParseError(
        parsed.assistantNote.ifBlank {
          "No readable utang items detected in the photo. Try brighter lighting or closer framing."
        }
      )
    }

    reconcileUtangTotals(parsed)
  }

  suspend fun generatePoliteReminder(
    apiKey: String,
    storeName: String,
    customerName: String,
    balancePhp: Double,
    recentItemsSummary: String,
    dueNote: String,
    language: ReminderLanguage
  ): PoliteReminderResponse = withContext(Dispatchers.IO) {
    val systemInstruction = """
      You write short, polite, culturally warm Philippine sari-sari store payment reminders for SMS or Messenger.
      Avoid sounding harsh or shaming — keep the suki relationship friendly and respectful ("po", warm greeting, clear PHP total, concise item recap).
      Write strictly in the requested language: ${language.label} (${language.hint}).
      Keep the message under 320 characters so it sends cleanly as SMS or Messenger chat.
      Return ONLY valid JSON matching the schema.
    """.trimIndent()

    val userInput = """
      Store Name: $storeName
      Customer Name: $customerName
      Unpaid Balance: PHP ${"%.2f".format(balancePhp)}
      Recent Unpaid Items: $recentItemsSummary
      Promised Due Note: ${dueNote.ifBlank { "None stated" }}
      Preferred Language: ${language.label}
    """.trimIndent()

    val rawJson = executeStructuredCall(
      apiKey = apiKey,
      systemInstruction = systemInstruction,
      inputElement = JsonPrimitive(userInput),
      schema = buildReminderSchema()
    )

    try {
      json.decodeFromString(PoliteReminderResponse.serializer(), cleanJsonText(rawJson))
    } catch (e: Exception) {
      throw UtangAiException.ParseError("Could not parse reminder message. Please retry.", e)
    }
  }

  private fun executeStructuredCall(
    apiKey: String,
    systemInstruction: String,
    inputElement: JsonElement,
    schema: JsonObject
  ): String {
    val cleanKey = apiKey.trim().removeSurrounding("\"").removeSurrounding("'").trim()
    if (cleanKey.isBlank()) throw UtangAiException.MissingApiKey()

    var lastTransientError: UtangAiException? = null

    for ((index, modelId) in MODEL_FALLBACK_CHAIN.withIndex()) {
      val payload = buildJsonObject {
        put("model", modelId)
        put("store", false)
        put("system_instruction", systemInstruction)
        put("input", inputElement)
        put(
          "response_format",
          buildJsonObject {
            put("type", "text")
            put("mime_type", "application/json")
            put("schema", schema)
          }
        )
      }

      val request = Request.Builder()
        .url(INTERACTIONS_ENDPOINT)
        .addHeader("Content-Type", "application/json")
        .addHeader("x-goog-api-key", cleanKey)
        .addHeader("Api-Revision", API_REVISION)
        .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
        .build()

      try {
        val bodyStr = client.newCall(request).execute().use { response ->
          val text = response.body?.string().orEmpty()
          if (!response.isSuccessful) {
            when (response.code) {
              401, 403 -> throw UtangAiException.AuthError()
              429 -> throw UtangAiException.RateLimitError()
              500, 502, 503, 504 -> throw UtangAiException.ApiError(
                response.code,
                "Model $modelId temporarily busy (HTTP ${response.code})."
              )
              else -> throw UtangAiException.ApiError(response.code, extractErrorMessage(text))
            }
          }
          text
        }
        return extractStructuredText(bodyStr)
      } catch (e: UtangAiException.RateLimitError) {
        lastTransientError = e
        if (index == MODEL_FALLBACK_CHAIN.lastIndex) throw e
        Thread.sleep(600L)
      } catch (e: UtangAiException.ApiError) {
        val isTransient = e.message?.let { msg ->
          msg.contains("500") || msg.contains("502") || msg.contains("503") || msg.contains("504")
        } == true
        if (isTransient && index < MODEL_FALLBACK_CHAIN.lastIndex) {
          lastTransientError = e
          Thread.sleep(600L)
          continue
        }
        throw e
      } catch (e: UtangAiException) {
        throw e
      } catch (e: UnknownHostException) {
        throw UtangAiException.NetworkError(
          "No internet connection detected. Check Wi-Fi/mobile data or switch to Offline Demo Mode.",
          e
        )
      } catch (e: SocketTimeoutException) {
        throw UtangAiException.NetworkError(
          "Gemini request timed out. Tap Retry or enable Offline Demo Mode.",
          e
        )
      } catch (e: IOException) {
        throw UtangAiException.NetworkError(
          "Network error while contacting Gemini API. Tap Retry or use Offline Demo Mode.",
          e
        )
      }
    }

    throw (lastTransientError ?: UtangAiException.ApiError(503, "Service temporarily unavailable."))
  }

  private fun buildUtangParserSchema(): JsonObject = buildJsonObject {
    put("type", "object")
    put(
      "properties",
      buildJsonObject {
        put("customer_name", buildJsonObject {
          put("type", "string")
          put("description", "Name of the customer (suki) taking the utang.")
        })
        put("due_note", buildJsonObject {
          put("type", "string")
          put("description", "Promised payment date or note, or empty string if none.")
        })
        put("items", buildJsonObject {
          put("type", "array")
          put("items", buildJsonObject {
            put("type", "object")
            put("properties", buildJsonObject {
              put("item_name", buildJsonObject { put("type", "string") })
              put("quantity", buildJsonObject { put("type", "integer") })
              put("unit_price_php", buildJsonObject { put("type", "number") })
              put("subtotal_php", buildJsonObject { put("type", "number") })
              put("price_estimated", buildJsonObject {
                put("type", "boolean")
                put("description", "True if unit_price_php was estimated because no price was written in the note.")
              })
            })
            put(
              "required",
              buildJsonArray {
                add(JsonPrimitive("item_name"))
                add(JsonPrimitive("quantity"))
                add(JsonPrimitive("unit_price_php"))
                add(JsonPrimitive("subtotal_php"))
                add(JsonPrimitive("price_estimated"))
              }
            )
          })
        })
        put("total_php", buildJsonObject { put("type", "number") })
        put("assistant_note", buildJsonObject {
          put("type", "string")
          put("description", "Short 1-sentence confirmation noting any estimated prices.")
        })
      }
    )
    put(
      "required",
      buildJsonArray {
        add(JsonPrimitive("customer_name"))
        add(JsonPrimitive("due_note"))
        add(JsonPrimitive("items"))
        add(JsonPrimitive("total_php"))
        add(JsonPrimitive("assistant_note"))
      }
    )
  }

  private fun buildReminderSchema(): JsonObject = buildJsonObject {
    put("type", "object")
    put(
      "properties",
      buildJsonObject {
        put("language", buildJsonObject { put("type", "string") })
        put("subject", buildJsonObject { put("type", "string") })
        put("message", buildJsonObject { put("type", "string") })
      }
    )
    put(
      "required",
      buildJsonArray {
        add(JsonPrimitive("language"))
        add(JsonPrimitive("subject"))
        add(JsonPrimitive("message"))
      }
    )
  }

  private fun extractStructuredText(rawResponse: String): String {
    val root = try {
      json.parseToJsonElement(rawResponse).jsonObject
    } catch (e: Exception) {
      throw UtangAiException.ParseError("Unexpected Gemini response structure.", e)
    }

    val steps = root["steps"]?.jsonArray
    if (steps != null) {
      val collected = buildString {
        for (stepElement in steps) {
          val stepObj = stepElement.jsonObject
          if (stepObj["type"]?.jsonPrimitive?.contentOrNull == "model_output") {
            val contentArray = stepObj["content"]?.jsonArray ?: continue
            for (partElement in contentArray) {
              val partObj = partElement.jsonObject
              if (partObj["type"]?.jsonPrimitive?.contentOrNull == "text") {
                partObj["text"]?.jsonPrimitive?.contentOrNull?.let { append(it) }
              }
            }
          }
        }
      }.trim()
      if (collected.isNotEmpty()) return collected
    }

    throw UtangAiException.ParseError("Gemini returned an empty payload.")
  }

  private fun extractErrorMessage(bodyStr: String): String =
    try {
      json.parseToJsonElement(bodyStr).jsonObject["error"]?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull
        ?: bodyStr.take(140).ifBlank { "Request failed" }
    } catch (_: Exception) {
      bodyStr.take(140).ifBlank { "Request failed" }
    }

  private fun cleanJsonText(raw: String): String {
    val trimmed = raw.trim()
    return if (trimmed.startsWith("```")) {
      trimmed.removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
    } else {
      trimmed
    }
  }

  private fun reconcileUtangTotals(parsed: ParsedUtangResponse): ParsedUtangResponse {
    val safeItems = parsed.items.mapNotNull { item ->
      val cleanName = item.itemName.trim()
      if (cleanName.isBlank()) return@mapNotNull null
      val safeQty = item.quantity.coerceAtLeast(1)
      val safePrice = roundToCentavos(item.unitPricePhp.coerceAtLeast(0.0))
      val subtotal = roundToCentavos(safeQty * safePrice)
      ParsedUtangItem(
        itemName = cleanName,
        quantity = safeQty,
        unitPricePhp = safePrice,
        subtotalPhp = subtotal,
        priceEstimated = item.priceEstimated
      )
    }
    val total = roundToCentavos(safeItems.sumOf { it.subtotalPhp })
    val estimatedCount = safeItems.count { it.priceEstimated }
    val note = parsed.assistantNote.ifBlank {
      if (estimatedCount > 0) {
        "Parsed ${safeItems.size} items totaling ₱${"%.2f".format(total)}. $estimatedCount price(s) estimated — tap any item to adjust."
      } else {
        "Parsed ${safeItems.size} items totaling ₱${"%.2f".format(total)}."
      }
    }
    return parsed.copy(
      customerName = parsed.customerName.trim().ifBlank { "Walk-in Suki" },
      items = safeItems,
      totalPhp = total,
      assistantNote = note
    )
  }

  private fun roundToCentavos(value: Double): Double =
    (value * 100.0).roundToInt() / 100.0
}
