package ph.listasmart.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface UtangDao {
  @Transaction
  @Query("SELECT * FROM suki_customers ORDER BY name ASC")
  fun observeAllLedgers(): Flow<List<SukiLedger>>

  @Transaction
  @Query("SELECT * FROM suki_customers WHERE id = :customerId")
  fun observeLedger(customerId: Long): Flow<SukiLedger?>

  @Query("SELECT * FROM suki_customers WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name)) LIMIT 1")
  suspend fun findCustomerByName(name: String): SukiCustomerEntity?

  @Query("SELECT COUNT(*) FROM suki_customers")
  suspend fun countCustomers(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertCustomer(customer: SukiCustomerEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertEntry(entry: UtangEntryEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertItems(items: List<UtangItemEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPayment(payment: PaymentRecordEntity): Long

  @Query("UPDATE suki_customers SET phoneNumber = :phoneNumber WHERE id = :customerId")
  suspend fun updateCustomerPhone(customerId: Long, phoneNumber: String)

  @Transaction
  suspend fun saveParsedUtang(
    customerName: String,
    phoneNumber: String = "",
    defaultCreditLimitPhp: Double,
    rawNote: String,
    dueNote: String,
    totalPhp: Double,
    sourceMode: String,
    items: List<UtangItemEntity>,
    createdAtMillis: Long = System.currentTimeMillis()
  ): Long {
    val cleanName = customerName.trim().ifBlank { "Walk-in Suki" }
    val cleanPhone = phoneNumber.trim()
    val existing = findCustomerByName(cleanName)
    val customerId = if (existing != null) {
      if (cleanPhone.isNotBlank() && cleanPhone != existing.phoneNumber) {
        updateCustomerPhone(existing.id, cleanPhone)
      }
      existing.id
    } else {
      insertCustomer(
        SukiCustomerEntity(
          name = cleanName,
          phoneNumber = cleanPhone,
          creditLimitPhp = defaultCreditLimitPhp,
          createdAtMillis = createdAtMillis
        )
      )
    }
    val entryId = insertEntry(
      UtangEntryEntity(
        customerId = customerId,
        rawNote = rawNote,
        dueNote = dueNote.trim(),
        totalPhp = totalPhp,
        sourceMode = sourceMode,
        createdAtMillis = createdAtMillis
      )
    )
    insertItems(items.map { it.copy(entryId = entryId) })
    return customerId
  }

  @Query("DELETE FROM utang_entries WHERE id = :entryId")
  suspend fun deleteEntryById(entryId: Long)

  @Query("DELETE FROM payment_records WHERE id = :paymentId")
  suspend fun deletePaymentById(paymentId: Long)

  @Query("DELETE FROM suki_customers WHERE id = :customerId")
  suspend fun deleteCustomerById(customerId: Long)

  @Query("DELETE FROM suki_customers")
  suspend fun deleteAllCustomers()
}
