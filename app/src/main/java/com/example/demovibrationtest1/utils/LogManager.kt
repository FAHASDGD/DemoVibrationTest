package com.example.demovibrationtest1.utils

import androidx.lifecycle.MutableLiveData

/**
 * 集中管理日志，支持 LiveData 实时更新
 */
object LogManager {
    private val logList = mutableListOf<String>()
    val logsLiveData = MutableLiveData<String>()
    private const val MAX_LOGS = 1000

    fun appendLog(msg: String) {
        synchronized(logList) {
            logList.add(msg)
            if (logList.size > MAX_LOGS) {
                logList.removeAt(0)
            }
            logsLiveData.postValue(logList.joinToString("\n"))
        }
    }

    fun getLogs(): String {
        synchronized(logList) {
            return logList.joinToString("\n")
        }
    }

    fun clear() {
        synchronized(logList) {
            logList.clear()
            logsLiveData.postValue("")
        }
    }
}
