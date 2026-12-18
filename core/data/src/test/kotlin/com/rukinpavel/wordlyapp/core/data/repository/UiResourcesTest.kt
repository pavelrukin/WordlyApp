package com.rukinpavel.wordlyapp.core.data.repository

import com.rukinpavel.wordlyapp.core.model.Language
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Guards the per-language string resources that live in :core:ui (read from the file system). */
class UiResourcesTest {

    private val nameRegex = Regex("""<string\s+name="([^"]+)"[^>]*>(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)

    private fun strings(folder: String): Map<String, String> {
        val file = File("../ui/src/main/res/$folder/strings.xml")
        assertTrue("Missing ${file.path}", file.exists())
        return nameRegex
            .findAll(file.readText(Charsets.UTF_8))
            .associate { match -> match.groupValues[1] to match.groupValues[2].trim() }
    }

    private fun folder(language: Language) = "values-${language.code}"

    @Test
    fun `every language has the same string keys as English`() {
        val englishKeys = strings("values-en").keys
        Language.entries.forEach { language ->
            assertEquals("Key mismatch in ${folder(language)}", englishKeys, strings(folder(language)).keys)
        }
    }

    @Test
    fun `tutorial demo word has five letters that are on the language keyboard`() {
        Language.entries.forEach { language ->
            val word = strings(folder(language)).getValue("tutorial_demo_word")
            val keyboardLetters = language.keyboardRows.joinToString("").toSet()
            assertEquals("${language.code}: demo word '$word' must have 5 letters", 5, word.length)
            assertEquals("${language.code}: demo word must be upper case", word.uppercase(), word)
            val onKeyboard = word.all { letter -> letter in keyboardLetters }
            assertTrue("${language.code}: demo word '$word' uses letters not on keyboard", onKeyboard)
        }
    }

    @Test
    fun `language names are only defined in the default resources`() {
        val default = strings("values")
        Language.entries.forEach { language ->
            assertTrue("lang_${language.code} missing in default strings", default.containsKey("lang_${language.code}"))
            assertTrue(
                "lang_${language.code} must not be duplicated in ${folder(language)}",
                strings(folder(language)).keys.none { it.startsWith("lang_") },
            )
        }
    }
}
