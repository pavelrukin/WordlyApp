package com.rukinpavel.wordlyapp.core.data.repository

import com.rukinpavel.wordlyapp.core.model.Language
import com.rukinpavel.wordlyapp.core.model.NativeLanguage
import org.junit.Assert.assertEquals
import org.junit.Test

class NativeLanguagePreferenceTest {

    @Test
    fun `unset value resolves to the system language`() {
        assertEquals(NativeLanguage.Selected(Language.PL), nativeLanguageFromStored(null, Language.PL))
    }

    @Test
    fun `off marker resolves to Off`() {
        assertEquals(NativeLanguage.Off, nativeLanguageFromStored("off", Language.PL))
    }

    @Test
    fun `known code resolves to that language`() {
        assertEquals(NativeLanguage.Selected(Language.DE), nativeLanguageFromStored("de", Language.PL))
    }

    @Test
    fun `every supported language code round trips through the stored value`() {
        Language.entries.forEach { language ->
            val other = Language.entries.first { it != language }
            assertEquals(NativeLanguage.Selected(language), nativeLanguageFromStored(language.code, other))
        }
    }

    @Test
    fun `blank stored value is treated as unset`() {
        assertEquals(NativeLanguage.Selected(Language.UK), nativeLanguageFromStored("", Language.UK))
    }

    @Test
    fun `unset value for a system language outside the supported eight resolves to the English fallback`() {
        assertEquals(
            NativeLanguage.Selected(Language.EN),
            nativeLanguageFromStored(null, Language.fromCode("hu")),
        )
    }

    @Test
    fun `unknown code resolves to the system language`() {
        assertEquals(NativeLanguage.Selected(Language.PL), nativeLanguageFromStored("hu", Language.PL))
    }
}
