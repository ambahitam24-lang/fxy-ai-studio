package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CommandPlan
import com.example.data.FxyDestination
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioHeroBanner
import com.example.ui.theme.CyanSoft
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ElectricPurpleSoft
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.StatusError
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun CommandCenterScreen(
    demoMode: Boolean,
    isPlanning: Boolean,
    plan: CommandPlan?,
    error: String?,
    onAnalyze: (String) -> Unit,
    onExecutePlan: (CommandPlan, String) -> Unit,
    onClearPlan: () -> Unit,
    onOpenAutomation: () -> Unit
) {
    var instruction by rememberSaveable { mutableStateOf("") }

    val presets = listOf(
        "Ubah cerita pendek robot penyelamat di Jakarta menjadi storyboard animasi, naskah narasi, dan subtitle video.",
        "Buat konsep landing page SaaS AI dark mode lengkap dengan kode HTML/CSS dan brief banner promosi.",
        "Susun rencana podcast video 10 menit, 3 ide klip vertikal 9:16, dan naskah intro suara."
    )

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        DemoModeBanner(visible = demoMode)

        StudioHeroBanner(
            imageRes = R.drawable.img_fxy_hero_1798554095001,
            title = "AI Command Center",
            subtitle = "Satu instruksi untuk menganalisis, merencanakan, dan menjalankan banyak studio sekaligus.",
            badge = "ORCHESTRATOR • MULTI-MODUL"
        )

        GlassCard(accentColor = ElectricPurple) {
            SectionHeader(
                title = "Perintah Utama",
                subtitle = "AI akan memecah instruksi menjadi langkah terurut di Automation Engine"
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = instruction,
                onValueChange = { instruction = it },
                placeholder = {
                    Text(
                        "Contoh: Ubah cerita ini menjadi animasi lengkap dengan narasi, subtitle, dan rencana video...",
                        color = TextSecondary
                    )
                },
                minLines = 4,
                maxLines = 7,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("command_input_field"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = GlassBorder,
                    focusedContainerColor = GlassSurface,
                    unfocusedContainerColor = GlassSurface,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                shape = RoundedCornerShape(16.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text("Contoh cepat:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presets.forEachIndexed { idx, preset ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(ElectricPurpleSoft.copy(alpha = 0.7f))
                            .border(1.dp, ElectricPurple.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .clickable { instruction = preset }
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = "Preset #${idx + 1}",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            NeonPrimaryButton(
                text = "Analisis & Buat Rencana Kerja",
                icon = Icons.Outlined.AutoAwesome,
                loading = isPlanning,
                enabled = instruction.isNotBlank(),
                testTag = "command_analyze_button",
                modifier = Modifier.fillMaxWidth(),
                onClick = { onAnalyze(instruction) }
            )
        }

        if (error != null) {
            GlassCard(accentColor = StatusError) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = StatusError)
                    Text(error, style = MaterialTheme.typography.bodySmall, color = StatusError)
                }
            }
        }

        if (plan != null) {
            GlassCard(accentColor = NeonCyan) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        label = "EST. ${plan.estimatedRequests} REQUEST",
                        color = NeonCyan,
                        containerColor = CyanSoft
                    )
                    Text(
                        text = "Reset",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onClearPlan)
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(plan.planTitle, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Spacer(Modifier.height(4.dp))
                Text(plan.analysis, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Spacer(Modifier.height(14.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    plan.steps.forEach { step ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(GlassSurface)
                                .border(1.dp, GlassBorder.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(ElectricPurpleSoft)
                                    .border(1.dp, ElectricPurple, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    step.order.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NeonCyan
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(step.taskTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    "${step.studio.label} • Output: ${step.expectedAsset}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCyan
                                )
                                Text(step.instruction, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                NeonPrimaryButton(
                    text = "Jalankan Workflow di Automation",
                    icon = Icons.Outlined.PlayArrow,
                    testTag = "command_execute_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        onExecutePlan(plan, instruction)
                        onOpenAutomation()
                    }
                )
            }
        }
    }
}
