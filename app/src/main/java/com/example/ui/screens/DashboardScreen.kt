package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FxyDestination
import com.example.data.FxyJob
import com.example.data.FxyProject
import com.example.data.FxyUsage
import com.example.data.JobStatus
import com.example.data.ProjectStatus
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioHeroBanner
import com.example.ui.theme.CyanSoft
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ElectricPurpleSoft
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun DashboardScreen(
    ownerName: String,
    projects: List<FxyProject>,
    jobs: List<FxyJob>,
    usage: FxyUsage?,
    onNavigate: (FxyDestination) -> Unit
) {
    val activeTasks = jobs.count { it.resolvedStatus() == JobStatus.RUNNING || it.resolvedStatus() == JobStatus.QUEUED }
    val completedTasks = jobs.count { it.resolvedStatus() == JobStatus.COMPLETED }
    val requests = usage?.requestsCount ?: 0L
    val limit = usage?.monthlyLimit ?: 100L
    val demoMode = usage?.demoModeEnabled ?: false

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        DemoModeBanner(visible = demoMode)

        StudioHeroBanner(
            imageRes = R.drawable.img_fxy_hero_1798554095001,
            title = "Selamat datang, ${ownerName.ifBlank { "Creator" }}",
            subtitle = "Create Anything. Powered by AI. — 6 studio kreatif & Automation Engine siap dijalankan.",
            badge = if (demoMode) "MODE DEMO" else "PRIVATE STUDIO LIVE"
        )

        // Quick Primary CTA to Command Center
        NeonPrimaryButton(
            text = "Buka AI Command Center",
            icon = Icons.Outlined.AutoAwesome,
            testTag = "dashboard_command_cta",
            modifier = Modifier.fillMaxWidth(),
            onClick = { onNavigate(FxyDestination.COMMAND_CENTER) }
        )

        // KPI Metrics 2x2 Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricCard(
                title = "Total Projects",
                value = projects.size.toString(),
                subtitle = "Tersimpan di Cloud",
                icon = Icons.Outlined.FolderOpen,
                accent = ElectricPurple,
                modifier = Modifier.weight(1f),
                onClick = { onNavigate(FxyDestination.MY_PROJECTS) }
            )
            MetricCard(
                title = "AI Usage",
                value = "$requests / $limit",
                subtitle = usage?.preferredModel ?: "gemini-4-hydrogen",
                icon = Icons.Outlined.Bolt,
                accent = NeonCyan,
                modifier = Modifier.weight(1f),
                onClick = { onNavigate(FxyDestination.SETTINGS) }
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricCard(
                title = "Active Tasks",
                value = activeTasks.toString(),
                subtitle = "Antrean & Berjalan",
                icon = Icons.Outlined.Schedule,
                accent = StatusWarning,
                modifier = Modifier.weight(1f),
                onClick = { onNavigate(FxyDestination.AUTOMATION) }
            )
            MetricCard(
                title = "Completed",
                value = completedTasks.toString(),
                subtitle = "Workflow selesai",
                icon = Icons.Outlined.CheckCircle,
                accent = StatusSuccess,
                modifier = Modifier.weight(1f),
                onClick = { onNavigate(FxyDestination.AUTOMATION) }
            )
        }

        // Usage Progress Bar
        GlassCard(accentColor = NeonCyan) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Estimasi Kuota Bulan Ini", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                StatusPill(
                    label = "${((requests.toFloat() / limit.coerceAtLeast(1L)) * 100).toInt()}%",
                    color = NeonCyan,
                    containerColor = CyanSoft
                )
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { (requests.toFloat() / limit.coerceAtLeast(1L)).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50)),
                color = NeonCyan,
                trackColor = ElectricPurpleSoft
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Est. token: ${usage?.estimatedTokens ?: 0L} • Prioritas layanan hemat biaya aktif",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }

        // 6 Studio Shortcuts
        SectionHeader(
            title = "6 Studio AI",
            subtitle = "Pilih modul kreatif untuk langsung mulai produksi"
        )

        val studios = listOf(
            StudioShortcutItem("Video Studio", "Text, Script, Storyboard & SRT", Icons.Outlined.Videocam, ElectricPurple, FxyDestination.VIDEO_STUDIO),
            StudioShortcutItem("Animation Studio", "Stickman, 2D & Konsistensi", Icons.Outlined.Animation, NeonCyan, FxyDestination.ANIMATION_STUDIO),
            StudioShortcutItem("Website Builder", "HTML, CSS & React Component", Icons.Outlined.Language, ElectricPurple, FxyDestination.WEBSITE_BUILDER),
            StudioShortcutItem("Design Studio", "Thumbnail, Poster, Logo & Banner", Icons.Outlined.Palette, NeonCyan, FxyDestination.DESIGN_STUDIO),
            StudioShortcutItem("Auto Clip", "9:16 / 16:9 / 1:1 & Captions", Icons.Outlined.ContentCut, ElectricPurple, FxyDestination.AUTO_CLIP),
            StudioShortcutItem("Voice Studio", "TTS ID/EN & Naskah Narator", Icons.Outlined.GraphicEq, NeonCyan, FxyDestination.VOICE_STUDIO)
        )

        studios.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { item ->
                    GlassCard(
                        accentColor = item.accent,
                        padding = 14.dp,
                        onClick = { onNavigate(item.destination) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("shortcut_${item.destination.name.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(item.accent.copy(alpha = 0.16f))
                                .border(1.dp, item.accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(item.icon, contentDescription = item.title, tint = item.accent, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(item.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(2.dp))
                        Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Recent Projects
        SectionHeader(
            title = "Proyek Terbaru",
            subtitle = "Riwayat karya terbaru Anda di Cloud Firestore",
            trailing = {
                Text(
                    text = "Lihat Semua",
                    style = MaterialTheme.typography.labelLarge,
                    color = NeonCyan,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onNavigate(FxyDestination.MY_PROJECTS) }
                        .padding(horizontal = 8.dp, vertical = 12.dp)
                )
            }
        )

        if (projects.isEmpty()) {
            GlassCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Outlined.PlayCircleOutline, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(28.dp))
                    Column {
                        Text("Belum ada proyek", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            "Mulai dari AI Command Center atau salah satu dari 6 studio di atas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        } else {
            projects.take(4).forEach { project ->
                GlassCard(
                    padding = 14.dp,
                    onClick = { onNavigate(FxyDestination.MY_PROJECTS) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                project.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                project.resolvedStudio().label,
                                style = MaterialTheme.typography.bodySmall,
                                color = NeonCyan
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        val st = project.resolvedStatus()
                        StatusPill(
                            label = if (project.demoMode) "DEMO" else st.label,
                            color = when {
                                project.demoMode -> StatusWarning
                                st == ProjectStatus.COMPLETED -> StatusSuccess
                                st == ProjectStatus.PROCESSING -> NeonCyan
                                else -> TextSecondary
                            },
                            containerColor = when {
                                project.demoMode -> StatusWarningContainer
                                st == ProjectStatus.COMPLETED -> StatusSuccessContainer
                                else -> CyanSoft
                            }
                        )
                    }
                }
            }
        }
    }
}

private data class StudioShortcutItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val destination: FxyDestination
)

@Composable
private fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = modifier,
        accentColor = accent,
        padding = 14.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1)
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(value, style = MaterialTheme.typography.headlineMedium, color = TextPrimary, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
