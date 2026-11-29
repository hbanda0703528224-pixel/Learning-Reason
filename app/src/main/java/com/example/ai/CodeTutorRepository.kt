package com.example.ai

import android.util.Log
import com.example.model.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

enum class AiTutorFocus {
    EXECUTION_FLOW,
    COMPONENT_INTERACTIONS,
    HIDDEN_LOGIC,
    SMALI_TO_JAVA_MAP,
    CUSTOM_QUESTION
}

object CodeTutorRepository {

    private const val TAG = "CodeTutorRepository"
    internal const val PRIMARY_FAST_MODEL = "gemini-3.5-flash-lite"
    internal const val FALLBACK_MODEL = "gemini-3.8-flash"
    private const val PER_MODEL_TIMEOUT_MS = 25_000L
    private const val MAX_CACHE_ENTRIES = 40

    private val fastGenerationConfig by lazy {
        generationConfig {
            temperature = 0.25f
        }
    }

    private val tutorSystemInstruction by lazy {
        content {
            text(
                "You are an expert, thorough Android Smali & Java Code Tutor in the Learning Reason app. " +
                    "Never hide, skip, omit, or gloss over any method, register, branch, condition, encoded literal, reflection call, or interaction. " +
                    "Explain completely and transparently how every part of the program works, executes, and connects."
            )
        }
    }

    private val modelsByName = mutableMapOf<String, GenerativeModel>()

    private val cacheLock = Any()
    private val lessonCache = object : LinkedHashMap<String, String>(MAX_CACHE_ENTRIES + 1, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean {
            return size > MAX_CACHE_ENTRIES
        }
    }

    private fun getOrCreateModel(modelName: String): GenerativeModel {
        return synchronized(modelsByName) {
            modelsByName.getOrPut(modelName) {
                Firebase.ai.generativeModel(
                    modelName = modelName,
                    generationConfig = fastGenerationConfig,
                    systemInstruction = tutorSystemInstruction
                )
            }
        }
    }

    internal fun selectModelChain(): List<String> = listOf(
        PRIMARY_FAST_MODEL,
        FALLBACK_MODEL,
        PRIMARY_FAST_MODEL
    )

    internal fun buildCacheKey(
        className: String,
        javaCode: String,
        smaliCode: String,
        focus: AiTutorFocus,
        customQuestion: String,
        language: AppLanguage
    ): String {
        return listOf(
            className,
            javaCode.hashCode().toString(),
            smaliCode.hashCode().toString(),
            focus.name,
            customQuestion.trim(),
            language.name
        ).joinToString("|")
    }

    internal fun getCachedLesson(key: String): String? = synchronized(cacheLock) {
        lessonCache[key]
    }

    internal fun cacheLesson(key: String, explanation: String) {
        if (explanation.isBlank()) return
        synchronized(cacheLock) {
            lessonCache[key] = explanation
        }
    }

    internal fun clearCache() {
        synchronized(cacheLock) {
            lessonCache.clear()
        }
    }

    fun streamExplanation(
        className: String,
        javaCode: String,
        smaliCode: String,
        focus: AiTutorFocus,
        customQuestion: String,
        language: AppLanguage,
        forceRefresh: Boolean = false
    ): Flow<String> = flow {
        val cacheKey = buildCacheKey(
            className = className,
            javaCode = javaCode,
            smaliCode = smaliCode,
            focus = focus,
            customQuestion = customQuestion,
            language = language
        )

        if (!forceRefresh) {
            val cached = getCachedLesson(cacheKey)
            if (!cached.isNullOrBlank()) {
                emit(cached)
                return@flow
            }
        }

        val prompt = buildTutorPrompt(
            className = className,
            javaCode = javaCode,
            smaliCode = smaliCode,
            focus = focus,
            customQuestion = customQuestion,
            language = language
        )

        val modelChain = selectModelChain()
        var lastError: Throwable? = null

        for ((attemptIndex, modelName) in modelChain.withIndex()) {
            val accumulated = StringBuilder()
            try {
                // Only add a tiny pause on the 3rd attempt after both distinct models were already tried immediately.
                if (attemptIndex == 2) {
                    delay(350L)
                }

                val model = getOrCreateModel(modelName)
                withTimeout(PER_MODEL_TIMEOUT_MS) {
                    model.generateContentStream(prompt).collect { chunk ->
                        val piece = chunk.text.orEmpty()
                        if (piece.isNotEmpty()) {
                            accumulated.append(piece)
                            emit(accumulated.toString())
                        }
                    }
                }

                val finalOutput = accumulated.toString()
                if (finalOutput.isNotBlank()) {
                    cacheLesson(cacheKey, finalOutput)
                    return@flow
                } else {
                    lastError = IllegalStateException("AI server returned an empty explanation.")
                }
            } catch (e: CancellationException) {
                if (e is TimeoutCancellationException) {
                    Log.w(TAG, "Model $modelName timed out on direct stream, failing over if available.", e)
                    lastError = e
                    if (accumulated.isNotBlank()) {
                        cacheLesson(cacheKey, accumulated.toString())
                        return@flow
                    }
                } else {
                    throw e
                }
            } catch (e: Exception) {
                Log.w(TAG, "Model $modelName failed: ${e.message}", e)
                lastError = e
                // If partial chunks were already streamed to the student, keep them rather than failing mid-lesson.
                if (accumulated.isNotBlank()) {
                    cacheLesson(cacheKey, accumulated.toString())
                    return@flow
                }
                if (!isRetryableModelDemandError(e)) {
                    throw e
                }
            }
        }

        val finalException = lastError
        if (finalException is TimeoutCancellationException) {
            throw IllegalStateException(
                if (language == AppLanguage.CHICHEWA) {
                    "Server ya AI yachedwa kuyankha. Chonde yesaninso."
                } else {
                    "The AI server took too long to respond. Please try again."
                },
                finalException
            )
        } else if (finalException != null) {
            val detail = finalException.localizedMessage ?: finalException.javaClass.simpleName
            val prefix = if (language == AppLanguage.CHICHEWA) {
                "Server ya AI ili ndi anthu ambiri pakali pano: "
            } else {
                "AI server is temporarily busy: "
            }
            throw IllegalStateException("$prefix$detail", finalException)
        }
    }

    internal fun isRetryableModelDemandError(error: Throwable): Boolean {
        if (error is TimeoutCancellationException) return true
        val msg = buildString {
            var current: Throwable? = error
            while (current != null) {
                append(current.message.orEmpty())
                append(' ')
                current = current.cause
            }
        }.lowercase()

        if (msg.contains("app check") || msg.contains("403") || msg.contains("permission_denied")) {
            return false
        }

        return msg.contains("high demand") ||
            msg.contains("overloaded") ||
            msg.contains("unavailable") ||
            msg.contains("resource_exhausted") ||
            msg.contains("resource exhausted") ||
            msg.contains("503") ||
            msg.contains("429") ||
            msg.contains("try again later") ||
            msg.contains("rate limit") ||
            msg.contains("quota") ||
            msg.contains("deadline") ||
            msg.contains("timeout")
    }

    internal fun buildTutorPrompt(
        className: String,
        javaCode: String,
        smaliCode: String,
        focus: AiTutorFocus,
        customQuestion: String,
        language: AppLanguage
    ): String {
        val langInstruction = if (language == AppLanguage.CHICHEWA) {
            "Yankhani m'Chichewa chomveka bwino kwa ophunzira, koma gwiritsani ntchito mayina enieni a code mu Chingerezi (monga method, register, class, Intent, Base64)."
        } else {
            "Answer in clear, structured educational English suitable for students studying Android reverse engineering and Java."
        }

        val taskFocus = when (focus) {
            AiTutorFocus.EXECUTION_FLOW -> if (language == AppLanguage.CHICHEWA) {
                "Fotokozani ndondomeko ya momwe code iyi imayendera sitepe ndi sitepe pamene app ikuthamanga (execution flow): chomwe chimayamba, ma condition omwe amayesedwa, ndi zotsatira zake."
            } else {
                "Explain step-by-step how this code executes at runtime: entry points, branches/conditions, data transformations, and return values."
            }
            AiTutorFocus.COMPONENT_INTERACTIONS -> if (language == AppLanguage.CHICHEWA) {
                "Fotokozani momwe zigawo za code iyi zimalumikizirana (architecture & interactions): ma method omwe amaitanana, ma field omwe amagawana deta, ndi ma Android/Java API omwe akulankhulana nawo."
            } else {
                "Explain how the parts of this code connect and interact: method call relationships, field state sharing, and external Android/Java class dependencies."
            }
            AiTutorFocus.HIDDEN_LOGIC -> if (language == AppLanguage.CHICHEWA) {
                "Santhulani zinthu zobisika kapena zovuta kumvetsa (monga mayina a ProGuard, Base64, reflection, hashing, kapena URL) ndipo fotokozani cholinga chake chenicheni."
            } else {
                "Analyze any obfuscated, encoded, reflective, or cryptographic logic in this code and explain its true purpose clearly."
            }
            AiTutorFocus.SMALI_TO_JAVA_MAP -> if (language == AppLanguage.CHICHEWA) {
                "Fananizani ma register ndi ma instruction a Smali (v0, p0, invoke-*, if-*) ndi mizere ya Java kuti wophunzira awone momwe Smali imasinthira kukhala Java."
            } else {
                "Map the key Smali instructions and registers (v0, p0, invoke-*, branches) directly to their corresponding Java statements."
            }
            AiTutorFocus.CUSTOM_QUESTION -> customQuestion.trim()
        }

        val completenessRule = if (language == AppLanguage.CHICHEWA) {
            "MUSABISE kanthu kalikonse: fotokozani ma method onse, ma branch onse (if/else/loops), ma variable, zinthu zobisika, ndi momwe zigawo zonse za pulogalamuyi zimalumikizirana kuyambira poyambira mpaka pamapeto."
        } else {
            "Do NOT hide, omit, or skip anything: explain every method, branch, variable, hidden/encoded detail, and how all parts of the program work and interact from start to finish."
        }

        return """
            $langInstruction
            $completenessRule

            Focus for this lesson ($className):
            $taskFocus

            --- DECOMPILED JAVA ---
            $javaCode

            --- SMALI BYTECODE ---
            $smaliCode
        """.trimIndent()
    }
}
