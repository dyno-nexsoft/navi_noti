package com.dyno.navi_noti.ui.screens.components

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties
import com.dyno.navi_noti.R

/// Công bố rõ ràng trước khi đưa người dùng tới cài đặt Truy cập thông báo (yêu cầu của Google Play về
/// dữ liệu nhạy cảm). Chỉ nút Đồng ý mới mở cài đặt; chạm ra ngoài hay nút Back không được coi là đồng ý.
@Composable
fun ListenerDisclosureDialog(onAccept: () -> Unit, onDecline: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDecline,
        properties = DialogProperties(dismissOnClickOutside = false),
        icon = { Icon(Icons.Outlined.NotificationsActive, contentDescription = null) },
        title = { Text(stringResource(R.string.disclosure_title)) },
        text = {
            Text(
                text = stringResource(R.string.disclosure_body),
                modifier = Modifier.verticalScroll(rememberScrollState())
            )
        },
        confirmButton = {
            TextButton(onClick = onAccept) { Text(stringResource(R.string.disclosure_accept)) }
        },
        dismissButton = {
            TextButton(onClick = onDecline) { Text(stringResource(R.string.disclosure_decline)) }
        }
    )
}
