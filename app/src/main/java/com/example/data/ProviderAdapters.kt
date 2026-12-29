package com.example.data

enum class ProviderCategory(val label: String) {
    TEXT_AI("Text & Code AI"),
    IMAGE_AI("Image Rendering AI"),
    VIDEO_AI("Video Rendering AI"),
    ANIMATION_AI("Animation Rendering AI"),
    SPEECH_AI("Speech & Audio AI"),
    VIDEO_PROCESSING("Video Processing (Auto Clip)")
}

data class ProviderAdapterStatus(
    val category: ProviderCategory,
    val adapterName: String,
    val configured: Boolean,
    val costTier: String,
    val statusNote: String
)

object ProviderRegistry {
    val adapters: List<ProviderAdapterStatus> = listOf(
        ProviderAdapterStatus(
            category = ProviderCategory.TEXT_AI,
            adapterName = "Firebase AI Logic • Gemini",
            configured = true,
            costTier = "Free Tier • Prioritas Hemat Biaya",
            statusNote = "Aktif untuk storyboard Video/Animasi, karakter konsisten, HTML/CSS/React live preview, Auto Clip plan, dan Command Center."
        ),
        ProviderAdapterStatus(
            category = ProviderCategory.IMAGE_AI,
            adapterName = "Firebase AI Logic • Nano Banana 2.1",
            configured = true,
            costTier = "Memerlukan Paket Blaze Firebase",
            statusNote = "Terhubung untuk generasi & edit gambar PNG/JPG di Design Studio. Error kuota/billing ditampilkan transparan."
        ),
        ProviderAdapterStatus(
            category = ProviderCategory.SPEECH_AI,
            adapterName = "Android TextToSpeech + WAV Exporter",
            configured = true,
            costTier = "Gratis • On-Device (MP3 Cloud belum aktif)",
            statusNote = "Pratinjau & ekspor file audio WAV ID/EN aktif di perangkat. Cloud MP3/Neural Voice: Provider belum dikonfigurasi."
        ),
        ProviderAdapterStatus(
            category = ProviderCategory.VIDEO_AI,
            adapterName = "External Text-to-Video Adapter",
            configured = false,
            costTier = "Eksternal (GPU Render)",
            statusNote = "Provider belum dikonfigurasi. Pembuatan ide, naskah, storyboard terstruktur & SRT aktif."
        ),
        ProviderAdapterStatus(
            category = ProviderCategory.ANIMATION_AI,
            adapterName = "External Animation Render Adapter",
            configured = false,
            costTier = "Eksternal (GPU Render)",
            statusNote = "Provider belum dikonfigurasi. Generator karakter konsisten & storyboard frame aktif."
        ),
        ProviderAdapterStatus(
            category = ProviderCategory.VIDEO_PROCESSING,
            adapterName = "Inspektor Lokal + Cloud FFmpeg Worker",
            configured = false,
            costTier = "Lokal Aktif • Cloud Worker Belum Aktif",
            statusNote = "Ekstraksi metadata & frame video lokal aktif. Pemotongan MP4 otomatis cloud: Provider belum dikonfigurasi."
        )
    )
}
