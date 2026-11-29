package com.example

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ai.configureAppCheck
import com.example.data.StudySamples
import com.example.engine.BatchNotificationHelper
import com.example.ui.LocalizedStrings
import com.example.ui.MainViewModel
import com.example.ui.screens.CodeSamplesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InspectorScreen
import com.example.ui.theme.LearningReasonTheme
import kotlinx.coroutines.launch

object Routes {
    const val HOME = "home"
    const val INSPECTOR = "inspector"
    const val SAMPLES = "samples"
}

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        viewModel.handleIncomingIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val batchState by viewModel.batchState.collectAsStateWithLifecycle()
            val navigateToInspector by viewModel.navigateToInspectorEvent.collectAsStateWithLifecycle()
            val strings = remember(settings.language) { LocalizedStrings.get(settings.language) }
            val navController = rememberNavController()
            val snackbarHostState = remember { SnackbarHostState() }
            val coroutineScope = rememberCoroutineScope()
            var pendingExportContent by remember { mutableStateOf<String?>(null) }
            var pendingTxtExportContent by remember { mutableStateOf<String?>(null) }

            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { _ -> }

            fun requestNotificationPermissionIfNeeded() {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !BatchNotificationHelper.canPostNotifications(this@MainActivity)
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            val filePickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri ->
                uri?.let { viewModel.processUri(it) }
            }

            val multiFilePickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenMultipleDocuments()
            ) { uris ->
                if (uris.isNotEmpty()) {
                    requestNotificationPermissionIfNeeded()
                    viewModel.queueUris(uris)
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(strings.addedToQueueToast)
                    }
                }
            }

            val exportJavaLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("text/x-java-source")
            ) { uri ->
                val text = pendingExportContent
                pendingExportContent = null
                if (uri != null && text != null) {
                    runCatching {
                        contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(text.toByteArray(Charsets.UTF_8))
                        } ?: error("Output stream unavailable")
                    }.onSuccess {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(strings.exportedSuccess)
                        }
                    }.onFailure {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(strings.exportError)
                        }
                    }
                }
            }

            val exportTextLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("text/plain")
            ) { uri ->
                val text = pendingTxtExportContent
                pendingTxtExportContent = null
                if (uri != null && text != null) {
                    runCatching {
                        contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(text.toByteArray(Charsets.UTF_8))
                        } ?: error("Output stream unavailable")
                    }.onSuccess {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(strings.saveTxtSuccess)
                        }
                    }.onFailure {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(strings.saveTxtError)
                        }
                    }
                }
            }

            LaunchedEffect(navigateToInspector) {
                if (navigateToInspector) {
                    viewModel.consumeInspectorNavigationEvent()
                    if (navController.currentDestination?.route != Routes.INSPECTOR) {
                        navController.navigate(Routes.INSPECTOR) {
                            launchSingleTop = true
                        }
                    }
                }
            }

            LearningReasonTheme {
                NavHost(
                    navController = navController,
                    startDestination = Routes.HOME
                ) {
                    composable(Routes.HOME) {
                        HomeScreen(
                            settings = settings,
                            strings = strings,
                            samples = viewModel.samples,
                            libraryItems = StudySamples.libraryItems,
                            activeHomeTab = uiState.activeHomeTab,
                            batchState = batchState,
                            snackbarHostState = snackbarHostState,
                            inlineSmaliText = uiState.inlineSmaliText,
                            showPasteDialog = uiState.showPasteDialog,
                            pasteInitialText = uiState.pasteInitialText,
                            onSelectHomeTab = { tab -> viewModel.selectHomeTab(tab) },
                            onInlineSmaliChange = { viewModel.updateInlineSmaliText(it) },
                            onLoadInlineSample = { viewModel.loadSampleIntoInlineEditor() },
                            onInlineConvertClick = {
                                val text = uiState.inlineSmaliText
                                if (text.isNotBlank()) {
                                    viewModel.convertPastedSmali("StudioSnippet.smali", text, autoExplainWithAi = false)
                                } else {
                                    viewModel.openPasteDialog()
                                }
                            },
                            onInlineExplainAiClick = {
                                val text = uiState.inlineSmaliText
                                if (text.isNotBlank()) {
                                    viewModel.convertPastedSmali("StudioSnippet.smali", text, autoExplainWithAi = true)
                                } else {
                                    viewModel.openStudySample(viewModel.samples.first(), autoExplainWithAi = true)
                                }
                            },
                            onQueueInlineSmali = {
                                val text = uiState.inlineSmaliText
                                if (text.isNotBlank()) {
                                    requestNotificationPermissionIfNeeded()
                                    viewModel.queuePastedSmali("StudioBatch_${System.currentTimeMillis() % 10000}.smali", text)
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(strings.addedToQueueToast)
                                    }
                                }
                            },
                            onPickFileClick = {
                                filePickerLauncher.launch(arrayOf("*/*"))
                            },
                            onQueueFilesClick = {
                                multiFilePickerLauncher.launch(arrayOf("*/*"))
                            },
                            onOpenPasteDialog = { viewModel.openPasteDialog(uiState.inlineSmaliText) },
                            onClosePasteDialog = { viewModel.closePasteDialog() },
                            onConvertPastedSmali = { name, code ->
                                viewModel.convertPastedSmali(name, code)
                            },
                            onQueuePastedSmali = { name, code ->
                                requestNotificationPermissionIfNeeded()
                                viewModel.queuePastedSmali(name, code)
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(strings.addedToQueueToast)
                                }
                            },
                            onOpenBatchItem = { item -> viewModel.openBatchItem(item) },
                            onOpenCombinedBatch = { viewModel.openCombinedBatch() },
                            onRemoveBatchItem = { id -> viewModel.removeBatchItem(id) },
                            onClearBatchQueue = { viewModel.clearBatchQueue() },
                            onDismissBatchBanner = { viewModel.dismissBatchBanner() },
                            onSelectSample = { sample ->
                                viewModel.openStudySample(sample)
                            },
                            onSelectRecent = { record ->
                                viewModel.openRecentRecord(record)
                            },
                            onDeleteRecent = { record ->
                                viewModel.removeRecentRecord(record)
                            },
                            onClearHistory = { viewModel.clearRecentHistory() },
                            onToggleLanguage = { viewModel.toggleLanguage() },
                            onToggleDeobfuscation = { viewModel.toggleDeobfuscation(reconvertIfActive = false) }
                        )
                    }

                    composable(Routes.SAMPLES) {
                        CodeSamplesScreen(
                            libraryItems = StudySamples.libraryItems,
                            language = settings.language,
                            strings = strings,
                            onBack = { navController.popBackStack() },
                            onOpenSampleInInspector = { sample ->
                                viewModel.openStudySample(sample)
                            }
                        )
                    }

                    composable(Routes.INSPECTOR) {
                        InspectorScreen(
                            uiState = uiState,
                            batchState = batchState,
                            settings = settings,
                            strings = strings,
                            snackbarHostState = snackbarHostState,
                            onBack = { navController.popBackStack() },
                            onRetry = { viewModel.retryLastConversion() },
                            onSelectTab = { tab -> viewModel.selectTab(tab) },
                            onSelectClass = { classId -> viewModel.selectClassById(classId) },
                            onClassSearchChange = { query -> viewModel.updateClassSearchQuery(query) },
                            onCodeSearchChange = { query -> viewModel.updateCodeSearchQuery(query) },
                            onToggleDeobfuscation = { viewModel.toggleDeobfuscation(reconvertIfActive = true) },
                            onToggleWordWrap = { viewModel.toggleWordWrap() },
                            onSelectRecent = { record -> viewModel.openRecentRecord(record) },
                            onDeleteRecent = { record -> viewModel.removeRecentRecord(record) },
                            onClearHistory = { viewModel.clearRecentHistory() },
                            onZoomIn = { viewModel.adjustFontSize(1.5f) },
                            onZoomOut = { viewModel.adjustFontSize(-1.5f) },
                            onCopyJava = { cls ->
                                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText(cls.simpleName, cls.javaCode))
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(strings.copyJavaSuccess)
                                }
                            },
                            onShareJava = { cls ->
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "${cls.simpleName}.java")
                                    putExtra(Intent.EXTRA_TEXT, cls.javaCode)
                                }
                                startActivity(Intent.createChooser(shareIntent, strings.shareAction))
                            },
                            onExportJava = { cls ->
                                pendingExportContent = cls.javaCode
                                exportJavaLauncher.launch("${cls.simpleName}.java")
                            },
                            onExportTxt = { cls ->
                                pendingTxtExportContent = buildString {
                                    appendLine("// Class: ${cls.fullName}")
                                    appendLine("// Study export from Learning Reason")
                                    appendLine()
                                    append(cls.javaCode)
                                }
                                exportTextLauncher.launch("${cls.simpleName}_study.txt")
                            },
                            onExplainWithAi = { focus, question, forceRefresh ->
                                viewModel.explainCurrentClassWithAi(focus, question, forceRefresh)
                            },
                            onCopyAiText = { aiText ->
                                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("AI Explanation", aiText))
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(strings.aiCopySuccess)
                                }
                            },
                            onOpenCombinedBatch = { viewModel.openCombinedBatch() },
                            onDismissBatchBanner = { viewModel.dismissBatchBanner() }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.handleIncomingIntent(intent)
    }
}
