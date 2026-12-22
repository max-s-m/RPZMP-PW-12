package com.example.pw12.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pw12.viewmodel.ErrorHandlingViewModel

/**
 * Просунутий рівень: автоматичний retry при тимчасових помилках (503/IO),
 * різні повідомлення для HTTP-кодів та перегляд файлу журналу помилок.
 */
@Composable
fun ErrorLevel3(vm: ErrorHandlingViewModel = viewModel()) {
    val snackbarHostState = remember { SnackbarHostState() }
    val status by vm.statusText.collectAsState()
    val isLoading by vm.isLoading.collectAsState()
    val logs by vm.errorLogs.collectAsState()

    LaunchedEffect(Unit) {
        vm.snackbarEvents.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp), contentAlignment = Alignment.TopCenter) {
            Column(modifier = Modifier.widthIn(max = 560.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Просунутий: Retry + Журнал у файл", style = MaterialTheme.typography.titleLarge)
                Text(status, style = MaterialTheme.typography.bodyMedium)

                if (isLoading) CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = { vm.performRequest("retry_503", enableRetry = true) },
                        modifier = Modifier.weight(1f)
                    ) { Text("503 з Retry (3 спроби)") }
                    OutlinedButton(
                        onClick = { vm.performRequest("io_error", enableRetry = true) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Обрив мережі") }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { vm.performRequest("400") }, modifier = Modifier.weight(1f)) { Text("400") }
                    OutlinedButton(onClick = { vm.performRequest("401") }, modifier = Modifier.weight(1f)) { Text("401") }
                    OutlinedButton(onClick = { vm.performRequest("404") }, modifier = Modifier.weight(1f)) { Text("404") }
                    OutlinedButton(onClick = { vm.performRequest("500") }, modifier = Modifier.weight(1f)) { Text("500") }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Журнал (substation_errors.log):", style = MaterialTheme.typography.titleSmall)
                    TextButton(onClick = { vm.clearLogs() }) { Text("Очистити") }
                }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(logs) { line ->
                        Text(text = line, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}