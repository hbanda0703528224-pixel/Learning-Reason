package com.example.engine

import com.example.model.HiddenFinding
import com.example.model.HiddenFindingCategory
import com.example.model.OpcodeExplanation
import java.nio.charset.StandardCharsets
import java.util.Base64

object CodeAnalyzer {

    private val base64CandidateRegex = Regex("\"([A-Za-z0-9+/]{8,}={0,2})\"")
    private val urlRegex = Regex("https?://[\\w\\-._~:/?#\\[\\]@!$&'()*+,;=%]+")
    private val hexByteArrayRegex = Regex("new\\s+byte\\s*\\[\\s*]\\s*\\{([^}]{4,4096})\\}")
    private val shortObfuscatedNameRegex = Regex("^(?:[a-zA-Z]{1,2}|[a-z]\\d+)$")

    fun analyzeClass(
        fullName: String,
        simpleName: String,
        rawName: String?,
        javaCode: String,
        smaliCode: String,
        isChichewa: Boolean = true
    ): List<HiddenFinding> {
        val findings = mutableListOf<HiddenFinding>()
        val seenIds = mutableSetOf<String>()

        fun addFinding(finding: HiddenFinding) {
            if (seenIds.add(finding.id)) {
                findings.add(finding)
            }
        }

        // 1. Obfuscated / Deobfuscated symbol detection
        if (rawName != null && rawName != fullName) {
            addFinding(
                HiddenFinding(
                    id = "obf_alias_$rawName",
                    category = HiddenFindingCategory.OBFUSCATED_SYMBOL,
                    title = if (isChichewa) "Dzina Lobisika Lasinthidwa (Deobfuscated)" else "Obfuscated Identifier Resolved",
                    detail = if (isChichewa) {
                        "Class iyi inabisidwa dzina ngati '$rawName' pogwiritsa ntchito ProGuard/R8, koma JADX yaisanthula kukhala '$fullName'."
                    } else {
                        "Original obfuscated symbol '$rawName' was resolved by deobfuscation to '$fullName'."
                    },
                    decodedPreview = "$rawName  ->  $fullName"
                )
            )
        } else if (shortObfuscatedNameRegex.matches(simpleName) || simpleName.contains("\$r8\$")) {
            addFinding(
                HiddenFinding(
                    id = "obf_short_$simpleName",
                    category = HiddenFindingCategory.OBFUSCATED_SYMBOL,
                    title = if (isChichewa) "Mayina Aafupi a Obfuscation" else "Short Obfuscated Class Name",
                    detail = if (isChichewa) {
                        "Dzina lakuti '$simpleName' ndi chizindikiro chakuti code inasinthidwa (obfuscated) kuti isawerengeke mosavuta."
                    } else {
                        "Identifier '$simpleName' matches ProGuard/R8 minification patterns used to hide original names."
                    }
                )
            )
        }

        // 2. Base64 literal detection & auto-decoding
        val combinedText = "$javaCode\n$smaliCode"
        base64CandidateRegex.findAll(combinedText).forEachIndexed { index, match ->
            val candidate = match.groupValues[1]
            if (candidate.length % 4 == 0) {
                val decoded = tryDecodePrintableBase64(candidate)
                if (decoded != null) {
                    val lineHint = findLineNumber(javaCode, candidate) ?: findLineNumber(smaliCode, candidate)
                    addFinding(
                        HiddenFinding(
                            id = "b64_${candidate.hashCode()}_$index",
                            category = HiddenFindingCategory.ENCODED_STRING,
                            title = if (isChichewa) "Mawu Obisika mu Base64 Awululidwa" else "Base64 Encoded String Decoded",
                            detail = if (isChichewa) {
                                "Mawu awa '$candidate' anaikidwa mu Base64 kuti asawoneke mwachindunji mu code."
                            } else {
                                "Literal '$candidate' is Base64-encoded inside bytecode and decodes cleanly to readable text."
                            },
                            decodedPreview = decoded,
                            lineHint = lineHint
                        )
                    )
                }
            }
        }

        // 3. Hex/Byte array string construction
        hexByteArrayRegex.findAll(javaCode).forEachIndexed { index, match ->
            val body = match.groupValues[1]
            val decodedBytes = tryDecodeByteArrayLiteral(body)
            if (decodedBytes != null) {
                addFinding(
                    HiddenFinding(
                        id = "bytes_${body.hashCode()}_$index",
                        category = HiddenFindingCategory.ENCODED_STRING,
                        title = if (isChichewa) "Mndandanda wa Ma-Byte (Byte Array) Wasinthidwa" else "Byte-Array Literal Decoded",
                        detail = if (isChichewa) {
                            "Mawu awa anabisidwa ngati manambala a ma-byte m'malo molemba mawu achindunji."
                        } else {
                            "Text was constructed from raw numeric/hex bytes to conceal plain string literals."
                        },
                        decodedPreview = decodedBytes,
                        lineHint = findLineNumber(javaCode, match.value.take(24))
                    )
                )
            }
        }

        // 4. Reflection & Dynamic invocation
        val reflectionIndicators = listOf("Class.forName", "getDeclaredMethod", "getDeclaredField", "setAccessible", "Method.invoke", "DexClassLoader")
        val matchedReflection = reflectionIndicators.filter { combinedText.contains(it) }
        if (matchedReflection.isNotEmpty()) {
            addFinding(
                HiddenFinding(
                    id = "reflection_${matchedReflection.joinToString("_")}",
                    category = HiddenFindingCategory.REFLECTION,
                    title = if (isChichewa) "Kugwiritsa Ntchito Reflection (Kuitana Ma Method Mobisika)" else "Java Reflection & Dynamic Calls",
                    detail = if (isChichewa) {
                        "Code iyi ikugwiritsa ntchito ${matchedReflection.joinToString(", ")} kuitana ma class kapena ma method pa nthawi yomwe app ikuthamanga."
                    } else {
                        "Uses ${matchedReflection.joinToString(", ")} to resolve and invoke classes or methods dynamically at runtime."
                    },
                    lineHint = findLineNumber(javaCode, matchedReflection.first())
                )
            )
        }

        // 5. Hashing & Cryptography
        val hasHash = combinedText.contains("MessageDigest") || combinedText.contains("SHA-256") || combinedText.contains("MD5")
        val hasCipher = combinedText.contains("Cipher") || combinedText.contains("SecretKeySpec")
        if (hasHash) {
            addFinding(
                HiddenFinding(
                    id = "crypto_hash",
                    category = HiddenFindingCategory.CRYPTO_HASH,
                    title = if (isChichewa) "Hash Function (Njira Imodzi - Siibwezeredwa)" else "One-Way Cryptographic Hash",
                    detail = if (isChichewa) {
                        "App iyi ikugwiritsa ntchito MessageDigest (monga SHA-256 kapena MD5). Hash ndi njira imodzi yokha yomwe siingasinthidwe kubwerera ku mawu oyamba, koma mutha kuwerenga momwe ikuyerekezera zotsatira."
                    } else {
                        "Uses MessageDigest (SHA-256/MD5). A cryptographic hash is one-way and cannot be reversed, though you can study how inputs are hashed and compared."
                    },
                    lineHint = findLineNumber(javaCode, "MessageDigest")
                )
            )
        }
        if (hasCipher) {
            addFinding(
                HiddenFinding(
                    id = "crypto_cipher",
                    category = HiddenFindingCategory.CRYPTO_HASH,
                    title = if (isChichewa) "Encryption / Decryption (Cipher)" else "Symmetric/Asymmetric Cipher Logic",
                    detail = if (isChichewa) {
                        "Code iyi ili ndi javax.crypto.Cipher kapena SecretKeySpec yomwe ikubisira kapena kumasula deta."
                    } else {
                        "Contains javax.crypto.Cipher or SecretKeySpec used to encrypt or decrypt runtime payloads."
                    },
                    lineHint = findLineNumber(javaCode, "Cipher")
                )
            )
        }

        // 6. Native JNI libraries
        if (combinedText.contains("System.loadLibrary") || Regex("\\bnative\\s+").containsMatchIn(javaCode)) {
            addFinding(
                HiddenFinding(
                    id = "native_jni",
                    category = HiddenFindingCategory.NATIVE_LIBRARY,
                    title = if (isChichewa) "Native C/C++ Library (.so)" else "Native JNI Library Bridge",
                    detail = if (isChichewa) {
                        "Ma method ena akupita ku library ya C/C++ (.so) kudzera mu JNI; code yawo yeniyeni siili mu Smali/DEX."
                    } else {
                        "Calls into native C/C++ (.so) code via JNI; implementation resides in native binaries rather than DEX bytecode."
                    },
                    lineHint = findLineNumber(javaCode, "native ") ?: findLineNumber(javaCode, "loadLibrary")
                )
            )
        }

        // 7. Network Endpoints / URLs
        urlRegex.findAll(combinedText).map { it.value }.distinct().forEachIndexed { idx, url ->
            addFinding(
                HiddenFinding(
                    id = "url_${url.hashCode()}_$idx",
                    category = HiddenFindingCategory.NETWORK_ENDPOINT,
                    title = if (isChichewa) "Adilesi ya Intaneti (URL) Yapezeka" else "Embedded URL / Endpoint",
                    detail = if (isChichewa) {
                        "Endpoint iyi yapezeka mkati mwa code ya class iyi:"
                    } else {
                        "Network endpoint embedded inside this class:"
                    },
                    decodedPreview = url,
                    lineHint = findLineNumber(javaCode, url)
                )
            )
        }

        return findings
    }

    fun extractOpcodesUsed(smaliCode: String): List<OpcodeExplanation> {
        val catalog = listOf(
            OpcodeExplanation(
                opcode = "const-string",
                meaningNy = "Imaika mawu (String) mu register.",
                meaningEn = "Loads a constant String literal into a register.",
                javaEquivalent = "String s = \"text\";"
            ),
            OpcodeExplanation(
                opcode = "const/",
                meaningNy = "Imaika nambala (int/boolean) mu register.",
                meaningEn = "Loads a numeric or boolean constant into a register.",
                javaEquivalent = "int x = 1; // kapena true"
            ),
            OpcodeExplanation(
                opcode = "invoke-virtual",
                meaningNy = "Imayitana method ya object wamba (non-static).",
                meaningEn = "Calls an instance method on an object reference.",
                javaEquivalent = "obj.myMethod(arg);"
            ),
            OpcodeExplanation(
                opcode = "invoke-static",
                meaningNy = "Imayitana static method popanda object.",
                meaningEn = "Calls a static class method directly.",
                javaEquivalent = "ClassName.staticMethod(arg);"
            ),
            OpcodeExplanation(
                opcode = "invoke-direct",
                meaningNy = "Imayitana constructor (<init>) kapena private method.",
                meaningEn = "Calls a constructor (<init>) or private method.",
                javaEquivalent = "new MyClass(arg);"
            ),
            OpcodeExplanation(
                opcode = "new-instance",
                meaningNy = "Imapanga malo a object yatsopano musanaitane <init>.",
                meaningEn = "Allocates a new object instance before calling <init>.",
                javaEquivalent = "MyClass obj = new MyClass();"
            ),
            OpcodeExplanation(
                opcode = "iget",
                meaningNy = "Imawerenga field ya mkati mwa object.",
                meaningEn = "Reads an instance field value from an object.",
                javaEquivalent = "val = this.field;"
            ),
            OpcodeExplanation(
                opcode = "iput",
                meaningNy = "Imasunga mtengo mu field ya object.",
                meaningEn = "Writes a value into an object's instance field.",
                javaEquivalent = "this.field = val;"
            ),
            OpcodeExplanation(
                opcode = "sget",
                meaningNy = "Imawerenga static field ya class.",
                meaningEn = "Reads a static field from a class.",
                javaEquivalent = "val = ClassName.STATIC_FIELD;"
            ),
            OpcodeExplanation(
                opcode = "if-eqz",
                meaningNy = "Imalumpha ku label ngati register ili 0 (false kapena null).",
                meaningEn = "Branches if register equals zero (false or null).",
                javaEquivalent = "if (x == 0) { ... }"
            ),
            OpcodeExplanation(
                opcode = "if-nez",
                meaningNy = "Imalumpha ku label ngati register si 0 (true kapena not null).",
                meaningEn = "Branches if register is non-zero (true or non-null).",
                javaEquivalent = "if (x != 0) { ... }"
            ),
            OpcodeExplanation(
                opcode = "check-cast",
                meaningNy = "Imatsimikizira mtundu wa object (type cast).",
                meaningEn = "Verifies and casts an object reference to a target type.",
                javaEquivalent = "(TargetType) obj;"
            ),
            OpcodeExplanation(
                opcode = "return",
                meaningNy = "Imabweza zotsatira kuchokera mu method.",
                meaningEn = "Returns control (and optional value) from the method.",
                javaEquivalent = "return result;"
            )
        )
        return catalog.filter { smaliCode.contains(it.opcode) }
    }

    private fun tryDecodePrintableBase64(input: String): String? {
        return try {
            val bytes = Base64.getDecoder().decode(input)
            if (bytes.size < 4) return null
            val text = String(bytes, StandardCharsets.UTF_8)
            val printableCount = text.count { it.code in 32..126 || it == '\n' || it == '\t' }
            if (printableCount.toFloat() / text.length >= 0.90f && text.any { it.isLetterOrDigit() }) {
                text
            } else {
                null
            }
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private fun tryDecodeByteArrayLiteral(body: String): String? {
        return try {
            val parts = body.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            if (parts.size < 4) return null
            val bytes = ByteArray(parts.size) { idx ->
                val token = parts[idx].removePrefix("(byte)").trim()
                val value = if (token.startsWith("0x", ignoreCase = true)) {
                    token.substring(2).toInt(16)
                } else {
                    token.toInt()
                }
                value.toByte()
            }
            val text = String(bytes, StandardCharsets.UTF_8)
            if (text.all { it.code in 32..126 } && text.any { it.isLetterOrDigit() }) text else null
        } catch (_: Exception) {
            null
        }
    }

    private fun findLineNumber(text: String, needle: String): Int? {
        if (needle.isBlank()) return null
        val lines = text.lineSequence()
        lines.forEachIndexed { idx, line ->
            if (line.contains(needle)) return idx + 1
        }
        return null
    }
}
