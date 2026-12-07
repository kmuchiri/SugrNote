package com.example.sugrnote.data.settings

import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.preferencesOf
import com.example.sugrnote.domain.model.LongActingInsulin
import com.example.sugrnote.domain.model.ShortActingInsulin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InsulinPreferencesTest {

    @Test
    fun longActingInsulin_entriesAndLabelsMatchExpectedList() {
        assertEquals(listOf(LongActingInsulin.LANTUS, LongActingInsulin.TRESIBA), LongActingInsulin.entries)
        assertEquals("Lantus", LongActingInsulin.LANTUS.displayLabel)
        assertEquals("Tresiba", LongActingInsulin.TRESIBA.displayLabel)
    }

    @Test
    fun shortActingInsulin_entriesAndLabelsMatchExpectedList() {
        assertEquals(
            listOf(ShortActingInsulin.NOVORAPID, ShortActingInsulin.FIASP, ShortActingInsulin.HUMALOG),
            ShortActingInsulin.entries
        )
        assertEquals("NovoRapid", ShortActingInsulin.NOVORAPID.displayLabel)
        assertEquals("Fiasp", ShortActingInsulin.FIASP.displayLabel)
        assertEquals("Humalog", ShortActingInsulin.HUMALOG.displayLabel)
    }

    @Test
    fun fromStoredName_parsesValidAndInvalidValuesSafely() {
        assertEquals(LongActingInsulin.LANTUS, LongActingInsulin.fromStoredName("LANTUS"))
        assertEquals(LongActingInsulin.TRESIBA, LongActingInsulin.fromStoredName("TRESIBA"))
        assertNull(LongActingInsulin.fromStoredName(null))
        assertNull(LongActingInsulin.fromStoredName(""))
        assertNull(LongActingInsulin.fromStoredName("UNKNOWN"))

        assertEquals(ShortActingInsulin.NOVORAPID, ShortActingInsulin.fromStoredName("NOVORAPID"))
        assertEquals(ShortActingInsulin.FIASP, ShortActingInsulin.fromStoredName("FIASP"))
        assertEquals(ShortActingInsulin.HUMALOG, ShortActingInsulin.fromStoredName("HUMALOG"))
        assertNull(ShortActingInsulin.fromStoredName(null))
        assertNull(ShortActingInsulin.fromStoredName(""))
        assertNull(ShortActingInsulin.fromStoredName("UNKNOWN"))
    }

    @Test
    fun userPreferences_defaultsHaveNoSelectedInsulins() {
        val defaults = UserPreferences()
        assertNull(defaults.longActingInsulin)
        assertNull(defaults.shortActingInsulin)
    }

    @Test
    fun toUserPreferences_mapsEmptyPreferences() {
        val mapped = SettingsRepository.toUserPreferences(emptyPreferences())
        assertNull(mapped.longActingInsulin)
        assertNull(mapped.shortActingInsulin)
    }

    @Test
    fun toUserPreferences_mapsValidSelections() {
        val prefs = preferencesOf(
            SettingsRepository.Keys.LONG_ACTING_INSULIN to LongActingInsulin.TRESIBA.name,
            SettingsRepository.Keys.SHORT_ACTING_INSULIN to ShortActingInsulin.FIASP.name
        )
        val mapped = SettingsRepository.toUserPreferences(prefs)
        assertEquals(LongActingInsulin.TRESIBA, mapped.longActingInsulin)
        assertEquals(ShortActingInsulin.FIASP, mapped.shortActingInsulin)
    }

    @Test
    fun toUserPreferences_mapsPartialSelections() {
        val onlyLong = preferencesOf(
            SettingsRepository.Keys.LONG_ACTING_INSULIN to LongActingInsulin.LANTUS.name
        )
        val mappedLong = SettingsRepository.toUserPreferences(onlyLong)
        assertEquals(LongActingInsulin.LANTUS, mappedLong.longActingInsulin)
        assertNull(mappedLong.shortActingInsulin)

        val onlyShort = preferencesOf(
            SettingsRepository.Keys.SHORT_ACTING_INSULIN to ShortActingInsulin.HUMALOG.name
        )
        val mappedShort = SettingsRepository.toUserPreferences(onlyShort)
        assertNull(mappedShort.longActingInsulin)
        assertEquals(ShortActingInsulin.HUMALOG, mappedShort.shortActingInsulin)
    }

    @Test
    fun toUserPreferences_handlesCorruptedInsulinValuesGracefully() {
        val prefs = preferencesOf(
            SettingsRepository.Keys.LONG_ACTING_INSULIN to "INVALID_LONG",
            SettingsRepository.Keys.SHORT_ACTING_INSULIN to "INVALID_SHORT"
        )
        val mapped = SettingsRepository.toUserPreferences(prefs)
        assertNull(mapped.longActingInsulin)
        assertNull(mapped.shortActingInsulin)
    }
}
