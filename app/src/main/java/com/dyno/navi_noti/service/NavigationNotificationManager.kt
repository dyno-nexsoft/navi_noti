package com.dyno.navi_noti.service

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.util.Log
import androidx.annotation.MainThread
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.dyno.navi_noti.MainActivity
import com.dyno.navi_noti.R
import com.dyno.navi_noti.data.model.NavigationStep
import com.dyno.navi_noti.data.model.NotificationFormatter
import com.dyno.navi_noti.data.preference.PreferencesManager
import com.dyno.navi_noti.data.repository.NavigationRepository
import com.dyno.navi_noti.util.withAppLanguage

/// Xuất bản và cập nhật notification điều hướng duy nhất (đồng bộ sang đồng hồ).
/// Một instance cho cả tiến trình (AppContainer); mọi lời gọi chạy trên main thread
/// (callback của NotificationListenerService, BroadcastReceiver và simulator đều ở main).
class NavigationNotificationManager(
    private val context: Context,
    private val preferences: PreferencesManager,
    private val repository: NavigationRepository
) {

    private val notificationManager = NotificationManagerCompat.from(context)
    // Đọc cấu hình mỗi lần quyết định để thay đổi trong Cài đặt có hiệu lực ngay giữa hành trình
    private val alertPolicy = NavigationAlertPolicy(settings = { preferences.alertSettings })
    private var lastPostedStep: NavigationStep? = null
    private var lastArrowIcon: Bitmap? = null

    init {
        createNotificationChannel()
    }

    /// Channel độ ưu tiên cao để đồng hồ nhận và rung (minSdk 28 nên luôn có channel)
    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notification_channel_desc)
            enableVibration(true)
            setShowBadge(true)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
        }
        context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
    }

    /// Xuất bản hoặc cập nhật notification điều hướng.
    /// [arrowIcon] là mũi tên gốc của Google Maps, chuyển tiếp để đồng hồ hiển thị đúng hướng rẽ
    fun showOrUpdateNotification(step: NavigationStep, arrowIcon: Bitmap? = null) {
        // Policy vẫn chạy khi im lặng để các mốc đã qua không rung bù lúc bật lại
        val shouldAlert = alertPolicy.shouldAlert(step) && !repository.isTripMuted.value
        if (shouldAlert && Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, "VIBRATE ${step.maneuver} ${step.distanceText.orEmpty()} ${step.streetName.orEmpty()}")
        }
        if (!shouldAlert && step == lastPostedStep && isSameArrow(arrowIcon, lastArrowIcon)) return
        lastArrowIcon = arrowIcon
        postNotification(step, silent = !shouldAlert)
    }

    /// Bitmap.sameAs() mang @WorkerThread vì so từng pixel; ở đây cả hai là ảnh 96x96 do
    /// ManeuverIconReader vẽ ra nên so trên main thread không đáng kể.
    @MainThread
    @SuppressLint("ThreadConstraint")
    private fun isSameArrow(current: Bitmap?, previous: Bitmap?): Boolean =
        current?.sameAs(previous) != false

    /// Khôi phục notification đã bị người dùng xóa khi hành trình vẫn đang diễn ra
    fun restoreNotification(step: NavigationStep) {
        postNotification(step, silent = true)
    }

    /// Bật/tắt "Im lặng chuyến này" từ app hoặc từ nút trên notification, rồi vẽ lại nút ngay
    fun setTripMuted(muted: Boolean) {
        repository.setTripMuted(muted)
        repository.currentStep.value?.let(::restoreNotification)
    }

    /// Xóa notification khi hành trình tạm dừng/kết thúc và quên mọi mốc rung của chuyến cũ
    fun dismissNotification() {
        notificationManager.cancel(NOTIFICATION_ID)
        alertPolicy.reset()
        lastPostedStep = null
        lastArrowIcon = null
    }

    private fun postNotification(step: NavigationStep, silent: Boolean) {
        val notificationContext = context.withAppLanguage(preferences.appLanguage.value)
        val text = NotificationFormatter.format(
            step,
            notificationContext,
            preferences.notificationStyle.value,
            preferences.notificationTemplate.value
        )

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(step.maneuver.iconRes)
            .setLargeIcon(lastArrowIcon)
            .setContentTitle(text.title)
            .setContentText(text.content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text.content))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pendingIntent)
            .setSubText(step.eta?.takeIf { preferences.showEta.value })
            .addAction(muteAction(notificationContext))
            .setOngoing(true)
            // Không dùng setOnlyAlertOnce(true): notification luôn đang hiển thị (cùng ID) nên cờ này
            // chặn mọi lần rung 100 m / 30 m / đến nơi. Việc im lặng giữa các mốc do setSilent quyết định.
            .setOnlyAlertOnce(false)
            .setSilent(silent)
            .build()

        try {
            notificationManager.notify(NOTIFICATION_ID, notification)
            lastPostedStep = step
        } catch (_: SecurityException) {
            // Người dùng chưa cấp quyền POST_NOTIFICATIONS trên Android 13+; UI hiển thị hướng dẫn cấp quyền
        }
    }

    private fun muteAction(localizedContext: Context): NotificationCompat.Action {
        val intent = Intent(context, MuteTripReceiver::class.java)
            .setAction(MuteTripReceiver.ACTION_TOGGLE_MUTE)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            1,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val muted = repository.isTripMuted.value
        return NotificationCompat.Action.Builder(
            if (muted) R.drawable.ic_nav_notification else R.drawable.ic_nav_waiting,
            localizedContext.getString(if (muted) R.string.action_unmute_trip else R.string.action_mute_trip),
            pendingIntent
        ).build()
    }

    companion object {
        const val CHANNEL_ID = "navi_noti_watch_channel"
        const val NOTIFICATION_ID = 1001
        private const val TAG = "NaviNoti"
    }
}
