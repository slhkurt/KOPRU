package com.kopru.app.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kopru.app.data.repository.DashboardSnapshot
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(viewModel: DashboardViewModel) {
    val state by viewModel.dashboard.collectAsState()
    val message by viewModel.message.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    var showCreateDialog by remember { mutableStateOf(false) }

    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("KÖPRÜ") }) },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showCreateDialog = true }) {
                Text("+")
            }
        }
    ) { padding ->
        DashboardContent(
            state = state,
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            onDelete = viewModel::deleteRelease
        )
    }

    if (showCreateDialog) {
        CreateReleaseDialog(
            onDismiss = { showCreateDialog = false },
            onSave = { title, tracks ->
                viewModel.createRelease(title, tracks)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun DashboardContent(
    state: DashboardSnapshot,
    modifier: Modifier = Modifier,
    onDelete: (String) -> Unit
) {
    val currency = remember {
        NumberFormat.getCurrencyInstance(Locale("tr", "TR"))
    }
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("NOKTASIZ • Müzik operasyon merkezi", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text("Yayınlarını, dinlenmelerini ve gelirini tek yerde takip et.",
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCard("Yayın", state.releases.size.toString(), Modifier.weight(1f))
                MetricCard("Dinlenme", state.totalStreams.toString(), Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCard("Net bakiye", currency.format(state.netBalanceMinor / 100.0), Modifier.weight(1f))
                MetricCard("Bekleyen", currency.format(state.pendingIncomeMinor / 100.0), Modifier.weight(1f))
            }
        }
        item {
            Text("Yayın taslakları", style = MaterialTheme.typography.titleLarge)
        }
        if (state.releases.isEmpty()) {
            item {
                Card {
                    Column(Modifier.padding(18.dp)) {
                        Text("Henüz yayın yok", style = MaterialTheme.typography.titleMedium)
                        Text("İlk yayın taslağını oluşturmak için + düğmesine dokun.")
                    }
                }
            }
        } else {
            items(state.releases, key = { it.id }) { release ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(release.title, style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f))
                            Text(release.batchState, color = MaterialTheme.colorScheme.secondary)
                        }
                        Text("Sanatçı: ${release.primaryArtist}")
                        Text(
                            "Planlanan tarih: " + SimpleDateFormat("dd.MM.yyyy", Locale("tr", "TR"))
                                .format(Date(release.releaseDateEpoch)),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = { onDelete(release.id) }) { Text("Taslağı sil") }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(Modifier.padding(14.dp)) {
            Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun CreateReleaseDialog(
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var tracks by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni yayın taslağı") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title, onValueChange = { title = it },
                    label = { Text("Yayın adı") }, singleLine = true
                )
                OutlinedTextField(
                    value = tracks, onValueChange = { tracks = it },
                    label = { Text("Parça adları") },
                    placeholder = { Text("Her satıra bir parça (1–6)") },
                    minLines = 3
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (title.isBlank()) error = "Yayın adı boş bırakılamaz."
                else if (tracks.split("\n", ",", ";").map(String::trim).filter(String::isNotEmpty).isEmpty())
                    error = "En az bir parça adı girin."
                else if (tracks.split("\n", ",", ";").map(String::trim).filter(String::isNotEmpty).size > 6)
                    error = "Bir yayında en fazla 6 parça olabilir."
                else onSave(title, tracks)
            }) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } }
    )
}
