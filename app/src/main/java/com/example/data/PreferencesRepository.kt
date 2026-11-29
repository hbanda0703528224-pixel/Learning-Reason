package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.RecentFileRecord
import com.example.model.SourceFormat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "learning_reason_prefs")

data class UserSettings(
    val language: AppLanguage = AppLanguage.CHICHEWA,
    val deobfuscationEnabled: Boolean = true,
    val codeFontSizeSp: Float = 13f,
    val wordWrapEnabled: Boolean = false,
    val recentFiles: List<RecentFileRecord> = emptyList()
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val DEOBFUSCATE = booleanPreferencesKey("deobfuscate")
        val CODE_FONT_SIZE = floatPreferencesKey("code_font_size")
        val WORD_WRAP = booleanPreferencesKey("word_wrap")
        val RECENT_FILES_JSON = stringPreferencesKey("recent_files_json")
    }

    companion object {
        const val MAX_RECENT_ITEMS = 12
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val langCode = prefs[Keys.LANGUAGE] ?: AppLanguage.CHICHEWA.code
        val language = AppLanguage.entries.firstOrNull { it.code == langCode } ?: AppLanguage.CHICHEWA
        val deobfuscate = prefs[Keys.DEOBFUSCATE] ?: true
        val fontSize = (prefs[Keys.CODE_FONT_SIZE] ?: 13f).coerceIn(10f, 22f)
        val wordWrap = prefs[Keys.WORD_WRAP] ?: false
        val recent = parseRecentJson(prefs[Keys.RECENT_FILES_JSON])
        UserSettings(
            language = language,
            deobfuscationEnabled = deobfuscate,
            codeFontSizeSp = fontSize,
            wordWrapEnabled = wordWrap,
            recentFiles = recent
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.code
        }
    }

    suspend fun setDeobfuscationEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DEOBFUSCATE] = enabled
        }
    }

    suspend fun setCodeFontSize(sizeSp: Float) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CODE_FONT_SIZE] = sizeSp.coerceIn(10f, 22f)
        }
    }

    suspend fun setWordWrapEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WORD_WRAP] = enabled
        }
    }

    suspend fun addRecentRecord(record: RecentFileRecord) {
        context.dataStore.edit { prefs ->
            val current = parseRecentJson(prefs[Keys.RECENT_FILES_JSON]).toMutableList()
            val replaced = current.filter { it.name == record.name && it.format == record.format && it.cachedPath != record.cachedPath }
            replaced.forEach { old -> runCatching { File(old.cachedPath).delete() } }
            current.removeAll { it.name == record.name && it.format == record.format }
            current.add(0, record)
            if (current.size > MAX_RECENT_ITEMS) {
                val evicted = current.subList(MAX_RECENT_ITEMS, current.size).toList()
                evicted.forEach { old ->
                    if (current.take(MAX_RECENT_ITEMS).none { it.cachedPath == old.cachedPath }) {
                        runCatching { File(old.cachedPath).delete() }
                    }
                }
            }
            prefs[Keys.RECENT_FILES_JSON] = serializeRecentJson(current.take(MAX_RECENT_ITEMS))
        }
    }

    suspend fun removeRecentRecord(recordId: String) {
        context.dataStore.edit { prefs ->
            val current = parseRecentJson(prefs[Keys.RECENT_FILES_JSON]).toMutableList()
            val removed = current.filter { it.id == recordId }
            current.removeAll { it.id == recordId }
            removed.forEach { rec ->
                if (current.none { it.cachedPath == rec.cachedPath }) {
                    runCatching { File(rec.cachedPath).delete() }
                }
            }
            prefs[Keys.RECENT_FILES_JSON] = serializeRecentJson(current)
        }
    }

    suspend fun clearRecentRecords() {
        context.dataStore.edit { prefs ->
            val current = parseRecentJson(prefs[Keys.RECENT_FILES_JSON])
            current.forEach { rec -> runCatching { File(rec.cachedPath).delete() } }
            prefs.remove(Keys.RECENT_FILES_JSON)
        }
    }

    internal fun parseRecentJson(raw: String?): List<RecentFileRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val formatName = obj.optString("format", SourceFormat.SMALI.name)
                    val format = runCatching { SourceFormat.valueOf(formatName) }.getOrDefault(SourceFormat.SMALI)
                    add(
                        RecentFileRecord(
                            id = obj.optString("id"),
                            name = obj.optString("name"),
                            format = format,
                            classCount = obj.optInt("classCount", 1),
                            findingsCount = obj.optInt("findingsCount", 0),
                            timestampMs = obj.optLong("timestampMs", 0L),
                            cachedPath = obj.optString("cachedPath")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    internal fun serializeRecentJson(items: List<RecentFileRecord>): String {
        val arr = JSONArray()
        items.forEach { rec ->
            arr.put(
                JSONObject().apply {
                    put("id", rec.id)
                    put("name", rec.name)
                    put("format", rec.format.name)
                    put("classCount", rec.classCount)
                    put("findingsCount", rec.findingsCount)
                    put("timestampMs", rec.timestampMs)
                    put("cachedPath", rec.cachedPath)
                }
            )
        }
        return arr.toString()
    }
}
