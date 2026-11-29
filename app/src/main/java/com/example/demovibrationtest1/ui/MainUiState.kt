package com.example.demovibrationtest1.ui

enum class AppScreen {
    MAIN,
    MANUAL_MODE,
    EXPERIMENT
}

/**
 * UI State representing the dashboard parameters for activity_main, manual mode and experiment.
 */
data class MainUiState(
    val currentScreen: AppScreen = AppScreen.MAIN,
    val statusText: String = "State: Unconnected",
    val isScanning: Boolean = false,
    val isConnected: Boolean = false,
    val isServicesReady: Boolean = false,
    val isManualModeActive: Boolean = false,
    val progressPercent: Int = 0,
    val isQuerying: Boolean = false,
    val isLogDialogShowing: Boolean = false,
    val logText: String = ""
)
