package com.dyno.navi_noti

import com.dyno.navi_noti.data.model.ManeuverType
import com.dyno.navi_noti.data.model.NavigationState
import com.dyno.navi_noti.data.model.NavigationStep
import com.dyno.navi_noti.data.repository.NavigationRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationRepositoryTest {

    private val turn = NavigationStep(action = "Rẽ phải", maneuver = ManeuverType.TURN_RIGHT, distanceMeters = 300)

    @Test
    fun updateStepDerivesState() {
        val repository = NavigationRepository()
        repository.updateStep(turn)
        assertEquals(NavigationState.NAVIGATING, repository.currentState.value)
        repository.updateStep(turn.copy(isApproaching = true))
        assertEquals(NavigationState.APPROACHING, repository.currentState.value)
        repository.updateStep(NavigationStep.waiting())
        assertEquals(NavigationState.WAITING, repository.currentState.value)
        repository.updateStep(NavigationStep.arrived())
        assertEquals(NavigationState.COMPLETED, repository.currentState.value)
    }

    @Test
    fun mutedStateIsRestoredAndPersisted() {
        val persisted = mutableListOf<Boolean>()
        val repository = NavigationRepository(initialMuted = true, onMutedChanged = persisted::add)
        assertTrue(repository.isTripMuted.value)

        repository.setTripMuted(true)
        assertTrue("Không ghi lại khi giá trị không đổi", persisted.isEmpty())

        repository.setTripMuted(false)
        assertEquals(listOf(false), persisted)
    }

    @Test
    fun endingTripClearsStepAndMute() {
        val persisted = mutableListOf<Boolean>()
        val repository = NavigationRepository(onMutedChanged = persisted::add)
        repository.updateStep(turn)
        repository.setTripMuted(true)

        repository.setState(NavigationState.IDLE)

        assertNull(repository.currentStep.value)
        assertFalse(repository.isTripMuted.value)
        assertEquals(listOf(true, false), persisted)
    }
}
