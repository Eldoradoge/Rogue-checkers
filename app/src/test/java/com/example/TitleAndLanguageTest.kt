package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppLanguage
import com.example.data.AppLanguageStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TitleAndLanguageTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("rogue_checkers_audio_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun appLanguageStore_savesAndLoadsSelectedLanguage() {
        AppLanguageStore.save(context, AppLanguage.JAPANESE)
        assertEquals(AppLanguage.JAPANESE, AppLanguageStore.load(context))

        AppLanguageStore.save(context, AppLanguage.SPANISH)
        assertEquals(AppLanguage.SPANISH, AppLanguageStore.load(context))
    }

    @Test
    fun appLanguage_fromTag_normalizesRegionalTagsAndFallsBackToEnglish() {
        assertEquals(AppLanguage.PORTUGUESE, AppLanguage.fromTag("pt-BR"))
        assertEquals(AppLanguage.CHINESE, AppLanguage.fromTag("zh_CN"))
        assertEquals(AppLanguage.FRENCH, AppLanguage.fromTag("FR"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("xx-UNKNOWN"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag(null))
    }

    @Test
    fun titleStrings_allLanguagesHaveNonBlankStartAndSettingsLabels() {
        for (lang in AppLanguage.entries) {
            val s = AppLanguageStore.titleStrings(lang)
            assertTrue("start blank for $lang", s.start.isNotBlank())
            assertTrue("settings blank for $lang", s.settings.isNotBlank())
            assertTrue("languageSection blank for $lang", s.languageSection.isNotBlank())
            assertTrue("accountSection blank for $lang", s.accountSection.isNotBlank())
            assertTrue("syncSection blank for $lang", s.syncSection.isNotBlank())
        }
    }
}
