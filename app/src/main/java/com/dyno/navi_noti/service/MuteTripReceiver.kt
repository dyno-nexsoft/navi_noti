package com.dyno.navi_noti.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dyno.navi_noti.appContainer

/// Nhận nút "Im lặng chuyến này" / "Bật rung lại" trên notification.
/// Dùng instance chung từ AppContainer nên vẫn hoạt động khi tiến trình vừa được hệ thống tạo lại.
class MuteTripReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_TOGGLE_MUTE) return
        val container = context.appContainer
        val muted = !container.navigationRepository.isTripMuted.value
        container.notificationManager.setTripMuted(muted)
    }

    companion object {
        const val ACTION_TOGGLE_MUTE = "com.dyno.navi_noti.action.TOGGLE_MUTE"
    }
}
