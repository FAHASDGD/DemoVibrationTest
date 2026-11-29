package com.example.demovibrationtest1.ble

import android.os.Handler
import android.os.Looper

class VibrationManager(val bleManager: BleManager) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var isRamping = false

    interface VibrationCallback {
        fun onProgressUpdate(percent: Int, ampValue: Int)
        fun onLog(message: String)
        fun onRampFinished()
    }

    var callback: VibrationCallback? = null

    // 快捷方式：访问独立的 HEX 控制管理器
    val hexManager = HexControlManager(bleManager).apply {
        logCallback = object : HexControlManager.HexLogCallback {
            override fun onLog(message: String) {
                callback?.onLog(message)
            }
        }
    }

    /**
     * 单板自动阶梯测试：从 100% 逐渐减少到 0%
     */
    fun startAmplitudeRamp(freq: Int) {
        if (isRamping) return
        isRamping = true

        Thread {
            try {
                mainHandler.post { callback?.onLog(">>> 开始自动阶梯测试 (100% -> 0%): $freq Hz") }
                initHardwareParams(freq)

                for (percent in 100 downTo 0 step 10) {
                    if (!isRamping) break
                    sendAmpAndTrigger(percent)
                    Thread.sleep(500)
                }

                mainHandler.post { callback?.onLog("自动阶梯测试完成") }
            } catch (e: Exception) {
                mainHandler.post { callback?.onLog("异常: ${e.message}") }
            } finally {
                isRamping = false
                mainHandler.post { callback?.onRampFinished() }
            }
        }.start()
    }

    /**
     * 初始化硬件参数
     */
    fun initHardwareParams(freq: Int) {
        bleManager.sendCommand("SET_FREQ")
        Thread.sleep(450)
        bleManager.sendCommand("$freq")
        Thread.sleep(450)
        bleManager.sendCommand("SET_ONF_CYC")
        Thread.sleep(450)
        bleManager.sendCommand("1")
        Thread.sleep(450)
        bleManager.sendCommand("SET_ON_TIME")
        Thread.sleep(450)
        bleManager.sendCommand("15")
        Thread.sleep(450)
    }

    /**
     * 设置振幅并立即触发震动
     */
    fun sendAmpAndTrigger(percent: Int) {
        val ampValue = if (percent <= 0) 0 else (125 * percent / 100).coerceAtLeast(1)
        mainHandler.post { callback?.onProgressUpdate(percent, ampValue) }
        
        if (ampValue > 0) {
            bleManager.sendCommand("SET_AMP1")
            Thread.sleep(450)
            bleManager.sendCommand("$ampValue")
            Thread.sleep(450)
            bleManager.sendCommand("LONG_Vibe")
            Thread.sleep(450)
        }
    }

    fun stopRamp() { 
        isRamping = false 
    }

    /**
     * 查询设备参数
     */
    fun queryParameters(label: String) {
        Thread {
            mainHandler.post { callback?.onLog("[$label] 正在查询频率...") }
            bleManager.sendCommand("ASK_FREQ")
            Thread.sleep(450)
            mainHandler.post { callback?.onLog("[$label] 正在查询振幅...") }
            bleManager.sendCommand("ASK_AMP")
            Thread.sleep(450)
        }.start()
    }
}
