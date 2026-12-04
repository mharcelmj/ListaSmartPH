package ph.listasmart.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ph.listasmart.app.data.ai.OfflineDemoUtangEngine
import ph.listasmart.app.data.model.ReminderLanguage

class OfflineDemoUtangEngineTest {

  private val engine = OfflineDemoUtangEngine()

  @Test
  fun parsesJuanUtangExampleWithExplicitAndEstimatedPrices() {
    val result = engine.parseLocalDemo(
      rawNote = "Juan utang a sardines, kopiko, mantika 5 pesos, bayad sa Friday",
      knownCustomers = listOf("Juan Dela Cruz")
    )

    assertEquals("Juan Dela Cruz", result.customerName)
    assertEquals(3, result.items.size)
    assertTrue("Should detect Friday due note", result.dueNote.contains("Friday", ignoreCase = true))

    val mantika = result.items.first { it.itemName.contains("Mantika", ignoreCase = true) }
    assertEquals(5.0, mantika.unitPricePhp, 0.01)
    assertFalse("Explicit 5 pesos should not be marked estimated", mantika.priceEstimated)

    val sardines = result.items.first { it.itemName.contains("Sardines", ignoreCase = true) }
    assertTrue("Sardines without typed price should be flagged estimated", sardines.priceEstimated)

    val expectedSum = result.items.sumOf { it.subtotalPhp }
    assertEquals(expectedSum, result.totalPhp, 0.01)
  }

  @Test
  fun parsesFilipinoTinderaLineTotalFormatWithHeaderDate() {
    val result = engine.parseLocalDemo(
      rawNote = "Dodong December 3 2026, 2 Kopiko Twin Pack 40",
      knownCustomers = emptyList()
    )

    assertEquals("Dodong", result.customerName)
    assertEquals(1, result.items.size)
    val kopiko = result.items.first()
    assertEquals(2, kopiko.quantity)
    assertEquals(20.0, kopiko.unitPricePhp, 0.01)
    assertEquals(40.0, kopiko.subtotalPhp, 0.01)
    assertFalse(kopiko.priceEstimated)
    assertEquals(40.0, result.totalPhp, 0.01)
  }

  @Test
  fun parsesMultipleQuantitiesAndExactPrices() {
    val result = engine.parseLocalDemo(
      rawNote = "Ate Maria kuha 2 lucky me 15 each, 3 itlog 9 each",
      knownCustomers = emptyList()
    )

    assertEquals("Ate Maria", result.customerName)
    assertEquals(2, result.items.size)
    assertEquals(57.0, result.totalPhp, 0.01)
  }

  @Test
  fun generatesBisayaPoliteReminderContainingBalance() {
    val reminder = engine.generateLocalReminder(
      storeName = "Tindahan ni Nena",
      customerName = "Juan",
      balancePhp = 89.0,
      recentItemsSummary = "2x Sardines, Kopiko, Mantika",
      dueNote = "Bayad sa Friday",
      language = ReminderLanguage.BISAYA
    )

    assertEquals("Bisaya", reminder.language)
    assertTrue(reminder.message.contains("Juan"))
    assertTrue(reminder.message.contains("89.00"))
  }
}
