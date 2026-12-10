package com.dyno.navi_noti.data.repository

import com.dyno.navi_noti.data.model.NavigationState
import com.dyno.navi_noti.data.model.NavigationStep
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/// Trạng thái điều hướng dùng chung giữa Service, Simulator và UI. Một instance duy nhất do AppContainer giữ.
/// [initialMuted] và [onMutedChanged] cho phép giữ "Im lặng chuyến này" qua lần tiến trình bị hệ thống kill.
class NavigationRepository(
    initialMuted: Boolean = false,
    private val onMutedChanged: (Boolean) -> Unit = {}
) {

    private val _currentState = MutableStateFlow(NavigationState.IDLE)
    val currentState: StateFlow<NavigationState> = _currentState.asStateFlow()

    private val _currentStep = MutableStateFlow<NavigationStep?>(null)
    val currentStep: StateFlow<NavigationStep?> = _currentStep.asStateFlow()

    private val _isServiceConnected = MutableStateFlow(false)
    val isServiceConnected: StateFlow<Boolean> = _isServiceConnected.asStateFlow()

    private val _isSimulatorRunning = MutableStateFlow(false)
    val isSimulatorRunning: StateFlow<Boolean> = _isSimulatorRunning.asStateFlow()

    private val _isTripMuted = MutableStateFlow(initialMuted)
    /// Người dùng bấm "Im lặng chuyến này": vẫn cập nhật nội dung nhưng không rung tới hết chuyến
    val isTripMuted: StateFlow<Boolean> = _isTripMuted.asStateFlow()

    /// Cập nhật bước điều hướng hiện tại và tự động suy luận trạng thái tương ứng
    fun updateStep(step: NavigationStep?) {
        _currentStep.value = step
        _currentState.value = when {
            step == null -> NavigationState.IDLE
            step.isDestination -> NavigationState.COMPLETED
            step.isWaiting -> NavigationState.WAITING
            step.isApproaching -> NavigationState.APPROACHING
            else -> NavigationState.NAVIGATING
        }
    }

    fun setTripMuted(muted: Boolean) {
        if (_isTripMuted.value == muted) return
        _isTripMuted.value = muted
        onMutedChanged(muted)
    }

    /// Cập nhật rõ ràng trạng thái điều hướng; kết thúc chuyến thì xoá bước cũ và bỏ im lặng
    fun setState(state: NavigationState) {
        _currentState.value = state
        if (state == NavigationState.COMPLETED || state == NavigationState.PAUSED || state == NavigationState.IDLE) {
            _currentStep.value = null
            setTripMuted(false)
        }
    }

    /// Đánh dấu trạng thái kết nối của dịch vụ Notification Listener
    fun setServiceConnected(connected: Boolean) {
        _isServiceConnected.value = connected
    }

    /// Đánh dấu trạng thái trình mô phỏng hành trình mẫu
    fun setSimulatorRunning(running: Boolean) {
        _isSimulatorRunning.value = running
    }
}
