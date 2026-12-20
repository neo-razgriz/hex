package ly.anoma.hex.speech

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LanguagesShownTest {
    @Test fun everythingIsShownUntilSomethingIsUnchecked() {
        assertEquals(DictationLanguage.entries, DictationLanguage.shown(emptySet()))
    }

    @Test fun anUncheckedLanguageLeavesTheList() {
        val shown = DictationLanguage.shown(setOf("fr", "de"))
        assertTrue(DictationLanguage.French !in shown && DictationLanguage.German !in shown)
        assertEquals(DictationLanguage.entries.size - 2, shown.size)
    }

    @Test fun theLanguageInUseStaysListed() {
        assertTrue(DictationLanguage.French in DictationLanguage.shown(setOf("fr"), keep = DictationLanguage.French))
        assertTrue(Spoken.French in Spoken.shown(Spoken.entries, setOf("fr"), keep = Spoken.French))
        assertTrue(Spoken.French !in Spoken.shown(Spoken.entries, setOf("fr")))
    }

    @Test fun hidingHidesTheLayoutToo() {
        // Layouts and dictation languages share one set of codes.
        assertEquals(Spoken.entries - Spoken.Hebrew, Spoken.shown(Spoken.entries, setOf("he")))
    }

    @Test fun theOrderOfAGivenListIsKept() {
        val recent = listOf(DictationLanguage.Hebrew, DictationLanguage.English)
        assertEquals(recent.take(1), DictationLanguage.shown(setOf("en"), from = recent))
    }
}
