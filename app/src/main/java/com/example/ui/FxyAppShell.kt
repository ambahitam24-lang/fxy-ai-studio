package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.MenuOpen
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PermMedia
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.signOut
import com.example.data.FxyDestination
import com.example.data.FxyViewModel
import com.example.data.StudioType
import com.example.data.UiState
import com.example.ui.components.StatusPill
import com.example.ui.screens.AnimationStudioScreen
import com.example.ui.screens.AssetLibraryScreen
import com.example.ui.screens.AutoClipScreen
import com.example.ui.screens.AutomationScreen
import com.example.ui.screens.CommandCenterScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DesignStudioScreen
import com.example.ui.screens.ExportCenterScreen
import com.example.ui.screens.MyProjectsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VideoStudioScreen
import com.example.ui.screens.VoiceStudioScreen
import com.example.ui.screens.WebsiteBuilderScreen
import com.example.ui.theme.CyanSoft
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ElectricPurpleSoft
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun FxyAppShell(
    viewModel: FxyViewModel,
    ownerDisplayName: String,
    ownerEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val projectsState by viewModel.projectsState.collectAsStateWithLifecycle()
    val assetsState by viewModel.assetsState.collectAsStateWithLifecycle()
    val jobsState by viewModel.jobsState.collectAsStateWithLifecycle()
    val usageState by viewModel.usageState.collectAsStateWithLifecycle()
    val generationState by viewModel.generationState.collectAsStateWithLifecycle()
    val videoStoryboard by viewModel.videoStoryboard.collectAsStateWithLifecycle()
    val videoBusy by viewModel.videoBusy.collectAsStateWithLifecycle()
    val videoError by viewModel.videoError.collectAsStateWithLifecycle()
    val animationCharacter by viewModel.animationCharacter.collectAsStateWithLifecycle()
    val animationStoryboard by viewModel.animationStoryboard.collectAsStateWithLifecycle()
    val animationBusy by viewModel.animationBusy.collectAsStateWithLifecycle()
    val animationError by viewModel.animationError.collectAsStateWithLifecycle()
    val websiteHtml by viewModel.websiteHtml.collectAsStateWithLifecycle()
    val websiteBusy by viewModel.websiteBusy.collectAsStateWithLifecycle()
    val websiteError by viewModel.websiteError.collectAsStateWithLifecycle()
    val imageGenState by viewModel.imageGenState.collectAsStateWithLifecycle()
    val autoClipPlan by viewModel.autoClipPlan.collectAsStateWithLifecycle()
    val autoClipBusy by viewModel.autoClipBusy.collectAsStateWithLifecycle()
    val autoClipError by viewModel.autoClipError.collectAsStateWithLifecycle()
    val commandPlan by viewModel.commandPlan.collectAsStateWithLifecycle()
    val commandError by viewModel.commandError.collectAsStateWithLifecycle()
    val isPlanning by viewModel.isPlanning.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val projects = (projectsState as? UiState.Success)?.data ?: emptyList()
    val assets = (assetsState as? UiState.Success)?.data ?: emptyList()
    val jobs = (jobsState as? UiState.Success)?.data ?: emptyList()
    val usage = (usageState as? UiState.Success)?.data
    val demoMode = usage?.demoModeEnabled ?: false

    var currentDestination by rememberSaveable { mutableStateOf(FxyDestination.DASHBOARD) }
    var desktopSidebarExpanded by rememberSaveable { mutableStateOf(true) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)

    LaunchedEffect(toastMessage) {
        toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    // Intercept system Back on secondary destinations to return cleanly to Dashboard.
    BackHandler(enabled = currentDestination != FxyDestination.DASHBOARD) {
        currentDestination = FxyDestination.DASHBOARD
    }

    val navigateTo: (FxyDestination) -> Unit = { destination ->
        currentDestination = destination
        scope.launch { drawerState.close() }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        val isWideScreen = maxWidth >= 840.dp

        val mainContent: @Composable (Modifier) -> Unit = { contentModifier ->
            AnimatedContent(
                targetState = currentDestination,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                label = "fxy_screen_transition",
                modifier = contentModifier
            ) { destination ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
                        when (destination) {
                            FxyDestination.DASHBOARD -> DashboardScreen(
                                ownerName = ownerDisplayName,
                                projects = projects,
                                jobs = jobs,
                                usage = usage,
                                onNavigate = navigateTo
                            )
                            FxyDestination.COMMAND_CENTER -> CommandCenterScreen(
                                demoMode = demoMode,
                                isPlanning = isPlanning,
                                plan = commandPlan,
                                error = commandError,
                                onAnalyze = viewModel::analyzeCommand,
                                onExecutePlan = viewModel::executeCommandPlan,
                                onClearPlan = viewModel::clearCommandPlan,
                                onOpenAutomation = { navigateTo(FxyDestination.AUTOMATION) }
                            )
                            FxyDestination.VIDEO_STUDIO -> VideoStudioScreen(
                                demoMode = demoMode,
                                storyboard = videoStoryboard,
                                isBusy = videoBusy,
                                error = videoError,
                                onGenerateStoryboard = viewModel::generateVideoStoryboard
                            )
                            FxyDestination.ANIMATION_STUDIO -> AnimationStudioScreen(
                                demoMode = demoMode,
                                character = animationCharacter,
                                storyboard = animationStoryboard,
                                isBusy = animationBusy,
                                error = animationError,
                                onGenerateCharacter = viewModel::generateAnimationCharacter,
                                onGenerateStoryboard = viewModel::generateAnimationStoryboard
                            )
                            FxyDestination.WEBSITE_BUILDER -> WebsiteBuilderScreen(
                                demoMode = demoMode,
                                htmlCode = websiteHtml,
                                isBusy = websiteBusy,
                                error = websiteError,
                                onGenerateWebsite = viewModel::generateWebsite,
                                onUpdateHtml = viewModel::updateWebsiteHtml,
                                onSaveSnapshot = viewModel::saveWebsiteSnapshot
                            )
                            FxyDestination.DESIGN_STUDIO -> DesignStudioScreen(
                                demoMode = demoMode,
                                imageState = imageGenState,
                                textGenerationState = generationState,
                                onGenerateImage = viewModel::generateDesignImage,
                                onGenerateBriefFallback = { mode, title, prompt, assetType, format ->
                                    viewModel.runStudioGeneration(StudioType.DESIGN, mode, title, prompt, assetType, format)
                                },
                                onClearBrief = viewModel::clearGeneration,
                                onShowToast = viewModel::showToast
                            )
                            FxyDestination.AUTO_CLIP -> AutoClipScreen(
                                demoMode = demoMode,
                                plan = autoClipPlan,
                                isBusy = autoClipBusy,
                                error = autoClipError,
                                onAnalyze = viewModel::analyzeAutoClip
                            )
                            FxyDestination.VOICE_STUDIO -> VoiceStudioScreen(
                                demoMode = demoMode,
                                generationState = generationState,
                                onGenerate = { mode, title, prompt, assetType, format ->
                                    viewModel.runStudioGeneration(StudioType.VOICE, mode, title, prompt, assetType, format)
                                },
                                onClearOutput = viewModel::clearGeneration,
                                onShowToast = viewModel::showToast
                            )
                            FxyDestination.MY_PROJECTS -> MyProjectsScreen(
                                projects = projects,
                                onCreateProject = viewModel::createManualProject,
                                onRenameProject = viewModel::renameProject,
                                onDeleteProject = viewModel::deleteProject
                            )
                            FxyDestination.ASSET_LIBRARY -> AssetLibraryScreen(
                                assets = assets,
                                onDeleteAsset = viewModel::deleteAsset
                            )
                            FxyDestination.AUTOMATION -> AutomationScreen(
                                jobs = jobs,
                                onCancelJob = viewModel::cancelJob,
                                onRetryJob = viewModel::retryJob,
                                onDeleteJob = viewModel::deleteJob
                            )
                            FxyDestination.EXPORT_CENTER -> ExportCenterScreen(assets = assets)
                            FxyDestination.SETTINGS -> SettingsScreen(
                                ownerEmail = ownerEmail,
                                usage = usage,
                                onToggleDemoMode = viewModel::setDemoMode,
                                onUpdateLimit = viewModel::setMonthlyLimit,
                                onSelectModel = viewModel::setPreferredModel,
                                onSignOut = {
                                    signOut(credentialManager, scope)
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }

        if (isWideScreen) {
            Row(modifier = Modifier.fillMaxSize()) {
                AnimatedVisibility(visible = desktopSidebarExpanded) {
                    SidebarContent(
                        current = currentDestination,
                        demoMode = demoMode,
                        ownerEmail = ownerEmail,
                        onSelect = navigateTo,
                        modifier = Modifier
                            .width(268.dp)
                            .fillMaxHeight()
                            .background(MidnightNavy)
                            .border(width = 1.dp, color = GlassBorder.copy(alpha = 0.4f))
                            .windowInsetsPadding(WindowInsets.statusBars)
                    )
                }
                Scaffold(
                    containerColor = ObsidianVoid,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        FxyTopBar(
                            title = currentDestination.title,
                            demoMode = demoMode,
                            onMenuClick = { desktopSidebarExpanded = !desktopSidebarExpanded },
                            isExpandedIcon = desktopSidebarExpanded
                        )
                    }
                ) { padding ->
                    mainContent(Modifier.fillMaxSize().padding(padding))
                }
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = MidnightNavy,
                        drawerContentColor = TextPrimary,
                        modifier = Modifier.width(288.dp)
                    ) {
                        SidebarContent(
                            current = currentDestination,
                            demoMode = demoMode,
                            ownerEmail = ownerEmail,
                            onSelect = navigateTo,
                            modifier = Modifier.fillMaxHeight()
                        )
                    }
                }
            ) {
                Scaffold(
                    containerColor = ObsidianVoid,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        FxyTopBar(
                            title = currentDestination.title,
                            demoMode = demoMode,
                            onMenuClick = { scope.launch { drawerState.open() } },
                            isExpandedIcon = false
                        )
                    },
                    bottomBar = {
                        FxyBottomBar(
                            current = currentDestination,
                            onSelect = navigateTo
                        )
                    }
                ) { padding ->
                    mainContent(Modifier.fillMaxSize().padding(padding))
                }
            }
        }
    }
}

@Composable
private fun FxyTopBar(
    title: String,
    demoMode: Boolean,
    onMenuClick: () -> Unit,
    isExpandedIcon: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MidnightNavy.copy(alpha = 0.94f))
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onMenuClick,
                modifier = Modifier.testTag("sidebar_toggle_button")
            ) {
                Icon(
                    imageVector = if (isExpandedIcon) Icons.Outlined.MenuOpen else Icons.Outlined.Menu,
                    contentDescription = "Buka atau tutup menu navigasi",
                    tint = NeonCyan
                )
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("FXY AI STUDIO", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
        }
        StatusPill(
            label = if (demoMode) "DEMO" else "LIVE",
            color = if (demoMode) StatusWarning else NeonCyan,
            containerColor = if (demoMode) StatusWarningContainer else CyanSoft,
            modifier = Modifier.padding(end = 8.dp)
        )
    }
}

@Composable
private fun FxyBottomBar(
    current: FxyDestination,
    onSelect: (FxyDestination) -> Unit
) {
    val quickTabs = listOf(
        Triple(FxyDestination.DASHBOARD, "Home", Icons.Outlined.Dashboard),
        Triple(FxyDestination.COMMAND_CENTER, "Command", Icons.Outlined.AutoAwesome),
        Triple(FxyDestination.VIDEO_STUDIO, "Video", Icons.Outlined.Videocam),
        Triple(FxyDestination.MY_PROJECTS, "Projects", Icons.Outlined.FolderOpen),
        Triple(FxyDestination.AUTOMATION, "Queue", Icons.Outlined.Bolt)
    )
    NavigationBar(
        containerColor = MidnightNavy,
        contentColor = TextPrimary,
        windowInsets = WindowInsets.navigationBars
    ) {
        quickTabs.forEach { (dest, label, icon) ->
            val selected = current == dest
            NavigationBarItem(
                selected = selected,
                onClick = { onSelect(dest) },
                icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(22.dp)) },
                label = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = NeonCyan,
                    selectedTextColor = NeonCyan,
                    indicatorColor = CyanSoft,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary
                )
            )
        }
    }
}

@Composable
private fun SidebarContent(
    current: FxyDestination,
    demoMode: Boolean,
    ownerEmail: String,
    onSelect: (FxyDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 16.dp)
    ) {
        // Brand Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(ElectricPurple, NeonCyan))),
                contentAlignment = Alignment.Center
            ) {
                Text("F", style = MaterialTheme.typography.titleLarge, color = ObsidianVoid, fontWeight = FontWeight.Bold)
            }
            Column {
                Text("FXY AI STUDIO", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(
                    if (demoMode) "Mode DEMO" else ownerEmail.ifBlank { "Private Owner" },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (demoMode) StatusWarning else NeonCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = GlassBorder.copy(alpha = 0.4f))
        Spacer(Modifier.height(10.dp))

        val grouped = FxyDestination.entries.groupBy { it.section }
        grouped.forEach { (section, items) ->
            Text(
                text = section.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
            items.forEach { dest ->
                val active = current == dest
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (active) {
                                Brush.horizontalGradient(listOf(ElectricPurpleSoft, CyanSoft))
                            } else {
                                Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = if (active) NeonCyan.copy(alpha = 0.45f) else Color.Transparent,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelect(dest) }
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = iconFor(dest),
                        contentDescription = dest.title,
                        tint = if (active) NeonCyan else TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = dest.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (active) TextPrimary else TextSecondary,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(2.dp))
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

private fun iconFor(destination: FxyDestination): ImageVector = when (destination) {
    FxyDestination.DASHBOARD -> Icons.Outlined.Dashboard
    FxyDestination.COMMAND_CENTER -> Icons.Outlined.AutoAwesome
    FxyDestination.VIDEO_STUDIO -> Icons.Outlined.Videocam
    FxyDestination.ANIMATION_STUDIO -> Icons.Outlined.Animation
    FxyDestination.WEBSITE_BUILDER -> Icons.Outlined.Language
    FxyDestination.DESIGN_STUDIO -> Icons.Outlined.Palette
    FxyDestination.AUTO_CLIP -> Icons.Outlined.ContentCut
    FxyDestination.VOICE_STUDIO -> Icons.Outlined.GraphicEq
    FxyDestination.MY_PROJECTS -> Icons.Outlined.FolderOpen
    FxyDestination.ASSET_LIBRARY -> Icons.Outlined.PermMedia
    FxyDestination.AUTOMATION -> Icons.Outlined.Bolt
    FxyDestination.EXPORT_CENTER -> Icons.Outlined.Download
    FxyDestination.SETTINGS -> Icons.Outlined.Settings
}
