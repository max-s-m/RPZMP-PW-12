package com.example.pw12.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pw12.viewmodel.ErrorHandlingViewModel

@Composable
fun ErrorLevel2(vm: ErrorHandlingViewModel = viewModel()) {
    val snackbarHostState = remember { SnackbarHostState() }
    val status by vm.statusText.collectAsState()
    val dialogError by vm.dialogError.collectAsState()

    LaunchedEffect(Unit) {
        vm.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (dialogError != null) {
        AlertDialog(
            onDismissRequest = { vm.dismissDialog() },
            title = { Text("Помилка мережевого запиту") },
            text = { Text(dialogError!!) },
            confirmButton = {
                TextButton(onClick = { vm.dismissDialog() }) { Text("Зрозуміло") }
            }
        )
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Середній: ErrorHandler + Snackbar / Dialog", style = MaterialTheme.typography.titleMedium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { vm.performRequest("404", useDialog = false) }, modifier = Modifier.weight(1f)) {
                    Text("404 → Snackbar")
                }
                OutlinedButton(onClick = { vm.performRequest("500", useDialog = true) }, modifier = Modifier.weight(1f)) {
                    Text("500 → Dialog")
                }
            }
            Text("Стан: $status")
        }
    }
}