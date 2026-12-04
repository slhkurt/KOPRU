package com.kopru.app.ui.dashboard

import android.content.Intent
import android.provider.Settings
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
import androidx.compose.material3.Switch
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
import com.kopru.app.data.db.entity.StreamMetricEntity
import com.kopru.app.data.db.entity.CashFlowEntity
import com.kopru.app.domain.ReleaseReadinessValidator
import com.kopru.app.domain.ReadinessSeverity
import com.kopru.app.domain.Ern432PreflightValidator
import com.kopru.app.domain.Ern432MessageHeaderBuilder
import com.kopru.app.domain.Ern432ReleaseMappingPlanBuilder
import com.kopru.app.domain.Ern432NewReleaseMessageBuilder
import com.kopru.app.data.repository.DashboardSnapshot
import com.kopru.app.routenote.RouteNoteHandoffSession
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import java.math.BigDecimal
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
    var metadataReleaseId by remember { mutableStateOf<String?>(null) }
    var exportReleaseId by remember { mutableStateOf<String?>(null) }
    var showErnSettings by remember { mutableStateOf(false) }
    var showArtistProfile by remember { mutableStateOf(false) }
    var showStreamDialog by remember { mutableStateOf(false) }
    var showCashFlowDialog by remember { mutableStateOf(false) }
    var ernReleaseId by remember { mutableStateOf<String?>(null) }
    var routeNoteAssistReleaseId by remember { mutableStateOf<String?>(null) }
    val artistSettings by viewModel.settings.collectAsState()
    val streamMetrics by viewModel.streamMetrics.collectAsState()
    val cashFlows by viewModel.cashFlows.collectAsState()
    val context = LocalContext.current
    val screenScope = androidx.compose.runtime.rememberCoroutineScope()
    val artworkPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val release = metadataReleaseId?.let { id -> state.releases.firstOrNull { it.id == id } }
        if (uri != null && release != null) {
            val permissionError = persistDocumentReadPermission(context, uri)
            if (permissionError != null) {
                viewModel.reportMessage(permissionError)
            } else {
                viewModel.selectArtwork(context.applicationContext, release, uri)
            }
        }
    }
    val archivePicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        val releaseId = exportReleaseId
        if (uri != null && releaseId != null) viewModel.exportPackage(context.applicationContext, releaseId, uri)
        exportReleaseId = null
    }

    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("KÖPRÜ") }, actions = { TextButton(onClick = { showStreamDialog = true }) { Text("Dinlenme +") }; TextButton(onClick = { showCashFlowDialog = true }) { Text("Gelir +") }; TextButton(onClick = { showArtistProfile = true }) { Text("Sanatçı profili") }; TextButton(onClick = { showErnSettings = true }) { Text("DDEX") }; TextButton(onClick = { openRouteNote(context) }) { Text("RouteNote") } }) },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showCreateDialog = true }) { Text("+") }
        }
    ) { padding ->
        DashboardContent(
            state = state,
            streamMetrics = streamMetrics,
            cashFlows = cashFlows,
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            onDelete = viewModel::deleteRelease,
            onOpen = { selectedReleaseId = it },
            onReadiness = { readinessReleaseId = it },
            onMetadata = { metadataReleaseId = it },
            onExport = { id -> exportReleaseId = id; archivePicker.launch("KOPRU_RouteNote_Aktarim_Paketi.zip") },
            onErnPreflight = { ernReleaseId = it },
            onRouteNoteAssist = { id ->
                state.releases.firstOrNull { it.id == id }?.let { release ->
                    screenScope.launch {
                        val tracks = viewModel.observeTracks(id).first()
                        RouteNoteHandoffSession.stage(context, release, artistSettings, tracks)
                        routeNoteAssistReleaseId = id
                    }
                }
            }
        )
    }

    routeNoteAssistReleaseId?.let { id ->
        val release = state.releases.firstOrNull { it.id == id }
        if (release == null) routeNoteAssistReleaseId = null
        else RouteNoteAssistDialog(
            releaseTitle = release.title,
            onOpenSettings = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
            onOpenRouteNote = {
                context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://www.routenote.com/")))
            },
            onDismiss = { routeNoteAssistReleaseId = null }
        )
    }

    if (showStreamDialog) {
        StreamMetricDialog(
            onSave = { platform, count, note -> viewModel.recordStreams(platform, count, note) },
            onDismiss = { showStreamDialog = false }
        )
    }

    if (showCashFlowDialog) {
        CashFlowDialog(
            onSave = { type, amount, description, platform, pending ->
                viewModel.recordCashFlow(type, amount, description, platform, pending)
            },
            onDismiss = { showCashFlowDialog = false }
        )
    }

    if (showArtistProfile) {
        ArtistProfileDialog(
            settings = artistSettings,
            onSave = viewModel::saveArtistProfile,
            onDismiss = { showArtistProfile = false }
        )
    }

    if (showErnSettings) {
        ErnSettingsDialog(
            senderDpid = artistSettings.ddexSenderDpid,
            recipientDpid = artistSettings.ddexRecipientDpid,
            language = artistSettings.ddexLanguageAndScriptCode,
            onSave = viewModel::saveErnSettings,
            onDismiss = { showErnSettings = false }
        )
    }

    ernReleaseId?.let { id ->
        val release = state.releases.firstOrNull { it.id == id }
        if (release == null) ernReleaseId = null
        else ErnPreflightDialog(
            release = release,
            tracks = viewModel.observeTracks(id).collectAsState(initial = emptyList()).value,
            settings = artistSettings,
            onDismiss = { ernReleaseId = null }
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

    metadataReleaseId?.let { releaseId ->
        val release = state.releases.firstOrNull { it.id == releaseId }
        if (release == null) metadataReleaseId = null
        else ReleaseMetadataDialog(
            release = release,
            viewModel = viewModel,
            onPickArtwork = { artworkPicker.launch(arrayOf("image/jpeg", "image/png")) },
            onDismiss = { metadataReleaseId = null }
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
    streamMetrics: List<StreamMetricEntity>,
    cashFlows: List<CashFlowEntity>,
    modifier: Modifier = Modifier,
    onDelete: (String) -> Unit,
    onOpen: (String) -> Unit,
    onReadiness: (String) -> Unit,
    onMetadata: (String) -> Unit,
    onExport: (String) -> Unit,
    onErnPreflight: (String) -> Unit,
    onRouteNoteAssist: (String) -> Unit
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
        item {
            Text("Son dinlenme kayıtları", style = MaterialTheme.typography.titleMedium)
            if (streamMetrics.isEmpty()) Text("Henüz manuel dinlenme kaydı yok.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            else streamMetrics.take(3).forEach { metric ->
                Text("${metric.platform} • ${NumberFormat.getIntegerInstance(Locale("tr", "TR")).format(metric.streamCount)} dinlenme")
            }
        }
        item {
            Text("Son finansal kayıtlar", style = MaterialTheme.typography.titleMedium)
            if (cashFlows.isEmpty()) Text("Henüz gelir/gider kaydı yok.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            else cashFlows.take(3).forEach { entry ->
                val label = when (entry.transactionType) {
                    "INCOME" -> "Gelir"
                    "FEE" -> "Komisyon"
                    "WITHDRAWAL" -> "Çekim"
                    else -> "Gider"
                }
                val amount = NumberFormat.getCurrencyInstance(Locale("tr", "TR")).format(entry.amountMinor / 100.0)
                Text("$label • $amount • ${entry.status}")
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
                            TextButton(onClick = { onOpen(release.id) }) { Text("Parçalar") }
                            TextButton(onClick = { onMetadata(release.id) }) { Text("Künye / kapak") }
                            TextButton(onClick = { onReadiness(release.id) }) { Text("Kontrol") }
                            TextButton(onClick = { onErnPreflight(release.id) }) { Text("DDEX ön kontrol") }
                        }
                        Row {
                            TextButton(onClick = { onExport(release.id) }) { Text("RouteNote paketi oluştur") }
                            TextButton(onClick = { onRouteNoteAssist(release.id) }) { Text("Alanları otomatik doldur") }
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
private fun RouteNoteAssistDialog(
    releaseTitle: String,
    onOpenSettings: () -> Unit,
    onOpenRouteNote: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("RouteNote alan yardımcısı") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("\"$releaseTitle\" yayınının künyesi cihazda 30 dakika süreyle hazırlandı.")
                Text("1. KÖPRÜ alan yardımcısını Android Erişilebilirlik ayarlarından etkinleştir.")
                Text("2. RouteNote sayfasını aç ve yayın/parça künye alanlarına dokun. Etiketi ve parça numarası tanınan alanlar otomatik doldurulur.")
                Text("Parola, ödeme, hak sahipliği, sözleşme ve son gönderim alanlarına dokunulmaz. Ses ve kapak dosyalarını RouteNote dosya seçicisinden sen seçersin; son gönderim sende kalır.")
                Text("Bu özellik RouteNote uygulamasında veya desteklenen mobil tarayıcılarda çalışır. Alan etiketleri erişilebilir değilse KÖPRÜ o alanı değiştirmez.")
            }
        },
        confirmButton = {
            Column {
                TextButton(onClick = onOpenSettings) { Text("Erişilebilirlik ayarlarını aç") }
                TextButton(onClick = onOpenRouteNote) { Text("RouteNote'u aç") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Kapat") } }
    )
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
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Yayın adı") }, singleLine = true)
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
    var featuring by remember(track.id) { mutableStateOf(track.featuringArtists) }
    var composers by remember(track.id) { mutableStateOf(track.composers) }
    var lyricists by remember(track.id) { mutableStateOf(track.lyricists) }
    var producers by remember(track.id) { mutableStateOf(track.producers) }
    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val permissionError = persistDocumentReadPermission(context, uri)
            if (permissionError != null) {
                viewModel.reportMessage(permissionError)
            } else {
                viewModel.selectAudio(context.applicationContext, track, uri)
            }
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
                label = { Text("ISRC (ERN XML için zorunlu)") }, singleLine = true
            )
            OutlinedTextField(
                value = featuring, onValueChange = { featuring = it },
                label = { Text("Featuring sanatçılar") }, singleLine = true
            )
            OutlinedTextField(
                value = composers, onValueChange = { composers = it },
                label = { Text("Besteciler (virgülle ayırın)") }, singleLine = true
            )
            OutlinedTextField(
                value = lyricists, onValueChange = { lyricists = it },
                label = { Text("Söz yazarları (virgülle ayırın)") }, singleLine = true
            )
            OutlinedTextField(
                value = producers, onValueChange = { producers = it },
                label = { Text("Prodüktörler (virgülle ayırın)") }, singleLine = true
            )
            TextButton(onClick = {
                viewModel.saveTrackMetadata(track, title, isrc, featuring, composers, lyricists, producers)
            }) {
                Text("Parça künyesini kaydet")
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


@Composable
private fun ReleaseMetadataDialog(
    release: ReleaseBatchEntity,
    viewModel: DashboardViewModel,
    onPickArtwork: () -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember(release.id) { mutableStateOf(release.title) }
    var artist by remember(release.id) { mutableStateOf(release.primaryArtist) }
    var upc by remember(release.id) { mutableStateOf(release.upc.orEmpty()) }
    var label by remember(release.id) { mutableStateOf(release.labelName) }
    var pLine by remember(release.id) { mutableStateOf(release.phonogramCopyright) }
    var cLine by remember(release.id) { mutableStateOf(release.copyright) }
    var genre by remember(release.id) { mutableStateOf(release.genre) }
    var language by remember(release.id) { mutableStateOf(release.language) }
    var explicit by remember(release.id) { mutableStateOf(release.isExplicit) }
    var aiDisclosure by remember(release.id) { mutableStateOf(release.aiDisclosure) }
    var ddexReleaseType by remember(release.id) { mutableStateOf(release.ddexReleaseType.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yayın künyesi") },
        text = {
            Column(
                Modifier.fillMaxWidth().verticalScroll(androidx.compose.foundation.rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(title, { title = it }, label = { Text("Yayın adı") }, singleLine = true)
                OutlinedTextField(value = artist, onValueChange = { artist = it }, label = { Text("Ana sanatçı") }, singleLine = true)
                OutlinedTextField(value = upc, onValueChange = { upc = it }, label = { Text("UPC / EAN (ERN XML için zorunlu)") }, singleLine = true)
                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label / plak şirketi") }, singleLine = true)
                OutlinedTextField(value = pLine, onValueChange = { pLine = it }, label = { Text("℗ Fonogram hakkı") }, singleLine = true)
                OutlinedTextField(value = cLine, onValueChange = { cLine = it }, label = { Text("© Yayın hakkı") }, singleLine = true)
                OutlinedTextField(value = genre, onValueChange = { genre = it }, label = { Text("Tür") }, singleLine = true)
                OutlinedTextField(value = language, onValueChange = { language = it }, label = { Text("Dil kodu (örn. tr)") }, singleLine = true)
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text("Explicit içerik")
                    Spacer(Modifier.weight(1f))
                    Switch(checked = explicit, onCheckedChange = { explicit = it })
                }
                OutlinedTextField(
                    value = aiDisclosure, onValueChange = { aiDisclosure = it },
                    label = { Text("AI beyanı (NOT_USED / USED / NOT_DECLARED)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = ddexReleaseType, onValueChange = { ddexReleaseType = it },
                    label = { Text("DDEX ReleaseType (Single / EP / Album / SingleResourceRelease)") },
                    singleLine = true
                )
                TextButton(onClick = onPickArtwork) { Text("Kapak görseli seç (JPEG/PNG)") }
                Text(
                    release.artworkUri?.let {
                        "Kapak: ${release.artworkWidth}×${release.artworkHeight} • ${release.artworkMimeType}"
                    } ?: "Henüz kapak görseli eklenmedi",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "RouteNote hedefi: 3000×3000 JPEG ve 25 MB altında. KÖPRÜ yerel dosya kontrollerini yapar; platformun son kararı RouteNote moderasyonundadır.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                viewModel.saveReleaseMetadata(
                    release, title, artist, upc, label, pLine, cLine,
                    genre, language, explicit, aiDisclosure, ddexReleaseType
                )
                onDismiss()
            }) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Kapat") } }
    )
}


@Composable
private fun ArtistProfileDialog(
    settings: com.kopru.app.data.settings.ArtistSettings,
    onSave: (String, String, String, String, String, String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var artist by remember { mutableStateOf(settings.artistName) }
    var legalName by remember { mutableStateOf(settings.legalName) }
    var email by remember { mutableStateOf(settings.contactEmail) }
    var composer by remember { mutableStateOf(settings.defaultComposer) }
    var lyricist by remember { mutableStateOf(settings.defaultLyricist) }
    var label by remember { mutableStateOf(settings.labelName) }
    var pLine by remember { mutableStateOf(settings.phonogramCopyright) }
    var cLine by remember { mutableStateOf(settings.copyright) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sanatçı ve RouteNote varsayılanları") },
        text = {
            Column(
                Modifier.fillMaxWidth().verticalScroll(androidx.compose.foundation.rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(artist, { artist = it }, label = { Text("Sanatçı adı") }, singleLine = true)
                OutlinedTextField(legalName, { legalName = it }, label = { Text("Yasal ad") }, singleLine = true)
                OutlinedTextField(email, { email = it }, label = { Text("İletişim e-postası") }, singleLine = true)
                OutlinedTextField(composer, { composer = it }, label = { Text("Varsayılan besteci") }, singleLine = true)
                OutlinedTextField(lyricist, { lyricist = it }, label = { Text("Varsayılan söz yazarı") }, singleLine = true)
                OutlinedTextField(label, { label = it }, label = { Text("Plak şirketi / Label (isteğe bağlı)") }, singleLine = true)
                OutlinedTextField(pLine, { pLine = it }, label = { Text("P-Line / ses kaydı telifi") }, singleLine = true)
                OutlinedTextField(cLine, { cLine = it }, label = { Text("C-Line / eser telifi") }, singleLine = true)
                Text(
                    "Besteci, söz yazarı, P-Line ve C-Line bilgileri yalnızca gerçek katkı ve hak sahipliğini yansıtıyorsa kullan. Boş bırakılan telif alanları otomatik uydurulmaz. Şifre bu profilde saklanmaz.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(artist, legalName, email, composer, lyricist, label, pLine, cLine); onDismiss() }) {
                Text("Profili kaydet")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Kapat") } }
    )
}

@Composable
private fun ErnSettingsDialog(
    senderDpid: String,
    recipientDpid: String,
    language: String,
    onSave: (String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var sender by remember { mutableStateOf(senderDpid) }
    var recipient by remember { mutableStateOf(recipientDpid) }
    var languageCode by remember { mutableStateOf(language) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("DDEX ERN 4.3.2 kimlik ayarları") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("DPID değerlerini DDEX tarafından verilen gerçek kurumsal kimliklerinden gir. Örnek biçim: PADPIDA1234567.")
                OutlinedTextField(
                    value = sender, onValueChange = { sender = it },
                    label = { Text("Gönderen DPID") }, singleLine = true
                )
                OutlinedTextField(
                    value = recipient, onValueChange = { recipient = it },
                    label = { Text("Alıcı DSP DPID") }, singleLine = true
                )
                OutlinedTextField(
                    value = languageCode, onValueChange = { languageCode = it },
                    label = { Text("Mesaj dili (BCP 47)") }, singleLine = true
                )
                Text(
                    "Bu ayarlar yerel cihazda DataStore ile saklanır. DPID oluşturmaz veya doğrulanmış DDEX üyeliği anlamına gelmez.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(sender, recipient, languageCode); onDismiss() }) {
                Text("Kaydet")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Kapat") } }
    )
}

@Composable
private fun ErnPreflightDialog(
    release: ReleaseBatchEntity,
    tracks: List<TrackItemEntity>,
    settings: com.kopru.app.data.settings.ArtistSettings,
    onDismiss: () -> Unit
) {
    val report = remember(release, tracks, settings) {
        Ern432PreflightValidator.validate(release, tracks, settings)
    }
    var headerXml by remember(release.id) { mutableStateOf<String?>(null) }
    var mappingJson by remember(release.id) { mutableStateOf<String?>(null) }
    var ernXml by remember(release.id) { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ERN 4.3.2 ön kontrol") },
        text = {
            Column(
                Modifier.fillMaxWidth().verticalScroll(androidx.compose.foundation.rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    if (report.canCreateMessageDraft) "Kimlik ve yerel metadata ön kontrolü tamamlandı"
                    else "${report.blockerCount} engelleyici eksik var",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (report.canCreateMessageDraft) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.error
                )
                Text("Uyarı: ${report.warningCount}")
                report.issues.forEach { issue ->
                    Text(
                        (if (issue.blocking) "• Eksik: " else "• Uyarı: ") + issue.message,
                        color = if (issue.blocking) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (report.canCreateMessageDraft) {
                    TextButton(onClick = {
                        headerXml = runCatching { Ern432MessageHeaderBuilder.build(settings).xml }
                            .getOrElse { "Başlık oluşturulamadı: ${it.message}" }
                    }) { Text("MessageHeader XML önizle") }
                    TextButton(onClick = {
                        ernXml = runCatching {
                            Ern432NewReleaseMessageBuilder.build(release, tracks, settings).xml
                        }.getOrElse { "ERN mesajı oluşturulamadı: ${it.message ?: "Bilinmeyen hata"}" }
                    }) { Text("Tam NewReleaseMessage XML önizle") }
                }
                headerXml?.let { xml ->
                    Text(xml, style = MaterialTheme.typography.bodySmall)
                }
                ernXml?.let { xml ->
                    Text(xml, style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = {
                    mappingJson = runCatching {
                        Ern432ReleaseMappingPlanBuilder.build(release, tracks).json
                    }.getOrElse { "Eşleme planı oluşturulamadı: " + (it.message ?: "Bilinmeyen hata") }
                }) { Text("Yayın / parça eşleme planını önizle") }
                mappingJson?.let { json ->
                    Text(json, style = MaterialTheme.typography.bodySmall)
                }
                Text(
                    "Tam NewReleaseMessage XML taslağı yalnızca seçilen temel audio alanlarını içerir. XSD/AVS/profile/Schematron doğrulaması, DSP profili, DealList, kapak Image resource eşlemesi ve gerçek DSP teslimatı henüz yoktur.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Kapat") } }
    )
}


/**
 * OpenDocument grants a temporary read grant and, when supported by the provider,
 * a persistable grant. Never store a document URI when the durable grant failed:
 * doing so would create a record that cannot reliably be exported later.
 */
private fun persistDocumentReadPermission(
    context: android.content.Context,
    uri: android.net.Uri
): String? = try {
    context.contentResolver.takePersistableUriPermission(
        uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
    )
    null
} catch (error: SecurityException) {
    "Dosya sağlayıcısı kalıcı okuma izni vermedi. Dosyayı cihazdaki yerel bir klasöre kaydedip yeniden seçin."
} catch (error: IllegalArgumentException) {
    "Seçilen dosya kalıcı belge iznini desteklemiyor. Dosyayı cihazdaki yerel bir klasöre kaydedip yeniden seçin."
}


@Composable
private fun StreamMetricDialog(
    onSave: (String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var platform by remember { mutableStateOf("Spotify") }
    var count by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Dinlenme kaydı ekle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(platform, { platform = it }, label = { Text("Platform") }, singleLine = true)
                OutlinedTextField(count, { count = it.filter(Char::isDigit) }, label = { Text("Dinlenme sayısı") }, singleLine = true)
                OutlinedTextField(note, { note = it }, label = { Text("Kaynak / not (isteğe bağlı)") }, singleLine = true)
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Text("Bu kayıt manuel girilir; platform API'sinden otomatik çekilmiş veri değildir.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                error = when {
                    platform.isBlank() -> "Platform adı gerekli."
                    count.toLongOrNull() == null || count.toLong() <= 0 -> "Geçerli bir dinlenme sayısı girin."
                    else -> null
                }
                if (error == null) { onSave(platform, count, note); onDismiss() }
            }) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } }
    )
}

@Composable
private fun CashFlowDialog(
    onSave: (String, String, String, String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var type by remember { mutableStateOf("INCOME") }
    var amount by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var platform by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Gelir / gider kaydı") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { type = "INCOME" }) { Text(if (type == "INCOME") "✓ Gelir" else "Gelir") }
                    TextButton(onClick = { type = "EXPENSE"; pending = false }) { Text(if (type == "EXPENSE") "✓ Gider" else "Gider") }
                    TextButton(onClick = { type = "FEE"; pending = false }) { Text(if (type == "FEE") "✓ Komisyon" else "Komisyon") }
                }
                OutlinedTextField(amount, { amount = it.filter { c -> c.isDigit() || c == ',' || c == '.' } }, label = { Text("Tutar (TL, ör. 125,50)") }, singleLine = true)
                OutlinedTextField(description, { description = it }, label = { Text("Açıklama") }, singleLine = true)
                OutlinedTextField(platform, { platform = it }, label = { Text("Platform (isteğe bağlı)") }, singleLine = true)
                if (type == "INCOME") {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text("Ödeme bekleniyor")
                        Spacer(Modifier.weight(1f))
                        Switch(checked = pending, onCheckedChange = { pending = it })
                    }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Text("Tutar TRY olarak saklanır. Kayıt manuel muhasebe girdisidir.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val normalized = amount.trim().let { if (it.contains(",")) it.replace(".", "").replace(",", ".") else it }
                val valid = runCatching { BigDecimal(normalized).movePointRight(2).longValueExact() }.getOrNull()
                error = when {
                    valid == null || valid <= 0 -> "Geçerli bir tutar girin."
                    else -> null
                }
                if (error == null) { onSave(type, amount, description, platform, pending); onDismiss() }
            }) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } }
    )
}


private fun openRouteNote(context: android.content.Context) {
    val appIntent = context.packageManager.getLaunchIntentForPackage("com.routenote.app")
    if (appIntent != null) context.startActivity(appIntent)
    else context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://www.routenote.com/")))
}
