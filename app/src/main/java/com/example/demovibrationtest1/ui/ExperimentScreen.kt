package com.example.demovibrationtest1.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.demovibrationtest1.ui.theme.DemoVibrationTest1Theme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExperimentScreen(
    onBackClick: () -> Unit,
    onTriggerThresholdVibration: (modeIndex: Int) -> Unit,
    onMaxSwipesExceededAlert: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Switch state: false = 固定模式, true = 变频模式
    var isFrequencyConversionMode by remember { mutableStateOf(false) }
    var swipeCount by remember { mutableIntStateOf(0) }

    // Use rememberUpdatedState to capture latest state inside pointerInput without restarting it
    val currentMode by rememberUpdatedState(isFrequencyConversionMode)
    val currentCount by rememberUpdatedState(swipeCount)

    var startDragX by remember { mutableFloatStateOf(0f) }
    var currentDragX by remember { mutableFloatStateOf(0f) }
    var isSwipingRight by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("实验页面", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top switch controls: Fixed Mode vs Variable Frequency Mode
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isFrequencyConversionMode) "变频模式" else "固定模式",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isFrequencyConversionMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Switch(
                        checked = isFrequencyConversionMode,
                        onCheckedChange = { checked ->
                            isFrequencyConversionMode = checked
                            // 2. 在开关切换的时候，滑动次数自动归零，从头开始
                            swipeCount = 0
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Swipe count display
            Text(
                text = "滑动次数: $swipeCount / 300 (${(swipeCount * 100 / 300)}%)",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (swipeCount >= 300) Color.Red else Color.DarkGray
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Left-to-right gesture touch area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color(0xFFF2F4F7))
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                startDragX = offset.x
                                currentDragX = offset.x
                                isSwipingRight = false
                            },
                            onDragEnd = {
                                if (isSwipingRight) {
                                    if (currentCount < 300) {
                                        val newCount = currentCount + 1
                                        swipeCount = newCount

                                        // 仅仅在总进度达到 10%, 30%, 50%, 70% 和 90% (即滑动次数 30, 90, 150, 210, 270) 的时候才震动
                                        when (newCount) {
                                            30 -> {
                                                // 10%: 固定模式 -> mode 3, 变频模式 -> mode 1
                                                val mode = if (!currentMode) 3 else 1
                                                onTriggerThresholdVibration(mode)
                                            }
                                            90 -> {
                                                // 30%: 固定模式 -> mode 3, 变频模式 -> mode 2
                                                val mode = if (!currentMode) 3 else 2
                                                onTriggerThresholdVibration(mode)
                                            }
                                            150 -> {
                                                // 50%: 固定模式 -> mode 3, 变频模式 -> mode 3
                                                val mode = if (!currentMode) 3 else 3
                                                onTriggerThresholdVibration(mode)
                                            }
                                            210 -> {
                                                // 70%: 固定模式 -> mode 3, 变频模式 -> mode 4
                                                val mode = if (!currentMode) 3 else 4
                                                onTriggerThresholdVibration(mode)
                                            }
                                            270 -> {
                                                // 90%: 固定模式 -> mode 3, 变频模式 -> mode 5
                                                val mode = if (!currentMode) 3 else 5
                                                onTriggerThresholdVibration(mode)
                                            }
                                        }
                                    } else {
                                        // 当超过 300 次时，依次发送 mode 1 和开始震动的 hex 码，并在震动 50ms 后发送停止震动的 Hex 码，合计循环 2 次
                                        onMaxSwipesExceededAlert()
                                    }
                                }
                            },
                            onDragCancel = {
                                isSwipingRight = false
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                currentDragX += dragAmount.x
                                val totalDragDistance = currentDragX - startDragX

                                if (totalDragDistance > 30f) {
                                    isSwipingRight = true
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "滑动翻页",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "滑动进度达到10%-30%-50%-70-90%时触发震动",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ExperimentScreenPreview() {
    DemoVibrationTest1Theme {
        ExperimentScreen(
            onBackClick = {},
            onTriggerThresholdVibration = {},
            onMaxSwipesExceededAlert = {}
        )
    }
}
