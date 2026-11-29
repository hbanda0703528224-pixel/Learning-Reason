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
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ai.configureAppCheck
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.data.CloudStudyRepository
import com.example.data.FileStorageHelper
import com.example.data.PreferencesRepository
import com.example.data.StudySamples
import com.example.data.UserSettings
import com.example.engine.BatchNotificationHelper
import com.example.model.AppLanguage
import com.example.ui.LocalizedStrings
import com.example.ui.MainViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CodeSamplesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InspectorScreen
import com.example.ui.theme.LearningReasonTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

object Routes {
    const val HOME = "home"
    const val INSPECTOR = "inspector"
    const val SAMPLES = "samples"
}

class MainActivity : ComponentActivity() {

    private var pendingIncomingIntent by mutableStateOf<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        pendingIncomingIntent = intent

        setContent {
            LearningReasonTheme {
                AppNavigation(
                    pendingIntent = pendingIncomingIntent,
                    onConsumePendingIntent = { pendingIncomingIntent = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingIncomingIntent = intent
    }
}

@Composable
private fun AppNavigation(
    pendingIntent: Intent?,
    onConsumePendingIntent: () -> Unit,
    auth: FirebaseAuth = Firebase.auth
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefsRepo = remember(context) { PreferencesRepository(context.applicationContext) }
    val localSettings by prefsRepo.settingsFlow.collectAsStateWithLifecycle(initialValue = UserSettings())
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        val strings = remember(localSettings.language) { LocalizedStrings.get(localSettings.language) }
        AuthScreen(
            language = localSettings.language,
            strings = strings,
            onToggleLanguage = {
                val next = if (localSettings.language == AppLanguage.CHICHEWA) {
                    AppLanguage.ENGLISH
                } else {
                    AppLanguage.CHICHEWA
                }
                scope.launch { prefsRepo.setLanguage(next) }
            },
            onAuthSuccess = {}
        )
    } else {
        key(user.uid) {
            AuthenticatedAppContent(
                currentUserId = user.uid,
                firebaseUser = user,
                pendingIntent = pendingIntent,
                onConsumePendingIntent = onConsumePendingIntent
            )
        }
    }
}

@Composable
private fun AuthenticatedAppContent(
    currentUserId: String,
    firebaseUser: FirebaseUser,
    pendingIntent: Intent?,
    onConsumePendingIntent: () -> Unit
) {
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MainViewModel(
                    prefsRepo = PreferencesRepository(app),
                    cloudRepo = CloudStudyRepository(db),
                    fileStorage = FileStorageHelper(app),
                    currentUserId = currentUserId,
                    firebaseUser = firebaseUser
                )
            }
        }
    )

    LaunchedEffect(currentUserId, pendingIntent) {
        if (pendingIntent != null) {
            viewModel.handleIncomingIntent(pendingIntent)
            onConsumePendingIntent()
        }
    }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val batchState by viewModel.batchState.collectAsStateWithLifecycle()
    val cloudSessionsState by viewModel.cloudSessionsState.collectAsStateWithLifecycle()
    val navigateToInspector by viewModel.navigateToInspectorEvent.collectAsStateWithLifecycle()
    val strings = remember(settings.language) { LocalizedStrings.get(settings.language) }
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var pendingExportContent by remember { mutableStateOf<String?>(null) }
    var pendingTxtExportContent by remember { mutableStateOf<String?>(null) }

    val userDisplayLabel = remember(firebaseUser) {
        firebaseUser.displayName?.takeIf { it.isNotBlank() }
            ?: firebaseUser.email?.takeIf { it.isNotBlank() }
            ?: "Google Account"
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !BatchNotificationHelper.canPostNotifications(context)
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
                context.contentResolver.openOutputStream(uri)?.use { out ->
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
                context.contentResolver.openOutputStream(uri)?.use { out ->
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
                cloudSessionsState = cloudSessionsState,
                userDisplayLabel = userDisplayLabel,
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
                onSelectCloudSession = { session ->
                    viewModel.openCloudSession(session)
                },
                onDeleteCloudSession = { session ->
                    viewModel.deleteCloudSession(session.id)
                },
                onToggleLanguage = { viewModel.toggleLanguage() },
                onToggleDeobfuscation = { viewModel.toggleDeobfuscation(reconvertIfActive = false) },
                onSignOutClick = {
                    signOutUser(credentialManager = credentialManager, scope = coroutineScope)
                }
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
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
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
                    context.startActivity(Intent.createChooser(shareIntent, strings.shareAction))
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
                onSaveToCloud = {
                    viewModel.saveCurrentClassToCloud { outcome ->
                        coroutineScope.launch {
                            if (outcome.isSuccess) {
                                snackbarHostState.showSnackbar(strings.savedCloudSuccess)
                            } else {
                                val errMsg = outcome.exceptionOrNull()?.localizedMessage
                                    ?: strings.savedCloudError
                                snackbarHostState.showSnackbar(errMsg)
                            }
                        }
                    }
                },
                onExplainWithAi = { focus, question, forceRefresh ->
                    viewModel.explainCurrentClassWithAi(focus, question, forceRefresh)
                },
                onCopyAiText = { aiText ->
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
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
