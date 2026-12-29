package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.LocalVideoInfo
import com.example.core.VoiceTtsController
import com.example.core.copyToClipboard
import com.example.core.inspectLocalVideo
import com.example.core.shareAudioFile
import com.example.core.shareTextAsset
import com.example.data.AssetType
import com.example.data.AutoClipPlan
import com.example.data.ClipMoment
import com.example.data.ExportFormat
import com.example.data.GenerationState
import com.example.data.StudioType
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.GenerationOutputCard
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.ProviderNoticeBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioHeroBanner
import com.example.ui.theme.CyanSoft
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun AutoClipScreen(
    demoMode: Boolean,
    plan: AutoClipPlan?,
    isBusy: Boolean,
    error: String?,
    onAnalyze: (videoMetaSummary: String, notes: String, targetRatio: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var videoInfo by remember { mutableStateOf<LocalVideoInfo?>(null) }
    var isInspecting by remember { mutableStateOf(false) }
    var inspectError by remember { mutableStateOf<String?>(null) }
    var aspectRatio by rememberSaveable { mutableStateOf("9:16") }
    var transcriptOrNotes by rememberSaveable { mutableStateOf("") }

    // Zero-permission Android Photo Picker for video selection (Play Policy compliant)
    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isInspecting = true
            inspectError = null
            scope.launch {
                val res = inspectLocalVideo(context, uri)
                res.onSuccess { info ->
                    videoInfo = info
                    aspectRatio = info.recommendedAspect
                }.onFailure { err ->
                    inspectError = "Gagal membaca metadata video: ${err.localizedMessage}"
                }
                isInspecting = false
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        DemoModeBanner(visible = demoMode)

        StudioHeroBanner(
            imageRes = R.drawable.img_studio_video_1798554095387,
            title = "AI Auto Clip",
            subtitle = "Inspeksi video lokal, ekstrak frame pratinjau, deteksi momen viral & ekspor caption SRT otomatis.",
            badge = "AUTO CLIP • INSPECTOR & AI"
        )

        ProviderNoticeBanner(
            title = "Pemotongan MP4 Cloud (FFmpeg)",
            message = "Provider belum dikonfigurasi. Inspeksi video lokal, ekstraksi thumbnail frame, deteksi momen AI & ekspor SRT aktif sepenuhnya."
        )

        GlassCard(accentColor = ElectricPurple) {
            Text("Sumber Video Lokal", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("autoclip_pick_video_button"),
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f))
            ) {
                Icon(Icons.Outlined.VideoLibrary, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text(
                    text = if (videoInfo != null) "Ganti Video (${videoInfo!!.displayName.take(22)})" else "Pilih Video dari Galeri",
                    color = NeonCyan
                )
            }

            if (isInspecting) {
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = NeonCyan)
                    Text("Membaca metadata & mengekstrak frame video...", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }

            if (inspectError != null) {
                Spacer(Modifier.height(8.dp))
                Text(inspectError!!, style = MaterialTheme.typography.bodySmall, color = StatusWarning)
            }

            videoInfo?.let { info ->
                Spacer(Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(GlassSurface.copy(alpha = 0.9f))
                        .border(1.dp, NeonCyan.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill("METADATA TERBACA", StatusSuccess, StatusSuccessContainer)
                        Text(info.formattedDuration(), style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                    }
                    Text(info.displayName, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusPill("${info.width}×${info.height}", NeonCyan, CyanSoft)
                        StatusPill(info.formattedSize(), TextPrimary, GlassSurface)
                        StatusPill(info.mimeType.substringAfter("/").uppercase(), ElectricPurple, GlassSurface)
                    }

                    if (info.frames.isNotEmpty()) {
                        Text("Frame Pratinjau Ter-ekstrak", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            info.frames.forEachIndexed { idx, frame ->
                                Image(
                                    bitmap = frame.asImageBitmap(),
                                    contentDescription = "Frame sampel ${idx + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .width(128.dp)
                                        .height(72.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(1.dp, GlassBorder, RoundedCornerShape(10.dp))
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Text("Rasio Output Target", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("9:16", "16:9", "1:1").forEach { ratio ->
                    StudioFilterChip(label = ratio, selected = aspectRatio == ratio) { aspectRatio = ratio }
                }
            }

            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = transcriptOrNotes,
                onValueChange = { transcriptOrNotes = it },
                label = { Text("Transkrip / Ringkasan Isi Video") },
                placeholder = {
                    Text(
                        "Tempel transkrip atau jelaskan isi video agar AI mendeteksi momen terbaik, skor retensi & caption SRT...",
                        color = TextSecondary
                    )
                },
                minLines = 4,
                maxLines = 7,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("autoclip_notes_input"),
                shape = RoundedCornerShape(14.dp),
                colors = studioTextFieldColors()
            )
            Spacer(Modifier.height(14.dp))
            NeonPrimaryButton(
                text = if (demoMode) "Uji Analisis Klip (DEMO)" else "Analisis Momen & Caption SRT",
                icon = Icons.Outlined.AutoAwesome,
                loading = isBusy,
                enabled = transcriptOrNotes.isNotBlank(),
                testTag = "autoclip_generate_button",
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val meta = videoInfo?.let {
                        "${it.displayName} | ${it.formattedDuration()} | ${it.width}x${it.height} | ${it.formattedSize()} | ${it.mimeType}"
                    } ?: "Tanpa file video lokal (berdasarkan ringkasan teks)"
                    onAnalyze(meta, transcriptOrNotes, aspectRatio)
                }
            )
        }

        if (error != null) {
            StudioErrorCard(message = error)
        }

        if (plan != null) {
            AutoClipResultCard(
                plan = plan,
                onShareSrt = { shareTextAsset(context, "autoclip_${plan.targetRatio.replace(":", "x")}.srt", plan.srtCaptions.ifBlank { plan.toMarkdown() }) },
                onCopySummary = { copyToClipboard(context, "Auto Clip ${plan.targetRatio}", plan.toMarkdown()) },
                onShareSummary = { shareTextAsset(context, "Auto Clip ${plan.targetRatio}", plan.toMarkdown()) }
            )
        }
    }
}

@Composable
private fun AutoClipResultCard(
    plan: AutoClipPlan,
    onShareSrt: () -> Unit,
    onCopySummary: () -> Unit,
    onShareSummary: () -> Unit
) {
    GlassCard(accentColor = if (plan.isDemo) StatusWarning else StatusSuccess) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPill(
                label = if (plan.isDemo) "HASIL DEMO" else "${plan.moments.size} MOMEN • ${plan.targetRatio}",
                color = if (plan.isDemo) StatusWarning else StatusSuccess,
                containerColor = if (plan.isDemo) StatusWarningContainer else StatusSuccessContainer
            )
            Row {
                IconButton(onClick = onCopySummary) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Salin ringkasan klip", tint = NeonCyan, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onShareSummary) {
                    Icon(Icons.Outlined.Share, contentDescription = "Bagikan ringkasan klip", tint = ElectricPurple, modifier = Modifier.size(20.dp))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(plan.summary, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Spacer(Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            plan.moments.forEach { m ->
                ClipMomentCard(m)
            }
        }

        if (plan.srtCaptions.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(GlassSurface)
                    .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                    .padding(10.dp)
            ) {
                Text("Preview Subtitle SRT", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                Spacer(Modifier.height(4.dp))
                Text(
                    plan.srtCaptions,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFont),
                    color = TextPrimary
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = onShareSrt,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("autoclip_export_srt_button"),
            shape = RoundedCornerShape(14.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f))
        ) {
            Icon(Icons.Outlined.Subtitles, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(8.dp))
            Text("Ekspor File Subtitle SRT", color = NeonCyan)
        }
    }
}

@Composable
private fun ClipMomentCard(moment: ClipMoment) {
    val scoreColor = when {
        moment.retentionScore >= 85 -> StatusSuccess
        moment.retentionScore >= 70 -> NeonCyan
        else -> StatusWarning
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(GlassSurface.copy(alpha = 0.85f))
            .border(1.dp, GlassBorder.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Klip ${moment.clipNumber} • ${moment.startTime}–${moment.endTime}",
                style = MaterialTheme.typography.labelLarge,
                color = NeonCyan
            )
            StatusPill("Skor ${moment.retentionScore}", scoreColor, GlassSurface)
        }
        Text(moment.hookTitle, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.SemiBold)
        Text("Alasan: ${moment.reason}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text("Caption: \"${moment.captionText}\"", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
    }
}

@Composable
fun VoiceStudioScreen(
    demoMode: Boolean,
    generationState: GenerationState,
    onGenerate: (modeLabel: String, title: String, prompt: String, assetType: AssetType, format: ExportFormat) -> Unit,
    onClearOutput: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    var scriptText by rememberSaveable { mutableStateOf("") }
    var languageTag by rememberSaveable { mutableStateOf("id-ID") }
    var voiceRole by rememberSaveable { mutableStateOf("Narator") }
    var pitch by rememberSaveable { mutableFloatStateOf(1.0f) }
    var rate by rememberSaveable { mutableFloatStateOf(1.0f) }
    var ttsReady by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }
    var isSynthesizing by remember { mutableStateOf(false) }
    var synthesizedFile by remember { mutableStateOf<File?>(null) }

    val ttsController = remember(context) {
        VoiceTtsController(
            context = context,
            onReady = { ttsReady = it },
            onSpeakingChanged = { isSpeaking = it },
            onSynthesisComplete = { file, err ->
                isSynthesizing = false
                if (file != null) {
                    synthesizedFile = file
                    onShowToast("File audio WAV berhasil dibuat (${(file.length() / 1024L).coerceAtLeast(1L)} KB)!")
                } else {
                    onShowToast(err ?: "Gagal menghasilkan file audio WAV.")
                }
            }
        )
    }

    DisposableEffect(Unit) {
        onDispose { ttsController.shutdown() }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        DemoModeBanner(visible = demoMode)

        StudioHeroBanner(
            imageRes = R.drawable.img_studio_audio_1798554127149,
            title = "AI Voice Studio",
            subtitle = "Text to Speech ID/EN real-time, ekspor file audio WAV nyata dari perangkat & penulis naskah suara AI.",
            badge = if (ttsReady) "TTS & WAV ENGINE SIAP" else "INISIALISASI TTS"
        )

        ProviderNoticeBanner(
            title = "Render Suara Neural Cloud (MP3)",
            message = "Sintesis suara lokal & ekspor WAV aktif langsung di perangkat (gratis). Ekspor MP3 cloud: Provider belum dikonfigurasi."
        )

        GlassCard(accentColor = NeonCyan) {
            Text("Bahasa & Karakter Suara", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioFilterChip(label = "Indonesia", selected = languageTag == "id-ID") { languageTag = "id-ID" }
                StudioFilterChip(label = "English", selected = languageTag == "en-US") { languageTag = "en-US" }
                listOf("Narator", "Karakter Energik", "Dokumenter Tenang").forEach { role ->
                    StudioFilterChip(label = role, selected = voiceRole == role) {
                        voiceRole = role
                        when (role) {
                            "Narator" -> { pitch = 1.0f; rate = 0.96f }
                            "Karakter Energik" -> { pitch = 1.22f; rate = 1.12f }
                            "Dokumenter Tenang" -> { pitch = 0.88f; rate = 0.88f }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Text("Pitch: ${"%.2f".format(pitch)}x", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Slider(
                value = pitch,
                onValueChange = { pitch = it },
                valueRange = 0.7f..1.4f,
                colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
            )
            Text("Kecepatan: ${"%.2f".format(rate)}x", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Slider(
                value = rate,
                onValueChange = { rate = it },
                valueRange = 0.7f..1.4f,
                colors = SliderDefaults.colors(thumbColor = ElectricPurple, activeTrackColor = ElectricPurple)
            )

            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = scriptText,
                onValueChange = { scriptText = it },
                label = { Text("Teks Narasi / Prompt Naskah") },
                placeholder = { Text("Tulis kalimat yang ingin diubah menjadi audio atau topik naskah...", color = TextSecondary) },
                minLines = 4,
                maxLines = 8,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("voice_script_input"),
                shape = RoundedCornerShape(14.dp),
                colors = studioTextFieldColors()
            )

            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        if (isSpeaking) ttsController.stop()
                        else ttsController.speak(scriptText, languageTag, pitch, rate)
                    },
                    enabled = ttsReady && scriptText.isNotBlank() && !isSynthesizing,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CyanSoft, contentColor = NeonCyan),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("voice_preview_button")
                ) {
                    Icon(
                        if (isSpeaking) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(if (isSpeaking) "Stop" else "Pratinjau")
                }

                OutlinedButton(
                    onClick = {
                        isSynthesizing = true
                        val started = ttsController.synthesizeToWav(
                            text = scriptText,
                            languageTag = languageTag,
                            pitch = pitch,
                            speechRate = rate,
                            label = "fxy_${voiceRole.lowercase()}"
                        )
                        if (!started) {
                            isSynthesizing = false
                            onShowToast("Engine TTS belum siap atau teks kosong.")
                        }
                    },
                    enabled = ttsReady && scriptText.isNotBlank() && !isSynthesizing,
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ElectricPurple.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("voice_export_wav_button")
                ) {
                    if (isSynthesizing) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = ElectricPurple)
                    } else {
                        Icon(Icons.Outlined.AudioFile, contentDescription = null, tint = ElectricPurple, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.size(6.dp))
                    Text(if (isSynthesizing) "Proses..." else "Buat WAV", color = ElectricPurple)
                }
            }

            synthesizedFile?.let { audioFile ->
                if (audioFile.exists() && audioFile.length() > 0L) {
                    Spacer(Modifier.height(12.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(GlassSurface)
                            .border(1.dp, StatusSuccess.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill("AUDIO WAV SIAP", StatusSuccess, StatusSuccessContainer)
                            Text("${(audioFile.length() / 1024L).coerceAtLeast(1L)} KB", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Text(audioFile.name, style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFont), color = TextPrimary)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (isSpeaking) ttsController.stop()
                                    else ttsController.playFile(audioFile)
                                },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("voice_play_wav_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f))
                            ) {
                                Icon(
                                    if (isSpeaking) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.size(6.dp))
                                Text(if (isSpeaking) "Stop" else "Putar WAV", color = NeonCyan)
                            }
                            Button(
                                onClick = { shareAudioFile(context, audioFile, "FXY Voice $voiceRole") },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("voice_share_wav_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CyanSoft, contentColor = NeonCyan)
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Ekspor WAV")
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            NeonPrimaryButton(
                text = "Sempurnakan Naskah Suara via AI",
                icon = Icons.Outlined.AutoAwesome,
                loading = generationState is GenerationState.Running,
                enabled = scriptText.isNotBlank(),
                testTag = "voice_generate_button",
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val prompt = "Modul AI Voice Studio\nBahasa: $languageTag\nGaya: $voiceRole\nTugas: Optimalkan naskah narasi dengan tanda jeda, penekanan intonasi, dan estimasi durasi baca.\n\nTeks:\n$scriptText"
                    onGenerate("Voice $voiceRole", "Naskah $voiceRole", prompt, AssetType.AUDIO_SCRIPT, ExportFormat.TXT)
                }
            )
        }

        GenerationOutputCard(
            state = generationState,
            currentStudio = StudioType.VOICE,
            onDismiss = onClearOutput
        )
    }
}
