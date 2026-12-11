package com.dyno.navi_noti.ui

import android.app.Application
import android.app.NotificationManager
import android.content.ComponentName
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.service.notification.NotificationListenerService
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.AndroidViewModel
import com.dyno.navi_noti.BuildConfig
import com.dyno.navi_noti.appContainer
import com.dyno.navi_noti.data.model.AlertPreset
import com.dyno.navi_noti.data.model.AlertSettings
import com.dyno.navi_noti.data.model.AppLanguage
import com.dyno.navi_noti.data.model.NavigationState
import com.dyno.navi_noti.data.model.NavigationStep
import com.dyno.navi_noti.data.model.NotificationStyle
import com.dyno.navi_noti.data.model.NotificationTemplate
import com.dyno.navi_noti.data.model.ThemeMode
import com.dyno.navi_noti.service.GoogleMapsNotificationListenerService
import com.dyno.navi_noti.service.NavigationNotificationManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/// ViewModel màn hình chính: chỉ đọc/ghi qua các instance dùng chung trong AppContainer
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val container = application.appContainer
    private val preferences = container.preferences
    private val repository = container.navigationRepository
    private val simulator = container.simulator
    private val notifications = container.notificationManager
    private val diagnostics = container.diagnostics

    val themeMode: StateFlow<ThemeMode> = preferences.themeMode
    val appLanguage: StateFlow<AppLanguage> = preferences.appLanguage
    val notificationStyle: StateFlow<NotificationStyle> = preferences.notificationStyle
    val notificationTemplate: StateFlow<NotificationTemplate> = preferences.notificationTemplate
    val alertPreset: StateFlow<AlertPreset> = preferences.alertPreset
    val customAlertSettings: StateFlow<AlertSettings> = preferences.customAlertSettings
    val showEta: StateFlow<Boolean> = preferences.showEta
    val diagnosticsEnabled: StateFlow<Boolean> = preferences.diagnosticsEnabled
    val diagnosticsCount: StateFlow<Int> = diagnostics.size

    val currentState: StateFlow<NavigationState> = repository.currentState
    val currentStep: StateFlow<NavigationStep?> = repository.currentStep
    val isTripMuted: StateFlow<Boolean> = repository.isTripMuted
    val isSimulatorRunning: StateFlow<Boolean> = repository.isSimulatorRunning
    val isServiceConnected: StateFlow<Boolean> = repository.isServiceConnected

    private val _isNotificationListenerGranted = MutableStateFlow(false)
    val isNotificationListenerGranted: StateFlow<Boolean> = _isNotificationListenerGranted.asStateFlow()

    private val _isPostNotificationGranted = MutableStateFlow(true)
    val isPostNotificationGranted: StateFlow<Boolean> = _isPostNotificationGranted.asStateFlow()

    private val _isChannelAlerting = MutableStateFlow(true)
    /// Kênh chỉ đường chưa bị tắt hay hạ xuống im lặng; nếu có, đồng hồ không rung dù app vẫn đăng thông báo
    val isChannelAlerting: StateFlow<Boolean> = _isChannelAlerting.asStateFlow()

    private val _isBatteryUnrestricted = MutableStateFlow(true)
    /// App đã được miễn tối ưu pin; nếu chưa, hệ thống/OEM dễ tắt listener giữa chuyến
    val isBatteryUnrestricted: StateFlow<Boolean> = _isBatteryUnrestricted.asStateFlow()

    init {
        checkPermission()
    }

    fun setThemeMode(mode: ThemeMode) = preferences.setThemeMode(mode)
    fun setAppLanguage(lang: AppLanguage) = preferences.setAppLanguage(lang)
    fun setNotificationStyle(style: NotificationStyle) = preferences.setNotificationStyle(style)
    fun setAlertPreset(preset: AlertPreset) = preferences.setAlertPreset(preset)
    fun setCustomAlertSettings(settings: AlertSettings) = preferences.setCustomAlertSettings(settings)
    fun setNotificationTemplate(template: NotificationTemplate) = preferences.setNotificationTemplate(template)
    fun setShowEta(show: Boolean) = preferences.setShowEta(show)

    /// Đổi cả trạng thái lẫn nút trên notification đang hiển thị
    fun setTripMuted(muted: Boolean) = notifications.setTripMuted(muted)

    fun setDiagnosticsEnabled(enabled: Boolean) {
        preferences.setDiagnosticsEnabled(enabled)
        if (!enabled) diagnostics.clear()
    }

    fun clearDiagnostics() = diagnostics.clear()

    /// Văn bản log chẩn đoán để người dùng tự chia sẻ khi báo lỗi
    fun exportDiagnostics(): String = diagnostics.export(
        "Navi Noti ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · " +
            "${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE}"
    )

    /// Kiểm tra quyền đọc thông báo, quyền đăng thông báo, mức kênh chỉ đường và trạng thái tối ưu pin
    fun checkPermission() {
        val context = getApplication<Application>()
        val component = ComponentName(context, GoogleMapsNotificationListenerService::class.java)
        val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
        val isGranted = flat?.split(":")?.any {
            ComponentName.unflattenFromString(it)?.packageName == context.packageName
        } == true
        _isNotificationListenerGranted.value = isGranted
        val notificationManager = NotificationManagerCompat.from(context)
        _isPostNotificationGranted.value = notificationManager.areNotificationsEnabled()
        // Chưa có kênh (chưa tạo) thì coi là ổn: kênh luôn được tạo với IMPORTANCE_HIGH
        val importance = notificationManager
            .getNotificationChannel(NavigationNotificationManager.CHANNEL_ID)?.importance
        _isChannelAlerting.value = importance == null || importance >= NotificationManager.IMPORTANCE_DEFAULT
        _isBatteryUnrestricted.value = context.getSystemService(PowerManager::class.java)
            ?.isIgnoringBatteryOptimizations(context.packageName) != false

        // Đã cấp quyền nhưng listener không chạy (bị OEM tắt, vừa cập nhật app): xin hệ thống bind lại
        if (isGranted && !repository.isServiceConnected.value) {
            runCatching { NotificationListenerService.requestRebind(component) }
        }
    }

    fun startSimulation() = simulator.startSimulation()

    fun stopSimulation() = simulator.stopSimulation()

    override fun onCleared() {
        super.onCleared()
        simulator.stopSimulation()
    }
}
