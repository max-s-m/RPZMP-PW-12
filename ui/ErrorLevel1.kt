package com.example.pw12.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pw12.viewmodel.ErrorHandlingViewModel

@Composable
fun ErrorLevel1(vm: ErrorHandlingViewModel = viewModel()) {
    val status by vm.statusText.collectAsState()
    var stationCode by remember { mutableStateOf("17") }
    var offlineMode by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Базовий рівень: перевірка інтернету", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = stationCode,
            onValueChange = { stationCode = it; validationError = null },
            label = { Text("Номер підстанції") },
            modifier = Modifier.fillMaxWidth()
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = offlineMode, onCheckedChange = { offlineMode = it })
            Text("Симулювати відсутність інтернету")
        }
        Button(
            onClick = {
                if (stationCode.isBlank()) {
                    validationError = "Некоректне введення: вкажіть номер підстанції"
                } else {
                    vm.performRequest(mode = "ok", simulateNoInternet = offlineMode)
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Виконати запит") }

        Text(
            text = validationError ?: status,
            color = if (validationError != null || status.contains("Відсутнє")) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
        )
    }
}