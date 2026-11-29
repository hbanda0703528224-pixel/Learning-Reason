package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.WrapText
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WrapText
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.AiTutorFocus
import com.example.data.UserSettings
import com.example.model.AppLanguage
import com.example.model.BatchQueueState
import com.example.model.ConversionResult
import com.example.model.DecompiledClassItem
import com.example.model.HiddenFinding
import com.example.model.HiddenFindingCategory
import com.example.model.OpcodeExplanation
import com.example.model.RecentFileRecord
import com.example.ui.AiTutorState
import com.example.ui.AppStrings
import com.example.ui.ConversionState
import com.example.ui.InspectorTab
import com.example.ui.MainUiState
import com.example.ui.components.CodeViewer
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InspectorScreen(
    uiState: MainUiState,
    batchState: BatchQueueState,
    settings: UserSettings,
    strings: AppStrings,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onSelectTab: (InspectorTab) -> Unit,
    onSelectClass: (String) -> Unit,
    onClassSearchChange: (String) -> Unit,
    onCodeSearchChange: (String) -> Unit,
    onToggleDeobfuscation: () -> Unit,
    onToggleWordWrap: () -> Unit,
    onSelectRecent: (RecentFileRecord) -> Unit,
    onDeleteRecent: (RecentFileRecord) -> Unit,
    onClearHistory: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onCopyJava: (DecompiledClassItem) -> Unit,
    onShareJava: (DecompiledClassItem) -> Unit,
    onExportJava: (DecompiledClassItem) -> Unit,
    onExportTxt: (DecompiledClassItem) -> Unit,
    onSaveToCloud: (DecompiledClassItem) -> Unit,
    onExplainWithAi: (AiTutorFocus, String, Boolean) -> Unit,
    onCopyAiText: (String) -> Unit,
    onOpenCombinedBatch: () -> Unit,
    onDismissBatchBanner: () -> Unit
) {
    var showClassSheet by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(true) }
    var showSaveShareMenu by remember { mutableStateOf(false) }

    val successResult = (uiState.conversionState as? ConversionState.Success)?.result
    val activeClass = successResult?.classes?.getOrNull(uiState.selectedClassIndex)
        ?: successResult?.classes?.firstOrNull()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("inspector_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.backHomeBtn
                        )
                    }
                },
                title = {
                    val titleText = activeClass?.simpleName
                        ?: when (val state = uiState.conversionState) {
                            is ConversionState.Loading -> state.fileName
                            is ConversionState.Error -> state.fileName
                            else -> strings.appName
                        }
                    val subText = if (successResult != null && activeClass != null) {
                        "${successResult.sourceName} • ${successResult.durationMs}ms"
                    } else {
                        strings.tagline
                    }
                    Column {
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showHistorySheet = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("inspector_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = strings.historySheetTitle
                        )
                    }
                    if (activeClass != null) {
                        IconButton(
                            onClick = { showSearchBar = !showSearchBar },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("toggle_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FindInPage,
                                contentDescription = strings.searchCodeHint
                            )
                        }
                        IconButton(
                            onClick = { onCopyJava(activeClass) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("copy_java_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = strings.copyAction
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { showSaveShareMenu = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("export_java_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SaveAlt,
                                    contentDescription = strings.saveShareMenuDesc
                                )
                            }
                            DropdownMenu(
                                expanded = showSaveShareMenu,
                                onDismissRequest = { showSaveShareMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(strings.copyAction) },
                                    leadingIcon = { Icon(Icons.Filled.ContentCopy, contentDescription = null) },
                                    onClick = {
                                        showSaveShareMenu = false
                                        onCopyJava(activeClass)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.saveTxtChip) },
                                    leadingIcon = { Icon(Icons.Filled.Description, contentDescription = null) },
                                    onClick = {
                                        showSaveShareMenu = false
                                        onExportTxt(activeClass)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.exportAction) },
                                    leadingIcon = { Icon(Icons.Filled.SaveAlt, contentDescription = null) },
                                    onClick = {
                                        showSaveShareMenu = false
                                        onExportJava(activeClass)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.saveCloudChip) },
                                    leadingIcon = { Icon(Icons.Filled.CloudUpload, contentDescription = null) },
                                    enabled = !uiState.isSavingToCloud,
                                    onClick = {
                                        showSaveShareMenu = false
                                        onSaveToCloud(activeClass)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.shareAction) },
                                    leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null) },
                                    onClick = {
                                        showSaveShareMenu = false
                                        onShareJava(activeClass)
                                    }
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
        ) {
            when (val state = uiState.conversionState) {
                is ConversionState.Idle -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Button(onClick = onBack) { Text(strings.backHomeBtn) }
                    }
                }

                is ConversionState.Loading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(48.dp),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = strings.convertingTitle,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${state.fileName} — ${strings.convertingSub}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                is ConversionState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = strings.errorTitle,
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(onClick = onBack) {
                                Text(strings.backHomeBtn)
                            }
                            Button(
                                onClick = onRetry,
                                modifier = Modifier.testTag("retry_convert_button")
                            ) {
                                Text(strings.retryBtn)
                            }
                        }
                    }
                }

                is ConversionState.Success -> {
                    if (activeClass != null) {
                        InspectorLoadedContent(
                            result = state.result,
                            activeClass = activeClass,
                            uiState = uiState,
                            batchState = batchState,
                            settings = settings,
                            strings = strings,
                            showSearchBar = showSearchBar,
                            onSelectTab = onSelectTab,
                            onOpenClassSheet = { showClassSheet = true },
                            onSelectClass = onSelectClass,
                            onClassSearchChange = onClassSearchChange,
                            onCodeSearchChange = onCodeSearchChange,
                            onToggleDeobfuscation = onToggleDeobfuscation,
                            onToggleWordWrap = onToggleWordWrap,
                            onZoomIn = onZoomIn,
                            onZoomOut = onZoomOut,
                            onShareJava = { onShareJava(activeClass) },
                            onExportJava = { onExportJava(activeClass) },
                            onExportTxt = { onExportTxt(activeClass) },
                            onSaveToCloud = { onSaveToCloud(activeClass) },
                            onExplainWithAi = onExplainWithAi,
                            onCopyAiText = onCopyAiText,
                            onOpenCombinedBatch = onOpenCombinedBatch,
                            onDismissBatchBanner = onDismissBatchBanner
                        )
                    }
                }
            }
        }
    }

    if (showClassSheet && successResult != null) {
        ModalBottomSheet(
            onDismissRequest = { showClassSheet = false }
        ) {
            ClassExplorerList(
                classes = successResult.classes,
                selectedClassId = activeClass?.id,
                searchQuery = uiState.classSearchQuery,
                strings = strings,
                onSearchChange = onClassSearchChange,
                onSelectClass = { id ->
                    onSelectClass(id)
                    showClassSheet = false
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(460.dp)
                    .padding(horizontal = 16.dp)
            )
        }
    }

    if (showHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false }
        ) {
            SessionHistorySheetContent(
                records = settings.recentFiles,
                activeFilePath = uiState.lastSourceFilePath,
                strings = strings,
                onSelect = { record ->
                    showHistorySheet = false
                    onSelectRecent(record)
                },
                onDelete = onDeleteRecent,
                onClearAll = {
                    onClearHistory()
                    showHistorySheet = false
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InspectorLoadedContent(
    result: ConversionResult,
    activeClass: DecompiledClassItem,
    uiState: MainUiState,
    batchState: BatchQueueState,
    settings: UserSettings,
    strings: AppStrings,
    showSearchBar: Boolean,
    onSelectTab: (InspectorTab) -> Unit,
    onOpenClassSheet: () -> Unit,
    onSelectClass: (String) -> Unit,
    onClassSearchChange: (String) -> Unit,
    onCodeSearchChange: (String) -> Unit,
    onToggleDeobfuscation: () -> Unit,
    onToggleWordWrap: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onShareJava: () -> Unit,
    onExportJava: () -> Unit,
    onExportTxt: () -> Unit,
    onSaveToCloud: () -> Unit,
    onExplainWithAi: (AiTutorFocus, String, Boolean) -> Unit,
    onCopyAiText: (String) -> Unit,
    onOpenCombinedBatch: () -> Unit,
    onDismissBatchBanner: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideLayout = maxWidth >= 840.dp && result.classes.size > 1

        Row(modifier = Modifier.fillMaxSize()) {
            if (isWideLayout) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .width(300.dp)
                        .fillMaxHeight()
                ) {
                    ClassExplorerList(
                        classes = result.classes,
                        selectedClassId = activeClass.id,
                        searchQuery = uiState.classSearchQuery,
                        strings = strings,
                        onSearchChange = onClassSearchChange,
                        onSelectClass = onSelectClass,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (batchState.isRunning || (batchState.batchReadyBannerVisible && batchState.completedCount > 0)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (batchState.isRunning) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("inspector_batch_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (batchState.isRunning) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text(
                                    text = "${strings.batchQueueTitle}: ${batchState.completedCount + batchState.failedCount}/${batchState.totalCount}",
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Text(
                                    text = "${strings.batchReadyTitle} (${batchState.completedCount}/${batchState.totalCount})",
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onOpenCombinedBatch) {
                                    Text(strings.openAllBatchBtn)
                                }
                                IconButton(
                                    onClick = onDismissBatchBanner,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Clear,
                                        contentDescription = strings.clearQueueBtn,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Metadata + Controls Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isWideLayout && result.classes.size > 1) {
                        AssistChip(
                            onClick = onOpenClassSheet,
                            label = {
                                Text("${strings.selectClassBtn} (${result.classes.size})")
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.AccountTree,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("switch_class_chip")
                        )
                    }

                    FilterChip(
                        selected = settings.deobfuscationEnabled,
                        onClick = onToggleDeobfuscation,
                        label = {
                            Text(
                                text = if (settings.deobfuscationEnabled) strings.deobfChipOn else strings.deobfChipOff,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Psychology,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("deobfuscate_inspector_chip")
                    )

                    AssistChip(
                        onClick = { onExplainWithAi(AiTutorFocus.EXECUTION_FLOW, "", false) },
                        label = {
                            Text(
                                text = strings.explainWithAiBtn,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = strings.explainWithAiBtn,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("toolbar_explain_ai_chip")
                    )

                    AssistChip(
                        onClick = onSaveToCloud,
                        enabled = !uiState.isSavingToCloud,
                        label = {
                            Text(
                                text = strings.saveCloudChip,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        leadingIcon = {
                            if (uiState.isSavingToCloud) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.CloudUpload,
                                    contentDescription = strings.saveCloudChip,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        },
                        modifier = Modifier.testTag("save_cloud_chip")
                    )

                    if (uiState.activeTab == InspectorTab.JAVA || uiState.activeTab == InspectorTab.SMALI) {
                        FilterChip(
                            selected = settings.wordWrapEnabled,
                            onClick = onToggleWordWrap,
                            label = {
                                Text(
                                    text = strings.wordWrapLabel,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.WrapText,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("word_wrap_chip")
                        )
                    }

                    if (uiState.activeTab == InspectorTab.JAVA || uiState.activeTab == InspectorTab.SMALI) {
                        AssistChip(
                            onClick = onExportTxt,
                            label = {
                                Text(
                                    text = strings.saveTxtChip,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Description,
                                    contentDescription = strings.saveTxtChip,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("save_txt_chip")
                        )

                        AssistChip(
                            onClick = onExportJava,
                            label = {
                                Text(
                                    text = strings.exportJavaChip,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.SaveAlt,
                                    contentDescription = strings.exportAction,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("export_java_chip")
                        )

                        IconButton(
                            onClick = onZoomOut,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("zoom_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ZoomOut,
                                contentDescription = "Decrease font size",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onZoomIn,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("zoom_in_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ZoomIn,
                                contentDescription = "Increase font size",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onShareJava,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("share_java_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = strings.shareAction,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (showSearchBar && (uiState.activeTab == InspectorTab.JAVA || uiState.activeTab == InspectorTab.SMALI)) {
                    OutlinedTextField(
                        value = uiState.codeSearchQuery,
                        onValueChange = onCodeSearchChange,
                        placeholder = { Text(strings.searchCodeHint) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = {
                            if (uiState.codeSearchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onCodeSearchChange("") },
                                    modifier = Modifier.testTag("clear_code_search_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Clear,
                                        contentDescription = strings.clearSearchDesc,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("code_search_input")
                    )
                }

                if (result.warnings.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = result.warnings.joinToString("\n"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                // Tabs: Java | Smali | Hidden | AI Tutor
                val selectedTabIndex = uiState.activeTab.ordinal
                PrimaryTabRow(
                    selectedTabIndex = selectedTabIndex,
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp))
                ) {
                    Tab(
                        selected = uiState.activeTab == InspectorTab.JAVA,
                        onClick = { onSelectTab(InspectorTab.JAVA) },
                        text = { Text(strings.tabJava, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        icon = { Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.testTag("tab_java")
                    )
                    Tab(
                        selected = uiState.activeTab == InspectorTab.SMALI,
                        onClick = { onSelectTab(InspectorTab.SMALI) },
                        text = { Text(strings.tabSmali, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        icon = { Icon(Icons.Filled.Terminal, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.testTag("tab_smali")
                    )
                    Tab(
                        selected = uiState.activeTab == InspectorTab.HIDDEN_GUIDE,
                        onClick = { onSelectTab(InspectorTab.HIDDEN_GUIDE) },
                        text = {
                            val badge = if (activeClass.findings.isNotEmpty()) " (${activeClass.findings.size})" else ""
                            Text("${strings.tabInspector}$badge", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        },
                        icon = { Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.testTag("tab_hidden_guide")
                    )
                    Tab(
                        selected = uiState.activeTab == InspectorTab.AI_TUTOR,
                        onClick = { onSelectTab(InspectorTab.AI_TUTOR) },
                        text = { Text(strings.tabAiTutor, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        icon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.testTag("tab_ai_tutor")
                    )
                }

                // Active Tab Body
                Box(modifier = Modifier.weight(1f)) {
                    when (uiState.activeTab) {
                        InspectorTab.JAVA -> {
                            CodeViewer(
                                code = activeClass.javaCode,
                                isJava = true,
                                fontSizeSp = settings.codeFontSizeSp,
                                searchQuery = uiState.codeSearchQuery,
                                wrapLines = settings.wordWrapEnabled,
                                prevMatchDesc = strings.prevMatchDesc,
                                nextMatchDesc = strings.nextMatchDesc,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        InspectorTab.SMALI -> {
                            CodeViewer(
                                code = activeClass.smaliCode,
                                isJava = false,
                                fontSizeSp = settings.codeFontSizeSp,
                                searchQuery = uiState.codeSearchQuery,
                                wrapLines = settings.wordWrapEnabled,
                                prevMatchDesc = strings.prevMatchDesc,
                                nextMatchDesc = strings.nextMatchDesc,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        InspectorTab.HIDDEN_GUIDE -> {
                            HiddenAndStudyGuideTab(
                                activeClass = activeClass,
                                language = settings.language,
                                strings = strings
                            )
                        }

                        InspectorTab.AI_TUTOR -> {
                            AiTutorTabContent(
                                aiState = uiState.aiTutorState,
                                strings = strings,
                                onSelectFocus = { focus -> onExplainWithAi(focus, "", false) },
                                onRetryFocus = { focus -> onExplainWithAi(focus, "", true) },
                                onAskQuestion = { question ->
                                    onExplainWithAi(AiTutorFocus.CUSTOM_QUESTION, question, true)
                                },
                                onCopyResponse = onCopyAiText
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClassExplorerList(
    classes: List<DecompiledClassItem>,
    selectedClassId: String?,
    searchQuery: String,
    strings: AppStrings,
    onSearchChange: (String) -> Unit,
    onSelectClass: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val filtered = remember(classes, searchQuery) {
        if (searchQuery.isBlank()) classes
        else classes.filter {
            it.fullName.contains(searchQuery, ignoreCase = true) ||
                (it.obfuscatedAlias?.contains(searchQuery, ignoreCase = true) == true)
        }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "${strings.classesDrawerTitle} (${filtered.size})",
            style = MaterialTheme.typography.titleLarge
        )
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text(strings.searchClassHint) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("class_search_input")
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(filtered, key = { it.id }) { item ->
                val isSelected = item.id == selectedClassId
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectClass(item.id) }
                        .testTag("class_item_${item.simpleName}")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.simpleName,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.packageName.ifEmpty { "(default)" },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (item.findings.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Text(
                                    text = "${item.findings.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HiddenAndStudyGuideTab(
    activeClass: DecompiledClassItem,
    language: AppLanguage,
    strings: AppStrings
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("hidden_guide_list"),
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Class Overview Card
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = activeClass.fullName,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (activeClass.obfuscatedAlias != null) {
                        Text(
                            text = "Raw symbol: ${activeClass.obfuscatedAlias}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    Text(
                        text = "${activeClass.methodCount} ${strings.methodsLabel} • ${activeClass.findings.size} ${strings.findingsCountLabel}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Hidden Code Section
        item {
            Text(
                text = strings.findingsSectionTitle,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (activeClass.findings.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(text = strings.noFindingsTitle, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = strings.noFindingsBody,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            items(activeClass.findings, key = { it.id }) { finding ->
                FindingCard(finding = finding, strings = strings)
            }
            if (activeClass.findings.any { it.category == HiddenFindingCategory.CRYPTO_HASH }) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.hashNoteBanner,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

        // Opcode Study Guide Section
        if (activeClass.opcodes.isNotEmpty()) {
            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text(
                    text = strings.opcodesSectionTitle,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(activeClass.opcodes, key = { it.opcode }) { opcode ->
                OpcodeGuideCard(opcode = opcode, language = language, strings = strings)
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun FindingCard(
    finding: HiddenFinding,
    strings: AppStrings
) {
    val icon = when (finding.category) {
        HiddenFindingCategory.OBFUSCATED_SYMBOL -> Icons.Filled.Psychology
        HiddenFindingCategory.ENCODED_STRING -> Icons.Filled.Key
        HiddenFindingCategory.REFLECTION -> Icons.Filled.AccountTree
        HiddenFindingCategory.CRYPTO_HASH -> Icons.Filled.Shield
        HiddenFindingCategory.NETWORK_ENDPOINT -> Icons.Filled.Link
        HiddenFindingCategory.NATIVE_LIBRARY -> Icons.Filled.Memory
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = finding.title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                if (finding.lineHint != null) {
                    AssistChip(
                        onClick = {},
                        label = { Text("${strings.lineLabel} ${finding.lineHint}") },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                }
            }
            Text(
                text = finding.detail,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (finding.decodedPreview != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = strings.decodedValueLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = finding.decodedPreview,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OpcodeGuideCard(
    opcode: OpcodeExplanation,
    language: AppLanguage,
    strings: AppStrings
) {
    val meaning = if (language == AppLanguage.CHICHEWA) opcode.meaningNy else opcode.meaningEn
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = opcode.opcode,
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = meaning,
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "${strings.javaEquivLabel} ${opcode.javaEquivalent}",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
private fun SessionHistorySheetContent(
    records: List<RecentFileRecord>,
    activeFilePath: String?,
    strings: AppStrings,
    onSelect: (RecentFileRecord) -> Unit,
    onDelete: (RecentFileRecord) -> Unit,
    onClearAll: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.historySheetTitle,
                style = MaterialTheme.typography.titleLarge
            )
            if (records.isNotEmpty()) {
                TextButton(
                    onClick = onClearAll,
                    modifier = Modifier.testTag("clear_history_sheet_button")
                ) {
                    Text(strings.clearHistoryBtn)
                }
            }
        }

        if (records.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = strings.noHistorySheetText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(records, key = { it.id }) { record ->
                    val isActive = record.cachedPath == activeFilePath
                    val formattedTime = remember(record.timestampMs) {
                        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                            .format(Date(record.timestampMs))
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isActive) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(record) }
                            .testTag("sheet_session_${record.name}")
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = record.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isActive) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.primary
                                        ) {
                                            Text(
                                                text = strings.activeSessionBadge,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${record.format.label} • ${record.classCount} ${strings.classesCountLabel} • $formattedTime",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { onDelete(record) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = strings.deleteHistoryDesc,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiTutorTabContent(
    aiState: AiTutorState,
    strings: AppStrings,
    onSelectFocus: (AiTutorFocus) -> Unit,
    onRetryFocus: (AiTutorFocus) -> Unit,
    onAskQuestion: (String) -> Unit,
    onCopyResponse: (String) -> Unit
) {
    var customQuestion by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = strings.aiTutorHeader,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.secondary)
                            )
                            Text(
                                text = strings.onlineServerBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                Text(
                    text = strings.aiTutorSub,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val activeFocus = when (aiState) {
                        is AiTutorState.Loading -> aiState.focus
                        is AiTutorState.Streaming -> aiState.focus
                        is AiTutorState.Success -> aiState.focus
                        is AiTutorState.Error -> aiState.focus
                        AiTutorState.Idle -> null
                    }
                    FilterChip(
                        selected = activeFocus == AiTutorFocus.EXECUTION_FLOW,
                        onClick = { onSelectFocus(AiTutorFocus.EXECUTION_FLOW) },
                        label = { Text(strings.aiFocusExecution) },
                        modifier = Modifier.testTag("ai_focus_execution")
                    )
                    FilterChip(
                        selected = activeFocus == AiTutorFocus.COMPONENT_INTERACTIONS,
                        onClick = { onSelectFocus(AiTutorFocus.COMPONENT_INTERACTIONS) },
                        label = { Text(strings.aiFocusInteractions) },
                        modifier = Modifier.testTag("ai_focus_interactions")
                    )
                    FilterChip(
                        selected = activeFocus == AiTutorFocus.HIDDEN_LOGIC,
                        onClick = { onSelectFocus(AiTutorFocus.HIDDEN_LOGIC) },
                        label = { Text(strings.aiFocusHidden) },
                        modifier = Modifier.testTag("ai_focus_hidden")
                    )
                    FilterChip(
                        selected = activeFocus == AiTutorFocus.SMALI_TO_JAVA_MAP,
                        onClick = { onSelectFocus(AiTutorFocus.SMALI_TO_JAVA_MAP) },
                        label = { Text(strings.aiFocusSmaliJava) },
                        modifier = Modifier.testTag("ai_focus_smali_java")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = customQuestion,
                        onValueChange = { customQuestion = it },
                        placeholder = { Text(strings.aiQuestionHint) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_custom_question_input")
                    )
                    IconButton(
                        onClick = {
                            if (customQuestion.isNotBlank()) {
                                val q = customQuestion
                                customQuestion = ""
                                onAskQuestion(q)
                            }
                        },
                        enabled = customQuestion.isNotBlank(),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("ai_send_question_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = strings.aiAskBtn,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        when (aiState) {
            AiTutorState.Idle -> {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = strings.aiEmptyPromptText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = { onSelectFocus(AiTutorFocus.EXECUTION_FLOW) },
                            modifier = Modifier.testTag("ai_start_explain_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.explainWithAiBtn)
                        }
                    }
                }
            }

            is AiTutorState.Loading -> {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.5.dp
                        )
                        Text(
                            text = strings.aiConnectingText,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }

            is AiTutorState.Streaming -> {
                AiResponseCard(
                    text = aiState.text,
                    isStreaming = true,
                    strings = strings,
                    onCopy = { onCopyResponse(aiState.text) }
                )
            }

            is AiTutorState.Success -> {
                AiResponseCard(
                    text = aiState.text,
                    isStreaming = false,
                    strings = strings,
                    onCopy = { onCopyResponse(aiState.text) }
                )
            }

            is AiTutorState.Error -> {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = aiState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        OutlinedButton(
                            onClick = { onRetryFocus(aiState.focus) },
                            modifier = Modifier.testTag("ai_retry_button")
                        ) {
                            Text(strings.retryBtn)
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun AiResponseCard(
    text: String,
    isStreaming: Boolean,
    strings: AppStrings,
    onCopy: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_response_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isStreaming) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = strings.tabAiTutor,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = strings.copyAction,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            SelectionContainer {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
    }
}
