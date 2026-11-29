package com.example.engine

import com.example.model.ConversionResult
import com.example.model.DecompiledClassItem
import com.example.model.SourceFormat
import jadx.api.JadxArgs
import jadx.api.JadxDecompiler
import jadx.api.JavaClass
import org.jf.baksmali.Adaptors.ClassDefinition
import org.jf.baksmali.BaksmaliOptions
import org.jf.baksmali.formatter.BaksmaliWriter
import org.jf.dexlib2.DexFileFactory
import org.jf.dexlib2.Opcodes
import org.jf.smali.Smali
import org.jf.smali.SmaliOptions
import java.io.File
import java.io.StringWriter

object SmaliToJavaEngine {

    private const val MAX_CLASSES_TO_LOAD = 500

    fun convertFile(
        inputFile: File,
        workDir: File,
        deobfuscate: Boolean,
        isChichewa: Boolean = true
    ): ConversionResult {
        val startMs = System.currentTimeMillis()
        val ext = inputFile.extension.lowercase()
        val warnings = mutableListOf<String>()

        val (format, dexFile, originalSmaliText) = when (ext) {
            "smali" -> {
                val rawSmali = inputFile.readText()
                val (normalizedSmali, wasWrapped) = normalizeSmaliSnippet(rawSmali)
                if (wasWrapped) {
                    warnings.add(
                        if (isChichewa) {
                            "Gawo la Smali lafupikitsidwa lazikidwa mkati mwa class yothandizira kuti liwerengedwe ngati Java."
                        } else {
                            "Partial Smali snippet was wrapped in a helper class header for decompilation."
                        }
                    )
                }
                val smaliWorkFile = File(workDir, "input_normalized.smali").apply {
                    writeText(normalizedSmali)
                }
                val outDex = File(workDir, "assembled_smali.dex").apply {
                    if (exists()) delete()
                }
                assembleSmaliToDex(smaliWorkFile, outDex)
                Triple(SourceFormat.SMALI, outDex, rawSmali)
            }
            "dex" -> Triple(SourceFormat.DEX, inputFile, null)
            "apk" -> Triple(SourceFormat.APK, inputFile, null)
            else -> {
                // Attempt reading as Smali text when extension is missing or generic (.txt)
                val maybeText = runCatching { inputFile.takeIf { it.length() < 25_000_000 }?.readText() }.getOrNull()
                if (maybeText != null && looksLikeSmali(maybeText)) {
                    val (normalizedSmali, _) = normalizeSmaliSnippet(maybeText)
                    val smaliWorkFile = File(workDir, "input_text.smali").apply { writeText(normalizedSmali) }
                    val outDex = File(workDir, "assembled_text.dex").apply { if (exists()) delete() }
                    assembleSmaliToDex(smaliWorkFile, outDex)
                    Triple(SourceFormat.SMALI, outDex, maybeText)
                } else {
                    throw IllegalArgumentException(
                        if (isChichewa) {
                            "Fayilo yosadziwika (.${ext.ifEmpty { "unknown" }}). Sankhani .smali, .dex, kapena .apk."
                        } else {
                            "Unsupported file format (.${ext.ifEmpty { "unknown" }}). Please choose a .smali, .dex, or .apk file."
                        }
                    )
                }
            }
        }

        val items = decompileDexOrApk(
            targetFile = dexFile,
            workDir = workDir,
            originalSmaliOverride = originalSmaliText,
            deobfuscate = deobfuscate,
            isChichewa = isChichewa,
            warnings = warnings
        )

        val elapsed = System.currentTimeMillis() - startMs
        return ConversionResult(
            sourceName = inputFile.name,
            sourceFormat = format,
            classes = items,
            deobfuscationEnabled = deobfuscate,
            durationMs = elapsed,
            warnings = warnings
        )
    }

    fun convertRawSmaliText(
        snippetName: String,
        smaliText: String,
        workDir: File,
        deobfuscate: Boolean,
        isChichewa: Boolean = true
    ): ConversionResult {
        val startMs = System.currentTimeMillis()
        val warnings = mutableListOf<String>()
        val (normalized, wasWrapped) = normalizeSmaliSnippet(smaliText)
        if (wasWrapped) {
            warnings.add(
                if (isChichewa) {
                    "Smali yopanda .class header yaikidwa mkati mwa LearningSnippet class kuti isinthidwe."
                } else {
                    "Smali snippet without a .class header was wrapped in a LearningSnippet class."
                }
            )
        }
        val smaliFile = File(workDir, "snippet_input.smali").apply { writeText(normalized) }
        val outDex = File(workDir, "snippet_output.dex").apply { if (exists()) delete() }
        assembleSmaliToDex(smaliFile, outDex)

        val items = decompileDexOrApk(
            targetFile = outDex,
            workDir = workDir,
            originalSmaliOverride = smaliText,
            deobfuscate = deobfuscate,
            isChichewa = isChichewa,
            warnings = warnings
        )
        return ConversionResult(
            sourceName = snippetName,
            sourceFormat = SourceFormat.RAW_SMALI,
            classes = items,
            deobfuscationEnabled = deobfuscate,
            durationMs = System.currentTimeMillis() - startMs,
            warnings = warnings
        )
    }

    private fun assembleSmaliToDex(smaliFile: File, outDex: File) {
        val options = SmaliOptions().apply {
            outputDexFile = outDex.absolutePath
            apiLevel = 26
        }
        val success = Smali.assemble(options, listOf(smaliFile.absolutePath))
        if (!success || !outDex.exists() || outDex.length() == 0L) {
            throw IllegalStateException(
                "Smali assembly failed. Check that directives (.class, .super, .method, .end method) and register names are valid."
            )
        }
    }

    private fun decompileDexOrApk(
        targetFile: File,
        workDir: File,
        originalSmaliOverride: String?,
        deobfuscate: Boolean,
        isChichewa: Boolean,
        warnings: MutableList<String>
    ): List<DecompiledClassItem> {
        val jadxOutDir = File(workDir, "jadx_out").apply {
            if (!exists()) mkdirs()
        }
        val jadxArgs = JadxArgs().apply {
            inputFiles = mutableListOf(targetFile)
            outDir = jadxOutDir
            isDeobfuscationOn = deobfuscate
            isShowInconsistentCode = true
            isUseImports = true
            isSkipResources = true
            threadsCount = 2
        }

        val smaliMap: Map<String, String> = if (originalSmaliOverride == null) {
            disassembleToSmaliMap(targetFile, limit = MAX_CLASSES_TO_LOAD)
        } else {
            emptyMap()
        }

        val resultItems = mutableListOf<DecompiledClassItem>()
        JadxDecompiler(jadxArgs).use { jadx ->
            jadx.load()
            val allClasses = jadx.classes
            if (allClasses.size > MAX_CLASSES_TO_LOAD) {
                warnings.add(
                    if (isChichewa) {
                        "Fayilo ili ndi ma class ambiri (${allClasses.size}). Ma class $MAX_CLASSES_TO_LOAD oyamba aonetsedwa kuti memory isadzaze."
                    } else {
                        "Archive contains ${allClasses.size} classes. Showing the first $MAX_CLASSES_TO_LOAD classes to preserve device memory."
                    }
                )
            }
            allClasses.take(MAX_CLASSES_TO_LOAD).forEachIndexed { index, javaClass ->
                val javaCode = runCatching { javaClass.code }.getOrElse { err ->
                    "// Decompilation warning: ${err.message ?: "Unable to render class"}"
                }
                val fullName = javaClass.fullName
                val rawName = javaClass.rawName
                val simpleName = javaClass.name
                val packageName = javaClass.`package`
                val smaliCode = originalSmaliOverride
                    ?: smaliMap[rawName]
                    ?: smaliMap[fullName]
                    ?: "// Smali disassembly unavailable for $fullName"

                val findings = CodeAnalyzer.analyzeClass(
                    fullName = fullName,
                    simpleName = simpleName,
                    rawName = rawName,
                    javaCode = javaCode,
                    smaliCode = smaliCode,
                    isChichewa = isChichewa
                )
                val opcodes = CodeAnalyzer.extractOpcodesUsed(smaliCode)
                val alias = if (rawName != fullName) rawName else null

                resultItems.add(
                    DecompiledClassItem(
                        id = "${index}_${rawName}",
                        fullName = fullName,
                        simpleName = simpleName,
                        packageName = packageName,
                        obfuscatedAlias = alias,
                        javaCode = javaCode,
                        smaliCode = smaliCode,
                        findings = findings,
                        opcodes = opcodes,
                        methodCount = javaClass.methods.size
                    )
                )
            }
        }

        if (resultItems.isEmpty()) {
            throw IllegalStateException(
                if (isChichewa) {
                    "Palibe ma class a Java omwe apezeka m'fayilo iyi."
                } else {
                    "No Java classes were found inside this file."
                }
            )
        }
        return resultItems
    }

    private fun disassembleToSmaliMap(targetFile: File, limit: Int): Map<String, String> {
        val map = LinkedHashMap<String, String>()
        return runCatching {
            val opcodes = Opcodes.getDefault()
            val container = DexFileFactory.loadDexContainer(targetFile, opcodes)
            val options = BaksmaliOptions()
            for (entryName in container.dexEntryNames) {
                if (map.size >= limit) break
                val dexEntry = container.getEntry(entryName) ?: continue
                val dexFile = dexEntry.dexFile
                for (classDef in dexFile.classes) {
                    if (map.size >= limit) break
                    val writer = StringWriter()
                    val baksmaliWriter = BaksmaliWriter(writer)
                    ClassDefinition(options, classDef).writeTo(baksmaliWriter)
                    baksmaliWriter.flush()
                    val dotName = classDef.type
                        .removePrefix("L")
                        .removeSuffix(";")
                        .replace('/', '.')
                    map[dotName] = writer.toString()
                }
            }
            map
        }.getOrDefault(emptyMap())
    }

    private fun normalizeSmaliSnippet(rawText: String): Pair<String, Boolean> {
        val trimmed = rawText.trim()
        val hasClassDirective = trimmed.lineSequence().any { it.trimStart().startsWith(".class ") }
        return if (hasClassDirective) {
            trimmed to false
        } else {
            val wrapped = buildString {
                appendLine(".class public Lcom/learning/ReasonSnippet;")
                appendLine(".super Ljava/lang/Object;")
                appendLine()
                if (!trimmed.contains(".method ")) {
                    appendLine(".method public static runSnippet()V")
                    appendLine("    .locals 4")
                    appendLine(trimmed.prependIndent("    "))
                    appendLine("    return-void")
                    appendLine(".end method")
                } else {
                    appendLine(trimmed)
                }
            }
            wrapped to true
        }
    }

    private fun looksLikeSmali(text: String): Boolean {
        val markers = listOf(".class ", ".method ", ".super ", "invoke-virtual", "const-string", ".locals ", ".registers ")
        return markers.any { text.contains(it) }
    }
}
