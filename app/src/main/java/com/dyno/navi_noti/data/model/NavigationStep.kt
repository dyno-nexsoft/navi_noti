package com.dyno.navi_noti.data.model

import android.content.Context
import com.dyno.navi_noti.R

/// Dữ liệu biểu diễn một bước điều hướng được tinh chỉnh để đọc tối ưu trên đồng hồ
data class NavigationStep(
    val action: String,
    val distanceText: String? = null,
    val streetName: String? = null,
    val distanceMeters: Int? = null,
    val maneuver: ManeuverType = ManeuverType.fromText(action),
    val isApproaching: Boolean = false,
    val isWaiting: Boolean = false,
    val isDestination: Boolean = false,
    /// Dòng ETA của Maps ("3 min · 900 m · 11:36 PM"), hiển thị phụ trên đồng hồ
    val eta: String? = null
) {
    /// Định dạng tiêu đề theo ngôn ngữ hệ thống hoặc ngữ cảnh ứng dụng
    fun formatTitle(context: Context): String = when {
        isDestination -> context.getString(R.string.action_arrived)
        isWaiting -> context.getString(R.string.action_waiting)
        // Vòng xoay giữ nguyên câu của Maps khi có số lối ra ("Đi theo lối ra thứ 2")
        maneuver == ManeuverType.ROUNDABOUT && action != maneuver.defaultActionName -> action
        else -> maneuver.titleRes?.let(context::getString) ?: action
    }

    /// Định dạng nội dung thông báo đa ngôn ngữ ngắn gọn cho đồng hồ
    fun formatContent(context: Context): String {
        if (isWaiting) return context.getString(R.string.content_waiting)
        if (isDestination) return context.getString(R.string.content_arrived)

        val cleanStreet = streetName?.takeIf(String::isNotBlank)
        val cleanDistance = distanceText?.takeIf(String::isNotBlank)
        val hasAction = maneuver != ManeuverType.UNKNOWN

        // Sắp tới đích: tên đường chính là tên điểm đến, không ghép "rẽ vào"
        if (maneuver == ManeuverType.DESTINATION && cleanStreet != null) {
            return cleanDistance?.let { context.getString(R.string.content_remaining, it, cleanStreet) }
                ?: cleanStreet
        }

        if (cleanStreet != null && hasAction) {
            val actionText = formatTitle(context)
            return when {
                maneuver == ManeuverType.STRAIGHT ->
                    cleanDistance?.let {
                        context.getString(
                            R.string.content_remaining_straight_street,
                            it,
                            actionText,
                            cleanStreet
                        )
                    } ?: context.getString(R.string.content_straight_street, actionText, cleanStreet)
                cleanDistance != null ->
                    context.getString(
                        R.string.content_remaining_action_street,
                        cleanDistance,
                        actionText,
                        cleanStreet
                    )
                else -> context.getString(R.string.content_action_street, actionText, cleanStreet)
            }
        }

        return when {
            cleanDistance != null && hasAction ->
                context.getString(R.string.content_remaining_action, cleanDistance, formatTitle(context))
            cleanDistance != null && cleanStreet != null ->
                context.getString(R.string.content_remaining, cleanDistance, cleanStreet)
            cleanDistance != null ->
                context.getString(R.string.content_remaining_no_street, cleanDistance)
            isApproaching && cleanStreet != null ->
                context.getString(R.string.content_approaching, cleanStreet)
            isApproaching -> context.getString(R.string.content_approaching_no_street)
            cleanStreet != null -> cleanStreet
            // action có thể là tên thao tác tiếng Việt mặc định; dùng chuỗi theo ngôn ngữ app
            hasAction -> formatTitle(context)
            else -> action
        }
    }

    /// Tiêu đề mặc định (phục vụ fallback hoặc unit test không cần context)
    val formattedTitle: String
        get() = when {
            isDestination -> "Đã đến nơi"
            isWaiting -> "Đang chờ hướng dẫn"
            else -> action
        }

    /// Nội dung mặc định (phục vụ fallback hoặc unit test không cần context)
    val formattedContent: String
        get() {
            if (isWaiting) return "Đang cập nhật lộ trình tiếp theo…"
            if (isDestination) {
                return streetName?.let { "Điểm đến: $it" } ?: "Bạn đã đến đích an toàn"
            }

            val prefix = when {
                !distanceText.isNullOrBlank() -> "Còn $distanceText"
                isApproaching -> "Đang đến điểm rẽ"
                else -> null
            }
            val cleanStreet = streetName?.takeIf { it.isNotBlank() }
            val displayAction = if (maneuver == ManeuverType.ROUNDABOUT) action else maneuver.defaultActionName

            return when {
                !distanceText.isNullOrBlank() && cleanStreet != null && maneuver == ManeuverType.STRAIGHT ->
                    "Còn $distanceText · $displayAction trên $cleanStreet"
                !distanceText.isNullOrBlank() && cleanStreet != null && maneuver != ManeuverType.UNKNOWN ->
                    "Còn $distanceText · $displayAction vào $cleanStreet"
                !distanceText.isNullOrBlank() && maneuver != ManeuverType.UNKNOWN ->
                    "Còn $distanceText · $displayAction"
                !distanceText.isNullOrBlank() && cleanStreet != null ->
                    "Còn $distanceText · $cleanStreet"
                cleanStreet != null && maneuver == ManeuverType.STRAIGHT ->
                    "$displayAction trên $cleanStreet"
                cleanStreet != null && maneuver != ManeuverType.UNKNOWN ->
                    "$displayAction vào $cleanStreet"
                !distanceText.isNullOrBlank() -> "Còn $distanceText"
                prefix != null && cleanStreet != null -> "$prefix · $cleanStreet"
                prefix != null -> prefix
                cleanStreet != null -> cleanStreet
                else -> action
            }
        }

    companion object {
        /// Tạo trạng thái chờ chỉ đường mới khi vừa rẽ xong
        fun waiting(): NavigationStep = NavigationStep(
            action = "Đang chờ hướng dẫn",
            isWaiting = true,
            maneuver = ManeuverType.WAITING
        )

        /// Tạo trạng thái đã đến đích
        fun arrived(destinationName: String? = null): NavigationStep = NavigationStep(
            action = "Đã đến nơi",
            streetName = destinationName,
            maneuver = ManeuverType.DESTINATION,
            isDestination = true
        )
    }
}
