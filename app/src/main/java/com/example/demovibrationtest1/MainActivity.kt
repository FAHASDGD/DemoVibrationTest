package com.example.demovibrationtest1

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.demovibrationtest1.ble.BleManager
import com.example.demovibrationtest1.ble.VibrationManager
import com.example.demovibrationtest1.ui.AppScreen
import com.example.demovibrationtest1.ui.ExperimentScreen
import com.example.demovibrationtest1.ui.MainScreen
import com.example.demovibrationtest1.ui.MainUiController
import com.example.demovibrationtest1.ui.ManualModeScreen
import com.example.demovibrationtest1.ui.theme.DemoVibrationTest1Theme
import com.example.demovibrationtest1.utils.PermissionManager

class MainActivity : AppCompatActivity() {

    private lateinit var bleManager1: BleManager
    private lateinit var vibrationManager1: VibrationManager
    private lateinit var uiController: MainUiController
    private lateinit var permissionManager: PermissionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 初始化 BLE 和单板震动控制 (针对 JW-aLRA-0887)
        bleManager1 = BleManager(this)
        vibrationManager1 = VibrationManager(bleManager1)

        uiController = MainUiController(
            this, 
            bleManager1, 
            vibrationManager1
        )
        permissionManager = PermissionManager(this)

        if (uiController.isComposeActive()) {
            setContent {
                DemoVibrationTest1Theme {
                    val state by uiController.uiState.collectAsState()
                    when (state.currentScreen) {
                        AppScreen.MAIN -> {
                            MainScreen(
                                uiState = state,
                                onScanConnectClick = { uiController.toggleBleScan() },
                                onDisconnectClick = { uiController.disconnectBle() },
                                onAutoRampClick = { uiController.startAutoRamp() },
                                onManualRampClick = { uiController.openManualModeScreen() },
                                onStartExperimentClick = { uiController.openExperimentScreen() },
                                onQueryStatusClick = { uiController.queryStatus() },
                                onShowLogClick = { uiController.showLogDialog() },
                                onGestureAction = { uiController.performManualStep() },
                                onCloseLogClick = { uiController.hideLogDialog() },
                                onClearLogClick = { uiController.clearLogs() }
                            )
                        }
                        AppScreen.MANUAL_MODE -> {
                            ManualModeScreen(
                                onBackClick = { uiController.navigateBackToMain() },
                                onModeSelect = { label, hexCode ->
                                    uiController.sendModeHex(label, hexCode)
                                }
                            )
                        }
                        AppScreen.EXPERIMENT -> {
                            ExperimentScreen(
                                onBackClick = { uiController.navigateBackToMain() },
                                onTriggerThresholdVibration = { modeIndex ->
                                    uiController.triggerThresholdVibration(modeIndex)
                                },
                                onMaxSwipesExceededAlert = {
                                    uiController.triggerMaxSwipesExceededAlert()
                                }
                            )
                        }
                    }
                }
            }
        } else {
            setContentView(R.layout.activity_main)
        }

        setupCallbacks()
        initViews()
        checkPermissions()
    }

    private fun setupCallbacks() {
        uiController.setupCallbacks()
    }

    private fun initViews() {
        uiController.initViews()
    }

    private fun checkPermissions() {
        permissionManager.checkPermissions()
    }

    override fun onDestroy() {
        vibrationManager1.stopRamp()
        bleManager1.close()
        super.onDestroy()
    }
}
