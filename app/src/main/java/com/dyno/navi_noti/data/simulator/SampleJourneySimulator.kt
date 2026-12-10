package com.dyno.navi_noti.data.simulator

import com.dyno.navi_noti.data.model.ManeuverType
import com.dyno.navi_noti.data.model.NavigationState
import com.dyno.navi_noti.data.model.NavigationStep
import com.dyno.navi_noti.data.repository.NavigationRepository
import com.dyno.navi_noti.service.NavigationNotificationManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/// Trình mô phỏng hành trình mẫu giúp người dùng kiểm tra thông báo trên đồng hồ.
/// Dùng chung NavigationNotificationManager với service (cùng notification ID, cùng alert policy) và chạy
/// trên main thread như các callback của service, nên không cần khoá đồng bộ.
class SampleJourneySimulator(
    private val notifications: NavigationNotificationManager,
    private val repository: NavigationRepository,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
) {

    private var simulationJob: Job? = null

    private val sampleRoute = listOf(
        // Bước 1: Bắt đầu đi thẳng
        NavigationStep(
            action = "Đi thẳng",
            distanceText = "500 m",
            streetName = "Đường Lê Lợi",
            distanceMeters = 500,
            maneuver = ManeuverType.STRAIGHT
        ) to 3500L,

        // Bước 2: Hướng dẫn chuyển sang rẽ phải và cập nhật im lặng
        NavigationStep(
            action = "Rẽ phải",
            distanceText = "300 m",
            streetName = "Đường Nguyễn Huệ",
            distanceMeters = 300,
            maneuver = ManeuverType.TURN_RIGHT
        ) to 3000L,

        // Bước 3: Cập nhật khoảng cách 180m (Silent update)
        NavigationStep(
            action = "Rẽ phải",
            distanceText = "180 m",
            streetName = "Đường Nguyễn Huệ",
            distanceMeters = 180,
            maneuver = ManeuverType.TURN_RIGHT
        ) to 3000L,

        // Bước 4: Còn 100m đến điểm rẽ - cảnh báo gần rẽ
        NavigationStep(
            action = "Rẽ phải",
            distanceText = "100 m",
            streetName = "Đường Nguyễn Huệ",
            distanceMeters = 100,
            maneuver = ManeuverType.TURN_RIGHT
        ) to 3000L,

        // Bước 5: Còn 30m đến điểm rẽ - cảnh báo sát điểm rẽ
        NavigationStep(
            action = "Rẽ phải",
            distanceText = "30 m",
            streetName = "Đường Nguyễn Huệ",
            distanceMeters = 30,
            isApproaching = true,
            maneuver = ManeuverType.TURN_RIGHT
        ) to 3000L,

        // Bước 6: Điểm rẽ đã tới, đang chờ hướng dẫn tiếp theo
        NavigationStep.waiting() to 2500L,

        // Bước 7: Hướng dẫn vào vòng xoay bằng lối ra thứ 2
        NavigationStep(
            action = "Đi theo lối ra thứ 2",
            distanceText = "120 m",
            streetName = "Đường Cách Mạng Tháng Tám",
            distanceMeters = 120,
            maneuver = ManeuverType.ROUNDABOUT
        ) to 3000L,

        // Bước 8: Nhắc lại lối ra và đường cần vào khi gần vòng xoay
        NavigationStep(
            action = "Đi theo lối ra thứ 2",
            distanceText = "30 m",
            streetName = "Đường Cách Mạng Tháng Tám",
            distanceMeters = 30,
            isApproaching = true,
            maneuver = ManeuverType.ROUNDABOUT
        ) to 3000L,

        // Bước 9: Đã đến nơi
        NavigationStep.arrived("Nhà hát Thành phố") to 4000L
    )

    /// Bắt đầu phát kịch bản hành trình mẫu lên thông báo đồng hồ
    fun startSimulation() {
        stopSimulation()
        // Bắt đầu sạch: quên các mốc rung của chuyến trước (kể cả chuyến Maps thật nếu đang chạy)
        notifications.dismissNotification()
        repository.setSimulatorRunning(true)

        simulationJob = scope.launch {
            for ((step, delayMs) in sampleRoute) {
                notifications.showOrUpdateNotification(step)
                repository.updateStep(step)
                delay(delayMs)
            }

            // Kết thúc hành trình, tự động dọn dẹp thông báo
            notifications.dismissNotification()
            repository.setState(NavigationState.COMPLETED)
            repository.setSimulatorRunning(false)
        }
    }

    /// Dừng chạy thử và gỡ thông báo ngay. Chỉ dọn khi đang chạy thử: ViewModel gọi hàm này khi bị huỷ,
    /// lúc đó Maps có thể đang dẫn đường thật và notification thật không được bị gỡ.
    fun stopSimulation() {
        val wasRunning = simulationJob?.isActive == true || repository.isSimulatorRunning.value
        simulationJob?.cancel()
        simulationJob = null
        if (wasRunning) {
            notifications.dismissNotification()
            repository.setState(NavigationState.IDLE)
        }
        repository.setSimulatorRunning(false)
    }
}
