package com.example.demovibrationtest1.ble

import android.annotation.SuppressLint
import android.bluetooth.*
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import java.nio.charset.StandardCharsets
import java.util.*

@SuppressLint("MissingPermission")
class BleManager(private val context: Context) {

    private val bluetoothAdapter: BluetoothAdapter? by lazy {
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
    }
    private val bluetoothLeScanner: BluetoothLeScanner? get() = bluetoothAdapter?.bluetoothLeScanner
    private var bluetoothGatt: BluetoothGatt? = null
    private var writeCharacteristic: BluetoothGattCharacteristic? = null
    private var notifyCharacteristic: BluetoothGattCharacteristic? = null

    // 使用专门的后台线程处理所有 BLE 操作，确保指令按序且带间隔发送
    private val bleThread = HandlerThread("BleThread-${System.currentTimeMillis()}").apply { start() }
    private val bleHandler = Handler(bleThread.looper)

    interface BleCallback {
        fun onConnectionStateChange(connected: Boolean)
        fun onServicesDiscovered(success: Boolean)
        fun onDataReceived(data: String)
        fun onHexReceived(hexString: String, bytes: ByteArray) {}
        fun onLog(message: String)
    }
    var callback: BleCallback? = null

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt?, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                callback?.onLog("GATT Connected")
                gatt?.discoverServices()
                callback?.onConnectionStateChange(true)
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                callback?.onLog("GATT Disconnected")
                callback?.onConnectionStateChange(false)
                writeCharacteristic = null
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt?, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS || gatt == null) return
            var wChar: BluetoothGattCharacteristic? = null
            var nChar: BluetoothGattCharacteristic? = null
            for (service in gatt.services) {
                val sUuid = service.uuid.toString().lowercase()
                if (sUuid.startsWith("00001800") || sUuid.startsWith("00001801") || sUuid.startsWith("0000180a")) continue
                for (ch in service.characteristics) {
                    val cUuid = ch.uuid.toString().lowercase()
                    val prop = ch.properties
                    val canWrite = (prop and BluetoothGattCharacteristic.PROPERTY_WRITE != 0) || (prop and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE != 0)
                    val canNotify = (prop and BluetoothGattCharacteristic.PROPERTY_NOTIFY != 0) || (prop and BluetoothGattCharacteristic.PROPERTY_INDICATE != 0)
                    if (cUuid.contains("ffe1") || cUuid.contains("fff2") || cUuid.contains("6e400002")) {
                        if (canWrite) wChar = ch
                        if (canNotify) nChar = ch
                    } else if (wChar == null && canWrite) {
                        wChar = ch
                    } else if (nChar == null && canNotify) {
                        nChar = ch
                    }
                }
            }
            writeCharacteristic = wChar
            notifyCharacteristic = nChar
            if (writeCharacteristic != null) {
                callback?.onLog("Write Char Bound: ${writeCharacteristic?.uuid?.toString()?.substring(0, 8)}")
                if (notifyCharacteristic != null) enableBleNotification(gatt, notifyCharacteristic!!)
                
                // 请求高连接优先级以降低延迟
                gatt.requestConnectionPriority(BluetoothGatt.CONNECTION_PRIORITY_HIGH)
                
                callback?.onServicesDiscovered(true)
            } else {
                callback?.onLog("Write Char Not Found")
                callback?.onServicesDiscovered(false)
            }
        }

        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, value: ByteArray) {
            handleReceivedData(value)
        }

        @Deprecated("Deprecated in Java")
        override fun onCharacteristicChanged(gatt: BluetoothGatt?, characteristic: BluetoothGattCharacteristic?) {
            characteristic?.value?.let { handleReceivedData(it) }
        }
    }

    private fun handleReceivedData(bytes: ByteArray) {
        val text = String(bytes, StandardCharsets.UTF_8).trim()
        val hexString = bytes.toHexString()
        if (text.isNotEmpty()) callback?.onDataReceived(text)
        callback?.onHexReceived(hexString, bytes)
    }

    private fun enableBleNotification(gatt: BluetoothGatt, ch: BluetoothGattCharacteristic) {
        gatt.setCharacteristicNotification(ch, true)
        val cccdUuid = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
        ch.getDescriptor(cccdUuid)?.let { descriptor ->
            val value = if ((ch.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY) != 0) BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE else BluetoothGattDescriptor.ENABLE_INDICATION_VALUE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) gatt.writeDescriptor(descriptor, value) else { 
                @Suppress("DEPRECATION")
                descriptor.value = value
                gatt.writeDescriptor(descriptor) 
            }
        }
    }

    fun startScan(scanCallback: ScanCallback) = bleHandler.post { bluetoothLeScanner?.startScan(scanCallback) }
    fun stopScan(scanCallback: ScanCallback) = bleHandler.post { bluetoothLeScanner?.stopScan(scanCallback) }
    
    fun connect(address: String) = bleHandler.post {
        bluetoothAdapter?.getRemoteDevice(address)?.let { 
            bluetoothGatt = it.connectGatt(context, false, gattCallback) 
        } 
    }
    
    fun disconnect() = bleHandler.post {
        bluetoothGatt?.disconnect()
    }

    /**
     * 发送字符串指令（如旧版的 ASCII 字符串）。
     */
    fun sendCommand(cmd: String) {
        bleHandler.post {
            sendBytesInternal("$cmd\n".toByteArray(StandardCharsets.UTF_8))
        }
    }

    /**
     * 直接发送 HEX 字符串，例如 "AA 55 01 02" 或 "AA550102"
     */
    fun sendHex(hexString: String) {
        bleHandler.post {
            try {
                val bytes = hexString.hexToByteArray()
                sendBytesInternal(bytes)
            } catch (e: Exception) {
                callback?.onLog("HEX解析错误: ${e.message}")
            }
        }
    }

    /**
     * 直接发送 ByteArray 字节数组
     */
    fun sendHexBytes(bytes: ByteArray) {
        bleHandler.post {
            sendBytesInternal(bytes)
        }
    }

    private fun sendBytesInternal(data: ByteArray) {
        val ch = writeCharacteristic ?: return
        val gatt = bluetoothGatt ?: return
        val writeType = if ((ch.properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0) 
            BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE else BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeCharacteristic(ch, data, writeType)
        } else {
            @Suppress("DEPRECATION")
            ch.value = data
            ch.writeType = writeType
            gatt.writeCharacteristic(ch)
        }
        Thread.sleep(450)
    }

    fun close() { 
        bleHandler.post {
            bluetoothGatt?.close()
            bluetoothGatt = null
            writeCharacteristic = null
            notifyCharacteristic = null 
        }
        bleThread.quitSafely()
    }

    companion object {
        fun String.hexToByteArray(): ByteArray {
            val cleanHex = this.replace(" ", "").replace("0x", "", ignoreCase = true)
            require(cleanHex.length % 2 == 0) { "HEX 字符串长度必须为偶数" }
            val result = ByteArray(cleanHex.length / 2)
            for (i in result.indices) {
                val index = i * 2
                result[i] = cleanHex.substring(index, index + 2).toInt(16).toByte()
            }
            return result
        }

        fun ByteArray.toHexString(): String {
            return joinToString(" ") { "%02X".format(it) }
        }
    }
}
