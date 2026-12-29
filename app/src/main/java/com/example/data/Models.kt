package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class StudioType(val label: String, val shortLabel: String) {
    VIDEO("AI Video Studio", "Video"),
    ANIMATION("AI Animation Studio", "Animasi"),
    WEBSITE("AI Website Builder", "Website"),
    DESIGN("AI Design Studio", "Desain"),
    AUTOCLIP("AI Auto Clip", "Auto Clip"),
    VOICE("AI Voice Studio", "Voice"),
    COMMAND("AI Command Center", "Command")
}

enum class ProjectStatus(val label: String) {
    DRAFT("Draf"),
    PROCESSING("Diproses"),
    COMPLETED("Selesai"),
    FAILED("Gagal")
}

enum class AssetType(val label: String) {
    SCRIPT("Naskah"),
    STORYBOARD("Storyboard"),
    HTML_CODE("HTML"),
    CSS_CODE("CSS"),
    REACT_CODE("React"),
    IMAGE_PROMPT("Prompt Desain"),
    AUDIO_SCRIPT("Naskah Suara"),
    SUBTITLE_SRT("Subtitle SRT"),
    CLIP_PLAN("Rencana Klip"),
    COMMAND_PLAN("Rencana AI")
}

enum class ExportFormat(val extension: String, val mimeType: String) {
    TXT("txt", "text/plain"),
    MD("md", "text/markdown"),
    SRT("srt", "text/plain"),
    HTML("html", "text/html"),
    CSS("css", "text/css"),
    TSX("tsx", "text/plain"),
    JSON("json", "application/json"),
    MP4("mp4", "video/mp4"),
    MP3("mp3", "audio/mpeg"),
    PNG("png", "image/png"),
    JPG("jpg", "image/jpeg")
}

enum class JobStatus(val label: String) {
    QUEUED("Antrean"),
    RUNNING("Berjalan"),
    COMPLETED("Selesai"),
    FAILED("Gagal"),
    CANCELLED("Dibatalkan")
}

enum class FxyDestination(val title: String, val section: String) {
    DASHBOARD("Dashboard", "Utama"),
    COMMAND_CENTER("AI Command Center", "Utama"),
    VIDEO_STUDIO("Video Studio", "6 Studio AI"),
    ANIMATION_STUDIO("Animation Studio", "6 Studio AI"),
    WEBSITE_BUILDER("Website Builder", "6 Studio AI"),
    DESIGN_STUDIO("Design Studio", "6 Studio AI"),
    AUTO_CLIP("Auto Clip", "6 Studio AI"),
    VOICE_STUDIO("Voice Studio", "6 Studio AI"),
    MY_PROJECTS("My Projects", "Workspace"),
    ASSET_LIBRARY("Asset Library", "Workspace"),
    AUTOMATION("Automation", "Workspace"),
    EXPORT_CENTER("Export Center", "Sistem"),
    SETTINGS("Settings", "Sistem")
}

@Keep
@IgnoreExtraProperties
data class FxyProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val studioType: String = StudioType.COMMAND.name,
    val summary: String = "",
    val prompt: String = "",
    val outputText: String = "",
    val status: String = ProjectStatus.DRAFT.name,
    val demoMode: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedStudio(): StudioType =
        enumValues<StudioType>().firstOrNull { it.name == studioType } ?: StudioType.COMMAND

    fun resolvedStatus(): ProjectStatus =
        enumValues<ProjectStatus>().firstOrNull { it.name == status } ?: ProjectStatus.DRAFT
}

@Keep
@IgnoreExtraProperties
data class FxyAsset(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val name: String = "",
    val assetType: String = AssetType.SCRIPT.name,
    val studioType: String = StudioType.COMMAND.name,
    val content: String = "",
    val exportFormat: String = ExportFormat.TXT.name,
    val sizeBytes: Long = 0L,
    val demoMode: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedAssetType(): AssetType =
        enumValues<AssetType>().firstOrNull { it.name == assetType } ?: AssetType.SCRIPT

    fun resolvedStudio(): StudioType =
        enumValues<StudioType>().firstOrNull { it.name == studioType } ?: StudioType.COMMAND

    fun resolvedFormat(): ExportFormat =
        enumValues<ExportFormat>().firstOrNull { it.name == exportFormat } ?: ExportFormat.TXT
}

@Keep
@IgnoreExtraProperties
data class FxyJob(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val title: String = "",
    val studioType: String = StudioType.COMMAND.name,
    val status: String = JobStatus.QUEUED.name,
    val progress: Long = 0L,
    val currentStep: String = "",
    val steps: List<String> = emptyList(),
    val resultSummary: String = "",
    val errorMessage: String = "",
    val retryCount: Long = 0L,
    val demoMode: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedStudio(): StudioType =
        enumValues<StudioType>().firstOrNull { it.name == studioType } ?: StudioType.COMMAND

    fun resolvedStatus(): JobStatus =
        enumValues<JobStatus>().firstOrNull { it.name == status } ?: JobStatus.QUEUED
}

@Keep
@IgnoreExtraProperties
data class FxyUsage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val monthKey: String = "",
    val requestsCount: Long = 0L,
    val estimatedTokens: Long = 0L,
    val monthlyLimit: Long = 100L,
    val demoModeEnabled: Boolean = false,
    val preferredModel: String = MODEL_HYDROGEN,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CommandPlanStep(
    val order: Int,
    val studio: StudioType,
    val taskTitle: String,
    val instruction: String,
    val expectedAsset: String
)

data class CommandPlan(
    val planTitle: String,
    val analysis: String,
    val estimatedRequests: Int,
    val steps: List<CommandPlanStep>
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface GenerationState {
    data object Idle : GenerationState
    data class Running(val label: String) : GenerationState
    data class Streaming(val text: String, val studio: StudioType) : GenerationState
    data class Success(val text: String, val studio: StudioType, val isDemo: Boolean) : GenerationState
    data class Error(val message: String) : GenerationState
}

sealed interface ImageGenState {
    data object Idle : ImageGenState
    data object Loading : ImageGenState
    data class Success(
        val bitmap: android.graphics.Bitmap,
        val prompt: String,
        val aspectRatioLabel: String,
        val isEdited: Boolean
    ) : ImageGenState
    data class Error(val message: String) : ImageGenState
}

data class StoryboardScene(
    val sceneNumber: Int,
    val durationSec: Int,
    val visualDescription: String,
    val cameraAngle: String,
    val narration: String,
    val transition: String
)

data class VideoStoryboard(
    val title: String,
    val synopsis: String,
    val totalDurationSec: Int,
    val scenes: List<StoryboardScene>,
    val isDemo: Boolean = false
) {
    fun toMarkdown(): String = buildString {
        appendLine("# $title")
        appendLine()
        appendLine(synopsis)
        appendLine()
        appendLine("Total Durasi: ${totalDurationSec}s • ${scenes.size} adegan")
        appendLine()
        scenes.forEach { s ->
            appendLine("## Adegan ${s.sceneNumber} (${s.durationSec}s) — ${s.cameraAngle}")
            appendLine("Visual: ${s.visualDescription}")
            appendLine("Narasi: ${s.narration}")
            appendLine("Transisi: ${s.transition}")
            appendLine()
        }
    }

    fun toSrt(): String = buildString {
        var cursor = 0
        scenes.forEachIndexed { idx, s ->
            val start = formatSrtTime(cursor)
            cursor += s.durationSec.coerceAtLeast(1)
            val end = formatSrtTime(cursor)
            appendLine("${idx + 1}")
            appendLine("$start --> $end")
            appendLine(s.narration)
            appendLine()
        }
    }
}

private fun formatSrtTime(totalSeconds: Int): String {
    val hrs = totalSeconds / 3600
    val mins = (totalSeconds % 3600) / 60
    val secs = totalSeconds % 60
    return "%02d:%02d:%02d,000".format(hrs, mins, secs)
}

data class AnimationCharacter(
    val name: String,
    val style: String,
    val appearance: String,
    val outfit: String,
    val colorPalette: String,
    val personality: String,
    val consistencyPrompt: String,
    val isDemo: Boolean = false
) {
    fun toMarkdown(): String = buildString {
        appendLine("# Karakter: $name")
        appendLine("Gaya: $style")
        appendLine("Penampilan: $appearance")
        appendLine("Kostum: $outfit")
        appendLine("Palet Warna: $colorPalette")
        appendLine("Kepribadian: $personality")
        appendLine()
        appendLine("Prompt Konsistensi:")
        appendLine(consistencyPrompt)
    }
}

data class ClipMoment(
    val clipNumber: Int,
    val startTime: String,
    val endTime: String,
    val hookTitle: String,
    val retentionScore: Int,
    val reason: String,
    val captionText: String
)

data class AutoClipPlan(
    val summary: String,
    val targetRatio: String,
    val moments: List<ClipMoment>,
    val srtCaptions: String,
    val isDemo: Boolean = false
) {
    fun toMarkdown(): String = buildString {
        appendLine("# Auto Clip Plan ($targetRatio)")
        appendLine(summary)
        appendLine()
        moments.forEach { m ->
            appendLine("## Klip ${m.clipNumber}: ${m.hookTitle} (${m.startTime} - ${m.endTime}) • Skor ${m.retentionScore}/100")
            appendLine("Alasan: ${m.reason}")
            appendLine("Caption: ${m.captionText}")
            appendLine()
        }
        appendLine("## Subtitle SRT")
        appendLine(srtCaptions)
    }
}

const val MODEL_HYDROGEN = "gemini-4-hydrogen"
const val MODEL_FLASH_LITE = "gemini-3.5-flash-lite"
const val MODEL_IMAGE_NANO_BANANA = "gemini-nano-banana-2.1"

