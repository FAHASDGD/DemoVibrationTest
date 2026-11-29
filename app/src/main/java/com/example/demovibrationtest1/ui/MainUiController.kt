package com.example.demovibrationtest1.ui

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityCompat
import com.example.demovibrationtest1.MainActivity
import com.example.demovibrationtest1.R
import com.example.demovibrationtest1.ble.BleManager
import com.example.demovibrationtest1.ble.VibrationManager
import com.example.demovibrationtest1.utils.LogManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicBoolean

class MainUiController(
    private val activity: MainActivity,
    private val bleManager1: BleManager,
    private val vibrationManager1: VibrationManager
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var isScanning = false
    private var isManualModeActive = false
    private var isQuerying = false 
    private var manualRampPercent = 100

    private val isComposeEnabled = AtomicBoolean(true)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    // Views present only when XML layout is inflated
    private var tvStatus: TextView? = null
    private var btnScanConnect: Button? = null
    private var btnDisconnect: Button? = null
    private var btnStartAutoRamp: Button? = null
    private var btnStartManualRamp: Button? = null
    private var btnQueryStatus: Button? = null
    private var btnShowLog: Button? = null
    private var gestureArea: View? = null

    private var gestureDetector: GestureDetector? = null

    private var device1Connected = false
    private var services1Ready = false
    private var isConnecting1 = false

    companion object {
        private const val TARGET_DEVICE_NAME = "JW-mLRA-0887"
        private const val DEFAULT_FREQ = 58

        private const val HEX_AMP = "AA 55 00 12 32 01 00 EB 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 3A FF"
        private const val HEX_START = "AA 55 00 0A 30 00 01 00 00 00 00 00 00 01 FF"
        private const val HEX_STOP = "AA 55 00 0A 30 00 00 00 00 00 00 00 00 00 FF"

        private val HEX_MODES = listOf(
            1 to "AA 55 00 0A 33 00 7F 01 01 01 01 01 01 01 FF",
            2 to "AA 55 00 0A 33 00 59 01 01 01 01 01 01 26 FF",
            3 to "AA 55 00 0A 33 00 40 01 01 01 01 01 01 40 FF",
            4 to "AA 55 00 0A 33 00 26 01 01 01 01 01 01 59 FF",
            5 to "AA 55 00 0A 33 00 01 01 01 01 01 01 01 7F FF"
        )
    }

    fun isComposeActive(): Boolean = isComposeEnabled.get()

    @SuppressLint("ClickableViewAccessibility")
    fun initViews() {
        if (!isComposeEnabled.get()) {
            // Find XML views only when XML path is active
            tvStatus = activity.findViewById(R.id.tvStatus)
            btnScanConnect = activity.findViewById(R.id.btnScanConnect)
            btnDisconnect = activity.findViewById(R.id.btnDisconnect)
            btnStartAutoRamp = activity.findViewById(R.id.btnStartAutoRamp)
            btnStartManualRamp = activity.findViewById(R.id.btnStartManualRamp)
            btnQueryStatus = activity.findViewById(R.id.btnQueryStatus)
            btnShowLog = activity.findViewById(R.id.btnShowLog)
            gestureArea = activity.findViewById(R.id.gestureArea)

            // 初始化手势检测器
            gestureDetector = GestureDetector(activity, object : GestureDetector.SimpleOnGestureListener() {
                override fun onDown(e: MotionEvent): Boolean = true

                override fun onFling(e1: MotionEvent?, e2: MotionEvent, velocityX: Float, velocityY: Float): Boolean {
                    if (isManualModeActive) {
                        performManualStep()
                        return true
                    }
                    return false
                }

                override fun onSingleTapUp(e: MotionEvent): Boolean {
                    if (isManualModeActive) {
                        performManualStep()
                        return true
                    }
                    return false
                }
            })

            // 仅在专门的 gestureArea 监听手势，避免干扰其他 UI
            gestureArea?.setOnTouchListener { _, event ->
                gestureDetector?.onTouchEvent(event) ?: false
                true
            }

            btnScanConnect?.setOnClickListener {
                if (!isScanning) startBleScan() else stopBleScan()
            }

            btnDisconnect?.setOnClickListener {
                appendLog(">>> 断开蓝牙连接 ($TARGET_DEVICE_NAME)")
                bleManager1.disconnect()
            }

            btnStartAutoRamp?.setOnClickListener {
                startAutoRamp()
            }

            btnStartManualRamp?.setOnClickListener {
                openManualModeScreen()
            }

            btnQueryStatus?.setOnClickListener {
                queryStatus()
            }

            btnShowLog?.setOnClickListener {
                showLogDialog()
            }
        }

        // Observe LogManager for Compose state updates
        LogManager.logsLiveData.observe(activity) { logs ->
            _uiState.update { it.copy(logText = logs) }
        }

        updateControls()
    }

    fun openManualModeScreen() {
        if (isComposeEnabled.get()) {
            _uiState.update { it.copy(currentScreen = AppScreen.MANUAL_MODE) }
        } else {
            val modes = listOf(
                "mode 1" to "AA 55 00 0A 33 00 7F 01 01 01 01 01 01 01 FF",
                "mode 2" to "AA 55 00 0A 33 00 59 01 01 01 01 01 01 26 FF",
                "mode 3" to "AA 55 00 0A 33 00 40 01 01 01 01 01 01 40 FF",
                "mode 4" to "AA 55 00 0A 33 00 26 01 01 01 01 01 01 59 FF",
                "mode 5" to "AA 55 00 0A 33 00 01 01 01 01 01 01 01 7F FF",
                "start" to HEX_START,
                "stop" to HEX_STOP
            )
            val builder = AlertDialog.Builder(activity)
            builder.setTitle("Manual Mode - Select Command")
            val layout = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(32, 32, 32, 32)
            }
            var dialog: AlertDialog? = null
            modes.forEach { (label, hex) ->
                val btn = Button(activity).apply {
                    text = label
                    setOnClickListener {
                        sendModeHex(label, hex)
                        dialog?.dismiss()
                    }
                }
                layout.addView(btn)
            }
            builder.setView(layout)
            builder.setNegativeButton("Cancel", null)
            dialog = builder.create()
            dialog.show()
        }
    }

    fun openExperimentScreen() {
        _uiState.update { it.copy(currentScreen = AppScreen.EXPERIMENT) }
    }

    fun navigateBackToMain() {
        _uiState.update { it.copy(currentScreen = AppScreen.MAIN) }
    }

    fun sendModeHex(label: String, hexCode: String) {
        appendLog(">>> [$label]: 发送 HEX: $hexCode")
        vibrationManager1.hexManager.sendHex(hexCode)
    }

    fun triggerThresholdVibration(modeIndex: Int) {
        val modeHex = HEX_MODES.find { it.first == modeIndex }?.second ?: return
        Thread {
            try {
                appendLog(">>> [Experiment Threshold]: 发送 mode $modeIndex")
                vibrationManager1.hexManager.sendHex(modeHex)
                Thread.sleep(20)

                appendLog(">>> [Experiment Threshold]: 发送 start (100ms)")
                vibrationManager1.hexManager.sendHex(HEX_START)

                Thread.sleep(100)

                appendLog(">>> [Experiment Threshold]: 发送 stop")
                vibrationManager1.hexManager.sendHex(HEX_STOP)
            } catch (e: Exception) {
                appendLog(">>> [Experiment Threshold] 异常: ${e.message}")
            }
        }.start()
    }

    fun triggerMaxSwipesExceededAlert() {
        val mode1Hex = HEX_MODES.first { it.first == 1 }.second
        Thread {
            try {
                repeat(2) { cycle ->
                    appendLog(">>> [Experiment Alert 循环 ${cycle + 1}/2]: 发送 mode 1")
                    vibrationManager1.hexManager.sendHex(mode1Hex)
                    Thread.sleep(20)

                    appendLog(">>> [Experiment Alert 循环 ${cycle + 1}/2]: 发送 start (50ms)")
                    vibrationManager1.hexManager.sendHex(HEX_START)
                    Thread.sleep(50)

                    appendLog(">>> [Experiment Alert 循环 ${cycle + 1}/2]: 发送 stop")
                    vibrationManager1.hexManager.sendHex(HEX_STOP)
                    Thread.sleep(100)
                }
            } catch (e: Exception) {
                appendLog(">>> [Experiment Alert] 异常: ${e.message}")
            }
        }.start()
    }

    private fun generateRandomNoConsecutiveModeList(): List<Pair<Int, String>> {
        while (true) {
            val list = mutableListOf<Pair<Int, String>>()
            HEX_MODES.forEach { modePair ->
                repeat(3) { list.add(modePair) }
            }
            list.shuffle()

            var hasConsecutiveDuplicate = false
            for (i in 0 until list.size - 1) {
                if (list[i].first == list[i + 1].first) {
                    hasConsecutiveDuplicate = true
                    break
                }
            }
            if (!hasConsecutiveDuplicate) {
                return list
            }
        }
    }

    fun startAutoRamp() {
        isManualModeActive = false
        _uiState.update {
            it.copy(
                isManualModeActive = false
            )
        }
        setRampButtonsEnabled(false)

        Thread {
            try {
                // 1. 发送 amp HEX 指令
                appendLog(">>> [Auto Mode] 步骤1: 发送 amp")
                vibrationManager1.hexManager.sendHex(HEX_AMP)
                Thread.sleep(300)

                // 2. 生成 15 次无相邻重复的随机 mode 组合，每个 mode 刚好出现 3 次
                val modeList = generateRandomNoConsecutiveModeList()

                // 3. 循环 15 次震动测试
                for (i in 0 until 15) {
                    val indexDisplay = i + 1
                    val (modeNum, modeHex) = modeList[i]

                    // a. 发送当前 mode 的 HEX
                    appendLog(">>> [Auto Mode $indexDisplay/15]: 发送 mode $modeNum")
                    vibrationManager1.hexManager.sendHex(modeHex)
                    Thread.sleep(100)

                    // b. 发送 start 的 HEX
                    appendLog(">>> [Auto Mode $indexDisplay/15]: 发送 start (震动 100ms)")
                    vibrationManager1.hexManager.sendHex(HEX_START)

                    // c. 震动 100ms
                    Thread.sleep(100)

                    // d. 发送 stop 的 HEX
                    appendLog(">>> [Auto Mode $indexDisplay/15]: 发送 stop")
                    vibrationManager1.hexManager.sendHex(HEX_STOP)

                    // e. 两次震动间隔 400ms
                    Thread.sleep(400)
                }

                appendLog(">>> [Auto Mode]: 15次无相邻重复随机震动测试完成")
                mainHandler.post {
                    setRampButtonsEnabled(true)
                }

            } catch (e: Exception) {
                appendLog(">>> [Auto Mode] 异常中断: ${e.message}")
                mainHandler.post { setRampButtonsEnabled(true) }
            }
        }.start()
    }

    fun startManualRamp() {
        openManualModeScreen()
    }

    fun queryStatus() {
        isQuerying = true
        _uiState.update { it.copy(isQuerying = true) }
        appendLog("")
        appendLog(">>> 开始查询设备 [$TARGET_DEVICE_NAME] 状态...")

        vibrationManager1.queryParameters(TARGET_DEVICE_NAME)

        mainHandler.postDelayed({
            isQuerying = false
            _uiState.update { it.copy(isQuerying = false) }
        }, 2500)
    }

    fun performManualStep() {
        if (!device1Connected || !services1Ready) return
        if (manualRampPercent < 0) {
            appendLog("手动循环已结束，请点击『Manual Mode』重新重置")
            return
        }
        val percent = manualRampPercent
        appendLog(">>> 手动步进: $TARGET_DEVICE_NAME ($percent%)")

        val currentPercent = percent
        Thread {
            if (currentPercent == 100) {
                vibrationManager1.initHardwareParams(DEFAULT_FREQ)
                Thread.sleep(450)
            }
            vibrationManager1.sendAmpAndTrigger(currentPercent)
        }.start()

        manualRampPercent -= 10
    }

    fun showLogDialog() {
        if (isComposeEnabled.get()) {
            _uiState.update { it.copy(isLogDialogShowing = true, logText = LogManager.getLogs()) }
        } else {
            val scrollView = ScrollView(activity)
            val textView = TextView(activity).apply {
                setPadding(32, 32, 32, 32)
                textSize = 12f
                typeface = android.graphics.Typeface.MONOSPACE
                text = LogManager.getLogs()
            }
            scrollView.addView(textView)

            val dialog = AlertDialog.Builder(activity)
                .setTitle("System Logs")
                .setView(scrollView)
                .setPositiveButton("Close", null)
                .setNeutralButton("Clear") { _, _ -> LogManager.clear() }
                .create()

            dialog.show()

            textView.post { scrollView.fullScroll(View.FOCUS_DOWN) }

            LogManager.logsLiveData.observe(activity) { logs ->
                if (dialog.isShowing) {
                    textView.text = logs
                    textView.post { scrollView.fullScroll(View.FOCUS_DOWN) }
                }
            }
        }
    }

    fun hideLogDialog() {
        _uiState.update { it.copy(isLogDialogShowing = false) }
    }

    fun clearLogs() {
        LogManager.clear()
        _uiState.update { it.copy(logText = "") }
    }

    fun setupCallbacks() {
        bleManager1.callback = object : BleManager.BleCallback {
            override fun onConnectionStateChange(connected: Boolean) {
                device1Connected = connected
                if (!connected) {
                    isConnecting1 = false
                    services1Ready = false
                } else {
                    stopBleScan()
                }
                updateStatus()
                updateControls()
            }
            override fun onServicesDiscovered(success: Boolean) {
                if (success) {
                    appendLog("★ $TARGET_DEVICE_NAME (${DEFAULT_FREQ}Hz) 已就绪")
                    services1Ready = true
                    // 蓝牙连接就绪后，自动发送 amp 对应的 HEX 码
                    sendModeHex("amp", HEX_AMP)
                }
                updateControls()
            }
            override fun onDataReceived(data: String) {
                if (isQuerying) appendLog("◀ $TARGET_DEVICE_NAME: $data")
            }
            override fun onLog(message: String) { appendLog("$TARGET_DEVICE_NAME: $message") }
        }

        vibrationManager1.callback = object : VibrationManager.VibrationCallback {
            override fun onProgressUpdate(percent: Int, ampValue: Int) {
                // Progress callback
            }
            override fun onLog(message: String) { appendLog(message) }
            override fun onRampFinished() {
                mainHandler.post { setRampButtonsEnabled(true) }
            }
        }
    }

    private fun updateStatus() {
        mainHandler.post {
            val status = "$TARGET_DEVICE_NAME:${if (device1Connected) "Connected" else "Unconnected"}"
            tvStatus?.text = status
            _uiState.update {
                it.copy(
                    statusText = status,
                    isConnected = device1Connected
                )
            }
        }
    }

    private fun updateControls() {
        mainHandler.post {
            val isReady = device1Connected && services1Ready
            btnStartAutoRamp?.isEnabled = isReady
            btnStartManualRamp?.isEnabled = isReady
            btnQueryStatus?.isEnabled = isReady
            btnDisconnect?.isEnabled = device1Connected
            if (!device1Connected && !isScanning) {
                btnScanConnect?.text = "Connect"
            }
            _uiState.update {
                it.copy(
                    isConnected = device1Connected,
                    isServicesReady = isReady,
                    isScanning = isScanning
                )
            }
        }
    }

    private fun setRampButtonsEnabled(enabled: Boolean) {
        btnStartAutoRamp?.isEnabled = enabled
        btnStartManualRamp?.isEnabled = enabled
    }

    fun appendLog(msg: String) {
        LogManager.appendLog(msg)
    }

    private fun checkBlePermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ActivityCompat.checkSelfPermission(activity, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED &&
                    ActivityCompat.checkSelfPermission(activity, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else {
            ActivityCompat.checkSelfPermission(activity, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun toggleBleScan() {
        if (!isScanning) startBleScan() else stopBleScan()
    }

    fun disconnectBle() {
        appendLog(">>> 断开蓝牙连接 ($TARGET_DEVICE_NAME)")
        bleManager1.disconnect()
    }

    private fun startBleScan() {
        if (!checkBlePermissions()) return
        isScanning = true
        btnScanConnect?.text = "Scanning"
        _uiState.update { it.copy(isScanning = true) }
        try {
            bleManager1.startScan(scanCallback)
        } catch (e: Exception) {
            isScanning = false
            _uiState.update { it.copy(isScanning = false) }
        }
        mainHandler.postDelayed({ if (isScanning) stopBleScan() }, 15000)
    }

    private fun stopBleScan() {
        if (!isScanning) return
        isScanning = false
        val text = if (device1Connected) "Connected" else "Connecting"
        btnScanConnect?.text = text
        _uiState.update { it.copy(isScanning = false) }
        try {
            bleManager1.stopScan(scanCallback)
        } catch (e: Exception) {}
        updateStatus()
    }

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult?) {
            val device = result?.device ?: return
            val name = try { device.name } catch (e: SecurityException) { null } ?: result.scanRecord?.deviceName ?: return

            if (name == TARGET_DEVICE_NAME && !device1Connected && !isConnecting1) {
                isConnecting1 = true
                appendLog("发现 $TARGET_DEVICE_NAME, 正在连接...")
                bleManager1.connect(device.address)
                stopBleScan()
            }
        }
    }
}
