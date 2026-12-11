package com.dyno.navi_noti.ui.screens.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dyno.navi_noti.R

/// Trạng thái thiết lập gom lại để SetupCard không phải nhận một loạt cờ rời
data class SetupStatus(
    val isListenerGranted: Boolean,
    val isPostGranted: Boolean,
    /// Kênh chỉ đường còn bật và đủ mức rung; người dùng có thể tắt riêng kênh dù app vẫn được đăng thông báo
    val isChannelAlerting: Boolean,
    /// Đã cấp quyền nhưng listener không chạy một lúc (bị hệ thống/OEM tắt)
    val isListenerStalled: Boolean,
    val isBatteryUnrestricted: Boolean,
    /// Hãng có cài đặt chạy nền riêng mà API Android không kiểm tra được (Tự khởi chạy, Ứng dụng ngủ...)
    val hasOemBackgroundSettings: Boolean
) {
    val ready: Boolean
        get() = isListenerGranted && isPostGranted && isChannelAlerting && !isListenerStalled
}

data class SetupActions(
    val onRequestListenerAccess: () -> Unit,
    val onOpenNotificationSettings: () -> Unit,
    val onOpenChannelSettings: () -> Unit,
    val onOpenBatterySettings: () -> Unit,
    val onOpenBackgroundGuide: () -> Unit
)

/// Checklist quyền bắt buộc và khuyến nghị chạy nền; khi đủ chỉ còn một dòng xác nhận gọn
@Composable
fun SetupCard(status: SetupStatus, actions: SetupActions, oemHint: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (status.ready) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (status.ready) {
                SetupRow(done = true, title = stringResource(R.string.setup_ready))
            } else {
                RequiredRows(status, actions)
            }
            when {
                !status.isBatteryUnrestricted -> BackgroundRow(oemHint, actions)
                // Đã miễn tối ưu pin nhưng hãng còn công tắc riêng không đọc được: vẫn nhắc, không tính vào ready
                status.hasOemBackgroundSettings -> OemBackgroundRow(oemHint, actions)
            }
        }
    }
}

@Composable
private fun RequiredRows(status: SetupStatus, actions: SetupActions) {
    Text(
        text = stringResource(R.string.setup_title),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold
    )
    if (status.isListenerStalled) {
        SetupRow(
            done = false,
            title = stringResource(R.string.setup_stalled_title),
            description = stringResource(R.string.setup_stalled_desc),
            onAction = actions.onRequestListenerAccess
        )
    } else {
        SetupRow(
            done = status.isListenerGranted,
            title = stringResource(R.string.setup_listener_title),
            description = stringResource(R.string.setup_listener_desc) +
                if (status.isListenerGranted) "" else "\n" + stringResource(R.string.setup_restricted_hint),
            onAction = actions.onRequestListenerAccess
        )
    }
    SetupRow(
        done = status.isPostGranted,
        title = stringResource(R.string.setup_post_title),
        description = stringResource(R.string.setup_post_desc),
        onAction = actions.onOpenNotificationSettings
    )
    // Chỉ có ý nghĩa khi đã được đăng thông báo; nếu chưa, hàng trên đã hướng dẫn trước
    if (status.isPostGranted && !status.isChannelAlerting) {
        SetupRow(
            done = false,
            title = stringResource(R.string.setup_channel_title),
            description = stringResource(R.string.setup_channel_desc),
            onAction = actions.onOpenChannelSettings
        )
    }
}

@Composable
private fun BackgroundRow(oemHint: String, actions: SetupActions) {
    SetupRow(
        done = false,
        icon = Icons.Outlined.BatteryAlert,
        title = stringResource(R.string.setup_background_title),
        description = stringResource(R.string.setup_background_desc) + "\n" + oemHint,
        onAction = actions.onOpenBatterySettings,
        secondary = true
    )
    TextButton(onClick = actions.onOpenBackgroundGuide) {
        Text(stringResource(R.string.setup_background_more))
    }
}

@Composable
private fun OemBackgroundRow(oemHint: String, actions: SetupActions) {
    SetupRow(
        done = false,
        icon = Icons.Outlined.Info,
        title = stringResource(R.string.setup_oem_title),
        description = oemHint,
        secondary = true
    )
    TextButton(onClick = actions.onOpenBackgroundGuide) {
        Text(stringResource(R.string.setup_background_more))
    }
}

@Composable
private fun SetupRow(
    done: Boolean,
    title: String,
    description: String? = null,
    onAction: (() -> Unit)? = null,
    icon: ImageVector? = null,
    secondary: Boolean = false
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon ?: if (done) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
            contentDescription = null,
            tint = when {
                done -> MaterialTheme.colorScheme.primary
                secondary -> MaterialTheme.colorScheme.onSurfaceVariant
                else -> MaterialTheme.colorScheme.error
            }
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            description?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (!done && onAction != null) {
            val label = stringResource(R.string.setup_open_btn)
            if (secondary) {
                OutlinedButton(onClick = onAction) { Text(label) }
            } else {
                Button(onClick = onAction) { Text(label) }
            }
        }
    }
}
