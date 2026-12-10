package com.dyno.navi_noti.service

import android.app.Notification
import android.content.ComponentName
import android.os.Build
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.dyno.navi_noti.appContainer
import com.dyno.navi_noti.data.diagnostics.MapsNotificationSample
import com.dyno.navi_noti.data.model.ManeuverType
import com.dyno.navi_noti.data.model.NavigationState
import com.dyno.navi_noti.data.model.NavigationStep
import com.dyno.navi_noti.service.parser.GoogleMapsNotificationParser

/// Dịch vụ hệ thống lắng nghe thông báo điều hướng từ Google Maps.
/// Trạng thái dùng chung nằm trong AppContainer; service chỉ chuyển sự kiện hệ thống thành cập nhật trạng thái.
class GoogleMapsNotificationListenerService : NotificationListenerService() {

    private val container by lazy { appContainer }
    private val repository get() = container.navigationRepository
    private val notifications get() = container.notificationManager
    private var arrivalReceived = false

    override fun onListenerConnected() {
        super.onListenerConnected()
        repository.setServiceConnected(true)
        resyncWithActiveNotifications()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        repository.setServiceConnected(false)
        // Không còn nhận cập nhật nữa: gỡ notification để đồng hồ không giữ chỉ dẫn đã cũ
        if (!repository.isSimulatorRunning.value) endTrip(NavigationState.IDLE)
        // Hệ thống/OEM có thể ngắt listener; xin bind lại (bị bỏ qua nếu người dùng đã thu hồi quyền)
        requestRebind(ComponentName(this, GoogleMapsNotificationListenerService::class.java))
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn?.packageName == GOOGLE_MAPS_PACKAGE && Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, "Maps notification id=${sbn.id} category=${sbn.notification?.category} ongoing=${sbn.isOngoing}")
        }
        if (sbn == null || !sbn.isMapsNavigation()) return
        if (repository.isSimulatorRunning.value) return // Ưu tiên chế độ mô phỏng nếu đang bật
        handleMapsNavigation(sbn)
    }

    override fun onNotificationRemoved(
        sbn: StatusBarNotification,
        rankingMap: RankingMap,
        reason: Int
    ) {
        super.onNotificationRemoved(sbn, rankingMap, reason)

        if (sbn.packageName == packageName &&
            sbn.id == NavigationNotificationManager.NOTIFICATION_ID &&
            isUserDismissal(reason)
        ) {
            val currentStep = repository.currentStep.value
            if (repository.currentState.value.shouldShowNotification && currentStep != null) {
                notifications.restoreNotification(currentStep)
            }
            return
        }

        // Gỡ tin cảnh báo của Maps (tắc đường, ngập...) không có nghĩa là kết thúc hành trình
        if (!sbn.isMapsNavigation()) return
        if (repository.isSimulatorRunning.value) return
        // Maps gỡ notification dẫn đường thì gỡ luôn bản trên đồng hồ để tránh thông tin cũ
        endTrip(NavigationState.COMPLETED)
    }

    /// Tiến trình có thể bị kill giữa chuyến: notification của app vẫn còn trên đồng hồ nhưng trạng thái
    /// trong RAM đã mất. Khi kết nối lại, đọc notification Maps đang hiển thị để khôi phục, hoặc dọn
    /// notification cũ nếu chuyến đã kết thúc trong lúc app không chạy.
    private fun resyncWithActiveNotifications() {
        if (repository.isSimulatorRunning.value) return
        val active = runCatching { activeNotifications?.toList() }.getOrNull().orEmpty()
        val mapsNavigation = active.filter { it.isMapsNavigation() }.maxByOrNull { it.postTime }
        if (mapsNavigation != null) {
            handleMapsNavigation(mapsNavigation)
        } else {
            endTrip(NavigationState.IDLE)
        }
    }

    private fun handleMapsNavigation(sbn: StatusBarNotification) {
        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return
        if (Log.isLoggable(TAG, Log.DEBUG)) logExtras(extras)

        val title = extras.text(Notification.EXTRA_TITLE)
        val text = extras.text(Notification.EXTRA_TEXT)
        val subText = extras.text(Notification.EXTRA_SUB_TEXT)
        val additionalTexts = extras.additionalTexts()

        val textStep = GoogleMapsNotificationParser.parse(title, text, subText, additionalTexts) ?: return
        val iconReader = container.iconReader
        val iconReading = iconReader.read(notification)
        var iconManeuver: ManeuverType? = null
        val parsedStep = when {
            textStep.maneuver.isTurn -> textStep.also { iconReader.learn(iconReading, it.maneuver) }
            textStep.isDestination -> textStep
            else -> {
                iconManeuver = iconReader.resolve(iconReading)
                GoogleMapsNotificationParser.parse(title, text, subText, additionalTexts, iconManeuver) ?: textStep
            }
        }
        recordDiagnostics(title, text, subText, additionalTexts, iconManeuver, parsedStep)

        if (arrivalReceived && !parsedStep.isDestination) return
        if (parsedStep.isDestination) arrivalReceived = true
        notifications.showOrUpdateNotification(parsedStep, iconReader.lastArrowBitmap)
        repository.updateStep(parsedStep)
    }

    private fun endTrip(state: NavigationState) {
        arrivalReceived = false
        notifications.dismissNotification()
        repository.setState(state)
    }

    private fun recordDiagnostics(
        title: String?,
        text: String?,
        subText: String?,
        additionalTexts: List<String>,
        iconManeuver: ManeuverType?,
        result: NavigationStep
    ) {
        if (!container.preferences.diagnosticsEnabled.value) return
        container.diagnostics.record(
            MapsNotificationSample(
                header = "Android ${Build.VERSION.RELEASE} · Maps ${mapsVersion()} · ${java.util.Locale.getDefault().toLanguageTag()}",
                title = title,
                text = text,
                subText = subText,
                extras = additionalTexts,
                iconManeuver = iconManeuver,
                expected = MapsNotificationSample.Expectation.of(result)
            )
        )
    }

    private fun mapsVersion(): String = runCatching {
        packageManager.getPackageInfo(GOOGLE_MAPS_PACKAGE, 0).versionName
    }.getOrNull() ?: "?"

    private fun Bundle.text(key: String): String? = getCharSequence(key)?.toString()

    private fun Bundle.additionalTexts(): List<String> = buildList {
        // Live Update (Android 16): chip status bar hiển thị shortCriticalText, thường là khoảng cách
        addNotBlank(text(EXTRA_SHORT_CRITICAL_TEXT))
        addNotBlank(text(Notification.EXTRA_TITLE_BIG))
        addNotBlank(text(Notification.EXTRA_BIG_TEXT))
        addNotBlank(text(Notification.EXTRA_INFO_TEXT))
        addNotBlank(text(Notification.EXTRA_SUMMARY_TEXT))
        getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.forEach { addNotBlank(it?.toString()) }
    }

    /// Bật bằng `adb shell setprop log.tag.NaviNoti DEBUG` để xem cấu trúc notification Maps trên máy thật
    @Suppress("DEPRECATION")
    private fun logExtras(extras: Bundle) {
        val dump = extras.keySet().sorted().joinToString("\n") { key -> "  $key = ${extras.get(key)}" }
        Log.d(TAG, "Maps notification extras:\n$dump")
    }

    /// Maps còn đăng tin cảnh báo (tắc đường, ngập...) cùng package.
    /// Notification dẫn đường là ongoing (foreground service) và category navigation nếu có khai báo.
    private fun StatusBarNotification.isMapsNavigation(): Boolean {
        if (packageName != GOOGLE_MAPS_PACKAGE || !isOngoing) return false
        val category = notification?.category ?: return true
        return category == Notification.CATEGORY_NAVIGATION
    }

    private fun MutableList<String>.addNotBlank(value: String?) {
        if (!value.isNullOrBlank()) add(value)
    }

    private fun isUserDismissal(reason: Int): Boolean =
        reason == REASON_CANCEL || reason == REASON_CANCEL_ALL

    companion object {
        const val GOOGLE_MAPS_PACKAGE = "com.google.android.apps.maps"
        private const val TAG = "NaviNoti"
        /// Notification.EXTRA_SHORT_CRITICAL_TEXT (API 36), dùng chuỗi để chạy được trên máy cũ
        private const val EXTRA_SHORT_CRITICAL_TEXT = "android.shortCriticalText"
    }
}
