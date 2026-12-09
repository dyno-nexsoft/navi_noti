package com.dyno.navi_noti

import com.dyno.navi_noti.data.model.ManeuverType
import com.dyno.navi_noti.data.model.NavigationState
import com.dyno.navi_noti.data.model.NavigationStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NavigationStateTest {

    private val turn = NavigationStep(action = "Rẽ phải", maneuver = ManeuverType.TURN_RIGHT, distanceMeters = 80)

    @Test
    fun activeStatesShowCurrentStep() {
        assertEquals(turn, NavigationState.NAVIGATING.visibleStep(turn))
        assertEquals(turn, NavigationState.APPROACHING.visibleStep(turn))
    }

    @Test
    fun arrivalStaysVisibleWhileCompleted() {
        // Repository chuyển sang COMPLETED khi nhận bước đến nơi, lúc notification "Đã đến" vẫn hiển thị
        val arrival = NavigationStep.arrived("Nhà hát Thành phố")
        assertEquals(arrival, NavigationState.COMPLETED.visibleStep(arrival))
    }

    @Test
    fun endedJourneyHidesStaleSteps() {
        assertNull(NavigationState.COMPLETED.visibleStep(turn))
        assertNull(NavigationState.IDLE.visibleStep(turn))
        assertNull(NavigationState.PAUSED.visibleStep(null))
    }
}
