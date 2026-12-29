package com.example.data

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "FxyViewModel"
private const val STOP_TIMEOUT_MS = 5000L

class FxyViewModel(
    private val repository: FxyRepository,
    private val aiEngine: FxyAiEngine,
    val currentUserId: String
) : ViewModel() {

    val projectsState: StateFlow<UiState<List<FxyProject>>> =
        repository.observeProjects(currentUserId)
            .map<List<FxyProject>, UiState<List<FxyProject>>> { UiState.Success(it) }
            .catch { error -> emit(unwrapToUiError(error, "Gagal memuat proyek.")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val assetsState: StateFlow<UiState<List<FxyAsset>>> =
        repository.observeAssets(currentUserId)
            .map<List<FxyAsset>, UiState<List<FxyAsset>>> { UiState.Success(it) }
            .catch { error -> emit(unwrapToUiError(error, "Gagal memuat aset.")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val jobsState: StateFlow<UiState<List<FxyJob>>> =
        repository.observeJobs(currentUserId)
            .map<List<FxyJob>, UiState<List<FxyJob>>> { UiState.Success(it) }
            .catch { error -> emit(unwrapToUiError(error, "Gagal memuat antrean tugas.")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val usageState: StateFlow<UiState<FxyUsage?>> =
        repository.observeUsage(currentUserId)
            .map<FxyUsage?, UiState<FxyUsage?>> { UiState.Success(it) }
            .catch { error -> emit(unwrapToUiError(error, "Gagal memuat statistik penggunaan.")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    // General studio streaming state (Voice / fallback modes)
    private val _generationState = MutableStateFlow<GenerationState>(GenerationState.Idle)
    val generationState: StateFlow<GenerationState> = _generationState.asStateFlow()

    // 1. Video Studio structured storyboard
    private val _videoStoryboard = MutableStateFlow<VideoStoryboard?>(null)
    val videoStoryboard: StateFlow<VideoStoryboard?> = _videoStoryboard.asStateFlow()
    private val _videoBusy = MutableStateFlow(false)
    val videoBusy: StateFlow<Boolean> = _videoBusy.asStateFlow()
    private val _videoError = MutableStateFlow<String?>(null)
    val videoError: StateFlow<String?> = _videoError.asStateFlow()

    // 2. Animation Studio character + storyboard
    private val _animationCharacter = MutableStateFlow<AnimationCharacter?>(null)
    val animationCharacter: StateFlow<AnimationCharacter?> = _animationCharacter.asStateFlow()
    private val _animationStoryboard = MutableStateFlow<VideoStoryboard?>(null)
    val animationStoryboard: StateFlow<VideoStoryboard?> = _animationStoryboard.asStateFlow()
    private val _animationBusy = MutableStateFlow(false)
    val animationBusy: StateFlow<Boolean> = _animationBusy.asStateFlow()
    private val _animationError = MutableStateFlow<String?>(null)
    val animationError: StateFlow<String?> = _animationError.asStateFlow()

    // 3. Website Builder HTML code + Live Preview
    private val _websiteHtml = MutableStateFlow("")
    val websiteHtml: StateFlow<String> = _websiteHtml.asStateFlow()
    private val _websiteBusy = MutableStateFlow(false)
    val websiteBusy: StateFlow<Boolean> = _websiteBusy.asStateFlow()
    private val _websiteError = MutableStateFlow<String?>(null)
    val websiteError: StateFlow<String?> = _websiteError.asStateFlow()

    // 4. Design Studio real AI Image Generation (Nano Banana 2.1)
    private val _imageGenState = MutableStateFlow<ImageGenState>(ImageGenState.Idle)
    val imageGenState: StateFlow<ImageGenState> = _imageGenState.asStateFlow()

    // 5. Auto Clip structured moments
    private val _autoClipPlan = MutableStateFlow<AutoClipPlan?>(null)
    val autoClipPlan: StateFlow<AutoClipPlan?> = _autoClipPlan.asStateFlow()
    private val _autoClipBusy = MutableStateFlow(false)
    val autoClipBusy: StateFlow<Boolean> = _autoClipBusy.asStateFlow()
    private val _autoClipError = MutableStateFlow<String?>(null)
    val autoClipError: StateFlow<String?> = _autoClipError.asStateFlow()

    // Command Center
    private val _commandPlan = MutableStateFlow<CommandPlan?>(null)
    val commandPlan: StateFlow<CommandPlan?> = _commandPlan.asStateFlow()
    private val _commandError = MutableStateFlow<String?>(null)
    val commandError: StateFlow<String?> = _commandError.asStateFlow()
    private val _isPlanning = MutableStateFlow(false)
    val isPlanning: StateFlow<Boolean> = _isPlanning.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val activeJobCoroutines = mutableMapOf<String, Job>()

    init {
        viewModelScope.launch { repository.ensureUsageDoc(currentUserId) }
    }

    private fun unwrapToUiError(error: Throwable, fallback: String): UiState.Error {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, fallback, root)
        return UiState.Error(root.localizedMessage ?: fallback)
    }

    fun clearToast() { _toastMessage.value = null }
    fun clearGeneration() { _generationState.value = GenerationState.Idle }
    fun clearCommandPlan() { _commandPlan.value = null; _commandError.value = null }
    fun updateWebsiteHtml(html: String) { _websiteHtml.value = html }
    fun showToast(msg: String) { _toastMessage.value = msg }

    private fun currentUsage(): FxyUsage? = (usageState.value as? UiState.Success)?.data
    private fun isDemoMode(): Boolean = currentUsage()?.demoModeEnabled ?: false
    private fun preferFastModel(): Boolean = currentUsage()?.preferredModel == MODEL_FLASH_LITE
    private fun hasQuotaRemaining(): Boolean = (currentUsage()?.let { it.requestsCount < it.monthlyLimit } ?: true)

    // --- 1. AI Video Studio: Storyboard Generator ---

    fun generateVideoStoryboard(titleInput: String, idea: String, style: String, durationSec: Int) {
        if (idea.isBlank()) {
            _videoError.value = "Ide video wajib diisi."
            return
        }
        val demo = isDemoMode()
        if (!demo && !hasQuotaRemaining()) {
            _videoError.value = "Batas kuota bulanan tercapai. Atur di Settings atau aktifkan Mode DEMO."
            return
        }
        _videoBusy.value = true
        _videoError.value = null

        viewModelScope.launch {
            val title = titleInput.ifBlank { "Storyboard: ${idea.take(36)}" }
            val projId = repository.createProject(
                currentUserId, title, StudioType.VIDEO,
                "$style • ${durationSec}s", idea, status = ProjectStatus.PROCESSING, demoMode = demo
            ).getOrNull()
            val jobId = projId?.let {
                repository.createJob(
                    currentUserId, it, "Video Storyboard • $title", StudioType.VIDEO,
                    listOf("Analisis ide", "Susun adegan & kamera", "Buat narasi & SRT", "Simpan ke Firestore"), demo
                ).getOrNull()
            }
            try {
                if (jobId != null) repository.updateJob(currentUserId, jobId, status = JobStatus.RUNNING, progress = 35L, currentStep = "Membuat storyboard terstruktur...")
                val sb = if (demo) {
                    delay(650L)
                    aiEngine.buildDemoStoryboard(idea, style, durationSec)
                } else {
                    val res = aiEngine.generateVideoStoryboard(idea, style, durationSec, null, preferFastModel())
                    repository.recordAiUsage(currentUserId, 650L)
                    res
                }
                _videoStoryboard.value = sb
                val md = sb.toMarkdown()
                if (projId != null) {
                    repository.updateProject(currentUserId, projId, title = sb.title, outputText = md, status = ProjectStatus.COMPLETED, demoMode = demo)
                    repository.createAsset(currentUserId, projId, "${sb.title.take(50)}.md", AssetType.STORYBOARD, StudioType.VIDEO, md, ExportFormat.MD, demo)
                    repository.createAsset(currentUserId, projId, "${sb.title.take(50)}.srt", AssetType.SUBTITLE_SRT, StudioType.VIDEO, sb.toSrt(), ExportFormat.SRT, demo)
                }
                if (jobId != null) repository.updateJob(currentUserId, jobId, status = JobStatus.COMPLETED, progress = 100L, currentStep = "Selesai", resultSummary = "${sb.scenes.size} adegan + SRT tersimpan.")
                _toastMessage.value = if (demo) "Storyboard DEMO dibuat." else "Storyboard & SRT berhasil disimpan!"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Gagal membuat storyboard."
                _videoError.value = msg
                if (projId != null) markFailure(projId, jobId, msg)
            } finally {
                _videoBusy.value = false
            }
        }
    }

    // --- 2. AI Animation Studio: Character & Storyboard ---

    fun generateAnimationCharacter(description: String, style: String) {
        if (description.isBlank()) {
            _animationError.value = "Deskripsi karakter wajib diisi."
            return
        }
        val demo = isDemoMode()
        if (!demo && !hasQuotaRemaining()) {
            _animationError.value = "Batas kuota bulanan tercapai."
            return
        }
        _animationBusy.value = true
        _animationError.value = null
        viewModelScope.launch {
            try {
                val char = if (demo) {
                    delay(550L)
                    aiEngine.buildDemoCharacter(description, style)
                } else {
                    val res = aiEngine.generateAnimationCharacter(description, style, preferFastModel())
                    repository.recordAiUsage(currentUserId, 420L)
                    res
                }
                _animationCharacter.value = char
                val projId = repository.createProject(
                    currentUserId, "Karakter: ${char.name}", StudioType.ANIMATION,
                    style, description, char.toMarkdown(), ProjectStatus.COMPLETED, demo
                ).getOrNull()
                if (projId != null) {
                    repository.createAsset(currentUserId, projId, "${char.name.take(40)}_sheet.md", AssetType.STORYBOARD, StudioType.ANIMATION, char.toMarkdown(), ExportFormat.MD, demo)
                }
                _toastMessage.value = if (demo) "Karakter DEMO dibuat." else "Karakter konsisten berhasil dibuat!"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _animationError.value = e.localizedMessage ?: "Gagal membuat karakter."
            } finally {
                _animationBusy.value = false
            }
        }
    }

    fun generateAnimationStoryboard(idea: String, style: String, durationSec: Int) {
        if (idea.isBlank()) {
            _animationError.value = "Ide cerita animasi wajib diisi."
            return
        }
        val demo = isDemoMode()
        if (!demo && !hasQuotaRemaining()) {
            _animationError.value = "Batas kuota bulanan tercapai."
            return
        }
        _animationBusy.value = true
        _animationError.value = null
        viewModelScope.launch {
            val activeChar = _animationCharacter.value
            val projId = repository.createProject(
                currentUserId, "Animasi: ${idea.take(36)}", StudioType.ANIMATION,
                "$style • ${activeChar?.name ?: "Tanpa karakter terkunci"}", idea, status = ProjectStatus.PROCESSING, demoMode = demo
            ).getOrNull()
            val jobId = projId?.let {
                repository.createJob(currentUserId, it, "Animation Storyboard", StudioType.ANIMATION, listOf("Kunci karakter", "Susun frame", "Simpan aset"), demo).getOrNull()
            }
            try {
                if (jobId != null) repository.updateJob(currentUserId, jobId, status = JobStatus.RUNNING, progress = 40L, currentStep = "Menyusun storyboard animasi...")
                val sb = if (demo) {
                    delay(600L)
                    aiEngine.buildDemoStoryboard(idea, style, durationSec)
                } else {
                    val res = aiEngine.generateVideoStoryboard(idea, style, durationSec, activeChar, preferFastModel())
                    repository.recordAiUsage(currentUserId, 700L)
                    res
                }
                _animationStoryboard.value = sb
                if (projId != null) {
                    repository.updateProject(currentUserId, projId, title = sb.title, outputText = sb.toMarkdown(), status = ProjectStatus.COMPLETED)
                    repository.createAsset(currentUserId, projId, "${sb.title.take(45)}_anim.md", AssetType.STORYBOARD, StudioType.ANIMATION, sb.toMarkdown(), ExportFormat.MD, demo)
                }
                if (jobId != null) repository.updateJob(currentUserId, jobId, status = JobStatus.COMPLETED, progress = 100L, currentStep = "Selesai", resultSummary = "${sb.scenes.size} adegan animasi tersimpan.")
                _toastMessage.value = if (demo) "Storyboard animasi DEMO dibuat." else "Storyboard animasi berhasil disimpan!"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Gagal membuat storyboard animasi."
                _animationError.value = msg
                if (projId != null) markFailure(projId, jobId, msg)
            } finally {
                _animationBusy.value = false
            }
        }
    }

    // --- 3. AI Website Builder: Code + Live Preview ---

    fun generateWebsite(titleInput: String, brief: String, modeLabel: String) {
        if (brief.isBlank()) {
            _websiteError.value = "Deskripsi website wajib diisi."
            return
        }
        val demo = isDemoMode()
        if (!demo && !hasQuotaRemaining()) {
            _websiteError.value = "Batas kuota bulanan tercapai."
            return
        }
        _websiteBusy.value = true
        _websiteError.value = null
        viewModelScope.launch {
            val title = titleInput.ifBlank { "Web: ${brief.take(32)}" }
            val projId = repository.createProject(
                currentUserId, title, StudioType.WEBSITE, modeLabel, brief, status = ProjectStatus.PROCESSING, demoMode = demo
            ).getOrNull()
            val jobId = projId?.let {
                repository.createJob(currentUserId, it, "Website Builder • $title", StudioType.WEBSITE, listOf("Analisis layout", "Generate HTML/CSS/JS", "Siapkan Live Preview"), demo).getOrNull()
            }
            try {
                if (jobId != null) repository.updateJob(currentUserId, jobId, status = JobStatus.RUNNING, progress = 30L, currentStep = "Menulis kode website...")
                val html = if (demo) {
                    delay(500L)
                    aiEngine.buildDemoHtml(brief)
                } else {
                    val generated = aiEngine.generateWebsiteHtml(brief, modeLabel, preferFastModel()) { partial ->
                        _websiteHtml.value = partial
                    }
                    repository.recordAiUsage(currentUserId, ((brief.length + generated.length) / 4L).coerceAtLeast(300L))
                    generated
                }
                _websiteHtml.value = html
                if (projId != null) {
                    repository.updateProject(currentUserId, projId, outputText = html, status = ProjectStatus.COMPLETED, demoMode = demo)
                    repository.createAsset(currentUserId, projId, "${title.take(40)}.html", AssetType.HTML_CODE, StudioType.WEBSITE, html, ExportFormat.HTML, demo)
                }
                if (jobId != null) repository.updateJob(currentUserId, jobId, status = JobStatus.COMPLETED, progress = 100L, currentStep = "Live preview siap", resultSummary = "Source code HTML tersimpan.")
                _toastMessage.value = if (demo) "Pratinjau DEMO siap." else "Website berhasil dibuat! Buka tab Live Preview."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Gagal membuat kode website."
                _websiteError.value = msg
                if (projId != null) markFailure(projId, jobId, msg)
            } finally {
                _websiteBusy.value = false
            }
        }
    }

    fun saveWebsiteSnapshot(title: String) {
        val code = _websiteHtml.value
        if (code.isBlank()) return
        viewModelScope.launch {
            val projId = repository.createProject(
                currentUserId, title.ifBlank { "Website Edit" }, StudioType.WEBSITE,
                "Disimpan dari editor kode", title, code, ProjectStatus.COMPLETED, isDemoMode()
            ).getOrNull()
            if (projId != null) {
                repository.createAsset(currentUserId, projId, "${title.ifBlank { "website" }.take(40)}.html", AssetType.HTML_CODE, StudioType.WEBSITE, code, ExportFormat.HTML, isDemoMode())
                _toastMessage.value = "Perubahan kode disimpan ke Asset Library."
            }
        }
    }

    // --- 4. AI Design Studio: Real Image Generation via Nano Banana 2.1 ---

    fun generateDesignImage(
        modeLabel: String,
        prompt: String,
        aspectRatio: AspectRatio,
        aspectLabel: String,
        inputBitmap: Bitmap? = null
    ) {
        if (prompt.isBlank()) {
            _imageGenState.value = ImageGenState.Error("Deskripsi desain atau gambar wajib diisi.")
            return
        }
        val demo = isDemoMode()
        if (demo) {
            _imageGenState.value = ImageGenState.Error(
                "Mode DEMO aktif — gambar AI tidak dibuat secara palsu. Nonaktifkan Mode DEMO di Settings untuk memanggil provider gambar Firebase AI Logic (Nano Banana 2.1)."
            )
            return
        }
        if (!hasQuotaRemaining()) {
            _imageGenState.value = ImageGenState.Error("Batas kuota bulanan tercapai.")
            return
        }

        _imageGenState.value = ImageGenState.Loading
        viewModelScope.launch {
            val projId = repository.createProject(
                currentUserId, "$modeLabel: ${prompt.take(30)}", StudioType.DESIGN,
                "Rasio $aspectLabel • $MODEL_IMAGE_NANO_BANANA", prompt, status = ProjectStatus.PROCESSING, demoMode = false
            ).getOrNull()
            val jobId = projId?.let {
                repository.createJob(currentUserId, it, "Image AI • $modeLabel", StudioType.DESIGN, listOf("Kirim ke provider gambar", "Sintesis gambar 1K", "Selesai"), false).getOrNull()
            }
            try {
                if (jobId != null) repository.updateJob(currentUserId, jobId, status = JobStatus.RUNNING, progress = 35L, currentStep = "Mensintesis gambar (30–60 dtk)...")
                val fullPrompt = "Design type: $modeLabel. Visual brief: $prompt"
                val bitmap = aiEngine.generateImageWithGemini(fullPrompt, aspectRatio, inputBitmap)
                repository.recordAiUsage(currentUserId, 1200L)
                _imageGenState.value = ImageGenState.Success(
                    bitmap = bitmap,
                    prompt = prompt,
                    aspectRatioLabel = aspectLabel,
                    isEdited = inputBitmap != null
                )
                if (projId != null) {
                    repository.updateProject(currentUserId, projId, outputText = "Gambar AI berhasil dihasilkan ($aspectLabel) via $MODEL_IMAGE_NANO_BANANA.\nPrompt: $prompt", status = ProjectStatus.COMPLETED)
                }
                if (jobId != null) repository.updateJob(currentUserId, jobId, status = JobStatus.COMPLETED, progress = 100L, currentStep = "Gambar siap diunduh / dibagikan.", resultSummary = "Berhasil ($aspectLabel).")
                _toastMessage.value = "Gambar AI berhasil dibuat!"
            } catch (e: TimeoutCancellationException) {
                val msg = "Generasi gambar timeout setelah 60 detik. Coba lagi."
                _imageGenState.value = ImageGenState.Error(msg)
                if (projId != null) markFailure(projId, jobId, msg)
            } catch (e: QuotaExceededException) {
                val msg = "Kuota/billing provider gambar terbatas (pastikan Firebase Blaze aktif). ${e.localizedMessage.orEmpty()}"
                _imageGenState.value = ImageGenState.Error(msg)
                if (projId != null) markFailure(projId, jobId, msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image generation failed", e)
                val msg = e.localizedMessage ?: "Provider gambar gagal menghasilkan gambar."
                _imageGenState.value = ImageGenState.Error(msg)
                if (projId != null) markFailure(projId, jobId, msg)
            }
        }
    }

    // --- 5. AI Auto Clip: Structured Moments & Captions ---

    fun analyzeAutoClip(videoMetaSummary: String, notes: String, targetRatio: String) {
        if (notes.isBlank()) {
            _autoClipError.value = "Masukkan ringkasan atau transkrip isi video terlebih dahulu."
            return
        }
        val demo = isDemoMode()
        if (!demo && !hasQuotaRemaining()) {
            _autoClipError.value = "Batas kuota bulanan tercapai."
            return
        }
        _autoClipBusy.value = true
        _autoClipError.value = null
        viewModelScope.launch {
            val projId = repository.createProject(
                currentUserId, "Auto Clip $targetRatio", StudioType.AUTOCLIP,
                videoMetaSummary.take(200), notes, status = ProjectStatus.PROCESSING, demoMode = demo
            ).getOrNull()
            val jobId = projId?.let {
                repository.createJob(currentUserId, it, "Auto Clip $targetRatio", StudioType.AUTOCLIP, listOf("Inspeksi metadata video", "Deteksi momen AI", "Generate SRT"), demo).getOrNull()
            }
            try {
                if (jobId != null) repository.updateJob(currentUserId, jobId, status = JobStatus.RUNNING, progress = 40L, currentStep = "Mendeteksi momen menarik...")
                val plan = if (demo) {
                    delay(550L)
                    aiEngine.buildDemoAutoClip(targetRatio)
                } else {
                    val res = aiEngine.generateAutoClipMoments(videoMetaSummary, notes, targetRatio, preferFastModel())
                    repository.recordAiUsage(currentUserId, 600L)
                    res
                }
                _autoClipPlan.value = plan
                if (projId != null) {
                    repository.updateProject(currentUserId, projId, outputText = plan.toMarkdown(), status = ProjectStatus.COMPLETED, demoMode = demo)
                    repository.createAsset(currentUserId, projId, "autoclip_${targetRatio.replace(":", "x")}.srt", AssetType.SUBTITLE_SRT, StudioType.AUTOCLIP, plan.srtCaptions.ifBlank { plan.toMarkdown() }, ExportFormat.SRT, demo)
                }
                if (jobId != null) repository.updateJob(currentUserId, jobId, status = JobStatus.COMPLETED, progress = 100L, currentStep = "Selesai", resultSummary = "${plan.moments.size} momen klip + SRT tersimpan.")
                _toastMessage.value = if (demo) "Rencana Auto Clip DEMO dibuat." else "Momen klip & SRT berhasil dibuat!"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Gagal menganalisis video."
                _autoClipError.value = msg
                if (projId != null) markFailure(projId, jobId, msg)
            } finally {
                _autoClipBusy.value = false
            }
        }
    }

    // --- General Studio Generation (Voice Script / Design Brief) ---

    fun runStudioGeneration(
        studio: StudioType,
        modeLabel: String,
        projectTitle: String,
        prompt: String,
        assetType: AssetType,
        exportFormat: ExportFormat
    ) {
        if (prompt.isBlank()) {
            _generationState.value = GenerationState.Error("Instruksi atau deskripsi tidak boleh kosong.")
            return
        }
        val demo = isDemoMode()
        if (!demo && !hasQuotaRemaining()) {
            _generationState.value = GenerationState.Error("Batas pemakaian bulanan tercapai.")
            return
        }
        _generationState.value = GenerationState.Running("Menyiapkan ${studio.shortLabel}...")
        viewModelScope.launch {
            val title = projectTitle.ifBlank { "${studio.shortLabel}: ${prompt.take(36)}" }
            val projId = repository.createProject(
                currentUserId, title, studio, "$modeLabel • ${prompt.take(120)}", prompt, status = ProjectStatus.PROCESSING, demoMode = demo
            ).getOrElse {
                _generationState.value = GenerationState.Error(it.localizedMessage ?: "Gagal membuat proyek.")
                return@launch
            }
            val jobId = repository.createJob(
                currentUserId, projId, "$modeLabel • $title", studio,
                listOf("Validasi input", "Proses AI", "Simpan aset"), demo
            ).getOrNull()
            try {
                if (jobId != null) repository.updateJob(currentUserId, jobId, status = JobStatus.RUNNING, progress = 30L, currentStep = "Menjalankan $modeLabel...")
                val resultText = if (demo) {
                    delay(600L)
                    aiEngine.buildDemoOutput(studio, modeLabel, prompt)
                } else {
                    val streamed = aiEngine.streamStudioContent(prompt, preferFastModel()) { partial ->
                        _generationState.value = GenerationState.Streaming(partial, studio)
                    }
                    if (streamed.isBlank()) throw IllegalStateException("Model AI mengembalikan respons kosong.")
                    repository.recordAiUsage(currentUserId, ((prompt.length + streamed.length) / 4L).coerceAtLeast(120L))
                    streamed
                }
                repository.updateProject(currentUserId, projId, outputText = resultText, status = ProjectStatus.COMPLETED, demoMode = demo)
                repository.createAsset(currentUserId, projId, "${title.take(60)}.${exportFormat.extension}", assetType, studio, resultText, exportFormat, demo)
                if (jobId != null) repository.updateJob(currentUserId, jobId, status = JobStatus.COMPLETED, progress = 100L, currentStep = "Selesai", resultSummary = "Aset tersimpan.")
                _generationState.value = GenerationState.Success(resultText, studio, demo)
                _toastMessage.value = if (demo) "Selesai (Mode DEMO)." else "Berhasil dihasilkan & disimpan!"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Gagal memproses instruksi AI."
                markFailure(projId, jobId, msg)
                _generationState.value = GenerationState.Error(msg)
            }
        }
    }

    private suspend fun markFailure(projectId: String, jobId: String?, message: String) {
        repository.updateProject(currentUserId, projectId, status = ProjectStatus.FAILED)
        if (jobId != null) {
            repository.updateJob(currentUserId, jobId, status = JobStatus.FAILED, currentStep = "Terhenti karena error.", errorMessage = message)
        }
    }

    // --- Command Center ---

    fun analyzeCommand(instruction: String) {
        if (instruction.isBlank()) {
            _commandError.value = "Tuliskan instruksi terlebih dahulu."
            return
        }
        val demo = isDemoMode()
        if (!demo && !hasQuotaRemaining()) {
            _commandError.value = "Batas pemakaian bulanan tercapai."
            return
        }
        _isPlanning.value = true
        _commandError.value = null
        _commandPlan.value = null
        viewModelScope.launch {
            try {
                val plan = if (demo) {
                    delay(500L)
                    aiEngine.buildDemoCommandPlan(instruction)
                } else {
                    val generated = aiEngine.generateCommandPlan(instruction, preferFastModel())
                    repository.recordAiUsage(currentUserId, (instruction.length / 2L + 400L))
                    generated
                }
                _commandPlan.value = plan
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _commandError.value = e.localizedMessage ?: "Gagal menganalisis perintah."
            } finally {
                _isPlanning.value = false
            }
        }
    }

    fun executeCommandPlan(plan: CommandPlan, originalInstruction: String) {
        val demo = isDemoMode()
        viewModelScope.launch {
            val projId = repository.createProject(
                currentUserId, plan.planTitle.take(120), StudioType.COMMAND,
                plan.analysis.take(500), originalInstruction, status = ProjectStatus.PROCESSING, demoMode = demo
            ).getOrElse {
                _commandError.value = it.localizedMessage ?: "Gagal membuat proyek workflow."
                return@launch
            }
            val jobId = repository.createJob(
                currentUserId, projId, plan.planTitle, StudioType.COMMAND,
                plan.steps.map { "${it.order}. [${it.studio.shortLabel}] ${it.taskTitle}" }, demo
            ).getOrElse {
                _commandError.value = it.localizedMessage ?: "Gagal membuat antrean workflow."
                return@launch
            }
            _toastMessage.value = "Workflow ditambahkan ke Automation Engine!"
            val worker = launch {
                val fullOutput = StringBuilder("# ${plan.planTitle}\nAnalisis: ${plan.analysis}\n\n")
                try {
                    repository.updateJob(currentUserId, jobId, status = JobStatus.RUNNING, progress = 5L, currentStep = "Memulai orkestrasi...")
                    plan.steps.forEachIndexed { index, step ->
                        val res = if (demo) {
                            delay(500L)
                            aiEngine.buildDemoOutput(step.studio, step.taskTitle, step.instruction)
                        } else {
                            val out = aiEngine.streamStudioContent("Modul ${step.studio.label} — ${step.taskTitle}\nKonteks: $originalInstruction\nTugas: ${step.instruction}", preferFastModel()) {}
                            repository.recordAiUsage(currentUserId, ((step.instruction.length + out.length) / 4L).coerceAtLeast(100L))
                            out
                        }
                        fullOutput.appendLine("## ${step.order}. ${step.studio.label}: ${step.taskTitle}\n$res\n")
                        val fmt = when (step.studio) { StudioType.WEBSITE -> ExportFormat.HTML; StudioType.VIDEO, StudioType.AUTOCLIP -> ExportFormat.SRT; StudioType.DESIGN -> ExportFormat.MD; else -> ExportFormat.TXT }
                        val at = when (step.studio) { StudioType.WEBSITE -> AssetType.HTML_CODE; StudioType.VIDEO -> AssetType.SCRIPT; StudioType.ANIMATION -> AssetType.STORYBOARD; StudioType.DESIGN -> AssetType.IMAGE_PROMPT; StudioType.AUTOCLIP -> AssetType.CLIP_PLAN; StudioType.VOICE -> AssetType.AUDIO_SCRIPT; StudioType.COMMAND -> AssetType.COMMAND_PLAN }
                        repository.createAsset(currentUserId, projId, step.expectedAsset.take(120), at, step.studio, res, fmt, demo)
                        repository.updateJob(currentUserId, jobId, progress = (((index + 1).toFloat() / plan.steps.size.coerceAtLeast(1)) * 95f).toLong(), currentStep = "Selesai: ${step.taskTitle}")
                    }
                    repository.updateProject(currentUserId, projId, outputText = fullOutput.toString(), status = ProjectStatus.COMPLETED)
                    repository.updateJob(currentUserId, jobId, status = JobStatus.COMPLETED, progress = 100L, currentStep = "Seluruh modul selesai.", resultSummary = "${plan.steps.size} aset tersimpan.")
                } catch (e: CancellationException) {
                    repository.updateJob(currentUserId, jobId, status = JobStatus.CANCELLED, currentStep = "Workflow dibatalkan.")
                    throw e
                } catch (e: Exception) {
                    markFailure(projId, jobId, e.localizedMessage ?: "Workflow gagal.")
                }
            }
            activeJobCoroutines[jobId] = worker
            worker.invokeOnCompletion { activeJobCoroutines.remove(jobId) }
        }
    }

    // --- Automation, Projects, Assets, Settings ---

    fun cancelJob(jobId: String) {
        activeJobCoroutines[jobId]?.cancel()
        viewModelScope.launch { repository.updateJob(currentUserId, jobId, status = JobStatus.CANCELLED, currentStep = "Dibatalkan.") }
    }

    fun deleteJob(jobId: String) { viewModelScope.launch { repository.deleteJob(currentUserId, jobId) } }

    fun retryJob(job: FxyJob) {
        if (job.retryCount >= 5L) { _toastMessage.value = "Batas retry maksimum (5x) tercapai."; return }
        viewModelScope.launch { repository.updateJob(currentUserId, job.id, status = JobStatus.QUEUED, progress = 0L, currentStep = "Dijadwalkan ulang...", errorMessage = "", retryCount = job.retryCount + 1L) }
    }

    fun createManualProject(title: String, studioType: StudioType, summary: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val res = repository.createProject(currentUserId, title, studioType, summary, summary, status = ProjectStatus.DRAFT, demoMode = isDemoMode())
            if (res.isSuccess) { _toastMessage.value = "Proyek baru dibuat."; onDone(true) } else { _toastMessage.value = "Gagal membuat proyek."; onDone(false) }
        }
    }

    fun renameProject(projectId: String, newTitle: String) {
        viewModelScope.launch {
            val res = repository.updateProject(currentUserId, projectId, title = newTitle)
            _toastMessage.value = if (res.isSuccess) "Nama proyek diperbarui." else "Gagal mengubah nama proyek."
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            val res = repository.deleteProject(currentUserId, projectId)
            _toastMessage.value = if (res.isSuccess) "Proyek dihapus." else "Gagal menghapus proyek."
        }
    }

    fun deleteAsset(assetId: String) {
        viewModelScope.launch {
            val res = repository.deleteAsset(currentUserId, assetId)
            _toastMessage.value = if (res.isSuccess) "Aset dihapus." else "Gagal menghapus aset."
        }
    }

    fun setDemoMode(enabled: Boolean) {
        viewModelScope.launch {
            val res = repository.updateSettings(currentUserId, demoModeEnabled = enabled)
            if (res.isSuccess) _toastMessage.value = if (enabled) "Mode DEMO aktif." else "Mode LIVE aktif."
        }
    }

    fun setMonthlyLimit(limit: Long) {
        viewModelScope.launch {
            val res = repository.updateSettings(currentUserId, monthlyLimit = limit)
            if (res.isSuccess) _toastMessage.value = "Batas kuota diperbarui ke $limit request/bulan."
        }
    }

    fun setPreferredModel(model: String) {
        viewModelScope.launch {
            val res = repository.updateSettings(currentUserId, preferredModel = model)
            if (res.isSuccess) _toastMessage.value = "Model utama diubah ke $model."
        }
    }
}
