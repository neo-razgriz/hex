package ly.anoma.hex.keyboard

import ly.anoma.hex.speech.DictationLanguage
import ly.anoma.hex.speech.Spoken
import ly.anoma.hex.speech.typingLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Labs › Keyboard › Hebrew layout: the standard Israeli keys, typed as tapped, with Western digits and no typing model. */
class HebrewLayoutTest {
    private fun page(symbols: Boolean = false, numberRow: Boolean = false) =
        KeyboardPage(Spoken.Hebrew, symbols, more = false, shifted = false, locked = false, enter = EnterKey(null, 0),
            kind = FieldKind.Text, numberRow = numberRow)

    @Test fun hebrewIsALabLayoutThatTypesAsTapped() {
        assertFalse(Spoken.Hebrew in Spoken.available())
        assertFalse(Spoken.Hebrew in Spoken.available(arabicLayout = true))
        assertTrue(Spoken.Hebrew in Spoken.available(hebrewLayout = true))
        assertEquals(Spoken.entries - Spoken.Arabic, Spoken.available(hebrewLayout = true))
        assertEquals(Spoken.entries, Spoken.available(arabicLayout = true, hebrewLayout = true))
        assertEquals(Spoken.Hebrew, Spoken.matching("he"))
        // Android still reports Hebrew as "iw".
        assertEquals(Spoken.Hebrew, Spoken.matching("iw"))
        assertFalse(Spoken.Hebrew.hasModel)
        assertNull(typingLayout(Spoken.Hebrew, DictationLanguage.English))
        assertNull(typingLayout(null, DictationLanguage.Hebrew))
    }

    @Test fun eachLabLayoutFollowsItsOwnSwitch() {
        assertFalse(Spoken.enabled(Spoken.Hebrew, arabicLayout = true, hebrewLayout = false))
        assertFalse(Spoken.enabled(Spoken.Arabic, arabicLayout = false, hebrewLayout = true))
        assertTrue(Spoken.enabled(Spoken.Hebrew, arabicLayout = false, hebrewLayout = true))
        assertTrue(Spoken.enabled(Spoken.English, arabicLayout = false, hebrewLayout = false))
    }

    @Test fun israeliRowsWithEveryLetterAndFinalForm() {
        val hebrew = page()
        assertEquals(listOf("'קראטוןםפ", "שדגכעיחלךף", "זסבהנמצתץ"), hebrew.lines)
        // The apostrophe, the 22 letters and the 5 final forms, each once.
        val all = hebrew.lines.joinToString("")
        assertEquals(28, all.length)
        assertEquals(28, all.toSet().size)
        assertEquals("'אבגדהוזחטיכלמנסעפצקרשת".toSet() + "ךםןףץ".toSet(), all.toSet())
        // Row 1 has nine keys and is centred. Row 2 is the widest at ten, so row 3's nine leave half a letter for shift and delete.
        assertEquals(0.5f, KeyboardMetrics.sideWidth(hebrew, hebrew.lines))
    }

    @Test fun digitsAndPunctuationAreTheLatinOnes() {
        val letters = page()
        assertEquals(KeyboardLetters.DIGITS, letters.digitSet)
        assertEquals(KeyboardLetters.DIGITS, page(numberRow = true).digits)
        assertEquals(KeyboardLetters.DIGITS, page(symbols = true).lines[0])
        assertEquals(",", letters.commaText)
        assertEquals(".", letters.periodText)
        // Row 1 has nine keys, so 0 would have none: no digit corner hints on it.
        assertNull(letters.hint(0, 0))
    }

    @Test fun hebrewLettersHoldNothingButTheApostropheHoldsGeresh() {
        assertEquals(listOf("'", "׳", "״"), LetterFeedback.options('\'', "he"))
        assertEquals(emptyList<String>(), LetterFeedback.options('ש', "he"))
        assertEquals(emptyList<String>(), LetterFeedback.holds('ק', "he", page().hint(0, 0)))
    }
}
