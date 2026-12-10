package com.dyno.navi_noti.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.annotation.StringRes
import com.dyno.navi_noti.R
import com.dyno.navi_noti.service.GoogleMapsNotificationListenerService

/// Các màn hình hệ thống / ứng dụng ngoài mà màn hình chính mở ra

internal fun Context.openGoogleMaps() {
    val intent = packageManager.getLaunchIntentForPackage(
        GoogleMapsNotificationListenerService.GOOGLE_MAPS_PACKAGE
    ) ?: return
    launch(intent)
}

internal fun Context.openListenerSettings() {
    launch(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
}

internal fun Context.openAppNotificationSettings() {
    launch(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
    )
}

/// Danh sách tối ưu pin của hệ thống. Không dùng ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS vì quyền
/// REQUEST_IGNORE_BATTERY_OPTIMIZATIONS bị Google Play giới hạn cho một số loại app.
internal fun Context.openBatterySettings() {
    if (!launch(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))) {
        launch(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
    }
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
