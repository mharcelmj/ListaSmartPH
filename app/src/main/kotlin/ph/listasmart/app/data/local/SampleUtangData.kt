package ph.listasmart.app.data.local

import ph.listasmart.app.data.model.AdvisorSourceMode

object SampleUtangData {
  suspend fun seed(dao: UtangDao, defaultCreditLimitPhp: Double) {
    val now = System.currentTimeMillis()
    val oneDayMs = 24L * 60L * 60L * 1000L

    // 1. Juan — Active unpaid utang (matches user's exact example!)
    dao.saveParsedUtang(
      customerName = "Juan Dela Cruz",
      phoneNumber = "09171234567",
      defaultCreditLimitPhp = defaultCreditLimitPhp,
      rawNote = "Juan utang 2 sardines 28 each, 2 kopiko 14, mantika 5 pesos, bayad sa Friday",
      dueNote = "Bayad sa Friday",
      totalPhp = 89.0,
      sourceMode = AdvisorSourceMode.OFFLINE_DEMO.name,
      createdAtMillis = now - oneDayMs,
      items = listOf(
        UtangItemEntity(entryId = 0, itemName = "Mega Sardines", quantity = 2, unitPricePhp = 28.0, subtotalPhp = 56.0),
        UtangItemEntity(entryId = 0, itemName = "Kopiko Blanca", quantity = 2, unitPricePhp = 14.0, subtotalPhp = 28.0),
        UtangItemEntity(entryId = 0, itemName = "Mantika (takal)", quantity = 1, unitPricePhp = 5.0, subtotalPhp = 5.0)
      )
    )

    // 2. Ate Maria — Larger utang with partial payment already recorded
    val mariaId = dao.saveParsedUtang(
      customerName = "Ate Maria Santos",
      phoneNumber = "09287654321",
      defaultCreditLimitPhp = defaultCreditLimitPhp,
      rawNote = "Ate Maria kuha 1 royal 1.5L 70, 3 lucky me canton 15, 4 itlog 9 each, 1kg bigas 56, bayad katapusan",
      dueNote = "Bayad sa Katapusan",
      totalPhp = 207.0,
      sourceMode = AdvisorSourceMode.OFFLINE_DEMO.name,
      createdAtMillis = now - (3 * oneDayMs),
      items = listOf(
        UtangItemEntity(entryId = 0, itemName = "Royal Tru-Orange 1.5L", quantity = 1, unitPricePhp = 70.0, subtotalPhp = 70.0),
        UtangItemEntity(entryId = 0, itemName = "Lucky Me Pancit Canton", quantity = 3, unitPricePhp = 15.0, subtotalPhp = 45.0),
        UtangItemEntity(entryId = 0, itemName = "Itlog (Egg)", quantity = 4, unitPricePhp = 9.0, subtotalPhp = 36.0),
        UtangItemEntity(entryId = 0, itemName = "Bigas (1 kg)", quantity = 1, unitPricePhp = 56.0, subtotalPhp = 56.0)
      )
    )
    dao.insertPayment(
      PaymentRecordEntity(
        customerId = mariaId,
        amountPhp = 100.0,
        note = "Partial bayad (cash)",
        paidAtMillis = now - oneDayMs
      )
    )

    // 3. Kuya Carlo — Fully settled suki (shows green Paid state)
    val carloId = dao.saveParsedUtang(
      customerName = "Kuya Carlo",
      phoneNumber = "09951112233",
      defaultCreditLimitPhp = defaultCreditLimitPhp,
      rawNote = "Carlo utang 2 coke mismo 22, 1 skyflakes 9, 1 surf sachet 8",
      dueNote = "Settled",
      totalPhp = 61.0,
      sourceMode = AdvisorSourceMode.OFFLINE_DEMO.name,
      createdAtMillis = now - (4 * oneDayMs),
      items = listOf(
        UtangItemEntity(entryId = 0, itemName = "Coke Mismo", quantity = 2, unitPricePhp = 22.0, subtotalPhp = 44.0),
        UtangItemEntity(entryId = 0, itemName = "SkyFlakes Crackers", quantity = 1, unitPricePhp = 9.0, subtotalPhp = 9.0),
        UtangItemEntity(entryId = 0, itemName = "Surf Powder Sachet", quantity = 1, unitPricePhp = 8.0, subtotalPhp = 8.0)
      )
    )
    dao.insertPayment(
      PaymentRecordEntity(
        customerId = carloId,
        amountPhp = 61.0,
        note = "Full bayad",
        paidAtMillis = now - (2 * oneDayMs)
      )
    )
  }
}
