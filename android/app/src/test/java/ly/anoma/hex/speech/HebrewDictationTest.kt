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
        // Hebrew has a typing model now, so swipes read it.
        assertNull(swipeUnreadableIn(null, DictationLanguage.Hebrew))
    }

    @Test fun automaticPicksHebrewOnAHebrewPhone() {
        val phone = phoneLanguage(null, null, listOf(Locale.forLanguageTag("iw-IL"), Locale.US))
        assertEquals(DictationLanguage.Hebrew, phone.spoken)
        assertNull(phone.unsupported)
        assertEquals(listOf(DictationLanguage.English), phone.others)
    }

    @Test fun ivritIsForDictationsThatStartInHebrewAndOnlyWithTheLab() {
        assertTrue(options().ivrit)
        assertFalse(options(hebrewModel = false).ivrit)
        // The fine-tune can't translate or tell languages apart, so those keep the standard model.
        assertFalse(options(translate = true).ivrit)
        assertFalse(options(spoken = DictationLanguage.English).ivrit)
        // Automatic listening for Hebrew and English still starts in Hebrew, so a Hebrew phone or layout reaches ivrit.ai.
        assertTrue(options(candidates = listOf(DictationLanguage.Hebrew, DictationLanguage.English)).ivrit)
        assertFalse(options(spoken = DictationLanguage.English, candidates = listOf(DictationLanguage.English, DictationLanguage.Hebrew)).ivrit)
        assertTrue(options(candidates = listOf(DictationLanguage.Hebrew)).ivrit)
        // It never changes which engine runs: Faster English dictation still takes only English.
        assertEquals(Engine.Standard, engineFor(options()))
    }

    @Test fun ivritsFullPrecisionModelIsPinnedToIvritAisFile() {
        // 1,624,555,275 bytes, ivrit-ai/whisper-large-v3-turbo-ggml at 2130c78e: about 1.6 GB.
        assertEquals(1625, ModelStore.hebrew.megabytes)
        assertEquals(1_624_555_275L, ModelStore.hebrew.bytes)
        assertEquals("ivrit-whisper-large-v3-turbo-c8090411113357097bfafc2b8e228ec1639fa7f5fe4ecb5d054ac0ccef8641b1.bin",
            ModelStore.hebrew.fileName)
    }

    @Test fun theQuantizedModelIsTheSmallerDefaultAndAFileOfItsOwn() {
        assertEquals(574_041_195L, ModelStore.hebrewQuantized.bytes)
        assertEquals(574, ModelStore.hebrewQuantized.megabytes)
        assertEquals("ivrit-whisper-large-v3-turbo-q5_0-6c1da92e8e41dd64b8cc402eee7eb7a433d2152567e1a4d9cf181fefcc67a572.bin",
            ModelStore.hebrewQuantized.fileName)
        // Each is its own download, so switching never overwrites the other.
        assertTrue(ModelStore.hebrewQuantized.fileName != ModelStore.hebrew.fileName)
        assertTrue(ModelStore.hebrewQuantized.bytes < ModelStore.hebrew.bytes)
    }

    @Test fun theChosenModelIsTriedFirstAndTheOtherIsTheFallback() {
        assertEquals(listOf(ModelStore.hebrewQuantized, ModelStore.hebrew), ModelStore.hebrewModels(fullPrecision = false))
        assertEquals(listOf(ModelStore.hebrew, ModelStore.hebrewQuantized), ModelStore.hebrewModels(fullPrecision = true))
        // The choice doesn't change when ivrit.ai's model is used, only which file.
        assertTrue(options().copy(hebrewFullPrecision = true).ivrit)
        assertFalse(options(hebrewModel = false).copy(hebrewFullPrecision = true).ivrit)
        assertFalse(SpeechOptions(Style.Polished, DictationLanguage.Hebrew, clean = true, translate = false).hebrewFullPrecision)
    }

    private val sizes = listOf(100L, 10L, 5L, 5L)
    private fun combined(vararg states: ModelStore.State) = Zipformer.combined(states.toList(), sizes)

    @Test fun zipformerIsOffAndItsFilesArePinned() {
        assertFalse(SpeechOptions(Style.Polished, DictationLanguage.Hebrew, clean = true, translate = false).hebrewFast)
        val stores = listOf(ModelStore.zipformerEncoder, ModelStore.zipformerDecoder, ModelStore.zipformerJoiner, ModelStore.zipformerTokens)
        assertEquals(70478964L + 1049105L + 771805L + 17086L, stores.sumOf { it.bytes })
        assertEquals(72, Zipformer.megabytes)
        // Each file is told apart on disk by name, so one cannot stand in for another.
        assertEquals(4, stores.map { it.fileName }.toSet().size)
    }

    @Test fun zipformerDownloadReadsAsOne() {
        val ready = ModelStore.State.Ready
        val none = ModelStore.State.Available
        assertEquals(ModelStore.State.Available, combined(none, none, none, none))
        assertEquals(ModelStore.State.Ready, combined(ready, ready, ready, ready))
        // The share is by bytes, and never 100 before every file is there.
        assertEquals(ModelStore.State.Loading(83), combined(ready, none, none, none))
        assertEquals(ModelStore.State.Loading(95), combined(ready, ready, ready, ModelStore.State.Loading(0)))
        assertEquals(ModelStore.State.Loading(99), combined(ready, ready, ready, ModelStore.State.Loading(100)))
        assertTrue(combined(ready, ModelStore.State.Loading(50), none, none) is ModelStore.State.Loading)
        assertEquals(ModelStore.State.WaitingForWifi, combined(ModelStore.State.WaitingForWifi, none, none, none))
        assertEquals(ModelStore.State.Retry(ModelStore.Problem.Connection), combined(ready, ModelStore.State.Retry(ModelStore.Problem.Connection), none, none))
    }
}
