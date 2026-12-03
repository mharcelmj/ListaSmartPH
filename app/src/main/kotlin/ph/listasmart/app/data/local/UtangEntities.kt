package ph.listasmart.app.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "suki_customers")
data class SukiCustomerEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val name: String,
  val phoneNumber: String = "",
  val note: String = "",
  val creditLimitPhp: Double = 500.0,
  val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "utang_entries",
  foreignKeys = [
    ForeignKey(
      entity = SukiCustomerEntity::class,
      parentColumns = ["id"],
      childColumns = ["customerId"],
      onDelete = ForeignKey.CASCADE
    )
  ],
  indices = [Index("customerId")]
)
data class UtangEntryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val customerId: Long,
  val rawNote: String,
  val dueNote: String = "",
  val totalPhp: Double,
  val sourceMode: String,
  val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "utang_items",
  foreignKeys = [
    ForeignKey(
      entity = UtangEntryEntity::class,
      parentColumns = ["id"],
      childColumns = ["entryId"],
      onDelete = ForeignKey.CASCADE
    )
  ],
  indices = [Index("entryId")]
)
data class UtangItemEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val entryId: Long,
  val itemName: String,
  val quantity: Int,
  val unitPricePhp: Double,
  val subtotalPhp: Double,
  val priceEstimated: Boolean = false
)

@Entity(
  tableName = "payment_records",
  foreignKeys = [
    ForeignKey(
      entity = SukiCustomerEntity::class,
      parentColumns = ["id"],
      childColumns = ["customerId"],
      onDelete = ForeignKey.CASCADE
    )
  ],
  indices = [Index("customerId")]
)
data class PaymentRecordEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val customerId: Long,
  val amountPhp: Double,
  val note: String = "",
  val paidAtMillis: Long = System.currentTimeMillis()
)

data class UtangEntryWithItems(
  @Embedded val entry: UtangEntryEntity,
  @Relation(
    parentColumn = "id",
    entityColumn = "entryId"
  )
  val items: List<UtangItemEntity>
)

data class SukiLedger(
  @Embedded val customer: SukiCustomerEntity,
  @Relation(
    entity = UtangEntryEntity::class,
    parentColumn = "id",
    entityColumn = "customerId"
  )
  val entries: List<UtangEntryWithItems>,
  @Relation(
    parentColumn = "id",
    entityColumn = "customerId"
  )
  val payments: List<PaymentRecordEntity>
) {
  val totalUtangPhp: Double
    get() = entries.sumOf { it.entry.totalPhp }

  val totalPaidPhp: Double
    get() = payments.sumOf { it.amountPhp }

  val balancePhp: Double
    get() = (totalUtangPhp - totalPaidPhp).coerceAtLeast(0.0)

  val isSettled: Boolean
    get() = balancePhp <= 0.01

  val isOverLimit: Boolean
    get() = !isSettled && balancePhp >= customer.creditLimitPhp

  val totalProductCount: Int
    get() = entries.sumOf { it.items.sumOf { item -> item.quantity } }

  val latestActivityMillis: Long
    get() {
      val maxEntry = entries.maxOfOrNull { it.entry.createdAtMillis } ?: 0L
      val maxPayment = payments.maxOfOrNull { it.paidAtMillis } ?: 0L
      return maxOf(maxEntry, maxPayment, customer.createdAtMillis)
    }

  val latestDueNote: String
    get() = entries
      .sortedByDescending { it.entry.createdAtMillis }
      .firstOrNull { it.entry.dueNote.isNotBlank() }
      ?.entry?.dueNote.orEmpty()
}
