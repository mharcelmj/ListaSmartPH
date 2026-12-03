package ph.listasmart.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ph.listasmart.app.data.model.ReminderLanguage
import ph.listasmart.app.data.model.StoreSettings

private val Context.listaDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "listasmart_store_prefs"
)

class ListaPreferencesRepository(private val context: Context) {

  private object Keys {
    val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    val STORE_NAME = stringPreferencesKey("store_name")
    val DEFAULT_CREDIT_LIMIT = doublePreferencesKey("default_credit_limit")
    val REMINDER_LANGUAGE = stringPreferencesKey("reminder_language")
    val DEMO_MODE_ENABLED = booleanPreferencesKey("demo_mode_enabled")
    val USER_API_KEY = stringPreferencesKey("user_api_key")
  }

  val settingsFlow: Flow<StoreSettings> = context.listaDataStore.data.map { prefs ->
    StoreSettings(
      onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
      storeName = prefs[Keys.STORE_NAME] ?: "Tindahan ni Nena",
      defaultCreditLimitPhp = prefs[Keys.DEFAULT_CREDIT_LIMIT] ?: 500.0,
      reminderLanguage = ReminderLanguage.fromName(
        prefs[Keys.REMINDER_LANGUAGE] ?: ReminderLanguage.TAGLISH.name
      ),
      demoModeEnabled = prefs[Keys.DEMO_MODE_ENABLED] ?: false,
      userApiKey = prefs[Keys.USER_API_KEY] ?: ""
    )
  }

  suspend fun saveStoreSettings(
    storeName: String,
    defaultCreditLimitPhp: Double,
    reminderLanguage: ReminderLanguage,
    markOnboardingComplete: Boolean = false
  ) {
    context.listaDataStore.edit { prefs ->
      prefs[Keys.STORE_NAME] = storeName.trim().ifBlank { "Tindahan ni Nena" }
      prefs[Keys.DEFAULT_CREDIT_LIMIT] = defaultCreditLimitPhp.coerceAtLeast(100.0)
      prefs[Keys.REMINDER_LANGUAGE] = reminderLanguage.name
      if (markOnboardingComplete) {
        prefs[Keys.ONBOARDING_COMPLETED] = true
      }
    }
  }

  suspend fun setDemoModeEnabled(enabled: Boolean) {
    context.listaDataStore.edit { prefs ->
      prefs[Keys.DEMO_MODE_ENABLED] = enabled
    }
  }

  suspend fun saveUserApiKey(apiKey: String) {
    context.listaDataStore.edit { prefs ->
      prefs[Keys.USER_API_KEY] = apiKey.trim().removeSurrounding("\"").removeSurrounding("'").trim()
    }
  }
}
