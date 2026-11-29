package com.example.demovibrationtest1.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.demovibrationtest1.ui.theme.DemoVibrationTest1Theme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualModeScreen(
    onBackClick: () -> Unit,
    onModeSelect: (label: String, hexCode: String) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Manual Mode", fontWeight = FontWeight.Bold) },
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
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
        ) {
            Text(
                text = "Select a mode to vibrate",
                fontSize = 20.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            val modes = listOf(
                "mode 1" to "AA 55 00 0A 33 00 7F 01 01 01 01 01 01 01 FF",
                "mode 2" to "AA 55 00 0A 33 00 59 01 01 01 01 01 01 26 FF",
                "mode 3" to "AA 55 00 0A 33 00 40 01 01 01 01 01 01 40 FF",
                "mode 4" to "AA 55 00 0A 33 00 26 01 01 01 01 01 01 59 FF",
                "mode 5" to "AA 55 00 0A 33 00 01 01 01 01 01 01 01 7F FF"
            )

            modes.forEach { (label, hex) ->
                Button(
                    onClick = { onModeSelect(label, hex) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(
                        text = label,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val controls = listOf(
                    "start" to "AA 55 00 0A 30 00 01 00 00 00 00 00 00 01 FF",
                    "stop" to "AA 55 00 0A 30 00 00 00 00 00 00 00 00 00 FF"
                )

                controls.forEach { (label, hex) ->
                    Button(
                        onClick = { onModeSelect(label, hex) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(
                            text = label,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ManualModeScreenPreview() {
    DemoVibrationTest1Theme {
        ManualModeScreen(
            onBackClick = {},
            onModeSelect = { _, _ -> }
        )
    }
}
