package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Queue
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CloudStudySession
import com.example.data.LibraryCodeSample
import com.example.data.UserSettings
import com.example.model.AppLanguage
import com.example.model.BatchItemStatus
import com.example.model.BatchQueueItem
import com.example.model.BatchQueueState
import com.example.model.RecentFileRecord
import com.example.model.StudySample
import com.example.ui.AppStrings
import com.example.ui.CloudSyncUiState
import com.example.ui.HomeTab
import com.example.ui.theme.CodePaletteDark
import com.example.ui.theme.CodePaletteLight
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    settings: UserSettings,
    strings: AppStrings,
    samples: List<StudySample>,
    libraryItems: List<LibraryCodeSample>,
    activeHomeTab: HomeTab,
    batchState: BatchQueueState,
    cloudSessionsState: CloudSyncUiState,
    userDisplayLabel: String,
    snackbarHostState: SnackbarHostState,
    inlineSmaliText: String,
    showPasteDialog: Boolean,
    pasteInitialText: String,
    onSelectHomeTab: (HomeTab) -> Unit,
    onInlineSmaliChange: (String) -> Unit,
    onLoadInlineSample: () -> Unit,
    onInlineConvertClick: () -> Unit,
    onInlineExplainAiClick: () -> Unit,
    onQueueInlineSmali: () -> Unit,
    onPickFileClick: () -> Unit,
    onQueueFilesClick: () -> Unit,
    onOpenPasteDialog: () -> Unit,
    onClosePasteDialog: () -> Unit,
    onConvertPastedSmali: (String, String) -> Unit,
    onQueuePastedSmali: (String, String) -> Unit,
    onOpenBatchItem: (BatchQueueItem) -> Unit,
    onOpenCombinedBatch: () -> Unit,
    onRemoveBatchItem: (String) -> Unit,
    onClearBatchQueue: () -> Unit,
    onDismissBatchBanner: () -> Unit,
    onSelectSample: (StudySample) -> Unit,
    onSelectRecent: (RecentFileRecord) -> Unit,
    onDeleteRecent: (RecentFileRecord) -> Unit,
    onClearHistory: () -> Unit,
    onSelectCloudSession: (CloudStudySession) -> Unit,
    onDeleteCloudSession: (CloudStudySession) -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleDeobfuscation: () -> Unit,
    onSignOutClick: () -> Unit
) {
    val cloudCount = (cloudSessionsState as? CloudSyncUiState.Success)?.sessions?.size ?: 0
    val totalSavedBadgeCount = cloudCount + settings.recentFiles.size

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isDesktopWidth = maxWidth >= 840.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                Column(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Code,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = strings.appName,
                                        style = MaterialTheme.typography.titleLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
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
                        },
                        actions = {
                            FilledTonalButton(
                                onClick = onToggleLanguage,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("language_toggle_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Language,
                                    contentDescription = "Switch language",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = settings.language.label,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            IconButton(
                                onClick = onSignOutClick,
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = "${strings.signOutLabel} ($userDisplayLabel)"
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )

                    if (!isDesktopWidth) {
                        PrimaryTabRow(
                            selectedTabIndex = activeHomeTab.ordinal,
                            containerColor = MaterialTheme.colorScheme.background
                        ) {
                            Tab(
                                selected = activeHomeTab == HomeTab.STUDIO,
                                onClick = { onSelectHomeTab(HomeTab.STUDIO) },
                                text = {
                                    Text(
                                        text = strings.tabHomeStudio,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Filled.Code,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                modifier = Modifier.testTag("home_tab_studio")
                            )

                            Tab(
                                selected = activeHomeTab == HomeTab.OPEN_FILE,
                                onClick = { onSelectHomeTab(HomeTab.OPEN_FILE) },
                                text = {
                                    Text(
                                        text = strings.tabHomeOpenFile,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (batchState.items.isNotEmpty()) {
                                                Badge {
                                                    Text("${batchState.items.size}")
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.FolderOpen,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("home_tab_open_file")
                            )

                            Tab(
                                selected = activeHomeTab == HomeTab.SAMPLES,
                                onClick = { onSelectHomeTab(HomeTab.SAMPLES) },
                                text = {
                                    Text(
                                        text = strings.tabHomeLibrary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Filled.School,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                modifier = Modifier.testTag("home_tab_samples")
                            )

                            Tab(
                                selected = activeHomeTab == HomeTab.SAVED,
                                onClick = { onSelectHomeTab(HomeTab.SAVED) },
                                text = {
                                    Text(
                                        text = strings.tabHomeSaved,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (totalSavedBadgeCount > 0) {
                                                Badge {
                                                    Text("$totalSavedBadgeCount")
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.History,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("home_tab_saved")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding()
            ) {
                if (isDesktopWidth) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        NavigationRailItem(
                            selected = activeHomeTab == HomeTab.STUDIO,
                            onClick = { onSelectHomeTab(HomeTab.STUDIO) },
                            icon = { Icon(Icons.Filled.Code, contentDescription = null) },
                            label = { Text(strings.tabHomeStudio) },
                            modifier = Modifier.testTag("home_rail_studio")
                        )
                        NavigationRailItem(
                            selected = activeHomeTab == HomeTab.OPEN_FILE,
                            onClick = { onSelectHomeTab(HomeTab.OPEN_FILE) },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (batchState.items.isNotEmpty()) {
                                            Badge { Text("${batchState.items.size}") }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Filled.FolderOpen, contentDescription = null)
                                }
                            },
                            label = { Text(strings.tabHomeOpenFile) },
                            modifier = Modifier.testTag("home_rail_open_file")
                        )
                        NavigationRailItem(
                            selected = activeHomeTab == HomeTab.SAMPLES,
                            onClick = { onSelectHomeTab(HomeTab.SAMPLES) },
                            icon = { Icon(Icons.Filled.School, contentDescription = null) },
                            label = { Text(strings.tabHomeLibrary) },
                            modifier = Modifier.testTag("home_rail_samples")
                        )
                        NavigationRailItem(
                            selected = activeHomeTab == HomeTab.SAVED,
                            onClick = { onSelectHomeTab(HomeTab.SAVED) },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (totalSavedBadgeCount > 0) {
                                            Badge { Text("$totalSavedBadgeCount") }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Filled.History, contentDescription = null)
                                }
                            },
                            label = { Text(strings.tabHomeSaved) },
                            modifier = Modifier.testTag("home_rail_saved")
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    when (activeHomeTab) {
                        HomeTab.STUDIO -> {
                            StudioTabContent(
                                settings = settings,
                                strings = strings,
                                inlineSmaliText = inlineSmaliText,
                                onInlineSmaliChange = onInlineSmaliChange,
                                onLoadInlineSample = onLoadInlineSample,
                                onInlineConvertClick = onInlineConvertClick,
                                onInlineExplainAiClick = onInlineExplainAiClick,
                                onQueueInlineSmali = onQueueInlineSmali,
                                onPickFileClick = onPickFileClick,
                                onOpenPasteDialog = onOpenPasteDialog,
                                onToggleDeobfuscation = onToggleDeobfuscation
                            )
                        }

                        HomeTab.OPEN_FILE -> {
                            OpenFileAndQueueTabContent(
                                strings = strings,
                                batchState = batchState,
                                onPickFileClick = onPickFileClick,
                                onQueueFilesClick = onQueueFilesClick,
                                onOpenBatchItem = onOpenBatchItem,
                                onOpenCombinedBatch = onOpenCombinedBatch,
                                onRemoveBatchItem = onRemoveBatchItem,
                                onClearBatchQueue = onClearBatchQueue,
                                onDismissBatchBanner = onDismissBatchBanner
                            )
                        }

                        HomeTab.SAMPLES -> {
                            CodeSamplesTabBody(
                                libraryItems = libraryItems,
                                language = settings.language,
                                strings = strings,
                                onOpenSampleInInspector = onSelectSample,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 920.dp)
                            )
                        }

                        HomeTab.SAVED -> {
                            SavedSessionsTabContent(
                                settings = settings,
                                strings = strings,
                                samples = samples,
                                userDisplayLabel = userDisplayLabel,
                                cloudSessionsState = cloudSessionsState,
                                onSelectCloudSession = onSelectCloudSession,
                                onDeleteCloudSession = onDeleteCloudSession,
                                onSelectRecent = onSelectRecent,
                                onDeleteRecent = onDeleteRecent,
                                onClearHistory = onClearHistory,
                                onSelectSample = onSelectSample
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPasteDialog) {
        PasteSmaliDialog(
            strings = strings,
            initialText = pasteInitialText,
            onDismiss = onClosePasteDialog,
            onConfirm = onConvertPastedSmali,
            onQueueConfirm = onQueuePastedSmali
        )
    }
}

@Composable
private fun StudioTabContent(
    settings: UserSettings,
    strings: AppStrings,
    inlineSmaliText: String,
    onInlineSmaliChange: (String) -> Unit,
    onLoadInlineSample: () -> Unit,
    onInlineConvertClick: () -> Unit,
    onInlineExplainAiClick: () -> Unit,
    onQueueInlineSmali: () -> Unit,
    onPickFileClick: () -> Unit,
    onOpenPasteDialog: () -> Unit,
    onToggleDeobfuscation: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            StudioHeroCard(
                strings = strings,
                inlineSmaliText = inlineSmaliText,
                onInlineSmaliChange = onInlineSmaliChange,
                onLoadInlineSample = onLoadInlineSample,
                onInlineConvertClick = onInlineConvertClick,
                onInlineExplainAiClick = onInlineExplainAiClick,
                onQueueInlineSmali = onQueueInlineSmali,
                onPickFileClick = onPickFileClick,
                onOpenPasteDialog = onOpenPasteDialog
            )
        }

        item {
            DeobfuscationToggleCard(
                settings = settings,
                strings = strings,
                onToggleDeobfuscation = onToggleDeobfuscation
            )
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun OpenFileAndQueueTabContent(
    strings: AppStrings,
    batchState: BatchQueueState,
    onPickFileClick: () -> Unit,
    onQueueFilesClick: () -> Unit,
    onOpenBatchItem: (BatchQueueItem) -> Unit,
    onOpenCombinedBatch: () -> Unit,
    onRemoveBatchItem: (String) -> Unit,
    onClearBatchQueue: () -> Unit,
    onDismissBatchBanner: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ElevatedCard(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.tabHomeOpenFile,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Button(
                        onClick = onPickFileClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_file_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FolderOpen,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.openFileBtn, style = MaterialTheme.typography.labelLarge)
                    }

                    OutlinedButton(
                        onClick = onQueueFilesClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("queue_multiple_files_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Queue,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.queueFilesBtn, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        if (batchState.items.isNotEmpty()) {
            item {
                BatchQueueCard(
                    batchState = batchState,
                    strings = strings,
                    onOpenItem = onOpenBatchItem,
                    onOpenCombined = onOpenCombinedBatch,
                    onRemoveItem = onRemoveBatchItem,
                    onClearQueue = onClearBatchQueue,
                    onDismissBanner = onDismissBatchBanner
                )
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = strings.mtGuideTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = strings.mtGuideBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun SavedSessionsTabContent(
    settings: UserSettings,
    strings: AppStrings,
    samples: List<StudySample>,
    userDisplayLabel: String,
    cloudSessionsState: CloudSyncUiState,
    onSelectCloudSession: (CloudStudySession) -> Unit,
    onDeleteCloudSession: (CloudStudySession) -> Unit,
    onSelectRecent: (RecentFileRecord) -> Unit,
    onDeleteRecent: (RecentFileRecord) -> Unit,
    onClearHistory: () -> Unit,
    onSelectSample: (StudySample) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.CloudDone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = strings.cloudSessionsTitle,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = userDisplayLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        when (cloudSessionsState) {
            CloudSyncUiState.Loading -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text(
                                text = strings.cloudSyncingText,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            is CloudSyncUiState.Error -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloudOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = cloudSessionsState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            is CloudSyncUiState.Success -> {
                if (cloudSessionsState.sessions.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = strings.noCloudSessionsText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(cloudSessionsState.sessions, key = { "cloud_${it.id}" }) { session ->
                        CloudStudySessionCard(
                            session = session,
                            strings = strings,
                            onClick = { onSelectCloudSession(session) },
                            onDelete = { onDeleteCloudSession(session) }
                        )
                    }
                }
            }
        }

        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.recentTitle,
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                if (settings.recentFiles.isNotEmpty()) {
                    TextButton(
                        onClick = onClearHistory,
                        modifier = Modifier.testTag("clear_history_home_button")
                    ) {
                        Text(strings.clearHistoryBtn)
                    }
                }
            }
        }

        if (settings.recentFiles.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.noRecentText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            item {
                Text(
                    text = strings.samplesTitle,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            items(samples, key = { it.id }) { sample ->
                StudySampleCard(
                    sample = sample,
                    language = settings.language,
                    onClick = { onSelectSample(sample) }
                )
            }
        } else {
            items(settings.recentFiles, key = { it.id }) { record ->
                RecentFileCard(
                    record = record,
                    strings = strings,
                    onClick = { onSelectRecent(record) },
                    onDelete = { onDeleteRecent(record) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun CloudStudySessionCard(
    session: CloudStudySession,
    strings: AppStrings,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val dateLabel = remember(session.updatedAt, session.createdAt) {
        val ts = session.updatedAt ?: session.createdAt
        if (ts != null) {
            DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(ts.toDate())
        } else {
            strings.cloudSyncingText
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("cloud_session_card_${session.simpleName}")
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.CloudDone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = session.simpleName.ifBlank { session.fileName },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!session.aiNotes.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = strings.cloudAiNotesBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "${session.fileName} • ${session.findingsCount} ${strings.findingsCountLabel} • $dateLabel",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("delete_cloud_${session.simpleName}")
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = strings.deleteHistoryDesc,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun DeobfuscationToggleCard(
    settings: UserSettings,
    strings: AppStrings,
    onToggleDeobfuscation: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggleDeobfuscation() }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Psychology,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.deobfuscateLabel,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = strings.deobfuscateHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = settings.deobfuscationEnabled,
                onCheckedChange = { onToggleDeobfuscation() },
                modifier = Modifier.testTag("deobfuscate_home_switch")
            )
        }
    }
}

@Composable
private fun StudioHeroCard(
    strings: AppStrings,
    inlineSmaliText: String,
    onInlineSmaliChange: (String) -> Unit,
    onLoadInlineSample: () -> Unit,
    onInlineConvertClick: () -> Unit,
    onInlineExplainAiClick: () -> Unit,
    onQueueInlineSmali: () -> Unit,
    onPickFileClick: () -> Unit,
    onOpenPasteDialog: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val editorBg = if (isDark) CodePaletteDark.background else CodePaletteLight.background
    val editorTextColor = if (isDark) CodePaletteDark.plain else CodePaletteLight.plain

    ElevatedCard(
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_decompiler_banner),
                    contentDescription = "Smali to Java conversion banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x330B1120),
                                    Color(0xEE0B1120)
                                )
                            )
                        )
                        .padding(16.dp),
                    contentAlignment = Alignment.BottomStart
                ) {
                    Text(
                        text = strings.heroTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.heroSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onInlineConvertClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("studio_convert_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoFixHigh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.convertToJavaBtn,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = onInlineExplainAiClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("studio_explain_ai_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.explainWithAiBtn,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Code,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "SMALI",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(
                                    onClick = onLoadInlineSample,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("inline_load_sample_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.loadSampleChip, style = MaterialTheme.typography.labelLarge)
                                }

                                TextButton(
                                    onClick = onPickFileClick,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("inline_upload_file_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.UploadFile,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.uploadFileChip, style = MaterialTheme.typography.labelLarge)
                                }

                                IconButton(
                                    onClick = onOpenPasteDialog,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("paste_smali_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentPaste,
                                        contentDescription = strings.pasteSmaliBtn,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = inlineSmaliText,
                            onValueChange = onInlineSmaliChange,
                            placeholder = {
                                Text(
                                    text = strings.inlineSmaliPlaceholder,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 12.sp
                                )
                            },
                            minLines = 5,
                            maxLines = 8,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                color = editorTextColor
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = editorBg,
                                unfocusedContainerColor = editorBg
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("inline_smali_editor")
                        )

                        if (inlineSmaliText.isNotBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = onQueueInlineSmali,
                                    modifier = Modifier.testTag("inline_add_queue_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PlaylistAdd,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.addToQueueBtn)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BatchQueueCard(
    batchState: BatchQueueState,
    strings: AppStrings,
    onOpenItem: (BatchQueueItem) -> Unit,
    onOpenCombined: () -> Unit,
    onRemoveItem: (String) -> Unit,
    onClearQueue: () -> Unit,
    onDismissBanner: () -> Unit
) {
    val finished = batchState.completedCount + batchState.failedCount
    val progress = if (batchState.totalCount > 0) {
        finished.toFloat() / batchState.totalCount.toFloat()
    } else 0f

    ElevatedCard(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("batch_queue_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (batchState.isRunning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Column {
                        Text(
                            text = if (batchState.isRunning) {
                                "${strings.batchQueueTitle} ($finished/${batchState.totalCount})"
                            } else {
                                "${strings.batchReadyTitle} (${batchState.completedCount}/${batchState.totalCount})"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (batchState.isRunning) strings.batchRunningSub else strings.batchReadySub,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (batchState.completedCount > 0 && !batchState.isRunning) {
                        FilledTonalButton(
                            onClick = onOpenCombined,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("open_all_batch_button")
                        ) {
                            Text(strings.openAllBatchBtn, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    if (!batchState.isRunning) {
                        IconButton(
                            onClick = onClearQueue,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("clear_batch_queue_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = strings.clearQueueBtn
                            )
                        }
                    } else if (batchState.batchReadyBannerVisible) {
                        IconButton(onClick = onDismissBanner) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = strings.clearQueueBtn
                            )
                        }
                    }
                }
            }

            if (batchState.isRunning) {
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .testTag("batch_progress_bar")
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                batchState.items.forEach { item ->
                    val canOpen = item.status == BatchItemStatus.COMPLETED && item.result != null
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = when (item.status) {
                            BatchItemStatus.COMPLETED -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                            BatchItemStatus.FAILED -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .then(
                                if (canOpen) Modifier.clickable { onOpenItem(item) } else Modifier
                            )
                            .testTag("batch_item_${item.fileName}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            when (item.status) {
                                BatchItemStatus.QUEUED -> Icon(
                                    imageVector = Icons.Filled.HourglassTop,
                                    contentDescription = strings.statusQueued,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                BatchItemStatus.PROCESSING -> CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                                BatchItemStatus.COMPLETED -> Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = strings.statusReady,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                BatchItemStatus.FAILED -> Icon(
                                    imageVector = Icons.Filled.ErrorOutline,
                                    contentDescription = strings.statusFailed,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.fileName,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val subtitle = when (item.status) {
                                    BatchItemStatus.QUEUED -> strings.statusQueued
                                    BatchItemStatus.PROCESSING -> strings.statusProcessing
                                    BatchItemStatus.COMPLETED -> "${strings.statusReady} • ${item.durationMs}ms • ${strings.tapToInspectLabel}"
                                    BatchItemStatus.FAILED -> item.errorMessage ?: strings.statusFailed
                                }
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (item.status != BatchItemStatus.PROCESSING) {
                                IconButton(
                                    onClick = { onRemoveItem(item.id) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = strings.clearQueueBtn,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudySampleCard(
    sample: StudySample,
    language: AppLanguage,
    onClick: () -> Unit
) {
    val title = if (language == AppLanguage.CHICHEWA) sample.titleNy else sample.titleEn
    val subtitle = if (language == AppLanguage.CHICHEWA) sample.subtitleNy else sample.subtitleEn

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("sample_card_${sample.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = sample.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = sample.fileName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Open sample",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun RecentFileCard(
    record: RecentFileRecord,
    strings: AppStrings,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val dateLabel = remember(record.timestampMs) {
        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(record.timestampMs))
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("recent_card_${record.name}")
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = record.format.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = record.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${record.classCount} ${strings.classesCountLabel} • ${record.findingsCount} ${strings.findingsCountLabel} • $dateLabel",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (record.findingsCount > 0) {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("delete_recent_${record.name}")
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = strings.deleteHistoryDesc,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun PasteSmaliDialog(
    strings: AppStrings,
    initialText: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
    onQueueConfirm: (String, String) -> Unit
) {
    var fileName by remember { mutableStateOf("Snippet.smali") }
    var codeText by remember(initialText) { mutableStateOf(initialText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = strings.pasteDialogTitle,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = fileName,
                    onValueChange = { fileName = it },
                    label = { Text(strings.pasteDialogNameHint) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("paste_filename_input")
                )
                OutlinedTextField(
                    value = codeText,
                    onValueChange = { codeText = it },
                    label = { Text(strings.pasteDialogCodeHint) },
                    minLines = 6,
                    maxLines = 12,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("paste_smali_input")
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onQueueConfirm(fileName, codeText) },
                    enabled = codeText.isNotBlank(),
                    modifier = Modifier.testTag("confirm_paste_queue_button")
                ) {
                    Text(strings.addToQueueBtn)
                }
                Button(
                    onClick = { onConfirm(fileName, codeText) },
                    enabled = codeText.isNotBlank(),
                    modifier = Modifier.testTag("confirm_paste_convert_button")
                ) {
                    Text(strings.pasteConvertBtn)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_paste_button")
            ) {
                Text(strings.cancelBtn)
            }
        }
    )
}
