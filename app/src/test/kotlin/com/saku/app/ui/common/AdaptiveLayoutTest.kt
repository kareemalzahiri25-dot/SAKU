package com.saku.app.ui.common

import androidx.compose.ui.unit.dp
import com.saku.app.data.preference.AppLanguage
import com.saku.app.data.preference.AppPreferences
import org.junit.Assert.assertEquals
import org.junit.Test

class AdaptiveLayoutTest {

    @Test
    fun classifyWindowWidth_handlesCompactMediumAndExpandedBreakpoints() {
        assertEquals(SakuWindowWidthClass.COMPACT, classifyWindowWidth(320.dp))
        assertEquals(SakuWindowWidthClass.COMPACT, classifyWindowWidth(599.dp))
        assertEquals(SakuWindowWidthClass.MEDIUM, classifyWindowWidth(600.dp))
        assertEquals(SakuWindowWidthClass.MEDIUM, classifyWindowWidth(839.dp))
        assertEquals(SakuWindowWidthClass.EXPANDED, classifyWindowWidth(840.dp))
        assertEquals(SakuWindowWidthClass.EXPANDED, classifyWindowWidth(1280.dp))
    }

    @Test
    fun adaptiveGridColumns_scalesAcrossPhoneTabletAndLargeFontScale() {
        // Narrow phone at normal font scale still fits 2 columns for 152dp min width? 320 < 152*2+12=316 -> 2 columns
        assertEquals(2, adaptiveGridColumns(availableWidth = 328.dp, minItemWidth = 152.dp))
        // Large accessibility font scale (1.5x -> capped 1.35x) drops narrow screen to 1 spacious column
        assertEquals(1, adaptiveGridColumns(availableWidth = 328.dp, minItemWidth = 152.dp, fontScale = 1.5f))
        // Expanded tablet scales cleanly up to maxColumns = 4
        assertEquals(4, adaptiveGridColumns(availableWidth = 900.dp, minItemWidth = 152.dp, maxColumns = 4))
    }

    @Test
    fun resolveInitialLanguage_respectsSavedPreferenceOrFallsBackToSystemLocale() {
        assertEquals(AppLanguage.ENGLISH, AppPreferences.resolveInitialLanguage(savedCode = "en", deviceLanguageCode = "id"))
        assertEquals(AppLanguage.INDONESIAN, AppPreferences.resolveInitialLanguage(savedCode = "id", deviceLanguageCode = "en"))
        assertEquals(AppLanguage.INDONESIAN, AppPreferences.resolveInitialLanguage(savedCode = null, deviceLanguageCode = "id"))
        assertEquals(AppLanguage.INDONESIAN, AppPreferences.resolveInitialLanguage(savedCode = null, deviceLanguageCode = "in"))
        assertEquals(AppLanguage.ENGLISH, AppPreferences.resolveInitialLanguage(savedCode = null, deviceLanguageCode = "en"))
        assertEquals(AppLanguage.ENGLISH, AppPreferences.resolveInitialLanguage(savedCode = null, deviceLanguageCode = "ja"))
    }
}
