package ph.listasmart.app

import android.app.Application
import ph.listasmart.app.data.ListaSmartRepository
import ph.listasmart.app.data.local.ListaSmartDatabase
import ph.listasmart.app.data.preferences.ListaPreferencesRepository

class ListaSmartApp : Application() {
  lateinit var repository: ListaSmartRepository
    private set

  override fun onCreate() {
    super.onCreate()
    val db = ListaSmartDatabase.getInstance(this)
    val prefs = ListaPreferencesRepository(this)
    repository = ListaSmartRepository(
      utangDao = db.utangDao(),
      preferences = prefs
    )
  }
}
