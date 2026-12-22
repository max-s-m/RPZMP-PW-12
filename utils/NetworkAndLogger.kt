package com.example.pw12.utils

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Перевірка наявності активного інтернет-з'єднання через ConnectivityManager.
 */
class NetworkChecker(private val context: Context) {
    fun isInternetAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}

/**
 * Реєстрація помилок мережевих запитів у локальний файл журналу substation_errors.log.
 */
class FileErrorLogger(context: Context) {
    private val logFile = File(context.filesDir, "substation_errors.log")
    private val formatter = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    fun logError(source: String, message: String) {
        val line = "[${formatter.format(Date())}] $source: $message\n"
        logFile.appendText(line)
    }

    fun readLogs(): List<String> {
        if (!logFile.exists()) return emptyList()
        return logFile.readLines().reversed().take(20)
    }

    fun clearLogs() {
        if (logFile.exists()) logFile.writeText("")
    }
}