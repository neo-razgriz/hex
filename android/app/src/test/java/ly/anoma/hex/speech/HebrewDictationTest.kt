package ly.anoma.hex.speech

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/** עברית: Whisper's "he", on stock Whisper small, or ivrit.ai's Hebrew fine-tune of Whisper large-v3-turbo with Labs ›
 * Hebrew dictation. The keys are Labs › Keyboard › Hebrew layout's. */
class HebrewDictationTest {
    private fun options(hebrewModel: Boolean = true, translate: Boolean = false,
                        spoken: DictationLanguage = DictationLanguage.Hebrew, candidates: List<DictationLanguage> = emptyList()) =
        SpeechOptions(Style.Polished, spoken, clean = true, translate = translate, candidates = candidates, hebrewModel = hebrewModel)

    @Test fun hebrewIsADictationLanguage() {
        assertEquals(DictationLanguage.Hebrew, DictationLanguage.matching("he"))
        // Android reports Hebrew as "iw", so a Hebrew phone finds it.
        assertEquals(DictationLanguage.Hebrew, DictationLanguage.matching("iw"))
        assertEquals("he", DictationLanguage.Hebrew.code)
        assertEquals("עברית", DictationLanguage.Hebrew.label)
        assertEquals(Spoken.Hebrew, DictationLanguage.Hebrew.layout)
        assertEquals("עברית", swipeUnreadableIn(null, DictationLanguage.Hebrew))
    }

    @Test fun automaticPicksHebrewOnAHebrewPhone() {
        val phone = phoneLanguage(null, null, listOf(Locale.forLanguageTag("iw-IL"), Locale.US))
        assertEquals(DictationLanguage.Hebrew, phone.spoken)
        assertNull(phone.unsupported)
        assertEquals(listOf(DictationLanguage.English), phone.others)
    }

    @Test fun ivritIsForHebrewOnlyAndOnlyWithTheLab() {
        assertTrue(options().ivrit)
        assertFalse(options(hebrewModel = false).ivrit)
        // The fine-tune can't translate or tell languages apart, so those keep the standard model.
        assertFalse(options(translate = true).ivrit)
        assertFalse(options(spoken = DictationLanguage.English).ivrit)
        assertFalse(options(candidates = listOf(DictationLanguage.Hebrew, DictationLanguage.English)).ivrit)
        assertTrue(options(candidates = listOf(DictationLanguage.Hebrew)).ivrit)
        // It never changes which engine runs: Faster English dictation still takes only English.
        assertEquals(Engine.Standard, engineFor(options()))
    }

    @Test fun ivritsModelIsPinnedToIvritAisFile() {
        // 1,624,555,275 bytes, ivrit-ai/whisper-large-v3-turbo-ggml at 2130c78e: about 1.6 GB.
        assertEquals(1625, ModelStore.hebrew.megabytes)
        assertEquals("ivrit-whisper-large-v3-turbo-c8090411113357097bfafc2b8e228ec1639fa7f5fe4ecb5d054ac0ccef8641b1.bin",
            ModelStore.hebrew.fileName)
    }
}
