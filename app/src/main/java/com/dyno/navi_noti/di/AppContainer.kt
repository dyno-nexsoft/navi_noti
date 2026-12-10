package com.dyno.navi_noti.di

import android.content.Context
import androidx.core.content.edit
import com.dyno.navi_noti.data.diagnostics.DiagnosticsLog
import com.dyno.navi_noti.data.preference.PreferencesManager
import com.dyno.navi_noti.data.repository.NavigationRepository
import com.dyno.navi_noti.data.simulator.SampleJourneySimulator
import com.dyno.navi_noti.service.NavigationNotificationManager
import com.dyno.navi_noti.service.icon.ManeuverIconReader
import com.dyno.navi_noti.util.AppLocales

/// DI thủ công: tạo và giữ một instance duy nhất cho mỗi thành phần dùng chung trong tiến trình.
/// App nhỏ (1 màn hình, 1 service) nên chưa cần Hilt; khi tách module có thể thay bằng Hilt mà không đổi API.
class AppContainer(context: Context) {

    private val appContext = context.applicationContext
    private val tripPrefs = appContext.getSharedPreferences(TRIP_PREFS_NAME, Context.MODE_PRIVATE)

    val preferences = PreferencesManager(appContext)

    val navigationRepository = NavigationRepository(
        initialMuted = restoreTripMuted(),
        onMutedChanged = { muted ->
            tripPrefs.edit {
                putBoolean(KEY_TRIP_MUTED, muted)
                putLong(KEY_TRIP_MUTED_AT, System.currentTimeMillis())
            }
        }
    )

    val diagnostics = DiagnosticsLog(isEnabled = { preferences.diagnosticsEnabled.value })

    val notificationManager = NavigationNotificationManager(appContext, preferences, navigationRepository)

    val iconReader: ManeuverIconReader by lazy { ManeuverIconReader(appContext) }

    val simulator: SampleJourneySimulator by lazy {
        SampleJourneySimulator(notificationManager, navigationRepository)
    }

    /// Android 13+: người dùng có thể đổi ngôn ngữ app trong Cài đặt hệ thống, lấy đó làm nguồn đúng
    fun syncAppLanguageFromSystem() {
        val systemChoice = AppLocales.read(appContext) ?: return
        if (!preferences.isAppLanguageSyncedToSystem) {
            // Lần đầu sau khi nâng cấp: đẩy lựa chọn cũ lên hệ thống thay vì để hệ thống ghi đè nó
            AppLocales.apply(appContext, preferences.appLanguage.value)
            preferences.markAppLanguageSynced()
            return
        }
        preferences.setAppLanguage(systemChoice, applyToSystem = false)
    }

    /// Chỉ khôi phục im lặng của chuyến vừa bị gián đoạn; cờ cũ quá lâu coi như chuyến đã kết thúc
    private fun restoreTripMuted(): Boolean {
        if (!tripPrefs.getBoolean(KEY_TRIP_MUTED, false)) return false
        val mutedAt = tripPrefs.getLong(KEY_TRIP_MUTED_AT, 0L)
        return System.currentTimeMillis() - mutedAt < TRIP_MUTE_MAX_AGE_MS
    }

    private companion object {
        const val TRIP_PREFS_NAME = "navi_noti_trip_state"
        const val KEY_TRIP_MUTED = "trip_muted"
        const val KEY_TRIP_MUTED_AT = "trip_muted_at"
        const val TRIP_MUTE_MAX_AGE_MS = 12 * 60 * 60 * 1000L
    }
}
