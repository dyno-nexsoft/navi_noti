package com.dyno.navi_noti.ui.screens

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.annotation.StringRes
import com.dyno.navi_noti.R
import com.dyno.navi_noti.service.GoogleMapsNotificationListenerService
import com.dyno.navi_noti.service.NavigationNotificationManager

/// Các màn hình hệ thống / ứng dụng ngoài mà màn hình chính mở ra

internal fun Context.openGoogleMaps() {
    val intent = packageManager.getLaunchIntentForPackage(
        GoogleMapsNotificationListenerService.GOOGLE_MAPS_PACKAGE
    ) ?: return
    launch(intent)
}

/// Android 11+ mở thẳng công tắc của app; máy không có màn đó thì về danh sách chung.
/// Trả về false khi máy không có cài đặt Truy cập thông báo (vd Android Go) để UI báo cho người dùng.
internal fun Context.openListenerSettings(): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val component = ComponentName(this, GoogleMapsNotificationListenerService::class.java)
        val detail = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
            .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, component.flattenToString())
        if (launch(detail)) return true
    }
    return launch(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
}

internal fun Context.openAppNotificationSettings() {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
    if (!launch(intent)) openAppDetails()
}

/// Cài đặt riêng của kênh chỉ đường, nơi người dùng bật lại hoặc đổi kênh từ "Im lặng" về "Cảnh báo"
internal fun Context.openNavigationChannelSettings() {
    val intent = Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        .putExtra(Settings.EXTRA_CHANNEL_ID, NavigationNotificationManager.CHANNEL_ID)
    if (!launch(intent)) openAppNotificationSettings()
}

/// Danh sách tối ưu pin của hệ thống. Không dùng ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS vì quyền
/// REQUEST_IGNORE_BATTERY_OPTIMIZATIONS bị Google Play giới hạn cho một số loại app.
internal fun Context.openBatterySettings() {
    if (!launch(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))) openAppDetails()
}

private fun Context.openAppDetails() {
    launch(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
}

internal fun Context.openUrl(url: String) {
    launch(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
}

internal fun Context.shareText(text: String, chooserTitle: String) {
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_SUBJECT, "Navi Noti diagnostics")
        .putExtra(Intent.EXTRA_TEXT, text)
    launch(Intent.createChooser(send, chooserTitle))
}

/// Hãng có cài đặt chạy nền riêng (Tự khởi chạy, Ứng dụng ngủ...) mà miễn tối ưu pin của Android không bao gồm
internal fun hasOemBackgroundSettings(manufacturer: String = Build.MANUFACTURER): Boolean =
    oemBackgroundHintRes(manufacturer) != R.string.oem_hint_generic

/// Hướng dẫn tắt tối ưu pin đặc thù theo hãng (các hãng tắt app nền mạnh tay nhất)
@StringRes
internal fun oemBackgroundHintRes(manufacturer: String = Build.MANUFACTURER): Int =
    when (oemSlug(manufacturer)) {
        "xiaomi" -> R.string.oem_hint_xiaomi
        "samsung" -> R.string.oem_hint_samsung
        "oppo", "realme", "oneplus" -> R.string.oem_hint_coloros
        "huawei", "honor" -> R.string.oem_hint_huawei
        else -> R.string.oem_hint_generic
    }

internal fun backgroundGuideUrl(manufacturer: String = Build.MANUFACTURER): String =
    "https://dontkillmyapp.com/" + (oemSlug(manufacturer) ?: "")

private fun oemSlug(manufacturer: String): String? = when (val name = manufacturer.lowercase()) {
    "xiaomi", "redmi", "poco" -> "xiaomi"
    "samsung", "oppo", "realme", "oneplus", "huawei", "honor", "vivo", "asus", "motorola", "nokia", "sony" -> name
    else -> null
}

/// LocalContext có thể là context đã đổi ngôn ngữ (không phải Activity) nên cần NEW_TASK
private fun Context.launch(intent: Intent): Boolean =
    runCatching { startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
