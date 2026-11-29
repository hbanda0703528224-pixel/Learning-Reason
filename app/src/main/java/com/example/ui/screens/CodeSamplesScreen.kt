package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.sp
import com.example.data.LibraryCodeSample
import com.example.data.SampleCategory
import com.example.engine.SyntaxHighlighter
import com.example.model.AppLanguage
import com.example.model.StudySample
import com.example.ui.AppStrings
import com.example.ui.theme.CodePaletteDark
import com.example.ui.theme.CodePaletteLight
import com.example.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodeSamplesScreen(
    libraryItems: List<LibraryCodeSample>,
    language: AppLanguage,
    strings: AppStrings,
    onBack: () -> Unit,
    onOpenSampleInInspector: (StudySample) -> Unit
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("samples_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.backHomeBtn
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = strings.codeSamplesLibraryTitle,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = strings.codeSamplesLibrarySub,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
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
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            CodeSamplesTabBody(
                libraryItems = libraryItems,
                language = language,
                strings = strings,
                onOpenSampleInInspector = onOpenSampleInInspector,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 820.dp)
            )
        }
    }
}

@Composable
fun CodeSamplesTabBody(
    libraryItems: List<LibraryCodeSample>,
    language: AppLanguage,
    strings: AppStrings,
    onOpenSampleInInspector: (StudySample) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf<SampleCategory?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    val filtered = remember(libraryItems, selectedCategory, searchQuery, language) {
        libraryItems.filter { item ->
            val categoryMatch = selectedCategory == null || item.category == selectedCategory
            val title = if (language == AppLanguage.CHICHEWA) item.sample.titleNy else item.sample.titleEn
            val sub = if (language == AppLanguage.CHICHEWA) item.sample.subtitleNy else item.sample.subtitleEn
            val queryMatch = searchQuery.isBlank() ||
                title.contains(searchQuery, ignoreCase = true) ||
                sub.contains(searchQuery, ignoreCase = true) ||
                item.sample.smaliContent.contains(searchQuery, ignoreCase = true) ||
                item.javaReference.contains(searchQuery, ignoreCase = true)
            categoryMatch && queryMatch
        }
    }

    Column(modifier = modifier) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(strings.searchSamplesHint) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Filled.Clear, contentDescription = strings.clearSearchDesc)
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("samples_search_input")
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text(strings.categoryAll) },
                    modifier = Modifier.testTag("category_chip_all")
                )
            }
            item {
                FilterChip(
                    selected = selectedCategory == SampleCategory.BASICS,
                    onClick = { selectedCategory = SampleCategory.BASICS },
                    label = { Text(strings.categoryBasics) },
                    modifier = Modifier.testTag("category_chip_basics")
                )
            }
            item {
                FilterChip(
                    selected = selectedCategory == SampleCategory.CONTROL_FLOW,
                    onClick = { selectedCategory = SampleCategory.CONTROL_FLOW },
                    label = { Text(strings.categoryControlFlow) },
                    modifier = Modifier.testTag("category_chip_control")
                )
            }
            item {
                FilterChip(
                    selected = selectedCategory == SampleCategory.OOP_ERRORS,
                    onClick = { selectedCategory = SampleCategory.OOP_ERRORS },
                    label = { Text(strings.categoryOopErrors) },
                    modifier = Modifier.testTag("category_chip_oop")
                )
            }
            item {
                FilterChip(
                    selected = selectedCategory == SampleCategory.SECURITY_OBFUSCATION,
                    onClick = { selectedCategory = SampleCategory.SECURITY_OBFUSCATION },
                    label = { Text(strings.categorySecurity) },
                    modifier = Modifier.testTag("category_chip_security")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(filtered, key = { it.sample.id }) { item ->
                LibrarySampleCard(
                    item = item,
                    language = language,
                    strings = strings,
                    onOpenInInspector = { onOpenSampleInInspector(item.sample) }
                )
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibrarySampleCard(
    item: LibraryCodeSample,
    language: AppLanguage,
    strings: AppStrings,
    onOpenInInspector: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var codeTab by remember { mutableIntStateOf(0) } // 0 = Smali vs Java comparison, 1 = Java, 2 = Smali
    val isDark = isSystemInDarkTheme()
    val codeBg = if (isDark) CodePaletteDark.background else CodePaletteLight.background
    val plainColor = if (isDark) CodePaletteDark.plain else CodePaletteLight.plain

    val title = if (language == AppLanguage.CHICHEWA) item.sample.titleNy else item.sample.titleEn
    val subtitle = if (language == AppLanguage.CHICHEWA) item.sample.subtitleNy else item.sample.subtitleEn
    val explanation = if (language == AppLanguage.CHICHEWA) item.explanationNy else item.explanationEn

    val highlightedSmali = remember(item.sample.smaliContent, isDark) {
        SyntaxHighlighter.highlightSmali(item.sample.smaliContent, isDark = isDark)
    }
    val highlightedJava = remember(item.javaReference, isDark) {
        SyntaxHighlighter.highlightJava(item.javaReference, isDark = isDark)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .testTag("library_card_${item.sample.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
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
                                text = item.sample.badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = item.sample.fileName,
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
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = strings.patternExplanationLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = explanation,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    PrimaryTabRow(
                        selectedTabIndex = codeTab,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.clip(RoundedCornerShape(10.dp))
                    ) {
                        Tab(
                            selected = codeTab == 0,
                            onClick = { codeTab = 0 },
                            text = { Text("Smali", maxLines = 1) },
                            icon = { Icon(Icons.Filled.Terminal, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                        Tab(
                            selected = codeTab == 1,
                            onClick = { codeTab = 1 },
                            text = { Text("Java", maxLines = 1) },
                            icon = { Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(codeBg)
                            .horizontalScroll(rememberScrollState())
                            .padding(12.dp)
                    ) {
                        SelectionContainer {
                            Text(
                                text = if (codeTab == 0) highlightedSmali else highlightedJava,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                color = plainColor
                            )
                        }
                    }

                    Button(
                        onClick = onOpenInInspector,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_library_sample_${item.sample.id}"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.openInInspectorBtn)
                    }
                }
            }
        }
    }
}
