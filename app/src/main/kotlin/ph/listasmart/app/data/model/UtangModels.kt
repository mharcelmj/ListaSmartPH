package ph.listasmart.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class ReminderLanguage(val label: String, val hint: String) {
  TAGLISH("Taglish", "Warm Filipino-English tone"),
  BISAYA("Bisaya", "Friendly Cebuano / Bisaya tone"),
  ENGLISH("English", "Polite plain English tone");

  companion object {
    fun fromName(value: String): ReminderLanguage =
      entries.firstOrNull { it.name == value } ?: TAGLISH
  }
}

enum class AdvisorSourceMode(val badgeLabel: String) {
  LIVE_GEMINI("LIVE GEMINI AI"),
  OFFLINE_DEMO("OFFLINE DEMO MODE");

  companion object {
    fun fromName(value: String): AdvisorSourceMode =
      entries.firstOrNull { it.name == value } ?: OFFLINE_DEMO
  }
}

data class StoreSettings(
  val onboardingCompleted: Boolean = false,
  val storeName: String = "Tindahan ni Nena",
  val defaultCreditLimitPhp: Double = 500.0,
  val reminderLanguage: ReminderLanguage = ReminderLanguage.TAGLISH,
  val demoModeEnabled: Boolean = false,
  val userApiKey: String = ""
)

@Serializable
data class ParsedUtangResponse(
  @SerialName("customer_name") val customerName: String,
  @SerialName("due_note") val dueNote: String = "",
  @SerialName("items") val items: List<ParsedUtangItem> = emptyList(),
  @SerialName("total_php") val totalPhp: Double = 0.0,
  @SerialName("assistant_note") val assistantNote: String = ""
)

@Serializable
data class ParsedUtangItem(
  @SerialName("item_name") val itemName: String,
  @SerialName("quantity") val quantity: Int = 1,
  @SerialName("unit_price_php") val unitPricePhp: Double = 0.0,
  @SerialName("subtotal_php") val subtotalPhp: Double = 0.0,
  @SerialName("price_estimated") val priceEstimated: Boolean = false
)

@Serializable
data class PoliteReminderResponse(
  @SerialName("language") val language: String,
  @SerialName("subject") val subject: String,
  @SerialName("message") val message: String
)
