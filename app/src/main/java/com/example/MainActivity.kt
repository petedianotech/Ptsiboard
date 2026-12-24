package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.configureAppCheck
import com.example.ui.AppTab
import com.example.ui.MainViewModel
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ThemesScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PtsiboardTheme
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBackground

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before UI or ViewModels.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val initialTab = when (intent?.getStringExtra("open_tab")) {
            "settings" -> AppTab.SETTINGS
            "themes" -> AppTab.THEMES
            "tools" -> AppTab.TOOLS
            else -> AppTab.HOME
        }
        val requestMic = intent?.getBooleanExtra("request_mic", false) == true

        setContent {
            PtsiboardTheme {
                PtsiboardApp(initialTab = initialTab, requestMicOnStart = requestMic)
            }
        }
    }
}

private data class NavItem(val tab: AppTab, val icon: ImageVector)

@Composable
private fun PtsiboardApp(
    initialTab: AppTab,
    requestMicOnStart: Boolean,
    viewModel: MainViewModel = viewModel()
) {
    var currentTab by rememberSaveable { mutableStateOf(initialTab) }

    val micLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { }
    androidx.compose.runtime.LaunchedEffect(requestMicOnStart) {
        if (requestMicOnStart) {
            micLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
        }
    }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isImeEnabled by viewModel.isImeEnabled.collectAsStateWithLifecycle()
    val isImeSelected by viewModel.isImeSelected.collectAsStateWithLifecycle()
    val previewPiState by viewModel.previewPiState.collectAsStateWithLifecycle()
    val clipboardEntries by viewModel.clipboardEntries.collectAsStateWithLifecycle()
    val snippets by viewModel.snippets.collectAsStateWithLifecycle()
    val learnedWords by viewModel.learnedWords.collectAsStateWithLifecycle()
    val connectionTestState by viewModel.connectionTestState.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshImeStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (currentTab != AppTab.HOME) {
        BackHandler { currentTab = AppTab.HOME }
    }

    val navItems = listOf(
        NavItem(AppTab.HOME, Icons.Rounded.Home),
        NavItem(AppTab.THEMES, Icons.Rounded.Palette),
        NavItem(AppTab.TOOLS, Icons.Rounded.AutoAwesomeMosaic),
        NavItem(AppTab.SETTINGS, Icons.Rounded.Settings)
    )

    val ambientBackdrop = Brush.verticalGradient(
        listOf(
            Color(0xFF0A1020),
            VoidBackground,
            Color(0xFF08101C)
        )
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ambientBackdrop)
    ) {
        val isExpanded = maxWidth >= 700.dp

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!isExpanded) {
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .navigationBarsPadding()
                            .clip(RoundedCornerShape(28.dp))
                            .background(GlassSurface.copy(alpha = 0.92f))
                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(28.dp))
                    ) {
                        NavigationBar(
                            containerColor = Color.Transparent,
                            windowInsets = WindowInsets(0, 0, 0, 0)
                        ) {
                            navItems.forEach { item ->
                                NavigationBarItem(
                                    selected = currentTab == item.tab,
                                    onClick = { currentTab = item.tab },
                                    icon = { Icon(item.icon, contentDescription = item.tab.label) },
                                    label = { Text(item.tab.label) },
                                    modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}"),
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = CyberCyan,
                                        selectedTextColor = CyberCyan,
                                        indicatorColor = CyberCyan.copy(alpha = 0.18f),
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary
                                    )
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isExpanded) {
                    NavigationRail(
                        containerColor = ObsidianSurface.copy(alpha = 0.9f),
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        navItems.forEach { item ->
                            NavigationRailItem(
                                selected = currentTab == item.tab,
                                onClick = { currentTab = item.tab },
                                icon = { Icon(item.icon, contentDescription = item.tab.label) },
                                label = { Text(item.tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CyberCyan,
                                    selectedTextColor = CyberCyan,
                                    indicatorColor = CyberCyan.copy(alpha = 0.18f),
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier.widthIn(max = 680.dp)
                    when (currentTab) {
                        AppTab.HOME -> HomeScreen(
                            settings = settings,
                            isImeEnabled = isImeEnabled,
                            isImeSelected = isImeSelected,
                            piState = previewPiState,
                            clipboardEntries = clipboardEntries,
                            snippets = snippets,
                            onNavigate = { currentTab = it },
                            onRunPi = viewModel::runPiOnPreview,
                            onDismissPi = viewModel::dismissPreviewPi,
                            onSelectTheme = viewModel::setThemeId,
                            onToggleOneHand = viewModel::toggleOneHandMode,
                            onToggleIncognito = { viewModel.setIncognitoMode(!settings.incognitoMode) },
                            onToggleNumberRow = { viewModel.setShowNumberRow(!settings.showNumberRow) },
                            onTogglePinClipboard = viewModel::togglePinClipboard,
                            onDeleteClipboard = viewModel::deleteClipboard,
                            onCopyText = viewModel::copyToClipboard,
                            onGetLatestClipboard = viewModel::getLatestSystemClipboard,
                            onSetHeightScale = viewModel::setHeightScale,
                            onSetCornerRadius = viewModel::setKeyCornerRadius,
                            onToggleFloating = viewModel::toggleFloating,
                            onMoveFloating = viewModel::moveFloating,
                            onToggleToolbarTool = viewModel::toggleToolbarTool,
                            onLearnWord = viewModel::recordLearnedWord,
                            modifier = contentModifier
                        )
                        AppTab.THEMES -> ThemesScreen(
                            settings = settings,
                            onSelectTheme = viewModel::setThemeId,
                            onSetCornerRadius = viewModel::setKeyCornerRadius,
                            onSetGlassOpacity = viewModel::setGlassOpacity,
                            onSetHeightPreset = viewModel::setHeightPreset,
                            onSetShowBorders = viewModel::setShowKeyBorders,
                            onSetShowNumberRow = viewModel::setShowNumberRow,
                            onSetShowKeyPopups = viewModel::setShowKeyPopups,
                            onSetOneHandMode = viewModel::setOneHandMode,
                            modifier = contentModifier
                        )
                        AppTab.TOOLS -> ToolsScreen(
                            clipboardEntries = clipboardEntries,
                            snippets = snippets,
                            learnedWords = learnedWords,
                            incognitoMode = settings.incognitoMode,
                            onAddManualClip = viewModel::saveManualClipboard,
                            onCopyText = viewModel::copyToClipboard,
                            onTogglePinClip = viewModel::togglePinClipboard,
                            onDeleteClip = viewModel::deleteClipboard,
                            onClearUnpinnedClips = viewModel::clearUnpinnedClipboard,
                            onAddSnippet = viewModel::saveSnippet,
                            onDeleteSnippet = viewModel::deleteSnippet,
                            onDeleteLearnedWord = viewModel::deleteLearnedWord,
                            onClearLearnedWords = viewModel::clearLearnedWords,
                            modifier = contentModifier
                        )
                        AppTab.SETTINGS -> SettingsScreen(
                            settings = settings,
                            connectionTestState = connectionTestState,
                            onSetPiProvider = viewModel::setPiProviderMode,
                            onSetPiModel = viewModel::setPiModelId,
                            onSetPiBaseUrl = viewModel::setPiCustomBaseUrl,
                            onSetPiDefaultTone = viewModel::setPiDefaultTone,
                            onSaveApiKey = viewModel::saveCustomApiKey,
                            onClearApiKey = viewModel::clearCustomApiKey,
                            onTestConnection = viewModel::testPiConnection,
                            onSetAutoCap = viewModel::setAutoCapitalize,
                            onSetDoubleSpacePeriod = viewModel::setDoubleSpacePeriod,
                            onSetSuggestions = viewModel::setShowSuggestions,
                            onSetSpaceCursor = viewModel::setSpaceCursorSwipe,
                            onSetBackspaceWord = viewModel::setBackspaceWordDelete,
                            onSetHapticEnabled = viewModel::setHapticEnabled,
                            onSetHapticStrengthMs = viewModel::setHapticStrengthMs,
                            onSetSoundEnabled = viewModel::setSoundEnabled,
                            onSetIncognito = viewModel::setIncognitoMode,
                            onToggleToolbarTool = viewModel::setToolbarToolEnabled,
                            onResetToolbarTools = viewModel::resetToolbarTools,
                            modifier = contentModifier
                        )
                    }
                }
            }
        }
    }
}
