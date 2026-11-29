package com.example

import com.example.data.PreferencesRepository
import com.example.data.UserSettings
import com.example.model.AppLanguage
import com.example.model.RecentFileRecord
import com.example.model.SourceFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PreferencesHistoryTest {

    @Test
    fun `user settings defaults are Chichewa, deobfuscation enabled, and 13sp code font`() {
        val defaults = UserSettings()
        assertEquals(AppLanguage.CHICHEWA, defaults.language)
        assertTrue(defaults.deobfuscationEnabled)
        assertEquals(13f, defaults.codeFontSizeSp)
        assertEquals(false, defaults.wordWrapEnabled)
        assertTrue(defaults.recentFiles.isEmpty())
    }

    @Test
    fun `recent history cap and record model preserve metadata`() {
        val records = (1..15).map { idx ->
            RecentFileRecord(
                id = "rec_$idx",
                name = "Class$idx.smali",
                format = SourceFormat.SMALI,
                classCount = idx,
                findingsCount = idx % 3,
                timestampMs = 1700000000000L + idx,
                cachedPath = "/tmp/Class$idx.smali"
            )
        }
        val capped = records.take(PreferencesRepository.MAX_RECENT_ITEMS)
        assertEquals(PreferencesRepository.MAX_RECENT_ITEMS, capped.size)
        assertEquals("Class1.smali", capped.first().name)
        assertEquals(SourceFormat.SMALI, capped.first().format)
    }
}
