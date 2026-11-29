package com.example.demovibrationtest1.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MainUiStateTest {

    @Test
    fun defaultUiState_hasExpectedInitialValues() {
        val state = MainUiState()
        assertEquals(AppScreen.MAIN, state.currentScreen)
        assertEquals("State: Unconnected", state.statusText)
        assertFalse(state.isScanning)
        assertFalse(state.isConnected)
        assertFalse(state.isServicesReady)
        assertFalse(state.isManualModeActive)
        assertEquals(0, state.progressPercent)
        assertFalse(state.isQuerying)
        assertFalse(state.isLogDialogShowing)
        assertEquals("", state.logText)
    }

    @Test
    fun copyState_updatesRampProgress() {
        val initial = MainUiState()
        val inProgress = initial.copy(
            isManualModeActive = true,
            progressPercent = 40
        )
        assertTrue(inProgress.isManualModeActive)
        assertEquals(40, inProgress.progressPercent)
    }

    @Test
    fun copyState_updatesCurrentScreen() {
        val initial = MainUiState()
        assertEquals(AppScreen.MAIN, initial.currentScreen)

        val manualScreenState = initial.copy(currentScreen = AppScreen.MANUAL_MODE)
        assertEquals(AppScreen.MANUAL_MODE, manualScreenState.currentScreen)

        val backToMain = manualScreenState.copy(currentScreen = AppScreen.MAIN)
        assertEquals(AppScreen.MAIN, backToMain.currentScreen)
    }
}
