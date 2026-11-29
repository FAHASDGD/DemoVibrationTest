package com.example.demovibrationtest1.ble

import com.example.demovibrationtest1.ble.BleManager.Companion.toHexString

/**
 * 独立的 HEX 指令控制管理器
 * 专门用于处理 HEX 进制控制指令的组装、解析与发送
 */
class HexControlManager(private val bleManager: BleManager) {

    interface HexLogCallback {
        fun onLog(message: String)
    }

    var logCallback: HexLogCallback? = null

    private fun log(message: String) {
        logCallback?.onLog(message)
    }

    /**
     * 直接发送 HEX 格式字符串（例如 "AA 55 01 02" 或 "AA550102"）
     */
    fun sendHex(hexString: String) {
        log("▶ 发送 HEX 指令: $hexString")
        bleManager.sendHex(hexString)
    }

    /**
     * 直接发送 ByteArray 字节数组 HEX 指令
     */
    fun sendHexBytes(bytes: ByteArray) {
        log("▶ 发送 HEX 字节: ${bytes.toHexString()}")
        bleManager.sendHexBytes(bytes)
    }

    /**
     * 构建通用 HEX 数据包结构并发送
     * @param header 帧头 (例如 byteArrayOf(0xAA.toByte(), 0x55.toByte()))
     * @param cmdId 功能指令码 (例如 0x01)
     * @param payload 数据载荷
     */
    fun sendHexPacket(header: ByteArray, cmdId: Byte, payload: ByteArray = byteArrayOf()) {
        val packet = ByteArray(header.size + 1 + payload.size)
        System.arraycopy(header, 0, packet, 0, header.size)
        packet[header.size] = cmdId
        if (payload.isNotEmpty()) {
            System.arraycopy(payload, 0, packet, header.size + 1, payload.size)
        }
        sendHexBytes(packet)
    }

    /**
     * HEX 码设置频率 (厂家格式模板，后续可替换为具体 HEX 协议)
     */
    fun sendSetFrequencyHex(freq: Int) {
        val hexCmd = "AA 55 01 " + String.format("%02X", freq)
        sendHex(hexCmd)
    }

    /**
     * HEX 码设置振幅 (厂家格式模板，后续可替换为具体 HEX 协议)
     */
    fun sendSetAmplitudeHex(amp: Int) {
        val hexCmd = "AA 55 02 " + String.format("%02X", amp)
        sendHex(hexCmd)
    }

    /**
     * HEX 码触发震动 (厂家格式模板，后续可替换为具体 HEX 协议)
     */
    fun sendTriggerVibrationHex() {
        sendHex("AA 55 03 01")
    }
}
