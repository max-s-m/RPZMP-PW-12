package com.example.pw12.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pw12.network.CentralizedErrorHandler
import com.example.pw12.network.SubstationErrorClient
import com.example.pw12.network.SubstationTelemetry
import com.example.pw12.utils.FileErrorLogger
import com.example.pw12.utils.NetworkChecker
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

class ErrorHandlingViewModel(application: Application) : AndroidViewModel(application) {
    private val networkChecker = NetworkChecker(application)
    private val logger = FileErrorLogger(application)
    private val errorHandler = CentralizedErrorHandler(logger)
    private val api = SubstationErrorClient.api

    private val _telemetry = MutableStateFlow<SubstationTelemetry?>(null)
    val telemetry: StateFlow<SubstationTelemetry?> = _telemetry.asStateFlow()

    private val _statusText = MutableStateFlow("Очікування запиту")
    val statusText: StateFlow<String> = _statusText.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorLogs = MutableStateFlow(logger.readLogs())
    val errorLogs: StateFlow<List<String>> = _errorLogs.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>()
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _dialogError = MutableStateFlow<String?>(null)
    val dialogError: StateFlow<String?> = _dialogError.asStateFlow()

    fun dismissDialog() { _dialogError.value = null }

    fun clearLogs() {
        logger.clearLogs()
        _errorLogs.value = emptyList()
    }

    /**
     * Виконання запиту з попередньою перевіркою мережі, централізованим перехопленням
     * помилок та опціональним retry для тимчасових збоїв (503 / IOException).
     */
    fun performRequest(
        mode: String,
        simulateNoInternet: Boolean = false,
        enableRetry: Boolean = false,
        useDialog: Boolean = false
    ) {
        if (simulateNoInternet || !networkChecker.isInternetAvailable()) {
            val msg = "Відсутнє інтернет-з'єднання! Перевірте Wi-Fi або мобільну мережу."
            logger.logError("NetworkCheck", msg)
            _errorLogs.value = logger.readLogs()
            _statusText.value = msg
            viewModelScope.launch {
                if (useDialog) _dialogError.value = msg else _snackbarEvents.emit(msg)
            }
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            val maxAttempts = if (enableRetry) 3 else 1

            for (attempt in 1..maxAttempts) {
                try {
                    _statusText.value = "Виконання запиту (спроба $attempt/$maxAttempts)..."
                    val data = api.fetchTelemetry(mode)
                    _telemetry.value = data
                    _statusText.value = "Успішно: ${data.powerMw} МВт (${data.frequencyHz} Гц)"
                    _isLoading.value = false
                    return@launch
                } catch (e: Throwable) {
                    val isTransient = e is IOException || (e is HttpException && e.code() == 503)
                    val handledMsg = errorHandler.handle(e, "Спроба $attempt")
                    _errorLogs.value = logger.readLogs()

                    if (enableRetry && isTransient && attempt < maxAttempts) {
                        _statusText.value = "$handledMsg -> Повтор через 0.6 с..."
                        delay(600)
                    } else {
                        _statusText.value = handledMsg
                        if (useDialog) _dialogError.value = handledMsg else _snackbarEvents.emit(handledMsg)
                        _isLoading.value = false
                        return@launch
                    }
                }
            }
        }
    }
}