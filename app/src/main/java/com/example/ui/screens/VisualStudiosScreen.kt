package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.copyToClipboard
import com.example.core.shareTextAsset
import com.example.data.AnimationCharacter
import com.example.data.StoryboardScene
import com.example.data.VideoStoryboard
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.ProviderNoticeBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioHeroBanner
import com.example.ui.theme.CyanSoft
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ElectricPurpleSoft
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun VideoStudioScreen(
    demoMode: Boolean,
    storyboard: VideoStoryboard?,
    isBusy: Boolean,
    error: String?,
    onGenerateStoryboard: (title: String, idea: String, style: String, durationSec: Int) -> Unit
) {
    val context = LocalContext.current
    val styles = listOf("Sinematik", "Edukasi Cepat", "Dokumenter", "Iklan Produk", "Storytelling")
    val durations = listOf(30, 60, 90, 120)

    var title by rememberSaveable { mutableStateOf("") }
    var idea by rememberSaveable { mutableStateOf("") }
    var selectedStyle by rememberSaveable { mutableStateOf(styles.first()) }
    var selectedDuration by rememberSaveable { mutableIntStateOf(60) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        DemoModeBanner(visible = demoMode)

        StudioHeroBanner(
            imageRes = R.drawable.img_studio_video_1798554095387,
            title = "AI Video Studio",
            subtitle = "Input ide video untuk menghasilkan storyboard terstruktur, arahan kamera, narasi & subtitle SRT.",
            badge = "VIDEO STUDIO • STORYBOARD & SRT"
        )

        ProviderNoticeBanner(
            title = "Render Video MP4 Cloud",
            message = "Provider belum dikonfigurasi. Generator ide, storyboard scene-by-scene, naskah & ekspor SRT aktif dan tersimpan otomatis."
        )

        GlassCard(accentColor = ElectricPurple) {
            Text("Gaya Visual & Durasi", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                styles.forEach { style ->
                    StudioFilterChip(label = style, selected = selectedStyle == style) { selectedStyle = style }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                durations.forEach { sec ->
                    StudioFilterChip(label = "${sec}s", selected = selectedDuration == sec) { selectedDuration = sec }
                }
            }

            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Judul Video (opsional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = studioTextFieldColors()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = idea,
                onValueChange = { idea = it },
                label = { Text("Ide / Script Video") },
                placeholder = {
                    Text(
                        "Contoh: Video edukasi masa depan energi surya di Indonesia dengan nuansa futuristik...",
                        color = TextSecondary
                    )
                },
                minLines = 4,
                maxLines = 8,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("video_idea_input"),
                shape = RoundedCornerShape(14.dp),
                colors = studioTextFieldColors()
            )
            Spacer(Modifier.height(14.dp))
            NeonPrimaryButton(
                text = if (demoMode) "Uji Buat Storyboard (DEMO)" else "Buat Storyboard",
                icon = Icons.Outlined.Movie,
                loading = isBusy,
                enabled = idea.isNotBlank(),
                testTag = "video_generate_button",
                modifier = Modifier.fillMaxWidth(),
                onClick = { onGenerateStoryboard(title, idea, selectedStyle, selectedDuration) }
            )
        }

        if (error != null) {
            StudioErrorCard(message = error)
        }

        if (storyboard != null) {
            StoryboardResultCard(
                storyboard = storyboard,
                onCopyMarkdown = { copyToClipboard(context, storyboard.title, storyboard.toMarkdown()) },
                onShareMarkdown = { shareTextAsset(context, storyboard.title, storyboard.toMarkdown()) },
                onShareSrt = { shareTextAsset(context, "${storyboard.title}.srt", storyboard.toSrt()) }
            )
        }
    }
}

@Composable
fun AnimationStudioScreen(
    demoMode: Boolean,
    character: AnimationCharacter?,
    storyboard: VideoStoryboard?,
    isBusy: Boolean,
    error: String?,
    onGenerateCharacter: (description: String, style: String) -> Unit,
    onGenerateStoryboard: (idea: String, style: String, durationSec: Int) -> Unit
) {
    val context = LocalContext.current
    val styles = listOf("Stickman", "2D Cartoon", "Anime Flat", "Chibi")
    val durations = listOf(30, 45, 60, 90)

    var selectedStyle by rememberSaveable { mutableStateOf(styles.first()) }
    var characterDesc by rememberSaveable { mutableStateOf("") }
    var storyIdea by rememberSaveable { mutableStateOf("") }
    var selectedDuration by rememberSaveable { mutableIntStateOf(45) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        DemoModeBanner(visible = demoMode)

        StudioHeroBanner(
            imageRes = R.drawable.img_studio_video_1798554095387,
            title = "AI Animation Studio",
            subtitle = "Buat karakter konsisten lalu susun storyboard animasi scene-by-scene yang mengunci identitas karakter.",
            badge = "ANIMATION • KARAKTER & STORYBOARD"
        )

        ProviderNoticeBanner(
            title = "Render Video Animasi MP4 Cloud",
            message = "Provider belum dikonfigurasi. Generator karakter konsisten & storyboard animasi terstruktur aktif sepenuhnya."
        )

        // Character Generator Card
        GlassCard(accentColor = NeonCyan) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.PersonOutline, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                    Text("1. Generator Karakter", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                if (character != null) {
                    StatusPill("Terkunci", StatusSuccess, StatusSuccessContainer)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                styles.forEach { style ->
                    StudioFilterChip(label = style, selected = selectedStyle == style) { selectedStyle = style }
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = characterDesc,
                onValueChange = { characterDesc = it },
                label = { Text("Deskripsi Karakter") },
                placeholder = {
                    Text(
                        "Contoh: Karakter mahasiswa ceria memakai jaket hoodie navy dan kacamata bulat...",
                        color = TextSecondary
                    )
                },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("anim_character_input"),
                shape = RoundedCornerShape(14.dp),
                colors = studioTextFieldColors()
            )
            Spacer(Modifier.height(12.dp))
            NeonPrimaryButton(
                text = if (demoMode) "Buat Karakter (DEMO)" else "Buat Karakter Konsisten",
                icon = Icons.Outlined.AutoAwesome,
                loading = isBusy,
                enabled = characterDesc.isNotBlank(),
                testTag = "anim_character_button",
                modifier = Modifier.fillMaxWidth(),
                onClick = { onGenerateCharacter(characterDesc, selectedStyle) }
            )
        }

        if (character != null) {
            CharacterSheetCard(
                character = character,
                onCopy = { copyToClipboard(context, character.name, character.toMarkdown()) }
            )
        }

        // Storyboard Generator Card
        GlassCard(accentColor = ElectricPurple) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("2. Storyboard Animasi", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                if (character != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Outlined.Lock, contentDescription = "Karakter terkunci", tint = StatusSuccess, modifier = Modifier.size(14.dp))
                        Text(character.name, style = MaterialTheme.typography.labelSmall, color = StatusSuccess)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                durations.forEach { sec ->
                    StudioFilterChip(label = "${sec}s", selected = selectedDuration == sec) { selectedDuration = sec }
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = storyIdea,
                onValueChange = { storyIdea = it },
                label = { Text("Ide Cerita Animasi") },
                placeholder = {
                    Text(
                        "Contoh: 3 kebiasaan menabung sederhana yang membuat uang saku awet sampai akhir bulan...",
                        color = TextSecondary
                    )
                },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("anim_story_input"),
                shape = RoundedCornerShape(14.dp),
                colors = studioTextFieldColors()
            )
            Spacer(Modifier.height(12.dp))
            NeonPrimaryButton(
                text = if (demoMode) "Buat Storyboard Animasi (DEMO)" else "Buat Storyboard Animasi",
                icon = Icons.Outlined.Movie,
                loading = isBusy,
                enabled = storyIdea.isNotBlank(),
                testTag = "anim_storyboard_button",
                modifier = Modifier.fillMaxWidth(),
                onClick = { onGenerateStoryboard(storyIdea, selectedStyle, selectedDuration) }
            )
        }

        if (error != null) {
            StudioErrorCard(message = error)
        }

        if (storyboard != null) {
            StoryboardResultCard(
                storyboard = storyboard,
                onCopyMarkdown = { copyToClipboard(context, storyboard.title, storyboard.toMarkdown()) },
                onShareMarkdown = { shareTextAsset(context, storyboard.title, storyboard.toMarkdown()) },
                onShareSrt = { shareTextAsset(context, "${storyboard.title}.srt", storyboard.toSrt()) }
            )
        }
    }
}

@Composable
private fun CharacterSheetCard(
    character: AnimationCharacter,
    onCopy: () -> Unit
) {
    GlassCard(accentColor = if (character.isDemo) StatusWarning else StatusSuccess) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(character.name, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Text(character.style, style = MaterialTheme.typography.labelSmall, color = NeonCyan)
            }
            StatusPill(
                label = if (character.isDemo) "DEMO" else "KONSISTEN",
                color = if (character.isDemo) StatusWarning else StatusSuccess,
                containerColor = if (character.isDemo) StatusWarningContainer else StatusSuccessContainer
            )
            IconButton(onClick = onCopy) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = "Salin lembar karakter", tint = NeonCyan, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        InfoRow("Penampilan", character.appearance)
        InfoRow("Kostum", character.outfit)
        InfoRow("Palet Warna", character.colorPalette)
        InfoRow("Kepribadian", character.personality)
        Spacer(Modifier.height(8.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(GlassSurface)
                .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                .padding(10.dp)
        ) {
            Text("Prompt Konsistensi (Otomatis disuntikkan ke Storyboard)", style = MaterialTheme.typography.labelSmall, color = ElectricPurple)
            Spacer(Modifier.height(4.dp))
            Text(
                character.consistencyPrompt,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFont),
                color = TextPrimary
            )
        }
    }
}

@Composable
private fun StoryboardResultCard(
    storyboard: VideoStoryboard,
    onCopyMarkdown: () -> Unit,
    onShareMarkdown: () -> Unit,
    onShareSrt: () -> Unit
) {
    GlassCard(accentColor = if (storyboard.isDemo) StatusWarning else StatusSuccess) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPill(
                label = if (storyboard.isDemo) "STORYBOARD DEMO" else "${storyboard.scenes.size} ADEGAN • ${storyboard.totalDurationSec}s",
                color = if (storyboard.isDemo) StatusWarning else StatusSuccess,
                containerColor = if (storyboard.isDemo) StatusWarningContainer else StatusSuccessContainer
            )
            Row {
                IconButton(onClick = onCopyMarkdown, modifier = Modifier.testTag("copy_storyboard_button")) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Salin Markdown", tint = NeonCyan, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onShareMarkdown, modifier = Modifier.testTag("share_storyboard_button")) {
                    Icon(Icons.Outlined.Share, contentDescription = "Bagikan Storyboard", tint = ElectricPurple, modifier = Modifier.size(20.dp))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(storyboard.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        Spacer(Modifier.height(4.dp))
        Text(storyboard.synopsis, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Spacer(Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            storyboard.scenes.forEach { scene ->
                SceneItemCard(scene)
            }
        }

        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = onShareSrt,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("export_srt_button"),
            shape = RoundedCornerShape(14.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f))
        ) {
            Icon(Icons.Outlined.Subtitles, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(8.dp))
            Text("Ekspor Subtitle SRT", color = NeonCyan)
        }
    }
}

@Composable
private fun SceneItemCard(scene: StoryboardScene) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(GlassSurface.copy(alpha = 0.85f))
            .border(1.dp, GlassBorder.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Adegan ${scene.sceneNumber}",
                style = MaterialTheme.typography.titleSmall,
                color = NeonCyan,
                fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.CameraAlt, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                Text("${scene.cameraAngle} • ${scene.durationSec}s", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
        }
        Text("Visual: ${scene.visualDescription}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
        Text("Narasi: \"${scene.narration}\"", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text("Transisi: ${scene.transition}", style = MaterialTheme.typography.labelSmall, color = ElectricPurple)
    }
}

@Composable
internal fun InfoRow(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 3.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = NeonCyan)
        Text(value, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
    }
}

@Composable
internal fun StudioFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelLarge) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = CyanSoft,
            selectedLabelColor = NeonCyan,
            containerColor = GlassSurface,
            labelColor = TextSecondary
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = GlassBorder,
            selectedBorderColor = NeonCyan
        )
    )
}

@Composable
internal fun StudioErrorCard(message: String) {
    GlassCard(accentColor = StatusError) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
            Icon(Icons.Outlined.ErrorOutline, contentDescription = "Error", tint = StatusError, modifier = Modifier.size(20.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Proses Gagal", style = MaterialTheme.typography.titleMedium, color = StatusError)
                Text(message, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }
    }
}

@Composable
internal fun studioTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = NeonCyan,
    unfocusedBorderColor = GlassBorder,
    focusedContainerColor = GlassSurface,
    unfocusedContainerColor = GlassSurface,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary
)
