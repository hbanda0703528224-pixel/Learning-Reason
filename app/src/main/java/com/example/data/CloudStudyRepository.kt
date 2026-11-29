package com.example.data

import android.content.Context
import com.example.R
import com.example.model.DecompiledClassItem
import com.example.model.SourceFormat
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CloudStudyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val MAX_FILE_NAME_LEN = 200
        const val MAX_CLASS_NAME_LEN = 300
        const val MAX_SIMPLE_NAME_LEN = 150
        const val MAX_PACKAGE_NAME_LEN = 250
        const val MAX_CODE_LEN = 200_000
        const val MAX_AI_NOTES_LEN = 100_000
    }

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) {
            "User must be signed in with Google before accessing Firestore."
        }
        return uid
    }

    suspend fun syncUserProfile(user: FirebaseUser, preferredLanguageCode: String): Result<Unit> {
        val uid = user.uid
        val docPath = "users/$uid"
        return try {
            val lang = if (preferredLanguageCode == "en") "en" else "ny"
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            val displayName = (user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore('@')
                ?: "Student")
                .take(120)
            val email = user.email?.takeIf { it.isNotBlank() }?.take(254)
            val photoUrl = user.photoUrl?.toString()?.takeIf { it.isNotBlank() }?.take(1024)

            if (!existing.exists()) {
                val createPayload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", displayName)
                    if (email != null) put("email", email)
                    if (photoUrl != null) put("photoUrl", photoUrl)
                    put("preferredLanguage", lang)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(createPayload).await()
            } else {
                val updatePayload = buildMap<String, Any> {
                    put("displayName", displayName)
                    if (email != null) put("email", email)
                    if (photoUrl != null) put("photoUrl", photoUrl)
                    put("preferredLanguage", lang)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePreferredLanguage(preferredLanguageCode: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val docPath = "users/$uid"
        return try {
            val lang = if (preferredLanguageCode == "en") "en" else "ny"
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                docRef.update(
                    mapOf(
                        "preferredLanguage" to lang,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeStudySessions(userId: String): Flow<List<CloudStudySession>> = flow {
        require(userId.isNotBlank()) { "Authenticated userId is required to observe study sessions." }
        val path = "users/$userId/studySessions"
        emitAll(
            db.collection("users")
                .document(userId)
                .collection("studySessions")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudStudySession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveStudySession(
        fileName: String,
        sourceFormat: SourceFormat,
        classCount: Int,
        decompiledClass: DecompiledClassItem,
        aiNotes: String?
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/studySessions"
        return try {
            val uid = requireUserId()
            val cleanFileName = fileName.trim().ifEmpty { "${decompiledClass.simpleName}.smali" }.take(MAX_FILE_NAME_LEN)
            val cleanClassName = decompiledClass.fullName.trim().ifEmpty { cleanFileName }.take(MAX_CLASS_NAME_LEN)
            val cleanSimpleName = decompiledClass.simpleName.trim().ifEmpty { cleanClassName.substringAfterLast('.') }.take(MAX_SIMPLE_NAME_LEN)
            val cleanPackageName = decompiledClass.packageName.trim().take(MAX_PACKAGE_NAME_LEN)
            val safeSmali = decompiledClass.smaliCode.ifBlank { "// Empty smali" }
            val safeJava = decompiledClass.javaCode.ifBlank { "// Empty java" }

            if (safeSmali.length > MAX_CODE_LEN || safeJava.length > MAX_CODE_LEN) {
                return Result.failure(
                    IllegalArgumentException("Class source exceeds the 200,000-character cloud sync limit.")
                )
            }

            val sanitizedNotes = aiNotes?.trim()?.takeIf { it.isNotEmpty() }?.take(MAX_AI_NOTES_LEN)
            val docId = buildStableDocId(cleanFileName, cleanClassName)
            val docRef = db.collection("users")
                .document(uid)
                .collection("studySessions")
                .document(docId)
            docPath = docRef.path

            val existing = docRef.get().await()
            if (!existing.exists()) {
                val createPayload = buildMap<String, Any> {
                    put("userId", uid)
                    put("fileName", cleanFileName)
                    put("sourceFormat", sourceFormat.name)
                    put("className", cleanClassName)
                    put("simpleName", cleanSimpleName)
                    put("packageName", cleanPackageName)
                    put("classCount", classCount.coerceIn(1, 100_000).toLong())
                    put("findingsCount", decompiledClass.findings.size.coerceIn(0, 100_000).toLong())
                    put("smaliCode", safeSmali)
                    put("javaCode", safeJava)
                    if (sanitizedNotes != null) put("aiNotes", sanitizedNotes)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(createPayload).await()
            } else {
                val updatePayload = buildMap<String, Any> {
                    put("fileName", cleanFileName)
                    put("sourceFormat", sourceFormat.name)
                    put("className", cleanClassName)
                    put("simpleName", cleanSimpleName)
                    put("packageName", cleanPackageName)
                    put("classCount", classCount.coerceIn(1, 100_000).toLong())
                    put("findingsCount", decompiledClass.findings.size.coerceIn(0, 100_000).toLong())
                    put("smaliCode", safeSmali)
                    put("javaCode", safeJava)
                    if (sanitizedNotes != null) put("aiNotes", sanitizedNotes)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updatePayload).await()
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateAiNotes(sessionId: String, aiNotes: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/studySessions/$sessionId"
        return try {
            val uid = requireUserId()
            require(sessionId.isNotBlank()) { "Session ID must not be blank." }
            val docRef = db.collection("users")
                .document(uid)
                .collection("studySessions")
                .document(sessionId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "aiNotes" to aiNotes.trim().take(MAX_AI_NOTES_LEN),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteStudySession(sessionId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/studySessions/$sessionId"
        return try {
            val uid = requireUserId()
            require(sessionId.isNotBlank()) { "Session ID must not be blank." }
            val docRef = db.collection("users")
                .document(uid)
                .collection("studySessions")
                .document(sessionId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    internal fun buildStableDocId(fileName: String, className: String): String {
        val raw = "${fileName}_${className}"
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .take(80)
            .ifEmpty { "session" }
        val hash = Integer.toHexString("${fileName}#${className}".hashCode())
        return "${raw}_${hash}".take(120)
    }
}
