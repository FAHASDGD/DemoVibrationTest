package com.example.demovibrationtest1.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.demovibrationtest1.ui.theme.DemoVibrationTest1Theme

@Composable
fun MainScreen(
    uiState: MainUiState,
    onScanConnectClick: () -> Unit,
    onDisconnectClick: () -> Unit,
    onAutoRampClick: () -> Unit,
    onManualRampClick: () -> Unit,
    onStartExperimentClick: () -> Unit,
    onQueryStatusClick: () -> Unit,
    onShowLogClick: () -> Unit,
    onGestureAction: () -> Unit,
    onCloseLogClick: () -> Unit,
    onClearLogClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Status header
        Text(
            text = uiState.statusText,
            color = Color(0xFF333333),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Connection button group
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val scanText = when {
                uiState.isScanning -> "Scanning"
                uiState.isConnected -> "Connected"
                else -> "Connection"
            }
            Button(
                onClick = onScanConnectClick,
                modifier = Modifier.weight(1f)
            ) {
                Text(scanText)
            }

            Button(
                onClick = onDisconnectClick,
                enabled = uiState.isConnected,
                modifier = Modifier.weight(1f)
            ) {
                Text("Off bluetooth")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Test mode button group
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onAutoRampClick,
                enabled = uiState.isServicesReady,
                modifier = Modifier.weight(1f)
            ) {
                Text("Auto Mode")
            }

            Button(
                onClick = onManualRampClick,
                enabled = uiState.isServicesReady,
                modifier = Modifier.weight(1f)
            ) {
                Text("Manual Mode")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Diagnostic buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onQueryStatusClick,
                enabled = uiState.isServicesReady,
                modifier = Modifier.weight(1f)
            ) {
                Text("Parameters", fontSize = 12.sp)
            }

            Button(
                onClick = onShowLogClick,
                modifier = Modifier.weight(1f)
            ) {
                Text("View Logs", fontSize = 12.sp)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Gesture Area filling remaining space
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color(0xFFF8F8F8))
                .pointerInput(uiState.isManualModeActive) {
                    if (uiState.isManualModeActive) {
                        detectTapGestures(
                            onTap = { onGestureAction() }
                        )
                    }
                }
                .pointerInput(uiState.isManualModeActive) {
                    if (uiState.isManualModeActive) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            onGestureAction()
                        }
                    }
                }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 红底白字按钮：“Experiment Start” (方形圆角, 换行不重叠且居中)
        Button(
            onClick = onStartExperimentClick,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Red,
                contentColor = Color.White
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Experiment",
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Start",
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    // System Log Dialog
    if (uiState.isLogDialogShowing) {
        AlertDialog(
            onDismissRequest = onCloseLogClick,
            title = { Text("System Logs") },
            text = {
                val scrollState = rememberScrollState()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                        .verticalScroll(scrollState)
                ) {
                    Text(
                        text = uiState.logText,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = onCloseLogClick) {
                    Text("Close")
                }
            },
            dismissButton = {
                TextButton(onClick = onClearLogClick) {
                    Text("Clear")
                }
            }
        )
    }
}

@Preview(showBackground = true)
@Composable
fun MainScreenPreview() {
    DemoVibrationTest1Theme {
        MainScreen(
            uiState = MainUiState(
                statusText = "JW-mLRA-0887:已连",
                isConnected = true,
                isServicesReady = true,
                progressPercent = 40
            ),
            onScanConnectClick = {},
            onDisconnectClick = {},
            onAutoRampClick = {},
            onManualRampClick = {},
            onStartExperimentClick = {},
            onQueryStatusClick = {},
            onShowLogClick = {},
            onGestureAction = {},
            onCloseLogClick = {},
            onClearLogClick = {}
        )
    }
}
