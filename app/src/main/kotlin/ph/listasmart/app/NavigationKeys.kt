package ph.listasmart.app

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable data object DashboardKey : NavKey
@Serializable data object QuickUtangKey : NavKey
@Serializable data object HistoryKey : NavKey
@Serializable data object SettingsKey : NavKey
@Serializable data class SukiDetailKey(val customerId: Long) : NavKey
