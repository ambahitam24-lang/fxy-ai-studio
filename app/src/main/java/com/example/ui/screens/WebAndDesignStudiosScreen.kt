package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.core.copyToClipboard
import com.example.core.loadDownscaledBitmap
import com.example.core.saveBitmapToGallery
import com.example.core.shareGeneratedBitmap
import com.example.core.shareTextAsset
import com.example.data.AssetType
import com.example.data.ExportFormat
import com.example.data.GenerationState
import com.example.data.ImageGenState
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
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.google.firebase.ai.type.AspectRatio
import kotlinx.coroutines.launch

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebsiteBuilderScreen(
    demoMode: Boolean,
    htmlCode: String,
    isBusy: Boolean,
    error: String?,
    onGenerateWebsite: (title: String, brief: String, modeLabel: String) -> Unit,
    onUpdateHtml: (String) -> Unit,
    onSaveSnapshot: (title: String) -> Unit
) {
    val context = LocalContext.current
    val modes = listOf("Landing Page", "Portofolio", "SaaS Dark", "Profil Bisnis", "Form Interaktif")

    var selectedMode by rememberSaveable { mutableStateOf(modes.first()) }
    var title by rememberSaveable { mutableStateOf("") }
    var brief by rememberSaveable { mutableStateOf("") }
    var activeTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Live Preview, 1 = Editor Kode
    var reloadCounter by rememberSaveable { mutableIntStateOf(0) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        DemoModeBanner(visible = demoMode)

        StudioHeroBanner(
            imageRes = R.drawable.img_studio_design_1798554094917,
            title = "AI Website Builder",
            subtitle = "Hasilkan kode HTML/CSS/JS lengkap, edit langsung di editor, dan lihat Live Preview secara real-time.",
            badge = "WEBSITE BUILDER • LIVE PREVIEW"
        )

        GlassCard(accentColor = ElectricPurple) {
            Text("Jenis Website", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                modes.forEach { mode ->
                    StudioFilterChip(label = mode, selected = selectedMode == mode) { selectedMode = mode }
                }
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Nama Website (opsional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = studioTextFieldColors()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = brief,
                onValueChange = { brief = it },
                label = { Text("Deskripsi Website") },
                placeholder = {
                    Text(
                        "Contoh: Landing page portofolio desainer UI dark mode dengan hero modern, daftar proyek, dan tombol kontak.",
                        color = TextSecondary
                    )
                },
                minLines = 3,
                maxLines = 7,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("website_brief_input"),
                shape = RoundedCornerShape(14.dp),
                colors = studioTextFieldColors()
            )
            Spacer(Modifier.height(14.dp))
            NeonPrimaryButton(
                text = if (demoMode) "Uji Generate Website (DEMO)" else "Generate Website",
                icon = Icons.Outlined.Code,
                loading = isBusy,
                enabled = brief.isNotBlank(),
                testTag = "website_generate_button",
                modifier = Modifier.fillMaxWidth(),
                onClick = { onGenerateWebsite(title, brief, selectedMode) }
            )
        }

        if (error != null) {
            StudioErrorCard(message = error)
        }

        if (htmlCode.isNotBlank()) {
            GlassCard(accentColor = NeonCyan) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill("HTML SIAP", StatusSuccess, StatusSuccessContainer)
                    Row {
                        IconButton(onClick = { reloadCounter++ }, modifier = Modifier.testTag("website_reload_preview_button")) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Muat ulang pratinjau", tint = NeonCyan, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { copyToClipboard(context, title.ifBlank { "website.html" }, htmlCode) }) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Salin HTML", tint = NeonCyan, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { shareTextAsset(context, "${title.ifBlank { "website" }}.html", htmlCode) }) {
                            Icon(Icons.Outlined.Share, contentDescription = "Ekspor HTML", tint = ElectricPurple, modifier = Modifier.size(20.dp))
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))

                TabRow(
                    selectedTabIndex = activeTab,
                    containerColor = MidnightNavy,
                    contentColor = NeonCyan,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp))
                ) {
                    Tab(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        text = { Text("Live Preview") },
                        icon = { Icon(Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.testTag("website_tab_preview")
                    )
                    Tab(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        text = { Text("Editor Kode") },
                        icon = { Icon(Icons.Outlined.Code, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.testTag("website_tab_code")
                    )
                }

                Spacer(Modifier.height(10.dp))

                if (activeTab == 0) {
                    // Sandboxed WebView rendering only inline HTML without file/content access.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(420.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, NeonCyan.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    webViewClient = WebViewClient()
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = false
                                    settings.allowFileAccess = false
                                    settings.allowContentAccess = false
                                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                    loadDataWithBaseURL(null, htmlCode, "text/html", "UTF-8", null)
                                    tag = "${htmlCode.hashCode()}_$reloadCounter"
                                }
                            },
                            update = { webView ->
                                val key = "${htmlCode.hashCode()}_$reloadCounter"
                                if (webView.tag != key) {
                                    webView.tag = key
                                    webView.loadDataWithBaseURL(null, htmlCode, "text/html", "UTF-8", null)
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(420.dp)
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = htmlCode,
                        onValueChange = onUpdateHtml,
                        label = { Text("Source Code HTML/CSS/JS") },
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFont),
                        minLines = 12,
                        maxLines = 22,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("website_code_editor"),
                        shape = RoundedCornerShape(14.dp),
                        colors = studioTextFieldColors()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { onSaveSnapshot(title.ifBlank { selectedMode }) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("website_save_snapshot_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f))
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("Simpan Versi Kode ke Asset Library", color = NeonCyan)
                    }
                }
            }
        }
    }
}

@Composable
fun DesignStudioScreen(
    demoMode: Boolean,
    imageState: ImageGenState,
    textGenerationState: GenerationState,
    onGenerateImage: (modeLabel: String, prompt: String, aspectRatio: AspectRatio, aspectLabel: String, inputBitmap: Bitmap?) -> Unit,
    onGenerateBriefFallback: (modeLabel: String, title: String, prompt: String, assetType: AssetType, format: ExportFormat) -> Unit,
    onClearBrief: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val modes = listOf("AI Image", "YouTube Thumbnail", "Poster", "Logo", "Banner", "Image Editing")
    val aspectOptions = listOf(
        "1:1" to AspectRatio.SQUARE_1x1,
        "16:9" to AspectRatio.LANDSCAPE_16x9,
        "9:16" to AspectRatio.PORTRAIT_9x16,
        "4:3" to AspectRatio.LANDSCAPE_4x3,
        "3:4" to AspectRatio.PORTRAIT_3x4
    )

    var selectedMode by rememberSaveable { mutableStateOf(modes.first()) }
    var selectedAspectLabel by rememberSaveable { mutableStateOf("1:1") }
    var prompt by rememberSaveable { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var referenceBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        selectedImageUri = uri
        if (uri != null) {
            scope.launch {
                referenceBitmap = loadDownscaledBitmap(context, uri, 1024)
            }
        } else {
            referenceBitmap = null
        }
    }

    val selectedAspectEnum = aspectOptions.firstOrNull { it.first == selectedAspectLabel }?.second ?: AspectRatio.SQUARE_1x1

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        DemoModeBanner(visible = demoMode)

        StudioHeroBanner(
            imageRes = R.drawable.img_studio_design_1798554094917,
            title = "AI Design Studio",
            subtitle = "Buat gambar AI sungguhan via Nano Banana 2.1, thumbnail, poster, logo, edit gambar & ekspor PNG/JPG.",
            badge = "DESIGN STUDIO • NANO BANANA 2.1"
        )

        ProviderNoticeBanner(
            title = "Provider Gambar AI (Firebase AI Logic)",
            message = "Menggunakan model gambar Nano Banana 2.1. Jika billing/App Check belum aktif atau kuota habis, error asli akan ditampilkan tanpa gambar palsu."
        )

        GlassCard(accentColor = ElectricPurple) {
            Text("Jenis Desain & Rasio", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                modes.forEach { mode ->
                    StudioFilterChip(label = mode, selected = selectedMode == mode) { selectedMode = mode }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                aspectOptions.forEach { (label, _) ->
                    StudioFilterChip(label = label, selected = selectedAspectLabel == label) { selectedAspectLabel = label }
                }
            }

            if (selectedMode == "Image Editing") {
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("design_pick_image_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f))
                ) {
                    Icon(Icons.Outlined.Image, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(
                        if (referenceBitmap != null) "Gambar referensi dipilih ✓ (Ganti)" else "Pilih Gambar untuk Diedit",
                        color = NeonCyan
                    )
                }
                if (referenceBitmap != null) {
                    Spacer(Modifier.height(8.dp))
                    Image(
                        bitmap = referenceBitmap!!.asImageBitmap(),
                        contentDescription = "Gambar referensi",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = { Text("Prompt Visual / Instruksi Desain") },
                placeholder = {
                    Text(
                        "Contoh: Poster futuristik konser musik elektronik, warna hitam navy ungu elektrik dan cyan, pencahayaan volumetrik...",
                        color = TextSecondary
                    )
                },
                minLines = 3,
                maxLines = 7,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("design_prompt_input"),
                shape = RoundedCornerShape(14.dp),
                colors = studioTextFieldColors()
            )
            Spacer(Modifier.height(14.dp))
            NeonPrimaryButton(
                text = "Generate Gambar via Provider",
                icon = Icons.Outlined.AutoAwesome,
                loading = imageState is ImageGenState.Loading,
                enabled = prompt.isNotBlank(),
                testTag = "design_generate_image_button",
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    onGenerateImage(
                        selectedMode,
                        prompt,
                        selectedAspectEnum,
                        selectedAspectLabel,
                        if (selectedMode == "Image Editing") referenceBitmap else null
                    )
                }
            )
        }

        when (imageState) {
            is ImageGenState.Idle -> Unit
            is ImageGenState.Loading -> {
                GlassCard(accentColor = NeonCyan) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp, color = NeonCyan)
                        Column {
                            Text("Mensintesis gambar via Nano Banana 2.1...", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("Biasanya memakan waktu 30–60 detik. Mohon tunggu.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
            }
            is ImageGenState.Success -> {
                GlassCard(accentColor = StatusSuccess) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            if (imageState.isEdited) "GAMBAR DIEDIT • ${imageState.aspectRatioLabel}" else "GAMBAR AI • ${imageState.aspectRatioLabel}",
                            StatusSuccess,
                            StatusSuccessContainer
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Image(
                        bitmap = imageState.bitmap.asImageBitmap(),
                        contentDescription = imageState.prompt,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, NeonCyan.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            scope.launch {
                                val res = saveBitmapToGallery(context, imageState.bitmap, selectedMode, isJpeg = false)
                                onShowToast(res.fold(
                                    onSuccess = { "Tersimpan ke Galeri: Pictures/FXY_AI_Studio/$it" },
                                    onFailure = { "Gagal menyimpan ke Galeri: ${it.localizedMessage}" }
                                ))
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("design_save_gallery_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CyanSoft, contentColor = NeonCyan)
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("Simpan PNG ke Galeri")
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { shareGeneratedBitmap(context, imageState.bitmap, selectedMode, isJpeg = false) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("design_share_png_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                        ) {
                            Text("Ekspor PNG", color = NeonCyan)
                        }
                        OutlinedButton(
                            onClick = { shareGeneratedBitmap(context, imageState.bitmap, selectedMode, isJpeg = true) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("design_share_jpg_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, ElectricPurple.copy(alpha = 0.6f))
                        ) {
                            Text("Ekspor JPG", color = ElectricPurple)
                        }
                    }
                }
            }
            is ImageGenState.Error -> {
                StudioErrorCard(message = imageState.message)
                OutlinedButton(
                    onClick = {
                        val briefPrompt = "Modul AI Design Studio\nJenis: $selectedMode\nRasio: $selectedAspectLabel\nTugas: Susun art-direction brief, palet warna hex, tipografi, komposisi visual, dan prompt siap pakai untuk generator gambar.\n\nDeskripsi:\n$prompt"
                        onGenerateBriefFallback(selectedMode, "Brief $selectedMode", briefPrompt, AssetType.IMAGE_PROMPT, ExportFormat.MD)
                    },
                    enabled = prompt.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("design_brief_fallback_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f))
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text("Buat Art-Direction Brief (Teks)", color = NeonCyan)
                }
            }
        }

        GenerationOutputCard(
            state = textGenerationState,
            currentStudio = StudioType.DESIGN,
            onDismiss = onClearBrief
        )
    }
}
