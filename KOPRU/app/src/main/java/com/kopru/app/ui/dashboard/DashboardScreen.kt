package com.kopru.app.ui.dashboard

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kopru.app.data.db.entity.TrackItemEntity
import com.kopru.app.data.db.entity.ReleaseBatchEntity
import com.kopru.app.domain.ReleaseReadinessValidator
import com.kopru.app.domain.ReadinessSeverity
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
    var selectedReleaseId by remember { mutableStateOf<String?>(null) }
    var readinessReleaseId by remember { mutableStateOf<String?>(null) }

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
            FloatingActionButton(onClick = { showCreateDialog = true }) { Text("+") }
        }
    ) { padding ->
        DashboardContent(
            state = state,
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            onDelete = viewModel::deleteRelease,
            onOpen = { selectedReleaseId = it },
            onReadiness = { readinessReleaseId = it }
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

    readinessReleaseId?.let { releaseId ->
        val release = state.releases.firstOrNull { it.id == releaseId }
        if (release == null) readinessReleaseId = null
        else ReleaseReadinessDialog(
            release = release,
            viewModel = viewModel,
            onDismiss = { readinessReleaseId = null }
        )
    }

    selectedReleaseId?.let { releaseId ->
        val release = state.releases.firstOrNull { it.id == releaseId }
        if (release == null) selectedReleaseId = null
        else TrackAssetsDialog(
            releaseTitle = release.title,
            releaseId = releaseId,
            viewModel = viewModel,
            onDismiss = { selectedReleaseId = null }
        )
    }
}

@Composable
private fun DashboardContent(
    state: DashboardSnapshot,
    modifier: Modifier = Modifier,
    onDelete: (String) -> Unit,
    onOpen: (String) -> Unit,
    onReadiness: (String) -> Unit
) {
    val currency = remember { NumberFormat.getCurrencyInstance(Locale("tr", "TR")) }
    LazyColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
        item { Text("Yayın taslakları", style = MaterialTheme.typography.titleLarge) }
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
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text(release.title, style = MaterialTheme.typography.titleMedium)
                        Text("Sanatçı: ${release.primaryArtist}")
                        Text(
                            "Planlanan tarih: " + SimpleDateFormat("dd.MM.yyyy", Locale("tr", "TR"))
                                .format(Date(release.releaseDateEpoch)),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row {
                            TextButton(onClick = { onOpen(release.id) }) { Text("Parça bilgileri") }
                            TextButton(onClick = { onReadiness(release.id) }) { Text("Yayın kontrolü") }
                            TextButton(onClick = { onDelete(release.id) }) { Text("Taslağı sil") }
                        }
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
private fun CreateReleaseDialog(onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var title by remember { mutableStateOf("") }
    var tracks by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni yayın taslağı") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Yayın adı") }, singleLine = true)
                OutlinedTextField(
                    tracks, { tracks = it }, label = { Text("Parça adları") },
                    placeholder = { Text("Her satıra bir parça (1–6)") }, minLines = 3
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val names = tracks.split("\n", ",", ";").map(String::trim).filter(String::isNotEmpty)
                error = when {
                    title.isBlank() -> "Yayın adı boş bırakılamaz."
                    names.isEmpty() -> "En az bir parça adı girin."
                    names.size > 6 -> "Bir yayında en fazla 6 parça olabilir."
                    else -> null
                }
                if (error == null) onSave(title, tracks)
            }) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } }
    )
}

@Composable
private fun TrackAssetsDialog(
    releaseTitle: String,
    releaseId: String,
    viewModel: DashboardViewModel,
    onDismiss: () -> Unit
) {
    val tracks by viewModel.observeTracks(releaseId).collectAsState(initial = emptyList())
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(releaseTitle) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(tracks, key = { it.id }) { track ->
                    TrackAssetEditor(track, viewModel)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Kapat") } }
    )
}

@Composable
private fun TrackAssetEditor(track: TrackItemEntity, viewModel: DashboardViewModel) {
    val context = LocalContext.current
    var title by remember(track.id) { mutableStateOf(track.title) }
    var isrc by remember(track.id) { mutableStateOf(track.isrc.orEmpty()) }
    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.selectAudio(context.applicationContext, track, uri)
        }
    }

    Card {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("${track.trackNumber}. Parça", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
                value = title, onValueChange = { title = it },
                label = { Text("Parça adı") }, singleLine = true
            )
            OutlinedTextField(
                value = isrc, onValueChange = { isrc = it },
                label = { Text("ISRC (isteğe bağlı)") }, singleLine = true
            )
            TextButton(onClick = { viewModel.saveTrackMetadata(track, title, isrc) }) {
                Text("Bilgileri kaydet")
            }
            Text(
                track.audioDurationMs?.let {
                    "Ses dosyası eklendi • ${it / 1000}s • ${track.audioMimeType}"
                } ?: "Henüz ses dosyası eklenmedi",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = { audioPicker.launch(arrayOf("audio/*")) }) {
                Text(if (track.audioUri == null) "Ses dosyası seç" else "Ses dosyasını değiştir")
            }
        }
    }
}


@Composable
private fun ReleaseReadinessDialog(
    release: ReleaseBatchEntity,
    viewModel: DashboardViewModel,
    onDismiss: () -> Unit
) {
    val tracks by viewModel.observeTracks(release.id).collectAsState(initial = emptyList())
    val report = remember(release, tracks) {
        ReleaseReadinessValidator.validate(release, tracks)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Dağıtım öncesi kontrol") },
        text = {
            Column(
                Modifier.fillMaxWidth().verticalScroll(androidx.compose.foundation.rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    if (report.isReady) "Ön kontrol: engelleyici eksik yok"
                    else "Ön kontrol: ${report.blockerCount} engelleyici eksik",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (report.isReady) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.error
                )
                Text("Uyarı: ${report.warningCount}")
                if (report.issues.isEmpty()) {
                    Text("Kontrol edilen alanlarda eksik bulunmadı.")
                } else {
                    report.issues.forEach { issue ->
                        Text(
                            (if (issue.severity == ReadinessSeverity.BLOCKER) "• Eksik: " else "• Uyarı: ") + issue.message,
                            color = if (issue.severity == ReadinessSeverity.BLOCKER)
                                MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    "Bu yerel ön kontroldür. Dağıtım sağlayıcısının teknik şartnamesi, hak sahipliği incelemesi, ses kalite kontrolü ve DDEX şema doğrulamasının yerine geçmez.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Kapat") } }
    )
}
