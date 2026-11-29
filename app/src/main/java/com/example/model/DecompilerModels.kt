package com.example.model

enum class AppLanguage(val code: String, val label: String) {
    CHICHEWA("ny", "NY"),
    ENGLISH("en", "EN")
}

enum class SourceFormat(val extension: String, val label: String) {
    SMALI("smali", "SMALI"),
    DEX("dex", "DEX"),
    APK("apk", "APK"),
    RAW_SMALI("smali", "SNIPPET")
}

enum class HiddenFindingCategory {
    OBFUSCATED_SYMBOL,
    ENCODED_STRING,
    REFLECTION,
    CRYPTO_HASH,
    NETWORK_ENDPOINT,
    NATIVE_LIBRARY
}

data class HiddenFinding(
    val id: String,
    val category: HiddenFindingCategory,
    val title: String,
    val detail: String,
    val decodedPreview: String? = null,
    val lineHint: Int? = null
)

data class OpcodeExplanation(
    val opcode: String,
    val meaningNy: String,
    val meaningEn: String,
    val javaEquivalent: String
)

data class DecompiledClassItem(
    val id: String,
    val fullName: String,
    val simpleName: String,
    val packageName: String,
    val obfuscatedAlias: String?,
    val javaCode: String,
    val smaliCode: String,
    val findings: List<HiddenFinding>,
    val opcodes: List<OpcodeExplanation>,
    val methodCount: Int
)

data class ConversionResult(
    val sourceName: String,
    val sourceFormat: SourceFormat,
    val classes: List<DecompiledClassItem>,
    val deobfuscationEnabled: Boolean,
    val durationMs: Long,
    val warnings: List<String> = emptyList()
)

data class StudySample(
    val id: String,
    val titleNy: String,
    val titleEn: String,
    val subtitleNy: String,
    val subtitleEn: String,
    val badge: String,
    val fileName: String,
    val smaliContent: String
)

data class RecentFileRecord(
    val id: String,
    val name: String,
    val format: SourceFormat,
    val classCount: Int,
    val findingsCount: Int,
    val timestampMs: Long,
    val cachedPath: String
)

enum class BatchItemStatus {
    QUEUED,
    PROCESSING,
    COMPLETED,
    FAILED
}

data class BatchQueueItem(
    val id: String,
    val fileName: String,
    val cachedFilePath: String,
    val status: BatchItemStatus = BatchItemStatus.QUEUED,
    val result: ConversionResult? = null,
    val errorMessage: String? = null,
    val durationMs: Long = 0L
)

data class BatchQueueState(
    val items: List<BatchQueueItem> = emptyList(),
    val isRunning: Boolean = false,
    val completedCount: Int = 0,
    val failedCount: Int = 0,
    val totalCount: Int = 0,
    val batchReadyBannerVisible: Boolean = false
)

