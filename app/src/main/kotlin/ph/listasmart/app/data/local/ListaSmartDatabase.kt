package ph.listasmart.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [
    SukiCustomerEntity::class,
    UtangEntryEntity::class,
    UtangItemEntity::class,
    PaymentRecordEntity::class
  ],
  version = 2,
  exportSchema = false
)
abstract class ListaSmartDatabase : RoomDatabase() {
  abstract fun utangDao(): UtangDao

  companion object {
    @Volatile
    private var INSTANCE: ListaSmartDatabase? = null

    fun getInstance(context: Context): ListaSmartDatabase =
      INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          ListaSmartDatabase::class.java,
          "listasmart_ph.db"
        ).fallbackToDestructiveMigration(dropAllTables = true)
          .build()
          .also { INSTANCE = it }
      }
  }
}
