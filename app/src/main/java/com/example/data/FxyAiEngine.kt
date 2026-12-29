package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "FxyAiEngine"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class FxyAiEngine {

    private val systemPrompt = """
        Kamu adalah mesin orkestrasi kreatif profesional FXY AI Studio ("Create Anything. Powered by AI.").
        Selalu jawab secara terstruktur, praktis, hemat token, dan langsung dapat digunakan untuk produksi.
        Gunakan Bahasa Indonesia yang profesional kecuali diminta menulis kode program atau bahasa Inggris.
        Jangan pernah mengklaim telah merender file MP4 atau MP3 biner jika hanya menghasilkan naskah, storyboard, prompt, atau kode sumber.
    """.trimIndent()

    // --- Schemas ---

    private val commandPlanSchema = Schema.obj(
        properties = mapOf(
            "planTitle" to Schema.string(description = "Judul singkat rencana workflow kreatif"),
            "analysis" to Schema.string(description = "Analisis ringkas instruksi pengguna"),
            "estimatedRequests" to Schema.integer(description = "Estimasi jumlah pemanggilan AI yang diperlukan"),
            "steps" to Schema.array(
                description = "Urutan langkah produksi antar modul studio",
                items = Schema.obj(
                    properties = mapOf(
                        "order" to Schema.integer(description = "Nomor urut mulai dari 1"),
                        "studio" to Schema.enumeration(
                            values = listOf("VIDEO", "ANIMATION", "WEBSITE", "DESIGN", "AUTOCLIP", "VOICE"),
                            description = "Modul studio yang bertanggung jawab"
                        ),
                        "taskTitle" to Schema.string(description = "Judul tugas singkat"),
                        "instruction" to Schema.string(description = "Instruksi detail untuk dieksekusi modul"),
                        "expectedAsset" to Schema.string(description = "Nama hasil aset teks/kode/SRT yang dihasilkan")
                    )
                )
            )
        )
    )

    private val storyboardSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Judul video atau animasi"),
            "synopsis" to Schema.string(description = "Sinopsis singkat 1-2 kalimat"),
            "totalDurationSec" to Schema.integer(description = "Total durasi dalam detik"),
            "scenes" to Schema.array(
                description = "Daftar adegan terurut 4-6 scene",
                items = Schema.obj(
                    properties = mapOf(
                        "sceneNumber" to Schema.integer(description = "Nomor adegan mulai dari 1"),
                        "durationSec" to Schema.integer(description = "Durasi adegan dalam detik"),
                        "visualDescription" to Schema.string(description = "Deskripsi visual detail setiap frame"),
                        "cameraAngle" to Schema.string(description = "Sudut kamera, mis. Wide Shot, Close Up, Pan Right"),
                        "narration" to Schema.string(description = "Teks voice-over atau dialog singkat"),
                        "transition" to Schema.string(description = "Jenis transisi ke adegan berikutnya")
                    )
                )
            )
        )
    )

    private val characterSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(description = "Nama karakter unik"),
            "style" to Schema.string(description = "Gaya animasi, mis. Stickman Modern atau 2D Cartoon"),
            "appearance" to Schema.string(description = "Ciri fisik konsisten: wajah, rambut, proporsi"),
            "outfit" to Schema.string(description = "Pakaian & aksesori khas karakter"),
            "colorPalette" to Schema.string(description = "Palet warna utama karakter"),
            "personality" to Schema.string(description = "Sifat, ekspresi khas & bahasa tubuh"),
            "consistencyPrompt" to Schema.string(description = "Prompt bahasa Inggris siap pakai untuk menjaga konsistensi karakter di semua adegan")
        )
    )

    private val autoClipSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Ringkasan analisis video dan potensi viral"),
            "moments" to Schema.array(
                description = "Daftar 3-5 momen klip terbaik",
                items = Schema.obj(
                    properties = mapOf(
                        "clipNumber" to Schema.integer(description = "Nomor klip mulai dari 1"),
                        "startTime" to Schema.string(description = "Format MM:SS"),
                        "endTime" to Schema.string(description = "Format MM:SS"),
                        "hookTitle" to Schema.string(description = "Judul hook pembuka menarik"),
                        "retentionScore" to Schema.integer(description = "Skor retensi 1-100"),
                        "reason" to Schema.string(description = "Alasan momen ini kuat untuk klip pendek"),
                        "captionText" to Schema.string(description = "Caption singkat siap tampil di layar")
                    )
                )
            ),
            "srtCaptions" to Schema.string(description = "Contoh subtitle SRT terurut berdasarkan momen klip")
        )
    )

    // --- Model Builders ---

    private fun buildTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(systemPrompt) },
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private fun buildJsonModel(modelName: String, level: ThinkingLevel, schema: Schema): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(systemPrompt) },
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryTextModel by lazy { buildTextModel(MODEL_HYDROGEN, ThinkingLevel.LOW) }
    private val fallbackTextModel by lazy { buildTextModel(MODEL_FLASH_LITE, ThinkingLevel.MINIMAL) }

    private val primaryPlanModel by lazy { buildJsonModel(MODEL_HYDROGEN, ThinkingLevel.LOW, commandPlanSchema) }
    private val fallbackPlanModel by lazy { buildJsonModel(MODEL_FLASH_LITE, ThinkingLevel.MINIMAL, commandPlanSchema) }

    private val primaryStoryboardModel by lazy { buildJsonModel(MODEL_HYDROGEN, ThinkingLevel.LOW, storyboardSchema) }
    private val fallbackStoryboardModel by lazy { buildJsonModel(MODEL_FLASH_LITE, ThinkingLevel.MINIMAL, storyboardSchema) }

    private val primaryCharacterModel by lazy { buildJsonModel(MODEL_HYDROGEN, ThinkingLevel.LOW, characterSchema) }
    private val fallbackCharacterModel by lazy { buildJsonModel(MODEL_FLASH_LITE, ThinkingLevel.MINIMAL, characterSchema) }

    private val primaryAutoClipModel by lazy { buildJsonModel(MODEL_HYDROGEN, ThinkingLevel.LOW, autoClipSchema) }
    private val fallbackAutoClipModel by lazy { buildJsonModel(MODEL_FLASH_LITE, ThinkingLevel.MINIMAL, autoClipSchema) }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        preferFastModel: Boolean,
        block: suspend (GenerativeModel) -> T
    ): T {
        if (preferFastModel) {
            return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
        }
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun streamJson(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: String,
        preferFastModel: Boolean
    ): String {
        val raw = runWithFallback(primary, fallback, preferFastModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (raw.isBlank()) throw IllegalStateException("Model AI mengembalikan respons JSON kosong.")
        return raw
    }

    // --- Public Generation APIs ---

    suspend fun streamStudioContent(
        prompt: String,
        preferFastModel: Boolean,
        onChunk: (String) -> Unit
    ): String {
        return runWithFallback(primaryTextModel, fallbackTextModel, preferFastModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun generateVideoStoryboard(
        idea: String,
        style: String,
        targetDurationSec: Int,
        characterSheet: AnimationCharacter? = null,
        preferFastModel: Boolean
    ): VideoStoryboard {
        val charBlock = if (characterSheet != null) {
            "\nWAJIB jaga konsistensi karakter berikut di semua scene:\n${characterSheet.name} — ${characterSheet.consistencyPrompt}\n"
        } else ""
        val prompt = """
            Buat storyboard produksi terstruktur dalam Bahasa Indonesia.
            Ide / Konsep: $idea
            Gaya Visual: $style
            Target Durasi Total: $targetDurationSec detik$charBlock
            Susun 4 sampai 6 adegan yang sinematik, runtut, dan memiliki narasi siap baca.
        """.trimIndent()
        val json = JSONObject(streamJson(primaryStoryboardModel, fallbackStoryboardModel, prompt, preferFastModel))
        val arr = json.getJSONArray("scenes")
        val scenes = (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            StoryboardScene(
                sceneNumber = o.optInt("sceneNumber", i + 1),
                durationSec = o.optInt("durationSec", (targetDurationSec / arr.length().coerceAtLeast(1)).coerceAtLeast(3)),
                visualDescription = o.optString("visualDescription", ""),
                cameraAngle = o.optString("cameraAngle", "Medium Shot"),
                narration = o.optString("narration", ""),
                transition = o.optString("transition", "Cut")
            )
        }
        return VideoStoryboard(
            title = json.optString("title", "Storyboard FXY"),
            synopsis = json.optString("synopsis", idea.take(160)),
            totalDurationSec = json.optInt("totalDurationSec", targetDurationSec),
            scenes = scenes,
            isDemo = false
        )
    }

    suspend fun generateAnimationCharacter(
        description: String,
        style: String,
        preferFastModel: Boolean
    ): AnimationCharacter {
        val prompt = """
            Rancang satu lembar karakter animasi konsisten.
            Gaya: $style
            Deskripsi ide karakter: $description
            Isi consistencyPrompt dalam bahasa Inggris yang ringkas & sangat spesifik agar bentuk, warna, dan pakaian tidak berubah antar adegan.
        """.trimIndent()
        val json = JSONObject(streamJson(primaryCharacterModel, fallbackCharacterModel, prompt, preferFastModel))
        return AnimationCharacter(
            name = json.optString("name", "Karakter FXY"),
            style = json.optString("style", style),
            appearance = json.optString("appearance", ""),
            outfit = json.optString("outfit", ""),
            colorPalette = json.optString("colorPalette", ""),
            personality = json.optString("personality", ""),
            consistencyPrompt = json.optString("consistencyPrompt", ""),
            isDemo = false
        )
    }

    suspend fun generateWebsiteHtml(
        brief: String,
        modeLabel: String,
        preferFastModel: Boolean,
        onChunk: (String) -> Unit
    ): String {
        val prompt = """
            Mode: $modeLabel
            Buat halaman website satu file HTML5 lengkap yang modern, responsif untuk layar ponsel, dengan CSS di dalam tag <style> dan JavaScript ringan di <script> bila perlu.
            Gunakan desain premium dark mode (hitam/navy/ungu elektrik/cyan) kecuali diminta tema lain.
            Keluarkan HANYA kode HTML valid mulai dari <!DOCTYPE html> sampai </html> tanpa teks penjelasan atau pembungkus markdown.
            Permintaan pengguna:
            $brief
        """.trimIndent()
        val raw = streamStudioContent(prompt, preferFastModel, onChunk)
        return extractCleanHtml(raw)
    }

    suspend fun generateAutoClipMoments(
        videoMetaSummary: String,
        transcriptOrNotes: String,
        targetRatio: String,
        preferFastModel: Boolean
    ): AutoClipPlan {
        val prompt = """
            Analisis konten video berikut untuk menghasilkan rekomendasi klip otomatis berasio $targetRatio.
            Metadata video lokal: $videoMetaSummary
            Transkrip / ringkasan isi:
            $transcriptOrNotes
            Tentukan 3 sampai 5 momen paling menarik lengkap dengan rentang MM:SS, hook pembuka, skor retensi 1-100, alasan, caption layar, dan contoh subtitle SRT.
        """.trimIndent()
        val json = JSONObject(streamJson(primaryAutoClipModel, fallbackAutoClipModel, prompt, preferFastModel))
        val arr = json.getJSONArray("moments")
        val moments = (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            ClipMoment(
                clipNumber = o.optInt("clipNumber", i + 1),
                startTime = o.optString("startTime", "00:00"),
                endTime = o.optString("endTime", "00:30"),
                hookTitle = o.optString("hookTitle", "Klip #${i + 1}"),
                retentionScore = o.optInt("retentionScore", 80).coerceIn(1, 100),
                reason = o.optString("reason", ""),
                captionText = o.optString("captionText", "")
            )
        }
        return AutoClipPlan(
            summary = json.optString("summary", "Analisis momen klip selesai."),
            targetRatio = targetRatio,
            moments = moments,
            srtCaptions = json.optString("srtCaptions", ""),
            isDemo = false
        )
    }

    suspend fun generateImageWithGemini(
        promptText: String,
        aspectRatio: AspectRatio,
        inputBitmap: Bitmap? = null
    ): Bitmap {
        val model = Firebase.ai.generativeModel(
            modelName = MODEL_IMAGE_NANO_BANANA,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(aspectRatio)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            }
        )
        val response = withTimeout(IMAGE_TIMEOUT_MS) {
            if (inputBitmap != null) {
                model.generateContent(
                    content {
                        image(inputBitmap)
                        text(promptText)
                    }
                )
            } else {
                model.generateContent(promptText)
            }
        }
        val imagePart = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()
        return imagePart?.image
            ?: throw IllegalStateException("Provider gambar tidak mengembalikan gambar.")
    }

    suspend fun generateCommandPlan(
        instruction: String,
        preferFastModel: Boolean
    ): CommandPlan {
        val prompt = """
            Analisis instruksi pengguna berikut dan buat rencana kerja multi-modul terurut untuk FXY AI Studio:
            "$instruction"
            Pilih 2 sampai 5 langkah yang paling relevan dari modul: VIDEO, ANIMATION, WEBSITE, DESIGN, AUTOCLIP, VOICE.
        """.trimIndent()
        val root = JSONObject(streamJson(primaryPlanModel, fallbackPlanModel, prompt, preferFastModel))
        val stepsArray = root.getJSONArray("steps")
        val steps = (0 until stepsArray.length()).map { idx ->
            val item = stepsArray.getJSONObject(idx)
            val studioRaw = item.optString("studio", "VIDEO")
            val studio = enumValues<StudioType>().firstOrNull { it.name == studioRaw } ?: StudioType.VIDEO
            CommandPlanStep(
                order = item.optInt("order", idx + 1),
                studio = studio,
                taskTitle = item.optString("taskTitle", "Langkah ${idx + 1}"),
                instruction = item.optString("instruction", instruction),
                expectedAsset = item.optString("expectedAsset", "Hasil ${studio.shortLabel}")
            )
        }
        return CommandPlan(
            planTitle = root.optString("planTitle", "Rencana Workflow FXY"),
            analysis = root.optString("analysis", "Rencana produksi otomatis disusun."),
            estimatedRequests = root.optInt("estimatedRequests", steps.size).coerceAtLeast(1),
            steps = steps
        )
    }

    // --- Demo Builders (Strictly labeled, never pretends to be real AI) ---

    fun buildDemoOutput(studio: StudioType, mode: String, prompt: String): String {
        val shortPrompt = prompt.trim().take(140)
        return """
            [MODE DEMO — BUKAN HASIL AI SUNGGUHAN]
            Modul: ${studio.label} ($mode)
            Input: "$shortPrompt"

            Ringkasan Uji Antarmuka:
            • Validasi formulir & pemetaan parameter selesai.
            • Nonaktifkan Mode DEMO di Settings untuk memanggil Gemini AI sungguhan.
        """.trimIndent()
    }

    fun buildDemoStoryboard(idea: String, style: String, durationSec: Int): VideoStoryboard =
        VideoStoryboard(
            title = "[DEMO] ${idea.take(40).ifBlank { "Konsep Video" }}",
            synopsis = "Mode DEMO aktif — ini contoh struktur storyboard untuk menguji antarmuka (bukan hasil AI sungguhan).",
            totalDurationSec = durationSec,
            isDemo = true,
            scenes = listOf(
                StoryboardScene(1, 8, "Establishing shot suasana utama ($style) dengan pencahayaan neon cyan & ungu.", "Wide Shot", "Pernahkah kamu membayangkan masa depan kreatif dalam satu studio?", "Fade In"),
                StoryboardScene(2, 12, "Karakter utama membuka ruang kerja futuristik dengan layar holografik.", "Medium Shot", "Semua ide bisa diubah menjadi storyboard, desain, dan kode.", "Match Cut"),
                StoryboardScene(3, (durationSec - 20).coerceAtLeast(8), "Montase cepat hasil kreatif diakhiri logo penutup.", "Dynamic Zoom", "Wujudkan idemu bersama FXY AI Studio.", "Fade Out")
            )
        )

    fun buildDemoCharacter(description: String, style: String): AnimationCharacter =
        AnimationCharacter(
            name = "[DEMO] Kora",
            style = style,
            appearance = "Siluet bersih bergaya $style berdasarkan: ${description.take(80)}",
            outfit = "Jaket gelap minimalis dengan garis aksen cyan & ransel kecil.",
            colorPalette = "Navy #0B1020, Cyan #22D3EE, Ungu #8B5CF6",
            personality = "Ekspresif, penasaran, dan energik.",
            consistencyPrompt = "Consistent character design of Kora in $style style, dark navy jacket with neon cyan trim, violet scarf, expressive eyes, clean outlines.",
            isDemo = true
        )

    fun buildDemoHtml(brief: String): String = """
        <!DOCTYPE html>
        <html lang="id">
        <head>
        <meta charset="UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <title>FXY Demo Preview</title>
        <style>
          body { margin:0; font-family:system-ui,sans-serif; background:#05070e; color:#f1f5f9; padding:24px; }
          .card { background:linear-gradient(135deg,#131c33,#192340); border:1px solid #2b3a66; border-radius:18px; padding:20px; }
          .badge { display:inline-block; background:#332609; color:#fbbf24; font-size:11px; padding:4px 10px; border-radius:999px; font-weight:700; }
          h1 { margin:12px 0 8px; background:linear-gradient(90deg,#8b5cf6,#22d3ee); -webkit-background-clip:text; color:transparent; }
          p { color:#94a3b8; line-height:1.5; }
        </style>
        </head>
        <body>
          <div class="card">
            <span class="badge">MODE DEMO — CONTOH PRATINJAU</span>
            <h1>FXY Website Preview</h1>
            <p>${brief.replace("<", "&lt;").replace(">", "&gt;").take(180)}</p>
          </div>
        </body>
        </html>
    """.trimIndent()

    fun buildDemoAutoClip(targetRatio: String): AutoClipPlan =
        AutoClipPlan(
            summary = "Mode DEMO — contoh deteksi momen klip rasio $targetRatio (bukan hasil AI sungguhan).",
            targetRatio = targetRatio,
            isDemo = true,
            moments = listOf(
                ClipMoment(1, "00:05", "00:28", "[DEMO] Hook Pembuka Kuat", 91, "Kalimat pembuka langsung memicu rasa penasaran.", "Ini alasan kenapa 90% kreator gagal..."),
                ClipMoment(2, "00:45", "01:12", "[DEMO] Inti Solusi Praktis", 86, "Menyampaikan langkah konkret dengan tempo cepat.", "Cukup 3 langkah sederhana ini!")
            ),
            srtCaptions = "1\n00:00:00,000 --> 00:00:04,000\n[DEMO] Ini contoh subtitle otomatis.\n"
        )

    fun buildDemoCommandPlan(instruction: String): CommandPlan =
        CommandPlan(
            planTitle = "[DEMO] Orkestrasi Multi-Studio",
            analysis = "Mode DEMO aktif — contoh rencana alur kerja tanpa memanggil kuota AI.",
            estimatedRequests = 3,
            steps = listOf(
                CommandPlanStep(1, StudioType.ANIMATION, "Storyboard & Karakter", "Susun karakter & adegan dari: $instruction", "Storyboard_Demo.md"),
                CommandPlanStep(2, StudioType.VOICE, "Naskah Narasi", "Buat naskah narasi Bahasa Indonesia.", "Narasi_Demo.txt"),
                CommandPlanStep(3, StudioType.VIDEO, "Naskah Video & SRT", "Gabungkan alur menjadi paket subtitle SRT.", "Subtitle_Demo.srt")
            )
        )
}

fun extractCleanHtml(raw: String): String {
    val trimmed = raw.trim()
    val fenceRegex = Regex("```(?:html)?\\s*([\\s\\S]*?)```", RegexOption.IGNORE_CASE)
    val match = fenceRegex.find(trimmed)
    val candidate = match?.groupValues?.getOrNull(1)?.trim() ?: trimmed
    val docStart = candidate.indexOf("<!DOCTYPE", ignoreCase = true)
    val htmlStart = if (docStart >= 0) docStart else candidate.indexOf("<html", ignoreCase = true)
    return if (htmlStart >= 0) candidate.substring(htmlStart) else candidate
}
