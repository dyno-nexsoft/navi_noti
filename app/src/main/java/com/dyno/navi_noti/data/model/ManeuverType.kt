package com.dyno.navi_noti.data.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.dyno.navi_noti.R
import com.dyno.navi_noti.data.locale.MapsPhrasebook

/// Loại thao tác rẽ hoặc chuyển hướng trong lộ trình điều hướng
enum class ManeuverType(
    val defaultActionName: String,
    @get:DrawableRes val iconRes: Int,
    val notificationArrow: String?,
    @get:StringRes val titleRes: Int?
) {
    TURN_LEFT("Rẽ trái", R.drawable.ic_nav_turn_left, "←", R.string.action_turn_left),
    TURN_RIGHT("Rẽ phải", R.drawable.ic_nav_turn_right, "→", R.string.action_turn_right),
    SLIGHT_LEFT("Chếch trái", R.drawable.ic_nav_turn_left, "↖", R.string.action_slight_left),
    SLIGHT_RIGHT("Chếch phải", R.drawable.ic_nav_turn_right, "↗", R.string.action_slight_right),
    SHARP_LEFT("Rẽ gắt trái", R.drawable.ic_nav_turn_left, "↙", R.string.action_sharp_left),
    SHARP_RIGHT("Rẽ gắt phải", R.drawable.ic_nav_turn_right, "↘", R.string.action_sharp_right),
    KEEP_LEFT("Đi bên trái", R.drawable.ic_nav_turn_left, "↖", R.string.action_keep_left),
    KEEP_RIGHT("Đi bên phải", R.drawable.ic_nav_turn_right, "↗", R.string.action_keep_right),
    U_TURN("Quay đầu", R.drawable.ic_nav_turn_left, "↶", R.string.action_u_turn),
    STRAIGHT("Đi thẳng", R.drawable.ic_nav_straight, "↑", R.string.action_straight),
    ROUNDABOUT("Đi theo lối ra", R.drawable.ic_nav_roundabout, "↻", R.string.action_roundabout),
    DESTINATION("Điểm đến", R.drawable.ic_nav_destination, "◎", R.string.action_destination),
    WAITING("Đang chờ hướng dẫn", R.drawable.ic_nav_waiting, "…", R.string.action_waiting),
    UNKNOWN("Tiếp tục theo lộ trình", R.drawable.ic_nav_notification, null, null);

    /// Thao tác có hướng rõ ràng (rẽ/quay đầu/vòng xoay), khác với đi thẳng hoặc không xác định
    val isTurn: Boolean
        get() = this != STRAIGHT && this != DESTINATION && this != WAITING && this != UNKNOWN

    companion object {
        /// Xác định loại thao tác từ câu hướng dẫn, theo từ khoá của mọi ngôn ngữ trong MapsPhrasebook.
        /// Thứ tự xét đi từ cụ thể đến chung để "chếch trái" không bị nhận thành "rẽ trái".
        fun fromText(text: String): ManeuverType {
            val lower = text.lowercase()
            return MapsPhrasebook.maneuverMatchOrder.firstOrNull { type ->
                MapsPhrasebook.keywordsFor(type).any(lower::contains)
            } ?: UNKNOWN
        }
    }
}
