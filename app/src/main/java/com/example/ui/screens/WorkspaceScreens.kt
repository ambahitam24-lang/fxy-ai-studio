package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.copyToClipboard
import com.example.core.shareTextAsset
import com.example.data.FxyAsset
import com.example.data.FxyJob
import com.example.data.FxyProject
import com.example.data.FxyUsage
import com.example.data.JobStatus
import com.example.data.MODEL_FLASH_LITE
import com.example.data.MODEL_HYDROGEN
import com.example.data.ProviderRegistry
import com.example.data.StudioType
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.ProviderNoticeBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.CyanSoft
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ElectricPurpleSoft
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToLong

@Composable
fun MyProjectsScreen(
    projects: List<FxyProject>,
    onCreateProject: (title: String, studio: StudioType, summary: String, onDone: (Boolean) -> Unit) -> Unit,
    onRenameProject: (id: String, newTitle: String) -> Unit,
    onDeleteProject: (id: String) -> Unit
) {
    val context = LocalContext.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<FxyProject?>(null) }
    var previewTarget by remember { mutableStateOf<FxyProject?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionHeader(
            title = "My Projects",
            subtitle = "${projects.size} proyek pribadi tersimpan di Cloud Firestore",
            trailing = {
                OutlinedButton(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.testTag("create_project_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Baru", color = NeonCyan)
                }
            }
        )

        if (projects.isEmpty()) {
            GlassCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Outlined.FolderOpen, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(28.dp))
                    Text("Belum ada proyek. Klik 'Baru' atau mulai berkarya dari studio AI.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        } else {
            projects.forEach { project ->
                GlassCard(
                    accentColor = if (project.demoMode) StatusWarning else ElectricPurple,
                    onClick = { previewTarget = project }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(project.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                "${project.resolvedStudio().label} • ${if (project.demoMode) "DEMO" else project.resolvedStatus().label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (project.demoMode) StatusWarning else NeonCyan
                            )
                        }
                        Row {
                            IconButton(onClick = { renameTarget = project }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Ganti nama", tint = TextSecondary, modifier = Modifier.size(18.dp))
                            }
                            if (project.outputText.isNotBlank()) {
                                IconButton(onClick = { shareTextAsset(context, project.title, project.outputText) }) {
                                    Icon(Icons.Outlined.Share, contentDescription = "Ekspor", tint = NeonCyan, modifier = Modifier.size(18.dp))
                                }
                            }
                            IconButton(onClick = { onDeleteProject(project.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus", tint = StatusError, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    if (project.summary.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(project.summary, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var title by remember { mutableStateOf("") }
        var summary by remember { mutableStateOf("") }
        var studio by remember { mutableStateOf(StudioType.VIDEO) }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = GlassSurface,
            title = { Text("Buat Proyek Baru", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Judul Proyek") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = summary,
                        onValueChange = { summary = it },
                        label = { Text("Ringkasan / Catatan") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(StudioType.VIDEO, StudioType.WEBSITE, StudioType.DESIGN).forEach { st ->
                            FilterChip(
                                selected = studio == st,
                                onClick = { studio = st },
                                label = { Text(st.shortLabel) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank(),
                    onClick = {
                        onCreateProject(title, studio, summary) { ok ->
                            if (ok) showCreateDialog = false
                        }
                    }
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Batal") }
            }
        )
    }

    renameTarget?.let { target ->
        var newTitle by remember(target.id) { mutableStateOf(target.title) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = GlassSurface,
            title = { Text("Ubah Nama Proyek", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it },
                    label = { Text("Judul Baru") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = newTitle.isNotBlank(),
                    onClick = {
                        onRenameProject(target.id, newTitle)
                        renameTarget = null
                    }
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Batal") }
            }
        )
    }

    previewTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { previewTarget = null },
            containerColor = GlassSurface,
            title = { Text(target.title, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${target.resolvedStudio().label} • ${target.resolvedStatus().label}", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                    Text(
                        target.outputText.ifBlank { target.prompt.ifBlank { "Belum ada output." } },
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFont),
                        color = TextPrimary,
                        maxLines = 18,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    shareTextAsset(context, target.title, target.outputText.ifBlank { target.prompt })
                }) { Text("Ekspor / Bagikan", color = NeonCyan) }
            },
            dismissButton = {
                TextButton(onClick = { previewTarget = null }) { Text("Tutup") }
            }
        )
    }
}

@Composable
fun AssetLibraryScreen(
    assets: List<FxyAsset>,
    onDeleteAsset: (id: String) -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var selectedAsset by remember { mutableStateOf<FxyAsset?>(null) }

    val filtered = remember(assets, query) {
        if (query.isBlank()) assets
        else assets.filter {
            it.name.contains(query, ignoreCase = true) ||
                it.resolvedStudio().label.contains(query, ignoreCase = true) ||
                it.resolvedAssetType().label.contains(query, ignoreCase = true)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionHeader(
            title = "Asset Library",
            subtitle = "${assets.size} file & hasil kreatif tersimpan"
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Cari aset...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NeonCyan,
                unfocusedBorderColor = GlassBorder,
                focusedContainerColor = GlassSurface,
                unfocusedContainerColor = GlassSurface,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            )
        )

        if (filtered.isEmpty()) {
            GlassCard {
                Text("Belum ada aset yang cocok. Hasil generasi dari 6 studio akan tersimpan otomatis di sini.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        } else {
            filtered.forEach { asset ->
                GlassCard(
                    accentColor = NeonCyan,
                    onClick = { selectedAsset = asset }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(asset.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${asset.resolvedAssetType().label} • ${asset.resolvedFormat().extension.uppercase()} • ${asset.sizeBytes} B${if (asset.demoMode) " • DEMO" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (asset.demoMode) StatusWarning else NeonCyan
                            )
                        }
                        Row {
                            IconButton(onClick = { copyToClipboard(context, asset.name, asset.content) }) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = "Salin", tint = NeonCyan, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { shareTextAsset(context, asset.name, asset.content, asset.resolvedFormat().mimeType) }) {
                                Icon(Icons.Outlined.Share, contentDescription = "Bagikan", tint = ElectricPurple, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteAsset(asset.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus", tint = StatusError, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    selectedAsset?.let { asset ->
        AlertDialog(
            onDismissRequest = { selectedAsset = null },
            containerColor = GlassSurface,
            title = { Text(asset.name, color = TextPrimary) },
            text = {
                Text(
                    asset.content,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFont),
                    color = TextPrimary,
                    maxLines = 20,
                    overflow = TextOverflow.Ellipsis
                )
            },
            confirmButton = {
                TextButton(onClick = { shareTextAsset(context, asset.name, asset.content, asset.resolvedFormat().mimeType) }) {
                    Text("Ekspor", color = NeonCyan)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedAsset = null }) { Text("Tutup") }
            }
        )
    }
}

@Composable
fun AutomationScreen(
    jobs: List<FxyJob>,
    onCancelJob: (String) -> Unit,
    onRetryJob: (FxyJob) -> Unit,
    onDeleteJob: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionHeader(
            title = "Automation Engine",
            subtitle = "Antrean tugas, progres real-time, pembatalan & riwayat workflow"
        )

        if (jobs.isEmpty()) {
            GlassCard {
                Text("Belum ada tugas di antrean. Jalankan studio AI atau AI Command Center untuk melihat progres di sini.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        } else {
            jobs.forEach { job ->
                val status = job.resolvedStatus()
                val statusColor = when (status) {
                    JobStatus.COMPLETED -> StatusSuccess
                    JobStatus.RUNNING, JobStatus.QUEUED -> NeonCyan
                    JobStatus.FAILED -> StatusError
                    JobStatus.CANCELLED -> StatusWarning
                }
                val statusBg = when (status) {
                    JobStatus.COMPLETED -> StatusSuccessContainer
                    JobStatus.RUNNING, JobStatus.QUEUED -> CyanSoft
                    JobStatus.FAILED -> StatusErrorContainer
                    JobStatus.CANCELLED -> StatusWarningContainer
                }
                GlassCard(accentColor = statusColor) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(job.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(job.currentStep, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        StatusPill(
                            label = if (job.demoMode) "${status.label} • DEMO" else status.label,
                            color = statusColor,
                            containerColor = statusBg
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { (job.progress.toFloat() / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = statusColor,
                        trackColor = ElectricPurpleSoft
                    )
                    if (job.errorMessage.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(job.errorMessage, style = MaterialTheme.typography.bodySmall, color = StatusError)
                    }
                    if (job.resultSummary.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(job.resultSummary, style = MaterialTheme.typography.bodySmall, color = StatusSuccess)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        if (status == JobStatus.RUNNING || status == JobStatus.QUEUED) {
                            TextButton(onClick = { onCancelJob(job.id) }) {
                                Icon(Icons.Outlined.Cancel, contentDescription = null, tint = StatusWarning, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Batalkan", color = StatusWarning)
                            }
                        }
                        if (status == JobStatus.FAILED || status == JobStatus.CANCELLED) {
                            TextButton(onClick = { onRetryJob(job) }) {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Retry (${job.retryCount}/5)", color = NeonCyan)
                            }
                        }
                        IconButton(onClick = { onDeleteJob(job.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus log", tint = TextSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExportCenterScreen(
    assets: List<FxyAsset>
) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionHeader(
            title = "Export Center",
            subtitle = "Ekspor kode sumber, naskah, SRT & status ekspor media biner"
        )
        ProviderNoticeBanner(
            title = "Ekspor Media Biner (MP4 / MP3 / PNG / JPG)",
            message = "Provider belum dikonfigurasi. Seluruh hasil teks, HTML, CSS, React, Markdown, dan subtitle SRT dapat langsung diekspor via share sheet Android."
        )

        if (assets.isEmpty()) {
            GlassCard {
                Text("Belum ada file siap ekspor.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        } else {
            assets.forEach { asset ->
                GlassCard(accentColor = ElectricPurple) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(asset.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${asset.resolvedStudio().shortLabel} • .${asset.resolvedFormat().extension} • ${asset.sizeBytes} bytes",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Button(
                            onClick = { shareTextAsset(context, asset.name, asset.content, asset.resolvedFormat().mimeType) },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ekspor")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    ownerEmail: String,
    usage: FxyUsage?,
    onToggleDemoMode: (Boolean) -> Unit,
    onUpdateLimit: (Long) -> Unit,
    onSelectModel: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val demoMode = usage?.demoModeEnabled ?: false
    var sliderValue by remember(usage?.monthlyLimit) { mutableFloatStateOf((usage?.monthlyLimit ?: 100L).toFloat()) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        DemoModeBanner(visible = demoMode)

        SectionHeader(
            title = "Settings & Provider Adapters",
            subtitle = "Kontrol biaya, Mode DEMO, keamanan privat, dan status adapter AI"
        )

        // Owner Account
        GlassCard(accentColor = ElectricPurple) {
            Text("Akun Pemilik (Privat)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Spacer(Modifier.height(4.dp))
            Text(ownerEmail.ifBlank { "Google Account Terverifikasi" }, style = MaterialTheme.typography.bodySmall, color = NeonCyan)
            Text("Registrasi publik dinonaktifkan • Isolasi Firestore per UID", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sign_out_button"),
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, StatusError.copy(alpha = 0.6f))
            ) {
                Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, tint = StatusError, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Keluar dari Akun", color = StatusError)
            }
        }

        // Demo Mode & Cost Saving
        GlassCard(accentColor = NeonCyan) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Mode DEMO", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text("Uji antarmuka tanpa memakai kuota AI. Tidak menghasilkan file AI sungguhan.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                Switch(
                    checked = demoMode,
                    onCheckedChange = onToggleDemoMode,
                    modifier = Modifier.testTag("demo_mode_switch"),
                    colors = SwitchDefaults.colors(checkedThumbColor = NeonCyan, checkedTrackColor = CyanSoft)
                )
            }

            Spacer(Modifier.height(14.dp))
            Text("Model Prioritas (Hemat Biaya)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = (usage?.preferredModel ?: MODEL_HYDROGEN) == MODEL_HYDROGEN,
                    onClick = { onSelectModel(MODEL_HYDROGEN) },
                    label = { Text("Hydrogen (Seimbang)") }
                )
                FilterChip(
                    selected = usage?.preferredModel == MODEL_FLASH_LITE,
                    onClick = { onSelectModel(MODEL_FLASH_LITE) },
                    label = { Text("Flash-Lite (Hemat)") }
                )
            }

            Spacer(Modifier.height(14.dp))
            Text("Batas Kuota Bulanan: ${sliderValue.roundToLong()} request", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
            Slider(
                value = sliderValue,
                onValueChange = { sliderValue = it },
                onValueChangeFinished = { onUpdateLimit(sliderValue.roundToLong()) },
                valueRange = 20f..500f,
                colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
            )
            Text(
                "Terpakai bulan ini: ${usage?.requestsCount ?: 0L} request • Est. ${usage?.estimatedTokens ?: 0L} token",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }

        // Provider Adapters Registry
        SectionHeader(
            title = "Sistem Provider Adapter",
            subtitle = "Status jujur seluruh adapter AI & pemrosesan media"
        )
        ProviderRegistry.adapters.forEach { adapter ->
            GlassCard(
                accentColor = if (adapter.configured) StatusSuccess else StatusWarning,
                padding = 14.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(adapter.category.label, style = MaterialTheme.typography.titleMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                    StatusPill(
                        label = if (adapter.configured) "AKTIF" else "BELUM DIKONFIGURASI",
                        color = if (adapter.configured) StatusSuccess else StatusWarning,
                        containerColor = if (adapter.configured) StatusSuccessContainer else StatusWarningContainer
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text("${adapter.adapterName} • ${adapter.costTier}", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                Spacer(Modifier.height(4.dp))
                Text(adapter.statusNote, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }
    }
}
